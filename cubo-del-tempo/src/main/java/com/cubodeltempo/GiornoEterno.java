package com.cubodeltempo;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.clock.ServerClockManager;
import net.minecraft.world.clock.WorldClock;
import net.minecraft.world.clock.WorldClocks;
import net.minecraft.world.level.gamerules.GameRules;
import org.jspecify.annotations.Nullable;

/**
 * Il "regista" del Cubo del Giorno: finche' nel mondo c'e' almeno un cubo, l'orologio del mondo resta fermo
 * a mezzogiorno (oppure a mezzanotte, se qualcuno ha premuto il cubo). Quando si toglie l'ultimo cubo, l'orologio
 * torna all'ora che c'era prima di mettere il primo cubo e riparte come prima.
 * <p>
 * Ogni cambio non e' un salto: il sole e la luna corrono veloci nel cielo per {@link #DURATA_CAMBIO} tick.
 * Premendo il cubo vanno sempre in avanti (tramonto, alba); mettendo il primo cubo o togliendo l'ultimo prendono la
 * strada piu' corta, anche all'indietro (se metti il cubo nel pomeriggio, il sole risale fino a mezzogiorno).
 */
public final class GiornoEterno {
	/** Quanto dura il "giro veloce" del sole quando cambia l'ora (60 tick = 3 secondi). */
	public static final int DURATA_CAMBIO = 60;
	/** Un giorno di Minecraft dura 24000 tick. */
	public static final int GIORNO = 24000;
	public static final int MEZZOGIORNO = 6000;
	public static final int MEZZANOTTE = 18000;
	/** Ogni quanti tick si controlla che i cubi della lista ci siano ancora davvero. */
	private static final int CONTROLLO_CUBI = 40;

	/** Come andava l'orologio prima del primo cubo: ora, velocita' e se era in pausa (/time pause). */
	public record OrarioPrima(long ticks, float velocita, boolean pausa) {
		static final Codec<OrarioPrima> CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.LONG.fieldOf("ticks").forGetter(OrarioPrima::ticks),
			Codec.FLOAT.fieldOf("velocita").forGetter(OrarioPrima::velocita),
			Codec.BOOL.fieldOf("pausa").forGetter(OrarioPrima::pausa)
		).apply(i, OrarioPrima::new));
	}

	/**
	 * Tutto quello che va salvato col mondo: dove sono i cubi, se e' notte e l'ora di prima.
	 * L'ora di prima resta salvata finche' l'orologio non ci e' tornato davvero (anche durante il giro veloce finale).
	 */
	public record Stato(List<GlobalPos> cubi, boolean notte, Optional<OrarioPrima> orarioPrima) {
		static final Stato VUOTO = new Stato(List.of(), false, Optional.empty());
		static final Codec<Stato> CODEC = RecordCodecBuilder.create(i -> i.group(
			GlobalPos.CODEC.listOf().fieldOf("cubi").forGetter(Stato::cubi),
			Codec.BOOL.fieldOf("notte").forGetter(Stato::notte),
			OrarioPrima.CODEC.optionalFieldOf("orario_prima").forGetter(Stato::orarioPrima)
		).apply(i, Stato::new));

		public boolean attivo() {
			return !this.cubi.isEmpty();
		}
	}

	private static final AttachmentType<Stato> STATO = AttachmentRegistry.create(
		CuboDelTempo.id("cubo_del_giorno"),
		builder -> builder.persistent(Stato.CODEC).initializer(() -> Stato.VUOTO)
	);

	/**
	 * Il giro veloce in corso: l'orologio corre fino a {@code arrivo} (in tick totali), poi si ferma.
	 * La velocita' e' negativa quando si torna indietro. {@code scadenza} e' una sicurezza: a quel tick del server
	 * il cambio finisce comunque.
	 */
	private record Cambio(long arrivo, float velocita, int scadenza) {
		boolean arrivato(long ora) {
			return this.velocita >= 0 ? ora >= this.arrivo : ora <= this.arrivo;
		}
	}

	private static @Nullable Cambio cambio;

	private GiornoEterno() {
	}

	public static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(GiornoEterno::sistemaAllAvvio);
		// se si esce durante il giro veloce, l'orologio viene salvato gia' arrivato
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
			if (cambio != null) {
				finisciCambio(server);
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> cambio = null);
		ServerTickEvents.END_SERVER_TICK.register(GiornoEterno::tick);
	}

	// ------------------------------------------------------------------ chiamate dal blocco

	/** Notte o giorno, come lo devono mostrare i cubi. Senza cubi nel mondo e' sempre "giorno". */
	public static boolean notte(MinecraftServer server) {
		Stato stato = stato(server);
		return stato.attivo() && stato.notte();
	}

	/** Un cubo e' stato messo (o c'era gia': in quel caso non fa niente). Il primo cubo ferma il sole a mezzogiorno. */
	public static void cuboMesso(ServerLevel level, BlockPos pos) {
		MinecraftServer server = level.getServer();
		Stato stato = stato(server);
		GlobalPos dove = GlobalPos.of(level.dimension(), pos.immutable());
		if (stato.cubi().contains(dove)) {
			return;
		}

		List<GlobalPos> cubi = new ArrayList<>(stato.cubi());
		cubi.add(dove);
		if (stato.attivo()) {
			salva(server, new Stato(List.copyOf(cubi), stato.notte(), stato.orarioPrima()));
			return;
		}

		// primo cubo: ci si segna com'era l'orologio (se stava ancora tornando all'ora di prima, quella resta buona)
		Optional<OrarioPrima> prima = stato.orarioPrima();
		if (prima.isEmpty()) {
			ServerClockManager.ServerClockInstance orologio = server.clockManager().getInstance(orologioMondo(server));
			prima = Optional.of(new OrarioPrima(orologio.totalTicks(), orologio.rate(), orologio.isPaused()));
		}
		salva(server, new Stato(List.copyOf(cubi), false, prima));
		vaiAllOra(server, MEZZOGIORNO, true);
		annuncia(server, Component.translatable("messaggio.cubodeltempo.giorno"));
		CuboDelTempo.LOGGER.info("Cubo del Giorno: sempre giorno (ora di prima {})", prima.get().ticks());
	}

	/** Un cubo e' stato tolto. Se era l'ultimo, l'orologio torna all'ora di prima e riparte. */
	public static void cuboTolto(ServerLevel level, BlockPos pos) {
		MinecraftServer server = level.getServer();
		Stato stato = stato(server);
		GlobalPos dove = GlobalPos.of(level.dimension(), pos.immutable());
		if (!stato.cubi().contains(dove)) {
			return;
		}

		List<GlobalPos> cubi = new ArrayList<>(stato.cubi());
		cubi.remove(dove);
		aggiornaCubi(server, stato, cubi);
	}

	/** Il cubo e' stato premuto: da giorno a notte o da notte a giorno. Restituisce true se adesso e' notte. */
	public static boolean cambiaGiornoNotte(ServerLevel level, BlockPos pos) {
		cuboMesso(level, pos);
		MinecraftServer server = level.getServer();
		Stato stato = stato(server);
		boolean notte = !stato.notte();
		salva(server, new Stato(stato.cubi(), notte, stato.orarioPrima()));
		vaiAllOra(server, notte ? MEZZANOTTE : MEZZOGIORNO, false);
		annuncia(server, Component.translatable(notte ? "messaggio.cubodeltempo.notte" : "messaggio.cubodeltempo.giorno"));
		return notte;
	}

	// ------------------------------------------------------------------ orologio

	private static void tick(MinecraftServer server) {
		Stato stato = stato(server);
		if (stato.attivo() && server.getTickCount() % CONTROLLO_CUBI == 0) {
			controllaCubi(server, stato);
			stato = stato(server);
		}

		Holder<WorldClock> holder = orologioMondo(server);
		ServerClockManager orologi = server.clockManager();
		ServerClockManager.ServerClockInstance orologio = orologi.getInstance(holder);

		if (cambio != null) {
			long ora = orologio.totalTicks();
			if (server.getGlobalGameRules().get(GameRules.ADVANCE_TIME)) {
				// l'orologio corre da solo; se qualcuno l'ha fermato o rallentato a meta' giro, lo si rimette a correre
				if (orologio.isPaused() || orologio.rate() != cambio.velocita()) {
					orologi.setRate(holder, cambio.velocita());
					orologi.setPaused(holder, false);
				}
			} else if (server.tickRateManager().runsNormally()) {
				// con /gamerule advance_time false l'orologio non corre da solo: lo spinge il cubo
				long passo = Math.max(1L, (long) Math.ceil(Math.abs(cambio.velocita())));
				ora = cambio.velocita() >= 0 ? Math.min(ora + passo, cambio.arrivo()) : Math.max(ora - passo, cambio.arrivo());
				orologi.setTotalTicks(holder, ora);
			}
			if (cambio.arrivato(ora) || server.getTickCount() >= cambio.scadenza()) {
				finisciCambio(server);
			}
			return;
		}

		// con il cubo nel mondo l'ora non si muove: se qualcuno l'ha cambiata (letto, /time) si torna subito indietro
		if (stato.attivo()) {
			int fase = stato.notte() ? MEZZANOTTE : MEZZOGIORNO;
			if (!orologio.isPaused() || Math.floorMod(orologio.totalTicks(), GIORNO) != fase) {
				orologi.setTotalTicks(holder, piuVicina(orologio.totalTicks(), fase));
				orologi.setPaused(holder, true);
			}
		}
	}

	/**
	 * Fa correre l'orologio fino a quando segna {@code fase} (0-23999): sempre in avanti, oppure per la strada piu'
	 * corta (anche all'indietro) se {@code stradaCorta}.
	 */
	private static void vaiAllOra(MinecraftServer server, int fase, boolean stradaCorta) {
		Holder<WorldClock> holder = orologioMondo(server);
		ServerClockManager orologi = server.clockManager();
		long ora = orologi.getInstance(holder).totalTicks();
		long arrivo = stradaCorta ? piuVicina(ora, fase) : prossima(ora, fase);
		float velocita = (arrivo - ora) / (float) DURATA_CAMBIO;
		if (Math.abs(velocita) < 1.0F) {
			velocita = arrivo >= ora ? 1.0F : -1.0F;
		}
		cambio = new Cambio(arrivo, velocita, server.getTickCount() + DURATA_CAMBIO * 2 + 20);
		if (arrivo == ora) {
			finisciCambio(server);
			return;
		}
		orologi.setRate(holder, velocita);
		orologi.setPaused(holder, false);
	}

	/** Fine del giro veloce: col cubo l'orologio resta fermo; senza cubi riparte com'era prima. */
	private static void finisciCambio(MinecraftServer server) {
		Cambio fatto = cambio;
		cambio = null;
		Holder<WorldClock> holder = orologioMondo(server);
		ServerClockManager orologi = server.clockManager();
		Stato stato = stato(server);
		OrarioPrima prima = stato.orarioPrima().orElse(new OrarioPrima(0L, 1.0F, false));

		if (fatto != null) {
			orologi.setTotalTicks(holder, fatto.arrivo());
		}
		orologi.setRate(holder, prima.velocita());
		orologi.setPaused(holder, stato.attivo() || prima.pausa());
		if (!stato.attivo() && stato.orarioPrima().isPresent()) {
			salva(server, Stato.VUOTO);
			CuboDelTempo.LOGGER.info("Cubo del Giorno: il tempo torna a scorrere");
		}
	}

	/** Toglie dalla lista i cubi che non ci sono piu' (per esempio sostituiti con /setblock o /fill). */
	private static void controllaCubi(MinecraftServer server, Stato stato) {
		List<GlobalPos> rimasti = new ArrayList<>();
		for (GlobalPos dove : stato.cubi()) {
			ServerLevel level = server.getLevel(dove.dimension());
			if (level == null) {
				continue;
			}
			// se la zona non e' caricata il cubo e' ancora li': non si guarda (e non si carica)
			if (level.isLoaded(dove.pos()) && !level.getBlockState(dove.pos()).is(CuboDelTempo.CUBO_DEL_GIORNO)) {
				continue;
			}
			rimasti.add(dove);
		}
		if (rimasti.size() != stato.cubi().size()) {
			aggiornaCubi(server, stato, rimasti);
		}
	}

	private static void aggiornaCubi(MinecraftServer server, Stato stato, List<GlobalPos> cubi) {
		if (!cubi.isEmpty()) {
			salva(server, new Stato(List.copyOf(cubi), stato.notte(), stato.orarioPrima()));
			return;
		}

		salva(server, new Stato(List.of(), false, stato.orarioPrima()));
		Optional<OrarioPrima> prima = stato.orarioPrima();
		if (prima.isPresent()) {
			vaiAllOra(server, Math.floorMod(prima.get().ticks(), GIORNO), true);
		} else {
			finisciCambio(server);
		}
		annuncia(server, Component.translatable("messaggio.cubodeltempo.tempo_libero"));
	}

	/** All'avvio del mondo: se si era usciti mentre l'ora tornava indietro, la si sistema subito. */
	private static void sistemaAllAvvio(MinecraftServer server) {
		cambio = null;
		Stato stato = stato(server);
		if (!stato.attivo() && stato.orarioPrima().isPresent()) {
			Holder<WorldClock> holder = orologioMondo(server);
			ServerClockManager orologi = server.clockManager();
			long ora = orologi.getInstance(holder).totalTicks();
			orologi.setTotalTicks(holder, piuVicina(ora, Math.floorMod(stato.orarioPrima().get().ticks(), GIORNO)));
			finisciCambio(server);
		}
		// con dei cubi nel mondo ci pensa tick(): rimette l'orologio fermo al giorno o alla notte
	}

	// ------------------------------------------------------------------ utilita'

	/** La prima volta, da {@code ora} in avanti, in cui l'orologio segna {@code fase}. */
	static long prossima(long ora, int fase) {
		return ora + Math.floorMod(fase - ora, GIORNO);
	}

	/** Il momento piu' vicino a {@code ora} (prima o dopo) in cui l'orologio segna {@code fase}; mai sotto zero. */
	static long piuVicina(long ora, int fase) {
		long avanti = prossima(ora, fase);
		long indietro = avanti - GIORNO;
		return indietro >= 0 && ora - indietro < avanti - ora ? indietro : avanti;
	}

	public static Stato stato(MinecraftServer server) {
		return server.overworld().getAttachedOrElse(STATO, Stato.VUOTO);
	}

	private static void salva(MinecraftServer server, Stato stato) {
		server.overworld().setAttached(STATO, stato);
	}

	private static Holder<WorldClock> orologioMondo(MinecraftServer server) {
		return server.registryAccess().getOrThrow(WorldClocks.OVERWORLD);
	}

	private static void annuncia(MinecraftServer server, Component messaggio) {
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			player.sendOverlayMessage(messaggio);
		}
	}
}
