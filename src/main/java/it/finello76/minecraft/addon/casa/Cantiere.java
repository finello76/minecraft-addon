package it.finello76.minecraft.addon.casa;

import it.finello76.minecraft.addon.amico.Frase;
import it.finello76.minecraft.addon.amico.Rotellino;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Il cantiere: mette nel mondo la casa di un {@link Progetto}, girata verso chi ha lanciato il cubo, e la fa crescere
 * uno strato alla volta dal basso verso l'alto. Si ricorda com'era il posto prima, cosi' la casa si puo' anche togliere.
 */
public final class Cantiere {
	/** Niente aggiornamenti ai vicini durante la costruzione: porte e letti a meta' non si rompono. */
	private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS | Block.UPDATE_SKIP_BLOCK_ENTITY_SIDEEFFECTS;
	/** Quanto scendono al massimo le fondamenta sotto la casa (terreno in discesa, acqua). */
	static final int FONDAMENTA_MAX = 12;
	private static final int TICK_PER_STRATO = 2;
	/** Quante case ci si ricorda per poterle togliere (solo finche' il mondo resta aperto). */
	private static final int CASE_RICORDATE = 32;

	private static final List<Cantiere> APERTI = new ArrayList<>();
	/** Le case costruite, dalla piu' nuova alla piu' vecchia. */
	private static final Deque<Casa> CASE = new ArrayDeque<>();

	/** Una casa costruita e com'era il posto prima. */
	private record Casa(ResourceKey<Level> dimensione, BoundingBox scatola, List<BlockPos> posizioni, List<BlockState> prima, List<@Nullable CompoundTag> dati) {
	}

	private record Modifica(BlockPos pos, BlockState stato) {
	}

	private final ServerLevel level;
	private final @Nullable ServerPlayer giocatore;
	private final List<List<Modifica>> strati;
	private final BoundingBox scatola;
	private final @Nullable Modello tipo;
	/** Costruzione: la casa da ricordare quando e' finita. */
	private final @Nullable Casa daRicordare;
	/** Costruzione: dove sta la casa (chi ci si trova dentro viene spostato davanti alla porta). */
	private final @Nullable AABB ingombro;
	private final Vec3 uscita;
	/** Demolizione: i bauli e gli altri blocchi con dei dati che c'erano prima, da rimettere com'erano. */
	private final Map<BlockPos, CompoundTag> datiDaRimettere;
	private int prossimo;
	private int attesa;

	private Cantiere(
		final ServerLevel level,
		final @Nullable ServerPlayer giocatore,
		final List<List<Modifica>> strati,
		final BoundingBox scatola,
		final @Nullable Modello tipo,
		final @Nullable Casa daRicordare,
		final @Nullable AABB ingombro,
		final Vec3 uscita,
		final Map<BlockPos, CompoundTag> datiDaRimettere
	) {
		this.level = level;
		this.giocatore = giocatore;
		this.strati = strati;
		this.scatola = scatola;
		this.tipo = tipo;
		this.daRicordare = daRicordare;
		this.ingombro = ingombro;
		this.uscita = uscita;
		this.datiDaRimettere = datiDaRimettere;
	}

	// ------------------------------------------------------------------ costruire

	/**
	 * Costruisce una casa con il gradino della porta in {@code terreno} (il blocco di terra dove e' caduto il cubo):
	 * la casa si allunga verso {@code verso} e la porta guarda indietro, verso chi l'ha lanciata.
	 *
	 * @param subito true = tutta in una volta (per i test), false = cresce uno strato ogni 2 tick
	 * @return false se li' non c'e' posto (troppo in alto o troppo in basso nel mondo)
	 */
	public static boolean costruisci(
		final ServerLevel level, final @Nullable ServerPlayer giocatore, final BlockPos terreno, final Direction verso, final Modello tipo, final boolean subito
	) {
		Progetto progetto = tipo.progetto();
		Rotation rot = rotazione(verso);
		BlockPos origine = origine(progetto, terreno, rot);
		int cima = progetto.cima();
		if (origine.getY() + cima + 2 > level.getMaxY() || origine.getY() + progetto.fondo() - 1 < level.getMinY()) {
			return false;
		}

		Map<BlockPos, BlockState> obiettivo = new LinkedHashMap<>();
		Map<BlockPos, BlockState> blocchi = progetto.blocchi();
		BlockState aria = Blocks.AIR.defaultBlockState();
		// 1) la casa, l'aria dentro e intorno (la sporgenza del tetto) e quello che resta degli alberi sopra
		for (int x = -1; x <= progetto.larghezza; x++) {
			for (int z = -1; z <= progetto.profondita; z++) {
				boolean dentro = progetto.dentro(x, z);
				for (int y = 0; y <= cima + 12; y++) {
					BlockPos pos = origine.offset(ruota(x, y, z, rot));
					BlockState voluto = blocchi.get(new BlockPos(x, y, z));
					if (voluto != null) {
						obiettivo.put(pos, voluto.rotate(rot));
						continue;
					}
					if (y == 0 || pos.getY() > level.getMaxY()) {
						// intorno alla casa il terreno resta com'e'
						continue;
					}
					BlockState ora = level.getBlockState(pos);
					boolean svuota;
					if (y <= cima + 2 && dentro) {
						svuota = true;
					} else if (y <= cima + 1) {
						// intorno alla casa si tolgono solo erba, fiori, foglie... non i muri dei vicini, la collina o l'acqua
						svuota = morbido(level, pos, ora) && ora.getFluidState().isEmpty();
					} else {
						svuota = ora.is(BlockTags.LEAVES) || ora.is(BlockTags.LOGS);
					}
					if (svuota) {
						obiettivo.put(pos, aria);
					}
				}
			}
		}
		// 2) davanti alla porta si deve poter passare
		for (int y = 1; y <= 2; y++) {
			if (!blocchi.containsKey(new BlockPos(progetto.portaX, y, -1))) {
				obiettivo.put(origine.offset(ruota(progetto.portaX, y, -1, rot)), aria);
			}
		}
		// 3) sotto terra: i fossati e le basi delle torri del progetto, poi le fondamenta giu' finche' si trova terreno vero
		Map<Long, Integer> fondoColonna = new HashMap<>();
		for (Map.Entry<BlockPos, BlockState> e : blocchi.entrySet()) {
			BlockPos l = e.getKey();
			if (l.getY() < 0) {
				obiettivo.put(origine.offset(ruota(l.getX(), l.getY(), l.getZ(), rot)), e.getValue().rotate(rot));
				fondoColonna.merge(BlockPos.asLong(l.getX(), 0, l.getZ()), l.getY(), Math::min);
			}
		}
		for (int x = -1; x <= progetto.larghezza; x++) {
			for (int z = -1; z < progetto.profondita; z++) {
				boolean gradino = z == -1 && x == progetto.portaX;
				if (!progetto.dentro(x, z) && !gradino) {
					continue;
				}
				int inizio = gradino ? 0 : fondoColonna.getOrDefault(BlockPos.asLong(x, 0, z), 0) - 1;
				for (int y = inizio; y >= -FONDAMENTA_MAX + Math.min(0, inizio + 1); y--) {
					BlockPos pos = origine.offset(ruota(x, y, z, rot));
					if (pos.getY() < level.getMinY() || !morbido(level, pos, level.getBlockState(pos))) {
						break;
					}
					obiettivo.put(pos, progetto.fondamenta);
				}
			}
		}

		// com'era prima (per poterla togliere) e gli strati: prima si fa posto, poi la casa cresce dal basso
		List<BlockPos> posizioni = new ArrayList<>();
		List<BlockState> prima = new ArrayList<>();
		List<@Nullable CompoundTag> dati = new ArrayList<>();
		List<Modifica> sgombero = new ArrayList<>();
		TreeMap<Integer, List<Modifica>> perAltezza = new TreeMap<>();
		for (Map.Entry<BlockPos, BlockState> e : obiettivo.entrySet()) {
			BlockPos pos = e.getKey();
			BlockState ora = level.getBlockState(pos);
			BlockEntity be = level.getBlockEntity(pos);
			if (ora == e.getValue() && be == null) {
				continue;
			}
			posizioni.add(pos);
			prima.add(ora);
			dati.add(be != null ? be.saveWithoutMetadata(level.registryAccess()) : null);
			Modifica m = new Modifica(pos, e.getValue());
			if (e.getValue().isAir() || pos.getY() < origine.getY()) {
				sgombero.add(m);
			} else {
				perAltezza.computeIfAbsent(pos.getY(), k -> new ArrayList<>()).add(m);
			}
		}
		if (posizioni.isEmpty()) {
			return false;
		}

		List<List<Modifica>> strati = new ArrayList<>();
		strati.add(sgombero);
		strati.addAll(perAltezza.values());
		BoundingBox scatola = BoundingBox.encapsulatingPositions(posizioni).orElseThrow();
		Casa casa = new Casa(level.dimension(), scatola, posizioni, prima, dati);
		BlockPos a = origine.offset(ruota(0, 0, 0, rot));
		BlockPos b = origine.offset(ruota(progetto.larghezza - 1, cima, progetto.profondita - 1, rot));
		AABB ingombro = AABB.encapsulatingFullBlocks(a, b);
		Vec3 uscita = Vec3.atBottomCenterOf(origine.offset(ruota(progetto.portaX, 1, -1, rot)));

		Cantiere cantiere = new Cantiere(level, giocatore, strati, scatola, tipo, casa, ingombro, uscita, Map.of());
		level.playSound(null, terreno, SoundEvents.BREEZE_INHALE, SoundSource.PLAYERS, 1.0F, 1.2F);
		Vec3 centro = ingombro.getCenter();
		level.sendParticles(ParticleTypes.POOF, centro.x, ingombro.minY + 1.0, centro.z, 60, ingombro.getXsize() * 0.4, 0.5, ingombro.getZsize() * 0.4, 0.02);
		avvia(cantiere, subito);
		return true;
	}

	// ------------------------------------------------------------------ togliere

	/**
	 * Toglie la casa (costruita con il cubo) che contiene {@code pos}: il posto torna com'era prima.
	 * Quello che c'era nei bauli della casa cade per terra.
	 *
	 * @return false se li' non c'e' una casa fatta con il cubo
	 */
	public static boolean demolisci(final ServerLevel level, final @Nullable ServerPlayer giocatore, final BlockPos pos, final boolean subito) {
		Casa casa = null;
		for (Casa c : CASE) {
			if (c.dimensione().equals(level.dimension()) && c.scatola().isInside(pos)) {
				casa = c;
				break;
			}
		}
		if (casa == null) {
			return false;
		}
		CASE.remove(casa);

		for (BlockPos p : casa.posizioni()) {
			if (level.getBlockEntity(p) instanceof Container contenitore) {
				Containers.dropContents(level, p, contenitore);
			}
		}
		// si smonta dall'alto in basso
		TreeMap<Integer, List<Modifica>> perAltezza = new TreeMap<>(Comparator.reverseOrder());
		Map<BlockPos, CompoundTag> dati = new HashMap<>();
		for (int i = 0; i < casa.posizioni().size(); i++) {
			BlockPos p = casa.posizioni().get(i);
			perAltezza.computeIfAbsent(p.getY(), k -> new ArrayList<>()).add(new Modifica(p, casa.prima().get(i)));
			CompoundTag tag = casa.dati().get(i);
			if (tag != null) {
				dati.put(p, tag);
			}
		}
		BoundingBox s = casa.scatola();
		Vec3 centro = new Vec3((s.minX() + s.maxX() + 1) / 2.0, s.minY(), (s.minZ() + s.maxZ() + 1) / 2.0);
		Cantiere cantiere = new Cantiere(level, giocatore, new ArrayList<>(perAltezza.values()), s, null, null, null, centro, dati);
		level.playSound(null, BlockPos.containing(centro), SoundEvents.BREEZE_INHALE, SoundSource.PLAYERS, 1.0F, 0.7F);
		avvia(cantiere, subito);
		return true;
	}

	// ------------------------------------------------------------------ avanzamento

	private static void avvia(final Cantiere cantiere, final boolean subito) {
		if (subito) {
			while (!cantiere.avanza()) {
				cantiere.attesa = 0;
			}
		} else {
			APERTI.add(cantiere);
		}
	}

	/** Ogni tick del server: le case crescono (o spariscono) di uno strato. */
	static void tick() {
		if (!APERTI.isEmpty()) {
			List<Cantiere> adesso = new ArrayList<>(APERTI);
			for (Cantiere c : adesso) {
				if (c.avanza()) {
					APERTI.remove(c);
				}
			}
		}
	}

	/** Il server si sta spegnendo: finisce subito le case a meta'. */
	static void finisciTutti() {
		for (Cantiere c : new ArrayList<>(APERTI)) {
			while (!c.avanza()) {
				c.attesa = 0;
			}
		}
		APERTI.clear();
	}

	/** Mondo chiuso: le case ricordate non valgono piu' (in un altro mondo ci sarebbero altre cose). */
	static void dimentica() {
		APERTI.clear();
		CASE.clear();
	}

	/** @return true quando ha finito */
	private boolean avanza() {
		if (this.attesa > 0) {
			this.attesa--;
			return false;
		}
		if (this.prossimo < this.strati.size()) {
			if (this.prossimo == 0 && this.ingombro != null) {
				this.sgombera();
			}
			List<Modifica> strato = this.strati.get(this.prossimo++);
			for (Modifica m : strato) {
				this.level.setBlock(m.pos(), m.stato(), FLAGS);
			}
			this.suonaStrato(strato);
			this.attesa = TICK_PER_STRATO - 1;
			if (this.prossimo < this.strati.size()) {
				return false;
			}
		}
		this.finisci();
		return true;
	}

	/** Chi si trova dove nasce la casa (anche Gattodoro) viene spostato davanti alla porta. */
	private void sgombera() {
		for (LivingEntity e : this.level.getEntitiesOfClass(LivingEntity.class, this.ingombro)) {
			e.teleportTo(this.uscita.x, this.uscita.y, this.uscita.z);
		}
	}

	private void suonaStrato(final List<Modifica> strato) {
		for (Modifica m : strato) {
			if (!m.stato().isAir()) {
				float tono = 0.7F + 0.06F * Math.min(this.prossimo, 12);
				this.level.playSound(null, m.pos(), m.stato().getSoundType().getPlaceSound(), SoundSource.BLOCKS, 0.7F, tono);
				return;
			}
		}
	}

	private void finisci() {
		for (Map.Entry<BlockPos, CompoundTag> e : this.datiDaRimettere.entrySet()) {
			BlockEntity be = this.level.getBlockEntity(e.getKey());
			if (be != null) {
				be.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, this.level.registryAccess(), e.getValue()));
				be.setChanged();
				this.level.sendBlockUpdated(e.getKey(), be.getBlockState(), be.getBlockState(), Block.UPDATE_CLIENTS);
			}
		}
		this.aggiustaForme();

		BoundingBox s = this.scatola;
		double cx = (s.minX() + s.maxX() + 1) / 2.0;
		double cz = (s.minZ() + s.maxZ() + 1) / 2.0;
		if (this.daRicordare != null) {
			CASE.addFirst(this.daRicordare);
			while (CASE.size() > CASE_RICORDATE) {
				CASE.removeLast();
			}
			this.level.sendParticles(ParticleTypes.HAPPY_VILLAGER, cx, this.uscita.y + 2.0, cz, 40, s.getXSpan() * 0.4, 2.0, s.getZSpan() * 0.4, 0.0);
			this.level.playSound(null, BlockPos.containing(this.uscita), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6F, 1.3F);
			if (this.giocatore != null && this.tipo != null) {
				this.giocatore.sendOverlayMessage(Component.translatable(this.tipo.messaggioFatto(), this.tipo.nome()));
				commenta(this.level, this.giocatore, this.tipo.frase());
			}
		} else {
			this.level.sendParticles(ParticleTypes.POOF, cx, this.uscita.y + 1.0, cz, 60, s.getXSpan() * 0.4, 1.0, s.getZSpan() * 0.4, 0.02);
			if (this.giocatore != null) {
				this.giocatore.sendOverlayMessage(Component.translatable("superpistoni.casa.tolta"));
			}
		}
	}

	/** Ricalcola i collegamenti di vetri, staccionate, scale... dopo aver piazzato i blocchi. */
	private void aggiustaForme() {
		BoundingBox s = this.scatola.inflatedBy(1);
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int x = s.minX(); x <= s.maxX(); x++) {
			for (int y = s.minY(); y <= s.maxY(); y++) {
				for (int z = s.minZ(); z <= s.maxZ(); z++) {
					pos.set(x, y, z);
					BlockState stato = this.level.getBlockState(pos);
					if (!stato.isAir()) {
						BlockState aggiornato = Block.updateFromNeighbourShapes(stato, this.level, pos);
						if (aggiornato != stato) {
							this.level.setBlock(pos, aggiornato, FLAGS);
						}
					}
				}
			}
		}
	}

	/** Se Gattodoro e' li' vicino, dice la sua sulla casa nuova. */
	private static void commenta(final ServerLevel level, final ServerPlayer player, final Frase frase) {
		for (Rotellino gatto : level.getEntitiesOfClass(Rotellino.class, new AABB(player.blockPosition()).inflate(24), r -> r.isOwnedBy(player))) {
			if (!gatto.staParlando()) {
				gatto.diciSalutando(frase, Rotellino.nomeDi(player));
				return;
			}
		}
	}

	// ------------------------------------------------------------------ utilita'

	/**
	 * Intorno e sotto la casa si possono togliere (o riempire) solo cose "morbide": aria, acqua, erba, fiori, foglie, neve...
	 */
	static boolean morbido(final BlockGetter level, final BlockPos pos, final BlockState stato) {
		return stato.isAir()
			|| stato.canBeReplaced()
			|| stato.is(BlockTags.LEAVES)
			|| (!stato.hasBlockEntity() && stato.getCollisionShape(level, pos).isEmpty());
	}

	/** La rotazione che porta il SUD della casa (la direzione in cui e' stato lanciato il cubo) verso {@code verso}. */
	static Rotation rotazione(final Direction verso) {
		return switch (verso) {
			case WEST -> Rotation.CLOCKWISE_90;
			case NORTH -> Rotation.CLOCKWISE_180;
			case EAST -> Rotation.COUNTERCLOCKWISE_90;
			default -> Rotation.NONE;
		};
	}

	/** Gira le coordinate di casa (x, z) come fa {@link BlockState#rotate} con le direzioni. */
	public static BlockPos ruota(final int x, final int y, final int z, final Rotation rot) {
		return switch (rot) {
			case NONE -> new BlockPos(x, y, z);
			case CLOCKWISE_90 -> new BlockPos(-z, y, x);
			case CLOCKWISE_180 -> new BlockPos(-x, y, -z);
			case COUNTERCLOCKWISE_90 -> new BlockPos(z, y, -x);
		};
	}

	private static BlockPos origine(final Progetto progetto, final BlockPos terreno, final Rotation rot) {
		return terreno.subtract(ruota(progetto.portaX, 0, -1, rot));
	}

	/** Per i test: i blocchi del progetto gia' girati e messi al loro posto nel mondo. */
	public static Map<BlockPos, BlockState> progettoNelMondo(final BlockPos terreno, final Direction verso, final Modello tipo) {
		Progetto progetto = tipo.progetto();
		Rotation rot = rotazione(verso);
		BlockPos origine = origine(progetto, terreno, rot);
		Map<BlockPos, BlockState> mondo = new LinkedHashMap<>();
		for (Map.Entry<BlockPos, BlockState> e : progetto.blocchi().entrySet()) {
			BlockPos l = e.getKey();
			mondo.put(origine.offset(ruota(l.getX(), l.getY(), l.getZ(), rot)), e.getValue().rotate(rot));
		}
		return Collections.unmodifiableMap(mondo);
	}

	/**
	 * Per i test: le caselle libere del pavimento dentro casa (a ogni piano), dove un mostro potrebbe nascere se fosse buio.
	 */
	public static List<BlockPos> pavimentoLibero(final BlockPos terreno, final Direction verso, final Modello tipo) {
		Progetto progetto = tipo.progetto();
		Rotation rot = rotazione(verso);
		BlockPos origine = origine(progetto, terreno, rot);
		Map<BlockPos, BlockState> blocchi = progetto.blocchi();
		List<BlockPos> libere = new ArrayList<>();
		for (int y = 1; y < progetto.cima() - 1; y += 4) {
			BlockState sotto = blocchi.get(new BlockPos(1, y - 1, 1));
			if (sotto == null || sotto.isAir()) {
				break;
			}
			for (int x = 1; x < progetto.larghezza - 1; x++) {
				for (int z = 1; z < progetto.profondita - 1; z++) {
					if (!blocchi.containsKey(new BlockPos(x, y, z))) {
						libere.add(origine.offset(ruota(x, y, z, rot)));
					}
				}
			}
		}
		return libere;
	}

	/** Per i test: quante case ci si ricorda. */
	public static int caseRicordate() {
		return CASE.size();
	}

	/** Per i test: quanti cantieri stanno ancora lavorando. */
	public static int cantieriAperti() {
		return APERTI.size();
	}
}
