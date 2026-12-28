package it.finello76.minecraft.addon.girevole;

import com.mojang.serialization.Codec;
import it.finello76.minecraft.addon.girevole.PistoneGirevoleBlock.Parte;
import it.finello76.minecraft.addon.girevole.Struttura.Pezzo;
import it.finello76.minecraft.addon.girevole.Struttura.Sede;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.Clearable;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Il motore del pistone girevole. Quando parte toglie i blocchi dal mondo e se li ricorda; server e client fanno girare lo
 * stesso angolo con lo stesso conto, e il client disegna i blocchi. Quando arriva alla fine dell'ultimo giro li rimette.
 */
public class PistoneGirevoleBlockEntity extends BlockEntity {
	/** Gradi al tick alle velocita' 1, 2, 3, 4: un giro in 32, 16, 8 e 4 secondi. */
	private static final double[] PASSI = {360.0 / 640, 360.0 / 320, 360.0 / 160, 360.0 / 80};
	private static final double ACCELERAZIONE = 0.06;
	private static final int FLAGS_TOGLI = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS | Block.UPDATE_SKIP_BLOCK_ENTITY_SIDEEFFECTS;
	private static final int FLAGS_METTI = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
	private static final Codec<Map<String, CompoundTag>> DATI = Codec.unboundedMap(Codec.STRING, CompoundTag.CODEC);
	/** Per quanti tick il client continua a disegnare i blocchi appena rimessi, finche' non ha ricostruito il mondo. */
	private static final int CODA = 6;

	private Struttura struttura = Struttura.VUOTA;
	/** Il contenuto dei blocchi che ne hanno uno (bauli, cartelli...): numero del pezzo -> dati. */
	private final Map<Integer, CompoundTag> dati = new HashMap<>();
	private boolean gira;
	private double angolo;
	private double angoloPrima;
	private double velocita;
	private boolean orario = true;

	// solo server
	private final Map<Integer, PostoGirevole> posti = new HashMap<>();
	private int tick;
	private int attesa;
	private boolean avvisato;

	// solo client
	private double correzione;
	private int coda;
	private Struttura visibiliDi = Struttura.VUOTA;
	private List<Pezzo> visibili = List.of();

	public PistoneGirevoleBlockEntity(final BlockPos pos, final BlockState state) {
		super(ModGirevole.PISTONE_GIREVOLE_BE, pos, state);
	}

	public Struttura struttura() {
		return this.struttura;
	}

	/** I pezzi da disegnare (il conto si rifa' solo quando cambia la struttura). */
	public List<Pezzo> visibili() {
		if (this.visibiliDi != this.struttura) {
			this.visibiliDi = this.struttura;
			this.visibili = this.struttura.visibili();
		}
		return this.visibili;
	}

	public boolean gira() {
		return this.gira;
	}

	/** C'e' qualcosa da disegnare: sta girando, oppure ha appena finito. */
	public boolean daDisegnare() {
		return this.gira || this.coda > 0;
	}

	public Direction fronte() {
		return this.getBlockState().getValue(PistoneGirevoleBlock.FACING);
	}

	/** I gradi di rotazione con il segno del verso (positivi = antiorario per chi guarda la testa). */
	private double conSegno(final double gradi) {
		return this.orario ? -gradi : gradi;
	}

	public double gradi(final float partialTicks) {
		return this.conSegno(Mth.lerp(partialTicks, this.angoloPrima, this.angolo));
	}

	// ---------------------------------------------------------------- il conto dell'angolo, uguale per server e client

	private record Passo(double angolo, double velocita, boolean arrivato) {
	}

	private Passo prossimo() {
		BlockState state = this.getBlockState();
		boolean acceso = state.getValue(PistoneGirevoleBlock.ACCESO);
		double obiettivo = PASSI[state.getValue(PistoneGirevoleBlock.VELOCITA) - 1];
		if (!acceso) {
			// finisce il giro, senza farsi aspettare troppo e rallentando alla fine
			obiettivo = Math.min(Math.max(obiettivo, PASSI[1]), Math.max(0.3, (360.0 - this.angolo) * 0.06));
		}
		double v = this.velocita + Mth.clamp(obiettivo - this.velocita, acceso ? -ACCELERAZIONE : -1.0, ACCELERAZIONE);
		double nuovo = this.angolo + v + this.correzione * 0.1;
		return !acceso && nuovo >= 360.0 ? new Passo(360.0, 0.0, true) : new Passo(nuovo, v, false);
	}

	/** L'angolo che ci sara' alla fine di questo tick: i posti si muovono prima del pistone, cosi' vanno a tempo con la ruota. */
	public double gradiProssimi() {
		return this.conSegno(this.prossimo().angolo());
	}

	/** Vero quando ha finito il giro. */
	private boolean avanza() {
		boolean verso = this.getBlockState().getValue(PistoneGirevoleBlock.ORARIO);
		if (verso != this.orario) {
			// cambia verso da dov'e', ripartendo da fermo
			this.orario = verso;
			this.angolo = 360.0 - this.angolo;
			this.velocita = 0.0;
			this.correzione = 0.0;
		}
		Passo passo = this.prossimo();
		this.angoloPrima = this.angolo;
		this.angolo = passo.angolo();
		this.velocita = passo.velocita();
		this.correzione *= 0.9;
		if (!passo.arrivato() && this.angolo >= 360.0) {
			this.angolo -= 360.0;
			this.angoloPrima -= 360.0;
		}
		return passo.arrivato();
	}

	// ---------------------------------------------------------------- client

	static void tickClient(final Level level, final BlockPos pos, final BlockState state, final PistoneGirevoleBlockEntity pistone) {
		if (pistone.gira) {
			pistone.avanza();
		} else if (pistone.coda > 0) {
			pistone.angoloPrima = pistone.angolo;
			if (--pistone.coda == 0) {
				pistone.struttura = Struttura.VUOTA;
			}
		}
	}

	void correggi(final double angoloServer) {
		double diff = Mth.wrapDegrees(angoloServer - this.angolo);
		if (Math.abs(diff) > 40.0) {
			this.angolo = angoloServer;
			this.angoloPrima = angoloServer;
			this.correzione = 0.0;
		} else {
			this.correzione = diff;
		}
	}

	// ---------------------------------------------------------------- server

	static void tickServer(final Level level, final BlockPos pos, final BlockState state, final PistoneGirevoleBlockEntity pistone) {
		pistone.tick++;
		boolean acceso = state.getValue(PistoneGirevoleBlock.ACCESO);
		if (!pistone.gira) {
			if (!acceso) {
				pistone.attesa = 0;
				pistone.avvisato = false;
			} else if (--pistone.attesa <= 0) {
				pistone.avvia((ServerLevel) level, state);
			}
			return;
		}
		if (pistone.avanza()) {
			pistone.ferma((ServerLevel) level, true);
			return;
		}
		pistone.setChanged();
		if (pistone.tick % 20 == 0) {
			int angolo = (int) (pistone.angolo * 65536.0 / 360.0) & 0xFFFF;
			level.blockEvent(pos, state.getBlock(), angolo >> 8, angolo & 0xFF);
			if (pistone.tick >= 60) {
				pistone.creaPosti((ServerLevel) level); // quelli che mancano, per esempio dopo aver riaperto il mondo
			}
		}
		if (pistone.struttura.isEmpty() && acceso && pistone.tick % 10 == 0) {
			// girava a vuoto e adesso c'e' qualcosa davanti: lo prende
			BlockPos primo = pos.relative(pistone.fronte());
			if (Raccolta.materiale(level, primo, level.getBlockState(primo))) {
				pistone.ferma((ServerLevel) level, true);
			}
		}
	}

	private void avvia(final ServerLevel level, final BlockState state) {
		BlockPos qui = this.worldPosition;
		Raccolta.Esito esito = Raccolta.raccogli(level, qui, this.fronte());
		if (esito.errore() != null) {
			this.attesa = 40; // riprova da solo, ma lo dice una volta sola
			if (!this.avvisato) {
				this.avvisato = true;
				for (ServerPlayer player : level.players()) {
					if (player.blockPosition().closerThan(qui, 32.0)) {
						player.sendOverlayMessage(Component.translatable(esito.errore()));
					}
				}
				level.playSound(null, qui, SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.BLOCKS, 0.8F, 0.6F);
			}
			return;
		}
		this.avvisato = false;
		List<Pezzo> pezzi = esito.struttura().pezzi();
		List<Sede> sedi = new ArrayList<>(esito.struttura().sedi());
		Map<Entity, Integer> salgono = this.chiSale(level, pezzi, sedi);
		this.struttura = new Struttura(pezzi, esito.struttura().perni(), List.copyOf(sedi));

		this.dati.clear();
		for (int i = 0; i < pezzi.size(); i++) {
			BlockEntity be = level.getBlockEntity(qui.offset(pezzi.get(i).off()));
			if (be != null) {
				this.dati.put(i, be.saveWithFullMetadata(level.registryAccess()));
				if (be instanceof Clearable svuotabile) {
					svuotabile.clearContent();
				}
			}
		}
		BlockState aria = Blocks.AIR.defaultBlockState();
		for (Pezzo pezzo : pezzi) {
			level.setBlock(qui.offset(pezzo.off()), aria, FLAGS_TOGLI);
		}
		for (Pezzo pezzo : pezzi) {
			BlockPos pos = qui.offset(pezzo.off());
			aria.updateNeighbourShapes(level, pos, Block.UPDATE_CLIENTS);
			level.updateNeighborsAt(pos, Blocks.AIR);
		}

		this.gira = true;
		this.angolo = 0.0;
		this.angoloPrima = 0.0;
		this.velocita = 0.0;
		this.orario = state.getValue(PistoneGirevoleBlock.ORARIO);
		this.tick = 0;
		this.cambiaParte(level, Parte.BASE);
		this.creaPosti(level);
		salgono.forEach((chi, sede) -> {
			PostoGirevole posto = this.posti.get(sede);
			if (posto == null) {
				posto = this.creaPosto(level, sede);
			}
			if (posto != null) {
				chi.startRiding(posto, true, true);
			}
		});
		level.playSound(null, qui, SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 0.5F, 0.6F);
	}

	/** Chi e' seduto o in piedi sulla struttura parte con lei: aggiunge un posto per chi non e' su un sedile. */
	private Map<Entity, Integer> chiSale(final ServerLevel level, final List<Pezzo> pezzi, final List<Sede> sedi) {
		Map<Entity, Integer> salgono = new HashMap<>();
		if (pezzi.isEmpty()) {
			return salgono;
		}
		Map<BlockPos, Integer> indice = new HashMap<>();
		AABB area = new AABB(this.worldPosition.offset(pezzi.getFirst().off()));
		for (int i = 0; i < pezzi.size(); i++) {
			BlockPos pos = this.worldPosition.offset(pezzi.get(i).off());
			indice.put(pos, i);
			area = area.minmax(new AABB(pos));
		}
		Vec3 centro = Vec3.atCenterOf(this.worldPosition);
		for (LivingEntity chi : level.getEntitiesOfClass(LivingEntity.class, area.expandTowards(0.0, 1.0, 0.0))) {
			if (chi.isSpectator() || chi instanceof Player player && player.getAbilities().flying) {
				continue;
			}
			Entity veicolo = chi.getVehicle();
			if (veicolo != null) {
				// seduto su un sedile, una sedia, un trono: il suo "veicolo" sta nella casella del sedile
				Integer pezzo = indice.get(veicolo.blockPosition());
				if (pezzo != null && !(veicolo instanceof LivingEntity)) {
					int sede = -1;
					for (int i = 0; i < sedi.size(); i++) {
						if (sedi.get(i).pezzo() == pezzo && !salgono.containsValue(i)) {
							sede = i;
						}
					}
					if (sede < 0) {
						sede = sedi.size();
						sedi.add(new Sede(veicolo.position().subtract(centro), pezzi.get(pezzo).gruppo(), veicolo.getYRot(), pezzo, false));
					}
					salgono.put(chi, sede);
				}
				continue;
			}
			Integer sotto = indice.get(BlockPos.containing(chi.getX(), chi.getY() - 0.1, chi.getZ()));
			if (sotto != null) {
				salgono.put(chi, sedi.size());
				sedi.add(new Sede(chi.position().subtract(centro), pezzi.get(sotto).gruppo(), chi.getYRot(), -1, false));
			}
		}
		return salgono;
	}

	/** Rimette tutti i blocchi dov'erano e fa scendere chi e' a bordo (chi era su un sedile ci resta seduto). */
	private void ferma(final ServerLevel level, final boolean pistoneIntero) {
		BlockPos qui = this.worldPosition;
		Struttura vecchia = this.struttura;
		List<Pezzo> pezzi = vecchia.pezzi();
		this.gira = false;
		this.struttura = Struttura.VUOTA;
		this.angolo = 0.0;
		this.angoloPrima = 0.0;
		this.velocita = 0.0;
		this.attesa = 0;

		for (int i = 0; i < pezzi.size(); i++) {
			BlockPos pos = qui.offset(pezzi.get(i).off());
			BlockState stato = pezzi.get(i).stato();
			if (!level.getBlockState(pos).canBeReplaced()) {
				level.destroyBlock(pos, true); // qualcuno ci ha costruito mentre girava: il blocco nuovo cade come oggetto
			}
			level.setBlock(pos, stato, FLAGS_METTI);
			CompoundTag tag = this.dati.get(i);
			BlockEntity be = tag == null ? null : level.getBlockEntity(pos);
			if (be != null) {
				be.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), tag));
				be.setChanged();
				level.sendBlockUpdated(pos, stato, stato, Block.UPDATE_CLIENTS);
			}
		}
		this.dati.clear();
		for (Pezzo pezzo : pezzi) {
			BlockPos pos = qui.offset(pezzo.off());
			level.getBlockState(pos).updateNeighbourShapes(level, pos, Block.UPDATE_CLIENTS);
			level.updateNeighborsAt(pos, pezzo.stato().getBlock());
		}
		if (pistoneIntero) {
			this.cambiaParte(level, Parte.INTERO);
			level.playSound(null, qui, SoundEvents.PISTON_CONTRACT, SoundSource.BLOCKS, 0.5F, 0.6F);
		}

		Vec3 centro = Vec3.atCenterOf(qui);
		List<PostoGirevole> daSvuotare = List.copyOf(this.posti.values());
		this.posti.clear();
		for (PostoGirevole posto : daSvuotare) {
			Entity chi = posto.getFirstPassenger();
			if (chi != null && posto.indice() < vecchia.sedi().size()) {
				Sede sede = vecchia.sedi().get(posto.indice());
				chi.stopRiding();
				chi.teleportTo(centro.x + sede.punto().x, centro.y + sede.punto().y + (sede.pezzo() < 0 ? 0.01 : 0.6), centro.z + sede.punto().z);
				chi.resetFallDistance();
				if (sede.pezzo() >= 0 && chi instanceof Player player) {
					BlockPos sedile = qui.offset(pezzi.get(sede.pezzo()).off());
					level.getBlockState(sedile).useWithoutItem(level, player, new BlockHitResult(Vec3.atCenterOf(sedile), Direction.UP, sedile, false));
				}
			}
			posto.discard();
		}
		if (!pezzi.isEmpty()) {
			this.libera(level, pezzi);
		}
	}

	/** Chi si trova dentro a un blocco appena tornato viene spostato nel posto libero piu' vicino. */
	private void libera(final ServerLevel level, final List<Pezzo> pezzi) {
		AABB area = new AABB(this.worldPosition.offset(pezzi.getFirst().off()));
		for (Pezzo pezzo : pezzi) {
			area = area.minmax(new AABB(this.worldPosition.offset(pezzo.off())));
		}
		for (LivingEntity chi : level.getEntitiesOfClass(LivingEntity.class, area, e -> !e.isSpectator() && !e.isPassenger())) {
			if (level.noCollision(chi, chi.getBoundingBox().deflate(0.02))) {
				continue;
			}
			cerca:
			for (int lontano = 1; lontano <= 4; lontano++) {
				for (Direction verso : new Direction[] {Direction.UP, Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST}) {
					Vec3 passo = Vec3.atLowerCornerOf(verso.getUnitVec3i()).scale(lontano);
					if (level.noCollision(chi, chi.getBoundingBox().move(passo))) {
						chi.teleportTo(chi.getX() + passo.x, chi.getY() + passo.y, chi.getZ() + passo.z);
						break cerca;
					}
				}
			}
		}
	}

	private void cambiaParte(final ServerLevel level, final Parte parte) {
		BlockState vecchio = this.getBlockState();
		BlockState nuovo = vecchio.setValue(PistoneGirevoleBlock.PARTE, parte);
		level.setBlock(this.worldPosition, nuovo, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
		this.setChanged();
		level.sendBlockUpdated(this.worldPosition, vecchio, nuovo, Block.UPDATE_CLIENTS);
	}

	/** Il pistone viene rotto mentre gira: i blocchi tornano subito al loro posto, non si perde niente. */
	@Override
	public void preRemoveSideEffects(final BlockPos pos, final BlockState state) {
		super.preRemoveSideEffects(pos, state);
		if (this.gira && this.level instanceof ServerLevel serverLevel) {
			this.ferma(serverLevel, false);
		}
	}

	// ---------------------------------------------------------------- posti

	private void creaPosti(final ServerLevel level) {
		for (int i = 0; i < this.struttura.sedi().size(); i++) {
			PostoGirevole posto = this.posti.get(i);
			if (this.struttura.sedi().get(i).libero() && (posto == null || posto.isRemoved())) {
				this.creaPosto(level, i);
			}
		}
	}

	private @Nullable PostoGirevole creaPosto(final ServerLevel level, final int indice) {
		PostoGirevole posto = ModGirevole.POSTO_GIREVOLE.create(level, EntitySpawnReason.TRIGGERED);
		if (posto != null) {
			posto.assegna(this.worldPosition, indice);
			posto.vaiAlPosto(this, this.gradi(1.0F));
			this.posti.put(indice, posto);
			level.addFreshEntity(posto);
		}
		return posto;
	}

	/** Un posto si presenta (dopo aver riaperto il mondo). Falso se quel posto non serve o ce n'e' gia' un altro. */
	boolean registra(final PostoGirevole posto) {
		if (!this.gira || posto.indice() >= this.struttura.sedi().size()) {
			return false;
		}
		PostoGirevole altro = this.posti.get(posto.indice());
		if (altro == posto) {
			return true;
		}
		if (altro != null && !altro.isRemoved()) {
			if (!posto.isVehicle() || altro.isVehicle()) {
				return false;
			}
			altro.discard();
		}
		this.posti.put(posto.indice(), posto);
		return true;
	}

	// ---------------------------------------------------------------- salvataggio

	private void salvaMovimento(final ValueOutput output) {
		output.putBoolean("Gira", this.gira);
		output.putBoolean("Orario", this.orario);
		output.store("Angolo", Codec.DOUBLE, this.angolo);
		output.store("Velocita", Codec.DOUBLE, this.velocita);
		if (this.gira) {
			output.store("Struttura", Struttura.CODEC, this.struttura);
		}
	}

	@Override
	protected void saveAdditional(final ValueOutput output) {
		super.saveAdditional(output);
		this.salvaMovimento(output);
		if (!this.dati.isEmpty()) {
			Map<String, CompoundTag> dati = new HashMap<>();
			this.dati.forEach((i, tag) -> dati.put(String.valueOf(i), tag));
			output.store("Dati", DATI, dati);
		}
	}

	@Override
	protected void loadAdditional(final ValueInput input) {
		super.loadAdditional(input);
		boolean girava = this.gira;
		this.gira = input.getBooleanOr("Gira", false);
		boolean client = this.level != null && this.level.isClientSide();
		if (client && girava && !this.gira) {
			// finito: ancora qualche istante di disegno, fermo al suo posto, mentre il mondo si ricostruisce
			this.coda = CODA;
			this.angolo = 0.0;
			this.angoloPrima = 0.0;
			return;
		}
		this.struttura = this.gira ? input.read("Struttura", Struttura.CODEC).orElse(Struttura.VUOTA) : Struttura.VUOTA;
		double angolo = input.read("Angolo", Codec.DOUBLE).orElse(0.0);
		if (client && girava) {
			this.correggi(angolo);
		} else {
			this.coda = 0;
			this.correzione = 0.0;
			this.orario = input.getBooleanOr("Orario", true);
			this.angolo = angolo;
			this.angoloPrima = angolo;
			this.velocita = input.read("Velocita", Codec.DOUBLE).orElse(0.0);
		}
		this.dati.clear();
		input.read("Dati", DATI).ifPresent(dati -> dati.forEach((i, tag) -> this.dati.put(Integer.parseInt(i), tag)));
	}

	@Override
	public CompoundTag getUpdateTag(final HolderLookup.Provider registries) {
		CompoundTag tag = this.saveCustomOnly(registries);
		tag.remove("Dati"); // il contenuto dei bauli al client non serve
		return tag;
	}

	@Override
	public ClientboundBlockEntityDataPacket getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}
}
