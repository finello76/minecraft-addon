package it.finello76.minecraft.addon.auto;

import it.finello76.minecraft.addon.auto.PezzoAutoBlock.Tipo;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializer;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.LinearInterpolationHandler;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.DismountHelper;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * Una macchina in viaggio: i blocchi della macchina, tolti dal mondo e disegnati tutti insieme, che si guidano come
 * una barca (W/S avanti e indietro, A/D per sterzare, spazio per il clacson). Quando chi guida scende, scendono tutti e
 * la macchina si parcheggia: si raddrizza sulla griglia e torna a essere fatta di blocchi.
 * <p>
 * La posizione dell'entita' e' il centro della macchina all'altezza del fondo delle ruote. Come le barche, il movimento
 * lo calcola il computer di chi guida. Il posto 0 e' quello di chi guida (dietro al volante); gli altri posti sono i
 * sedili della macchina.
 */
public class Automobile extends Entity {
	public static final EntityDataSerializer<Carrozzeria> SERIALIZER = EntityDataSerializer.forValueType(Carrozzeria.STREAM_CODEC);
	public static final EntityDataSerializer<List<Integer>> SERIALIZER_POSTI = EntityDataSerializer.forValueType(ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()));
	private static final EntityDataAccessor<Carrozzeria> DATA_CARROZZERIA = SynchedEntityData.defineId(Automobile.class, SERIALIZER);
	/** Per ogni passeggero (nell'ordine dei passeggeri) il numero del posto dove e' seduto. */
	private static final EntityDataAccessor<List<Integer>> DATA_POSTI = SynchedEntityData.defineId(Automobile.class, SERIALIZER_POSTI);
	public static final EntityDataSerializer<List<Appeso>> SERIALIZER_APPESI = EntityDataSerializer.forValueType(Appeso.STREAM_CODEC.apply(ByteBufCodecs.list()));
	/** Le cornici e i quadri appesi alla macchina. */
	private static final EntityDataAccessor<List<Appeso>> DATA_APPESI = SynchedEntityData.defineId(Automobile.class, SERIALIZER_APPESI);

	/** Velocita' massima in avanti (blocchi per tick): 9 blocchi al secondo. */
	public static final float MAX_AVANTI = 0.45F;
	public static final float MAX_INDIETRO = 0.18F;
	private static final float ACCELERAZIONE = 0.012F;
	private static final float ACCELERAZIONE_INDIETRO = 0.01F;
	private static final float FRENATA = 0.04F;
	/** Gradi per tick di curva con il volante tutto girato, a velocita' piena. */
	public static final float CURVA = 4.5F;
	/** Quanto e' "larga" ogni scatola di collisione (meta' lato): un po' meno di mezzo blocco, cosi' girando non si incastra. */
	private static final double MEZZO_LATO = 0.47;
	private static final double GRADINO = 1.0;
	private static final int FLAGS_METTI = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

	/** Un posto a sedere nel sistema della macchina: dove si appoggia il sedere e dove mettere i piedi quando si parcheggia. */
	public record Posto(double x, double y, double z, double piedi) {
	}

	// ---------------------------------------------------------------- dati ricavati dalla carrozzeria

	/** Le scatole di collisione nel sistema della macchina: {x, z, yBasso, yAlto}. */
	private List<double[]> scatole = List.of();
	private List<Posto> posti = List.of(new Posto(0.0, 1.0, 0.0, 1.0));

	/** Il contenuto dei blocchi con dentro qualcosa (portabagagli...), uno per pezzo; vuoto se non c'e' niente. Solo sul server. */
	private List<CompoundTag> dati = List.of();
	/** Sul client: le cornici finte da disegnare e la lista di {@link Appeso} da cui sono state fatte. */
	private List<@Nullable Entity> finti = List.of();
	private @Nullable List<Appeso> fintiDi;

	// ---------------------------------------------------------------- passeggeri (server)

	private final Map<Entity, Integer> postoDi = new IdentityHashMap<>();
	/** Chi era seduto sui sedili quando la macchina e' partita, con il suo posto (lo usa {@link Montaggio}). */
	final Map<Entity, Integer> sedutiAllaPartenza = new LinkedHashMap<>();
	private int postoPrenotato = -1;
	private @Nullable Vec3 puntoCliccato;
	private boolean scendonoTutti;

	// ---------------------------------------------------------------- guida (sul computer di chi guida)

	private float velocita;
	private float sterzo;
	private float deltaRotazione;
	private double velocitaY;

	// ---------------------------------------------------------------- animazioni (su tutti i computer)

	private float giroRuote;
	private float giroRuoteO;
	private float sterzoVisto;
	private float sterzoVistoO;

	// ---------------------------------------------------------------- server

	private int clacsonPausa;
	private int clacsonEco;
	private int tickAlVolante;
	private int prossimoTentativo;

	public Automobile(final EntityType<? extends Automobile> type, final Level level) {
		super(type, level);
		this.blocksBuilding = true;
	}

	// ================================================================ dati

	@Override
	protected void defineSynchedData(final SynchedEntityData.Builder builder) {
		builder.define(DATA_CARROZZERIA, Carrozzeria.VUOTA);
		builder.define(DATA_POSTI, List.of());
		builder.define(DATA_APPESI, List.of());
	}

	public Carrozzeria getCarrozzeria() {
		return this.entityData.get(DATA_CARROZZERIA);
	}

	public void setCarrozzeria(final Carrozzeria carrozzeria) {
		this.entityData.set(DATA_CARROZZERIA, carrozzeria);
		this.ricalcola();
	}

	/** Il contenuto salvato dei blocchi (stesso ordine dei pezzi; tag vuoto = niente). */
	public void setDati(final List<CompoundTag> dati) {
		this.dati = List.copyOf(dati);
	}

	public List<Posto> posti() {
		return this.posti;
	}

	public List<Appeso> appesi() {
		return this.entityData.get(DATA_APPESI);
	}

	public void setAppesi(final List<Appeso> appesi) {
		this.entityData.set(DATA_APPESI, List.copyOf(appesi));
	}

	/**
	 * Per il disegno (sul client): le cornici e i quadri appesi, come entita' finte che non stanno nel mondo, nello stesso
	 * ordine di {@link #appesi()} (null se una non si e' potuta creare).
	 */
	public List<@Nullable Entity> appesiFinti() {
		List<Appeso> appesi = this.appesi();
		if (appesi != this.fintiDi) {
			List<@Nullable Entity> finti = new ArrayList<>(appesi.size());
			for (Appeso appeso : appesi) {
				Entity finto = appeso.crea(this.level());
				if (finto != null) {
					// un numero tutto suo (negativo, cosi' non si confonde con le entita' vere): Minecraft lo chiede disegnando
					finto.setId(-1 - this.getId() * 64 - finti.size());
				}
				finti.add(finto);
			}
			this.finti = finti;
			this.fintiDi = appesi;
		}
		return this.finti;
	}

	@Override
	public void onSyncedDataUpdated(final EntityDataAccessor<?> accessor) {
		super.onSyncedDataUpdated(accessor);
		if (DATA_CARROZZERIA.equals(accessor)) {
			this.ricalcola();
		}
	}

	private void ricalcola() {
		Carrozzeria carrozzeria = this.getCarrozzeria();
		List<double[]> nuove = new ArrayList<>();
		Carrozzeria.Pezzo volante = null;
		for (Carrozzeria.Pezzo pezzo : carrozzeria.pezzi()) {
			BlockState stato = pezzo.stato();
			VoxelShape forma = stato.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
			if (!forma.isEmpty()) {
				nuove.add(new double[] {pezzo.x(), pezzo.z(), pezzo.y() + forma.min(Direction.Axis.Y), pezzo.y() + forma.max(Direction.Axis.Y)});
			}
			if (volante == null && this.eVolante(stato)) {
				volante = pezzo;
			}
		}
		this.scatole = nuove;

		// posto 0: chi guida si siede dietro al volante (a nord, nel sistema della macchina), sul sedile se c'e'
		List<Posto> nuoviPosti = new ArrayList<>();
		Carrozzeria.Pezzo sedileAutista = null;
		if (volante != null) {
			double x = volante.x();
			double z = volante.z() - 1.0;
			double y = volante.y() + 0.4;
			double piedi = volante.y();
			for (Carrozzeria.Pezzo pezzo : carrozzeria.pezzi()) {
				if (pezzo.x() == volante.x() && pezzo.z() == z && pezzo.y() == volante.y()) {
					if (pezzo.stato().getBlock() instanceof SedileBlock) {
						sedileAutista = pezzo;
						y = pezzo.y() + SedileBlock.ALTEZZA;
						piedi = y;
					} else {
						VoxelShape forma = pezzo.stato().getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
						if (!forma.isEmpty()) {
							y = pezzo.y() + forma.max(Direction.Axis.Y);
							piedi = y;
						}
					}
				}
			}
			nuoviPosti.add(new Posto(x, y, z, piedi));
		} else {
			nuoviPosti.add(new Posto(0.0, 1.0, 0.0, 1.0));
		}
		// gli altri posti: i sedili, prima quelli davanti
		List<Carrozzeria.Pezzo> sedili = new ArrayList<>();
		for (Carrozzeria.Pezzo pezzo : carrozzeria.pezzi()) {
			if (pezzo.stato().getBlock() instanceof SedileBlock && pezzo != sedileAutista) {
				sedili.add(pezzo);
			}
		}
		sedili.sort(Comparator.comparingDouble((Carrozzeria.Pezzo p) -> -p.z()).thenComparingDouble(p -> -p.x()).thenComparingInt(Carrozzeria.Pezzo::y));
		for (Carrozzeria.Pezzo sedile : sedili) {
			double y = sedile.y() + SedileBlock.ALTEZZA;
			nuoviPosti.add(new Posto(sedile.x(), y, sedile.z(), y));
		}
		this.posti = List.copyOf(nuoviPosti);

		if (this.scatole != null) {
			this.setBoundingBox(this.makeBoundingBox());
		}
	}

	/** Il pezzo davanti a cui si mette chi guida (per le navi e' il timone). */
	protected boolean eVolante(final BlockState stato) {
		return PezzoAutoBlock.is(stato, Tipo.VOLANTE);
	}

	/** Velocita' massima in avanti (le navi vanno piu' forte con piu' vele). */
	protected float maxAvanti() {
		return MAX_AVANTI;
	}

	/** Gradi per tick di curva a velocita' piena. */
	protected float curva() {
		return CURVA;
	}

	/** Chiave dei messaggi: "auto.comandi", "auto.niente_parcheggio"... (le navi usano "nave."). */
	protected String messaggio(final String nome) {
		return "auto." + nome;
	}

	@Override
	protected void addAdditionalSaveData(final ValueOutput output) {
		output.store("carrozzeria", Carrozzeria.CODEC, this.getCarrozzeria());
		output.store("dati", CompoundTag.CODEC.listOf(), this.dati);
		output.store("appesi", Appeso.CODEC.listOf(), this.appesi());
	}

	@Override
	protected void readAdditionalSaveData(final ValueInput input) {
		this.setCarrozzeria(input.read("carrozzeria", Carrozzeria.CODEC).orElse(Carrozzeria.VUOTA));
		this.dati = input.read("dati", CompoundTag.CODEC.listOf()).orElse(List.of());
		this.setAppesi(input.read("appesi", Appeso.CODEC.listOf()).orElse(List.of()));
	}

	// ================================================================ geometria

	/** Da "sistema della macchina" a mondo (solo la rotazione, senza la posizione). */
	public Vec3 ruota(final double x, final double y, final double z, final float yaw) {
		return new Vec3(x, y, z).yRot((float) Math.toRadians(-yaw));
	}

	private List<AABB> scatoleNelMondo(final Vec3 posizione, final float yaw) {
		float rad = (float) Math.toRadians(-yaw);
		float cos = Mth.cos(rad);
		float sin = Mth.sin(rad);
		List<AABB> risultato = new ArrayList<>(this.scatole.size());
		for (double[] s : this.scatole) {
			double cx = posizione.x + s[0] * cos + s[1] * sin;
			double cz = posizione.z + s[1] * cos - s[0] * sin;
			risultato.add(new AABB(cx - MEZZO_LATO, posizione.y + s[2], cz - MEZZO_LATO, cx + MEZZO_LATO, posizione.y + s[3], cz + MEZZO_LATO));
		}
		return risultato;
	}

	@Override
	protected AABB makeBoundingBox(final Vec3 posizione) {
		Carrozzeria carrozzeria = this.entityData == null ? null : this.getCarrozzeria();
		if (carrozzeria == null || carrozzeria.isEmpty()) {
			return super.makeBoundingBox(posizione);
		}
		float rad = (float) Math.toRadians(-this.getYRot());
		float cos = Mth.cos(rad);
		float sin = Mth.sin(rad);
		double minX = Double.MAX_VALUE;
		double minY = Double.MAX_VALUE;
		double minZ = Double.MAX_VALUE;
		double maxX = -Double.MAX_VALUE;
		double maxY = -Double.MAX_VALUE;
		double maxZ = -Double.MAX_VALUE;
		for (Carrozzeria.Pezzo p : carrozzeria.pezzi()) {
			double cx = p.x() * cos + p.z() * sin;
			double cz = p.z() * cos - p.x() * sin;
			minX = Math.min(minX, cx - 0.5);
			maxX = Math.max(maxX, cx + 0.5);
			minZ = Math.min(minZ, cz - 0.5);
			maxZ = Math.max(maxZ, cz + 0.5);
			minY = Math.min(minY, p.y());
			maxY = Math.max(maxY, p.y() + 1.0);
		}
		return new AABB(posizione.x + minX, posizione.y + minY, posizione.z + minZ, posizione.x + maxX, posizione.y + maxY, posizione.z + maxZ);
	}

	@Override
	public void setYRot(final float yRot) {
		super.setYRot(yRot);
		if (this.scatole != null) {
			this.setBoundingBox(this.makeBoundingBox());
		}
	}

	/** La macchina in quella posizione e con quella rotazione non tocca nessun blocco? */
	protected boolean ciSta(final Vec3 posizione, final float yaw) {
		for (AABB box : this.scatoleNelMondo(posizione, yaw)) {
			if (!this.level().noBlockCollision(this, box.deflate(1.0E-4))) {
				return false;
			}
		}
		return true;
	}

	// ================================================================ movimento

	@Override
	public void move(final MoverType type, final Vec3 delta) {
		if (this.scatole.isEmpty()) {
			super.move(type, delta);
			return;
		}
		if (type == MoverType.PISTON) {
			return;
		}
		Vec3 fatto = this.collisioni(delta);
		if (fatto.lengthSqr() > 1.0E-12) {
			this.setPos(this.getX() + fatto.x, this.getY() + fatto.y, this.getZ() + fatto.z);
		}
		boolean bloccataX = !Mth.equal(delta.x, fatto.x);
		boolean bloccataZ = !Mth.equal(delta.z, fatto.z);
		this.horizontalCollision = bloccataX || bloccataZ;
		this.verticalCollision = delta.y != fatto.y;
		this.verticalCollisionBelow = this.verticalCollision && delta.y < 0.0;
		this.setOnGroundWithMovement(this.verticalCollisionBelow, this.horizontalCollision, fatto);
	}

	/** Come le collisioni di Minecraft, ma con una scatola per ogni blocco della macchina; sale i gradini da 1 blocco. */
	private Vec3 collisioni(final Vec3 delta) {
		List<AABB> scatole = this.scatoleNelMondo(this.position(), this.getYRot());
		Vec3 normale = this.scorri(scatole, delta);
		boolean bloccata = !Mth.equal(delta.x, normale.x) || !Mth.equal(delta.z, normale.z);
		if (!bloccata || !(this.onGround() || delta.y < 0.0 && normale.y != delta.y)) {
			return normale;
		}
		// prova a salire sul gradino
		double su = asse(Direction.Axis.Y, scatole, GRADINO);
		if (su <= 0.0) {
			return normale;
		}
		List<AABB> alzate = sposta(scatole, 0.0, su, 0.0);
		Vec3 avanti = this.scorri(alzate, new Vec3(delta.x, 0.0, delta.z));
		List<AABB> spostate = sposta(alzate, avanti.x, 0.0, avanti.z);
		double giu = asse(Direction.Axis.Y, spostate, -su + Math.min(delta.y, 0.0));
		Vec3 gradino = new Vec3(avanti.x, su + giu, avanti.z);
		return gradino.horizontalDistanceSqr() > normale.horizontalDistanceSqr() + 1.0E-6 ? gradino : normale;
	}

	private Vec3 scorri(final List<AABB> scatole, final Vec3 delta) {
		double dy = asse(Direction.Axis.Y, scatole, delta.y);
		List<AABB> dopoY = dy == 0.0 ? scatole : sposta(scatole, 0.0, dy, 0.0);
		double dx;
		double dz;
		if (Math.abs(delta.x) >= Math.abs(delta.z)) {
			dx = asse(Direction.Axis.X, dopoY, delta.x);
			dz = asse(Direction.Axis.Z, dx == 0.0 ? dopoY : sposta(dopoY, dx, 0.0, 0.0), delta.z);
		} else {
			dz = asse(Direction.Axis.Z, dopoY, delta.z);
			dx = asse(Direction.Axis.X, dz == 0.0 ? dopoY : sposta(dopoY, 0.0, 0.0, dz), delta.x);
		}
		return new Vec3(dx, dy, dz);
	}

	private double asse(final Direction.Axis asse, final List<AABB> scatole, double distanza) {
		for (AABB box : scatole) {
			if (Math.abs(distanza) < 1.0E-7) {
				return 0.0;
			}
			AABB area = box.expandTowards(asse == Direction.Axis.X ? distanza : 0.0, asse == Direction.Axis.Y ? distanza : 0.0, asse == Direction.Axis.Z ? distanza : 0.0);
			Iterable<VoxelShape> forme = this.level().getBlockCollisions(this, area);
			distanza = Shapes.collide(asse, box, forme, distanza);
		}
		return Math.abs(distanza) < 1.0E-7 ? 0.0 : distanza;
	}

	private static List<AABB> sposta(final List<AABB> scatole, final double x, final double y, final double z) {
		List<AABB> risultato = new ArrayList<>(scatole.size());
		for (AABB box : scatole) {
			risultato.add(box.move(x, y, z));
		}
		return risultato;
	}

	// ================================================================ tick

	@Override
	public void tick() {
		super.tick();
		if (this.getCarrozzeria().isEmpty()) {
			if (!this.level().isClientSide()) {
				this.discard();
			}
			return;
		}

		if (this.isLocalInstanceAuthoritative()) {
			if (!this.level().isClientSide() && this.vaDaSola()) {
				this.pilota((ServerLevel) this.level());
			} else {
				if (this.level().isClientSide() && this.getControllingPassenger() instanceof Player autista) {
					this.guida(autista);
				} else {
					// nessuno guida: si ferma piano piano
					this.velocita *= 0.8F;
					this.sterzo = 0.0F;
					this.deltaRotazione = 0.0F;
				}
				this.avanza();
			}
		} else {
			this.setDeltaMovement(Vec3.ZERO);
			this.deltaRotazione = 0.0F;
		}

		if (this.level().isClientSide()) {
			this.animazioni();
		} else {
			this.tickServer((ServerLevel) this.level());
		}
	}

	/** Muove la macchina di un tick alla sua velocita', con la gravita' (sul computer che comanda). */
	protected void avanza() {
		if (this.onGround()) {
			this.velocitaY = -0.08;
		} else {
			this.velocitaY = Math.max(-3.0, (this.velocitaY - 0.08) * 0.98);
		}
		Vec3 avanti = this.ruota(0.0, 0.0, 1.0, this.getYRot());
		this.setDeltaMovement(avanti.x * this.velocita, this.velocitaY, avanti.z * this.velocita);
		this.move(MoverType.SELF, this.getDeltaMovement());
		if (this.horizontalCollision) {
			this.velocita = 0.0F;
		}
	}

	/** Va da sola, senza un giocatore che guida (la nave dei pirati): la muove {@link #pilota}. */
	protected boolean vaDaSola() {
		return false;
	}

	/** Un tick di viaggio di chi va da sola (sul server). */
	protected void pilota(final ServerLevel level) {
	}

	/** Si gira e chi e' a bordo gira con lei. */
	protected void girati(final float gradi) {
		this.deltaRotazione = gradi;
		if (gradi != 0.0F) {
			this.setYRot(this.getYRot() + gradi);
		}
	}

	protected float velocita() {
		return this.velocita;
	}

	protected void fermati() {
		this.velocita = 0.0F;
	}

	/** Comandi di chi guida (sul suo computer): W/S avanti e indietro, A/D sterzo. */
	private void guida(final Player autista) {
		boolean avanti = autista.zza > 0.1F;
		boolean indietro = autista.zza < -0.1F;
		if (avanti) {
			this.velocita = this.velocita < 0.0F ? Math.min(0.0F, this.velocita + FRENATA) : Math.min(this.maxAvanti(), this.velocita + ACCELERAZIONE);
		} else if (indietro) {
			this.velocita = this.velocita > 0.0F ? Math.max(0.0F, this.velocita - FRENATA) : Math.max(-MAX_INDIETRO, this.velocita - ACCELERAZIONE_INDIETRO);
		} else {
			this.velocita *= 0.94F;
			if (Math.abs(this.velocita) < 0.003F) {
				this.velocita = 0.0F;
			}
		}

		// A = sinistra (xxa > 0), D = destra
		float voluto = Mth.clamp(autista.xxa, -1.0F, 1.0F);
		this.sterzo += Mth.clamp(voluto - this.sterzo, -0.15F, 0.15F);
		float giro = -this.sterzo * this.curva() * Mth.clamp(this.velocita / 0.2F, -1.0F, 1.0F);
		this.deltaRotazione = 0.0F;
		if (Math.abs(giro) > 1.0E-3F && this.ciSta(this.position(), this.getYRot() + giro)) {
			this.setYRot(this.getYRot() + giro);
			this.deltaRotazione = giro;
		}
	}

	private void animazioni() {
		this.giroRuoteO = this.giroRuote;
		this.sterzoVistoO = this.sterzoVisto;
		Vec3 avanti = this.ruota(0.0, 0.0, 1.0, this.getYRot());
		double strada = (this.getX() - this.xo) * avanti.x + (this.getZ() - this.zo) * avanti.z;
		this.giroRuote += (float) (strada / 0.625); // raggio della ruota: 10 pixel

		if (this.isLocalInstanceAuthoritative() && this.getControllingPassenger() instanceof Player) {
			this.sterzoVisto = this.sterzo;
		} else {
			float girato = Mth.wrapDegrees(this.getYRot() - this.yRotO);
			float voluto = Math.abs(strada) > 0.01 ? Mth.clamp(-girato / (CURVA * 0.7F) * Math.signum((float) strada), -1.0F, 1.0F) : this.sterzoVisto;
			this.sterzoVisto += (voluto - this.sterzoVisto) * 0.4F;
		}
	}

	private void tickServer(final ServerLevel level) {
		if (this.getControllingPassenger() instanceof ServerPlayer autista) {
			this.tickAlVolante++;
			if (this.tickAlVolante == 30) {
				autista.sendOverlayMessage(Component.translatable(this.messaggio("comandi")));
			}
			// clacson: spazio
			if (this.clacsonPausa > 0) {
				this.clacsonPausa--;
			}
			if (autista.getLastClientInput().jump() && this.clacsonPausa == 0) {
				this.clacson(level);
				this.clacsonPausa = 14;
				this.clacsonEco = 5;
			}
			if (this.clacsonEco > 0 && --this.clacsonEco == 0) {
				this.clacson(level);
			}
			this.spingiAnimali(level);
		} else {
			this.tickAlVolante = 0;
			if (!this.isVehicle() && !this.vaDaSola() && --this.prossimoTentativo <= 0) {
				this.prossimoTentativo = 40;
				this.parcheggia(null);
			}
		}
	}

	/** Bip! Due note insieme, come un clacson; dal volante escono le note musicali. */
	protected void clacson(final ServerLevel level) {
		Posto autista = this.posti.getFirst();
		Vec3 volante = this.position().add(this.ruota(autista.x(), autista.y() + 0.6, autista.z() + 1.0, this.getYRot()));
		level.playSound(null, volante.x, volante.y, volante.z, SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.NEUTRAL, 1.6F, 0.71F);
		level.playSound(null, volante.x, volante.y, volante.z, SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.NEUTRAL, 1.6F, 0.89F);
		level.sendParticles(ParticleTypes.NOTE, volante.x, volante.y + 0.9, volante.z, 1, 0.0, 0.0, 0.0, 0.0);
	}

	/** Gli animali e i mostri sulla strada vengono spinti via (senza farsi male). */
	private void spingiAnimali(final ServerLevel level) {
		if (Math.abs(this.getX() - this.xo) + Math.abs(this.getZ() - this.zo) < 0.02) {
			return;
		}
		Vec3 centro = this.getBoundingBox().getCenter();
		for (Entity entity : level.getEntities(this, this.getBoundingBox().inflate(0.2), e -> e instanceof Mob && !e.isPassenger())) {
			for (AABB box : this.scatoleNelMondo(this.position(), this.getYRot())) {
				if (box.inflate(0.15).intersects(entity.getBoundingBox())) {
					Vec3 via = entity.position().subtract(centro).multiply(1.0, 0.0, 1.0).normalize().scale(0.4);
					entity.push(via.x, 0.15, via.z);
					break;
				}
			}
		}
	}

	// ================================================================ passeggeri

	@Override
	public InteractionResult interact(final Player player, final InteractionHand hand, final Vec3 location) {
		if (player.isSecondaryUseActive() || player.isPassenger() || !this.canAddPassenger(player)) {
			return InteractionResult.PASS;
		}
		if (!this.level().isClientSide()) {
			this.puntoCliccato = location;
			boolean salito = player.startRiding(this, true, true);
			this.puntoCliccato = null;
			return salito ? InteractionResult.SUCCESS : InteractionResult.PASS;
		}
		return InteractionResult.SUCCESS;
	}

	/** Fa salire {@code entity} proprio sul posto {@code posto} (usato quando la macchina parte con gente sui sedili). */
	public boolean faiSalire(final Entity entity, final int posto) {
		this.postoPrenotato = posto;
		boolean salito = entity.startRiding(this, true, true);
		this.postoPrenotato = -1;
		return salito;
	}

	@Override
	protected boolean canAddPassenger(final Entity passenger) {
		return this.getPassengers().stream().filter(this::haPosto).count() < this.posti.size();
	}

	/** Il passeggero occupa un posto a sedere? (sulla nave la scimmietta no: sta in cima all'albero) */
	protected boolean haPosto(final Entity passenger) {
		return true;
	}

	/** Dove si ritrova in piedi chi scende quando si parcheggia (di solito al posto del suo sedile). */
	protected Posto postoDiArrivo(final Entity entity, final int posto) {
		return this.posti.get(Mth.clamp(posto, 0, this.posti.size() - 1));
	}

	@Override
	protected void addPassenger(final Entity passenger) {
		super.addPassenger(passenger);
		if (!this.level().isClientSide()) {
			if (this.haPosto(passenger)) {
				this.postoDi.put(passenger, this.scegliPosto(passenger));
			}
			this.aggiornaPosti();
		}
	}

	/** Il primo che sale guida; gli altri si siedono sul sedile prenotato, o su quello libero piu' vicino a dove hanno cliccato. */
	private int scegliPosto(final Entity passenger) {
		List<Integer> liberi = new ArrayList<>();
		for (int i = 0; i < this.posti.size(); i++) {
			if (!this.postoDi.containsValue(i)) {
				liberi.add(i);
			}
		}
		if (liberi.isEmpty()) {
			return 0;
		}
		if (this.postoPrenotato >= 0 && liberi.contains(this.postoPrenotato)) {
			return this.postoPrenotato;
		}
		if (liberi.contains(0) && this.getFirstPassenger() == passenger) {
			return 0;
		}
		liberi.remove(Integer.valueOf(0));
		if (liberi.isEmpty()) {
			return 0;
		}
		if (this.puntoCliccato == null) {
			return liberi.getFirst();
		}
		// il punto cliccato (rispetto alla macchina) riportato nel sistema della macchina
		Vec3 locale = this.puntoCliccato.yRot((float) Math.toRadians(this.getYRot()));
		int migliore = liberi.getFirst();
		double distanza = Double.MAX_VALUE;
		for (int i : liberi) {
			Posto p = this.posti.get(i);
			double d = Mth.square(p.x() - locale.x) + Mth.square(p.z() - locale.z);
			if (d < distanza) {
				distanza = d;
				migliore = i;
			}
		}
		return migliore;
	}

	private void aggiornaPosti() {
		List<Integer> elenco = new ArrayList<>();
		List<Entity> passeggeri = this.getPassengers();
		for (int i = 0; i < passeggeri.size(); i++) {
			elenco.add(this.postoDi.getOrDefault(passeggeri.get(i), i));
		}
		this.entityData.set(DATA_POSTI, List.copyOf(elenco));
	}

	/** Il posto dove e' seduto il passeggero (su server e client). */
	public int postoDi(final Entity passenger) {
		Integer server = this.postoDi.get(passenger);
		if (server != null) {
			return server;
		}
		int i = this.getPassengers().indexOf(passenger);
		List<Integer> elenco = this.entityData.get(DATA_POSTI);
		int posto = i >= 0 && i < elenco.size() ? elenco.get(i) : Math.max(i, 0);
		return Mth.clamp(posto, 0, this.posti.size() - 1);
	}

	@Override
	public @Nullable LivingEntity getControllingPassenger() {
		return this.getFirstPassenger() instanceof Player player ? player : super.getControllingPassenger();
	}

	@Override
	protected Vec3 getPassengerAttachmentPoint(final Entity passenger, final EntityDimensions dimensions, final float scale) {
		Posto posto = this.posti.get(this.postoDi(passenger));
		return this.ruota(posto.x(), posto.y(), posto.z(), this.getYRot());
	}

	@Override
	protected void positionRider(final Entity passenger, final Entity.MoveFunction moveFunction) {
		super.positionRider(passenger, moveFunction);
		// chi e' seduto gira insieme alla macchina
		if (passenger.isLocalInstanceAuthoritative()) {
			passenger.setYRot(passenger.getYRot() + this.deltaRotazione);
			passenger.setYHeadRot(passenger.getYHeadRot() + this.deltaRotazione);
		}
		this.limitaRotazione(passenger);
	}

	@Override
	public void onPassengerTurned(final Entity passenger) {
		passenger.yRotO += this.limitaRotazione(passenger);
	}

	/** Chi e' seduto puo' girare la testa ma il corpo resta seduto dritto. */
	private float limitaRotazione(final Entity passenger) {
		passenger.setYBodyRot(this.getYRot());
		float delta = Mth.wrapDegrees(passenger.getYRot() - this.getYRot());
		float limitato = Mth.clamp(delta, -105.0F, 105.0F);
		passenger.setYRot(passenger.getYRot() + limitato - delta);
		return limitato - delta;
	}

	@Override
	protected void removePassenger(final Entity passenger) {
		boolean autista = this.getFirstPassenger() == passenger;
		Integer posto = this.postoDi.remove(passenger);
		super.removePassenger(passenger);
		if (this.level().isClientSide() || this.isRemoved() || this.scendonoTutti) {
			return;
		}
		this.aggiornaPosti();
		if (this.vaDaSola() || !autista && this.isVehicle()) {
			return; // e' sceso solo un passeggero: la macchina resta in viaggio
		}

		// e' sceso chi guida: scendono tutti e la macchina si parcheggia (chi guida per primo nell'elenco)
		Map<Entity, Integer> scendono = new LinkedHashMap<>();
		scendono.put(passenger, posto == null ? 0 : posto);
		List<Entity> altri = List.copyOf(this.getPassengers());
		for (Entity altro : altri) {
			scendono.put(altro, this.postoDi(altro));
		}
		this.scendonoTutti = true;
		for (Entity altro : altri) {
			altro.stopRiding();
		}
		this.postoDi.clear();
		this.aggiornaPosti();
		this.scendonoTutti = false;
		if (!this.parcheggiaTutti(scendono) && passenger instanceof Player player) {
			player.sendOverlayMessage(Component.translatable(this.messaggio("niente_parcheggio")));
			this.prossimoTentativo = 40;
		}
	}

	@Override
	public Vec3 getDismountLocationForPassenger(final LivingEntity passenger) {
		// un passeggero che scende mentre si viaggia: di fianco alla macchina, dalla parte del suo sedile
		Posto posto = this.posti.get(this.postoDi(passenger));
		double verso = posto.x() >= 0 ? 1.0 : -1.0;
		for (int k = 1; k <= 8; k++) {
			Vec3 fuori = this.position().add(this.ruota(posto.x() + verso * k, posto.piedi(), posto.z(), this.getYRot()));
			Vec3 trovato = DismountHelper.findSafeDismountLocation(passenger.getType(), this.level(), BlockPos.containing(fuori), true);
			if (trovato != null && !this.getBoundingBox().contains(trovato.add(0.0, 0.5, 0.0))) {
				return trovato;
			}
		}
		// se proprio non c'e' posto: sul tetto, sopra al sedile
		Vec3 sopra = this.position().add(this.ruota(posto.x(), 0.0, posto.z(), this.getYRot()));
		return new Vec3(sopra.x, this.getBoundingBox().maxY, sopra.z);
	}

	// ================================================================ parcheggio

	/** Parcheggia senza nessuno da far scendere (la macchina e' rimasta vuota). */
	public boolean parcheggia(final @Nullable Entity scendendo) {
		Map<Entity, Integer> scendono = new LinkedHashMap<>();
		if (scendendo != null) {
			scendono.put(scendendo, 0);
		}
		return this.parcheggiaTutti(scendono);
	}

	/**
	 * La macchina si raddrizza (di 90 gradi in 90 gradi), si allinea alla griglia e torna fatta di blocchi.
	 * Se non c'e' posto (la macchina e' dentro un muro...) prova un po' piu' in alto o di lato; se proprio non ci sta resta
	 * una macchina in viaggio, e ci si puo' risalire con un clic.
	 *
	 * @param scendono chi e' appena sceso, con il suo posto: viene messo in piedi al posto del suo sedile
	 */
	public boolean parcheggiaTutti(final Map<Entity, Integer> scendono) {
		Level level = this.level();
		List<Carrozzeria.Pezzo> pezzi = this.getCarrozzeria().pezzi();
		if (pezzi.isEmpty()) {
			this.discard();
			return true;
		}
		int quarti = Math.floorMod(Math.round(this.getYRot() / 90.0F), 4);
		float yaw = quarti * 90.0F;
		Direction avanti = Direction.fromYRot(yaw);
		Rotation rotazione = Rotation.values()[avanti.get2DDataValue()];

		Carrozzeria.Pezzo primo = pezzi.getFirst();
		Vec3 offPrimo = this.ruota(primo.x(), 0.0, primo.z(), yaw);
		double baseX = Math.round(this.getX() + offPrimo.x - 0.5) + 0.5 - offPrimo.x;
		double baseZ = Math.round(this.getZ() + offPrimo.z - 0.5) + 0.5 - offPrimo.z;
		int baseY = (int) Math.round(this.getY());

		int[][] prove = {{0, 0, 0}, {0, 1, 0}, {1, 0, 0}, {-1, 0, 0}, {0, 0, 1}, {0, 0, -1}, {0, 2, 0}, {1, 1, 0}, {-1, 1, 0}, {0, 1, 1}, {0, 1, -1}};
		for (int[] prova : prove) {
			List<BlockPos> posti = new ArrayList<>(pezzi.size());
			boolean libero = true;
			for (Carrozzeria.Pezzo pezzo : pezzi) {
				Vec3 off = this.ruota(pezzo.x(), 0.0, pezzo.z(), yaw);
				BlockPos pos = BlockPos.containing(baseX + prova[0] + off.x, baseY + prova[1] + pezzo.y() + 0.5, baseZ + prova[2] + off.z);
				BlockState qui = level.getBlockState(pos);
				if (!qui.canBeReplaced() || level.isOutsideBuildHeight(pos)) {
					libero = false;
					break;
				}
				posti.add(pos);
			}
			if (!libero) {
				continue;
			}

			for (int i = 0; i < posti.size(); i++) {
				level.setBlock(posti.get(i), pezzi.get(i).stato().rotate(rotazione), FLAGS_METTI);
			}
			// il libretto si ricorda quali blocchi sono della macchina: quando riparte non si porta via quelli che la toccano
			if (level instanceof ServerLevel serverLevel) {
				AutoParcheggiate.di(serverLevel).parcheggiata(posti);
			}
			// il contenuto dei portabagagli (e degli altri blocchi con dentro qualcosa)
			for (int i = 0; i < posti.size() && i < this.dati.size(); i++) {
				CompoundTag tag = this.dati.get(i);
				BlockEntity be = tag.isEmpty() ? null : level.getBlockEntity(posti.get(i));
				if (be != null) {
					be.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), tag));
					be.setChanged();
				}
			}
			for (int i = 0; i < posti.size(); i++) {
				BlockPos pos = posti.get(i);
				BlockState stato = level.getBlockState(pos);
				BlockState aggiornato = Block.updateFromNeighbourShapes(stato, level, pos);
				if (aggiornato != stato) {
					level.setBlock(pos, aggiornato, FLAGS_METTI);
				}
			}
			for (BlockPos pos : posti) {
				BlockState stato = level.getBlockState(pos);
				stato.updateNeighbourShapes(level, pos, Block.UPDATE_CLIENTS);
				level.updateNeighborsAt(pos, stato.getBlock());
			}
			// le cornici e i quadri si riappendono al loro posto
			if (level instanceof ServerLevel serverLevel) {
				for (Appeso appeso : this.appesi()) {
					Vec3 off = this.ruota(appeso.x(), 0.0, appeso.z(), yaw);
					appeso.riappendi(serverLevel, BlockPos.containing(baseX + prova[0] + off.x, baseY + prova[1] + appeso.y() + 0.5, baseZ + prova[2] + off.z), rotazione);
				}
			}

			// chi scende si ritrova in piedi al suo posto
			boolean primoCheScende = true;
			for (Map.Entry<Entity, Integer> scende : scendono.entrySet()) {
				Posto posto = this.postoDiArrivo(scende.getKey(), scende.getValue());
				Vec3 off = this.ruota(posto.x(), 0.0, posto.z(), yaw);
				double x = baseX + prova[0] + off.x;
				double y = baseY + prova[1] + posto.piedi();
				double z = baseZ + prova[2] + off.z;
				Entity entity = scende.getKey();
				if (entity.getVehicle() == null && !primoCheScende) {
					entity.teleportTo(x, y, z);
				} else {
					entity.setPos(x, y, z);
				}
				primoCheScende = false;
			}
			level.playSound(null, posti.getFirst(), SoundEvents.IRON_DOOR_OPEN, SoundSource.BLOCKS, 0.6F, 1.3F);
			this.discard();
			return true;
		}
		return false;
	}

	// ================================================================ varie

	@Override
	public boolean hurtServer(final ServerLevel level, final DamageSource source, final float damage) {
		return false;
	}

	@Override
	public boolean isPickable() {
		return !this.isRemoved();
	}

	@Override
	public boolean canBeCollidedWith(final @Nullable Entity other) {
		return true;
	}

	@Override
	public boolean isPushable() {
		return false;
	}

	@Override
	protected InterpolationHandler createInterpolationHandler() {
		return LinearInterpolationHandler.create(this, 3);
	}

	@Override
	public boolean causeFallDamage(final double fallDistance, final float damageModifier, final DamageSource damageSource) {
		return false;
	}

	// ---------------------------------------------------------------- per il disegno

	public float giroRuote(final float partialTicks) {
		return Mth.lerp(partialTicks, this.giroRuoteO, this.giroRuote);
	}

	public float sterzo(final float partialTicks) {
		return Mth.lerp(partialTicks, this.sterzoVistoO, this.sterzoVisto);
	}
}
