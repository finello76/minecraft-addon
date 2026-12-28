package it.finello76.minecraft.addon.nave;

import it.finello76.minecraft.addon.auto.Automobile;
import it.finello76.minecraft.addon.auto.Carrozzeria;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Una nave che naviga: e' una {@link Automobile} che sta a galla invece di andare per terra.
 * <ul>
 *   <li>La posizione e' il centro della nave alla linea di galleggiamento: non sale e non scende.</li>
 *   <li>Va solo dove sotto lo scafo c'e' acqua (non si arena sulla spiaggia) e si ferma contro i blocchi.</li>
 *   <li>Piu' vele ha, piu' va veloce. Senza vele va piano, come a remi.</li>
 *   <li>Spazio: sparano tutti i cannoni (se non ce ne sono, suona la campana).</li>
 * </ul>
 */
public class Nave extends Automobile {
	/** Velocita' senza vele (blocchi per tick) e quanto aggiunge ogni vela, fino al massimo. */
	public static final float VELOCITA_A_REMI = 0.15F;
	public static final float PER_VELA = 0.0125F;
	public static final float MAX_NAVE = 0.65F;
	/** Al massimo tanti cannoni sparano insieme. */
	private static final int MAX_CANNONI = 24;

	private Carrozzeria calcolata;
	private int vele;
	/** Ha almeno un cubo volante: e' un galeone volante, va anche in aria e sale e scende. */
	private boolean volante;
	/** I pezzi sul fondo della nave {x, z}: sotto questi ci deve essere l'acqua. */
	private List<float[]> fondo = List.of();
	private int ultimoSparo = -100;
	/** Dove si mettono le scimmiette mentre si naviga: in cima agli alberi e sui pennoni, i piu' alti per primi. */
	private List<Posto> trespoli = List.of();
	/** Le caselle dove il mare non si deve vedere mentre si naviga: la stiva e i pezzi non pieni accanto. {x, y, z} */
	private List<float[]> maschera = List.of();
	/** Sul server: il numero del trespolo di ogni scimmietta salita (serve ancora quando scende per ormeggiare). */
	private final java.util.Map<net.minecraft.world.entity.Entity, Integer> trespoloDi = new java.util.IdentityHashMap<>();

	public Nave(final EntityType<? extends Nave> type, final Level level) {
		super(type, level);
	}

	@Override
	protected boolean eVolante(final BlockState stato) {
		return stato.getBlock() instanceof TimoneBlock;
	}

	@Override
	protected String messaggio(final String nome) {
		return "nave." + nome + (nome.equals("comandi") && this.volante() ? "_volante" : "");
	}

	@Override
	protected float curva() {
		return 2.5F;
	}

	@Override
	protected float maxAvanti() {
		this.aggiorna();
		return Math.min(MAX_NAVE, VELOCITA_A_REMI + this.vele * PER_VELA);
	}

	public int vele() {
		this.aggiorna();
		return this.vele;
	}

	/** E' un galeone volante (ha almeno un cubo volante)? */
	public boolean volante() {
		this.aggiorna();
		return this.volante;
	}

	/** Conta vele e pezzi del fondo quando cambia la nave. */
	private void aggiorna() {
		Carrozzeria carrozzeria = this.getCarrozzeria();
		if (carrozzeria == this.calcolata) {
			return;
		}
		int n = 0;
		boolean vola = false;
		List<float[]> sotto = new ArrayList<>();
		for (Carrozzeria.Pezzo pezzo : carrozzeria.pezzi()) {
			if (ModNave.VELE.contains(pezzo.stato().getBlock())) {
				n++;
			}
			vola |= ModNave.eVolante(pezzo.stato());
			if (pezzo.y() == 0) {
				sotto.add(new float[] {pezzo.x(), pezzo.z()});
			}
		}
		this.vele = n;
		this.volante = vola;
		this.fondo = sotto;
		this.trespoli = trespoli(carrozzeria);
		this.maschera = maschera(carrozzeria);
		this.calcolata = carrozzeria;
	}

	/**
	 * Mentre la nave naviga, nelle caselle della stiva c'e' il mare del mondo e si vedrebbe l'acqua dentro lo scafo: il
	 * disegno ci mette sopra una "maschera" invisibile, come le barche di Minecraft. Sono le caselle d'aria della stiva e
	 * quelle dei pezzi non pieni (lastre, scalini...) fino all'altezza della stiva.
	 */
	private static List<float[]> maschera(final Carrozzeria carrozzeria) {
		int alto = 0;
		for (Carrozzeria.Pezzo p : carrozzeria.pezzi()) {
			if (p.stato().isAir()) {
				alto = Math.max(alto, p.y());
			}
		}
		List<float[]> caselle = new ArrayList<>();
		for (Carrozzeria.Pezzo p : carrozzeria.pezzi()) {
			if (p.y() <= alto && (p.stato().isAir()
				|| !net.minecraft.world.level.block.Block.isShapeFullBlock(p.stato().getCollisionShape(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, BlockPos.ZERO)))) {
				caselle.add(new float[] {p.x(), p.y(), p.z()});
			}
		}
		return List.copyOf(caselle);
	}

	/** Per il disegno: le caselle da coprire con la maschera dell'acqua. */
	public List<float[]> maschera() {
		this.aggiorna();
		return this.maschera;
	}

	/**
	 * I posti in cima: i pezzi con niente sopra, prima gli alberi e i pennoni, poi i piu' alti; i pezzi vicini a uno gia'
	 * scelto si saltano, cosi' due scimmiette non stanno una sopra l'altra.
	 */
	private static List<Posto> trespoli(final Carrozzeria carrozzeria) {
		java.util.Set<String> occupati = new java.util.HashSet<>();
		for (Carrozzeria.Pezzo p : carrozzeria.pezzi()) {
			if (!p.stato().getCollisionShape(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, BlockPos.ZERO).isEmpty()) {
				occupati.add(p.x() + "/" + p.y() + "/" + p.z());
			}
		}
		List<Carrozzeria.Pezzo> candidati = new ArrayList<>();
		for (Carrozzeria.Pezzo p : carrozzeria.pezzi()) {
			if (occupati.contains(p.x() + "/" + p.y() + "/" + p.z()) && !occupati.contains(p.x() + "/" + (p.y() + 1) + "/" + p.z())
				&& !occupati.contains(p.x() + "/" + (p.y() + 2) + "/" + p.z())) {
				candidati.add(p);
			}
		}
		candidati.sort(java.util.Comparator.comparingInt((Carrozzeria.Pezzo p) -> p.stato().is(ModNave.ALBERO) ? 0 : 1)
			.thenComparingInt(p -> -p.y()).thenComparingDouble(p -> Math.abs(p.x())).thenComparingDouble(p -> -p.z()));
		List<Posto> scelti = new ArrayList<>();
		for (Carrozzeria.Pezzo p : candidati) {
			boolean vicino = false;
			for (Posto s : scelti) {
				vicino |= Math.abs(s.x() - p.x()) + Math.abs(s.z() - p.z()) < 2.0;
			}
			if (!vicino) {
				double sopra = p.y() + p.stato().getCollisionShape(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, BlockPos.ZERO).max(Direction.Axis.Y);
				scelti.add(new Posto(p.x(), sopra, p.z(), sopra));
				if (scelti.size() >= 8) {
					break;
				}
			}
		}
		if (scelti.isEmpty()) {
			scelti.add(new Posto(0.0, 1.0, 0.0, 1.0));
		}
		return List.copyOf(scelti);
	}

	// ================================================================ chi sta sul ponte

	/**
	 * Chi era sul ponte quando la nave e' salpata (persone, animali...): parte con la nave, seduto dov'era, e quando la
	 * nave ormeggia si ritrova in piedi nello stesso punto del ponte. x, y, z: dove ha i piedi, nel sistema della nave.
	 */
	public record AlBordo(java.util.UUID chi, float x, float y, float z) {
		public static final com.mojang.serialization.Codec<AlBordo> CODEC = com.mojang.serialization.codecs.RecordCodecBuilder.create(i -> i.group(
			net.minecraft.core.UUIDUtil.CODEC.fieldOf("chi").forGetter(AlBordo::chi),
			com.mojang.serialization.Codec.FLOAT.fieldOf("x").forGetter(AlBordo::x),
			com.mojang.serialization.Codec.FLOAT.fieldOf("y").forGetter(AlBordo::y),
			com.mojang.serialization.Codec.FLOAT.fieldOf("z").forGetter(AlBordo::z)
		).apply(i, AlBordo::new));
		public static final net.minecraft.network.codec.StreamCodec<io.netty.buffer.ByteBuf, AlBordo> STREAM_CODEC = net.minecraft.network.codec.StreamCodec.composite(
			net.minecraft.core.UUIDUtil.STREAM_CODEC, AlBordo::chi,
			net.minecraft.network.codec.ByteBufCodecs.FLOAT, AlBordo::x,
			net.minecraft.network.codec.ByteBufCodecs.FLOAT, AlBordo::y,
			net.minecraft.network.codec.ByteBufCodecs.FLOAT, AlBordo::z,
			AlBordo::new
		);
	}

	public static final net.minecraft.network.syncher.EntityDataSerializer<List<AlBordo>> SERIALIZER_AL_BORDO =
		net.minecraft.network.syncher.EntityDataSerializer.forValueType(AlBordo.STREAM_CODEC.apply(net.minecraft.network.codec.ByteBufCodecs.list()));
	private static final net.minecraft.network.syncher.EntityDataAccessor<List<AlBordo>> DATA_AL_BORDO =
		net.minecraft.network.syncher.SynchedEntityData.defineId(Nave.class, SERIALIZER_AL_BORDO);
	/** Naviga da sola, guidata dai pirati (lo devono sapere anche i client: nessun giocatore a bordo la comanda). */
	private static final net.minecraft.network.syncher.EntityDataAccessor<Boolean> DATA_IN_ROTTA =
		net.minecraft.network.syncher.SynchedEntityData.defineId(Nave.class, net.minecraft.network.syncher.EntityDataSerializers.BOOLEAN);
	/** Sul server: chi e' sul ponte e aspetta di salire, appena il capitano e' al timone (il capitano sale per primo). */
	private final List<net.minecraft.world.entity.Entity> daImbarcare = new ArrayList<>();

	@Override
	protected void defineSynchedData(final net.minecraft.network.syncher.SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(DATA_AL_BORDO, List.of());
		builder.define(DATA_IN_ROTTA, false);
	}

	@Override
	protected void addAdditionalSaveData(final net.minecraft.world.level.storage.ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.store("al_bordo", AlBordo.CODEC.listOf(), this.entityData.get(DATA_AL_BORDO));
		output.storeNullable("rotta", Rotta.CODEC, this.rotta);
		output.store("bottino", net.minecraft.world.item.ItemStack.CODEC.listOf(), List.copyOf(this.bottino));
	}

	@Override
	protected void readAdditionalSaveData(final net.minecraft.world.level.storage.ValueInput input) {
		super.readAdditionalSaveData(input);
		this.entityData.set(DATA_AL_BORDO, input.read("al_bordo", AlBordo.CODEC.listOf()).orElse(List.of()));
		this.setRotta(input.read("rotta", Rotta.CODEC).orElse(null));
		this.bottino.clear();
		this.bottino.addAll(input.read("bottino", net.minecraft.world.item.ItemStack.CODEC.listOf()).orElse(List.of()));
	}

	/** {@code entity} e' sul ponte, con i piedi in (x, y, z) del sistema della nave: salira' con {@link #imbarca()}. */
	public void sulPonte(final net.minecraft.world.entity.Entity entity, final float x, final float y, final float z) {
		List<AlBordo> elenco = new ArrayList<>(this.entityData.get(DATA_AL_BORDO));
		elenco.add(new AlBordo(entity.getUUID(), x, y, z));
		this.entityData.set(DATA_AL_BORDO, List.copyOf(elenco));
		this.daImbarcare.add(entity);
	}

	/** {@code entity} e' sul ponte, con i piedi dove sono adesso nel mondo. */
	public void sulPonte(final net.minecraft.world.entity.Entity entity) {
		Vec3 locale = entity.position().subtract(this.position()).yRot((float) Math.toRadians(this.getYRot()));
		this.sulPonte(entity, (float) locale.x, (float) locale.y, (float) locale.z);
	}

	/** Fa salire chi era sul ponte (dopo il capitano, che deve essere il primo a bordo per guidare). */
	public void imbarca() {
		for (net.minecraft.world.entity.Entity entity : this.daImbarcare) {
			if (entity.isAlive() && !entity.isPassenger()) {
				entity.startRiding(this, true, true);
			}
		}
		this.daImbarcare.clear();
	}

	/** Dove sta sul ponte chi e' salito cosi' (null se e' salito in un altro modo: al timone, su un sedile, su un albero). */
	public @org.jspecify.annotations.Nullable AlBordo alBordo(final net.minecraft.world.entity.Entity entity) {
		for (AlBordo a : this.entityData.get(DATA_AL_BORDO)) {
			if (a.chi().equals(entity.getUUID())) {
				return a;
			}
		}
		return null;
	}

	/** Le persone viaggiano sedute sul ponte: un po' piu' in basso, se no sembrerebbero sedute nell'aria. */
	private static double seduto(final net.minecraft.world.entity.Entity entity) {
		return entity instanceof it.finello76.minecraft.addon.persona.Persona ? 0.55 * entity.getBbHeight() / 1.95 : 0.0;
	}

	// ================================================================ scimmiette a bordo

	/** Le scimmiette non occupano un sedile: stanno in cima agli alberi. Nemmeno chi sta sul ponte. */
	@Override
	protected boolean haPosto(final net.minecraft.world.entity.Entity passenger) {
		return !(passenger instanceof Scimmia) && this.alBordo(passenger) == null;
	}

	@Override
	protected boolean canAddPassenger(final net.minecraft.world.entity.Entity passenger) {
		if (this.alBordo(passenger) != null) {
			return true;
		}
		if (passenger instanceof Scimmia) {
			return this.getPassengers().stream().filter(p -> p instanceof Scimmia).count() < 8;
		}
		return super.canAddPassenger(passenger);
	}

	/** Il trespolo della scimmietta: il primo per la prima scimmietta a bordo, il secondo per la seconda... */
	public Posto trespolo(final net.minecraft.world.entity.Entity scimmia) {
		this.aggiorna();
		Integer salvato = this.trespoloDi.get(scimmia);
		if (salvato != null) {
			return this.trespoli.get(salvato % this.trespoli.size());
		}
		int i = 0;
		for (net.minecraft.world.entity.Entity p : this.getPassengers()) {
			if (p == scimmia) {
				break;
			}
			if (p instanceof Scimmia) {
				i++;
			}
		}
		return this.trespoli.get(i % this.trespoli.size());
	}

	@Override
	protected void addPassenger(final net.minecraft.world.entity.Entity passenger) {
		if (passenger instanceof Scimmia && !this.level().isClientSide()) {
			this.trespoloDi.put(passenger, (int) this.getPassengers().stream().filter(p -> p instanceof Scimmia).count());
		}
		super.addPassenger(passenger);
	}

	@Override
	protected Vec3 getPassengerAttachmentPoint(final net.minecraft.world.entity.Entity passenger, final net.minecraft.world.entity.EntityDimensions dimensions, final float scale) {
		AlBordo sulPonte = this.alBordo(passenger);
		if (sulPonte != null) {
			return this.ruota(sulPonte.x(), sulPonte.y() - seduto(passenger), sulPonte.z(), this.getYRot());
		}
		if (passenger instanceof Scimmia) {
			Posto t = this.trespolo(passenger);
			return this.ruota(t.x(), t.y(), t.z(), this.getYRot());
		}
		return super.getPassengerAttachmentPoint(passenger, dimensions, scale);
	}

	/** Quando si ormeggia, la scimmietta resta sul suo trespolo (e poi scende da sola, arrampicandosi). */
	@Override
	protected Posto postoDiArrivo(final net.minecraft.world.entity.Entity entity, final int posto) {
		AlBordo sulPonte = this.alBordo(entity);
		if (sulPonte != null) {
			return new Posto(sulPonte.x(), sulPonte.y(), sulPonte.z(), sulPonte.y());
		}
		return entity instanceof Scimmia ? this.trespolo(entity) : super.postoDiArrivo(entity, posto);
	}

	// ================================================================ movimento

	/** Sempre alla stessa altezza; avanti finche' non tocca un blocco o la riva. */
	@Override
	protected void avanza() {
		if (this.volante()) {
			this.vola();
			return;
		}
		Vec3 avanti = this.ruota(0.0, 0.0, 1.0, this.getYRot());
		double dx = avanti.x * this.velocita();
		double dz = avanti.z * this.velocita();
		this.setDeltaMovement(dx, 0.0, dz);
		if (Math.abs(dx) + Math.abs(dz) < 1.0E-6) {
			return;
		}
		Vec3 qui = this.position();
		Vec3[] prove = {qui.add(dx, 0.0, dz), qui.add(dx, 0.0, 0.0), qui.add(0.0, 0.0, dz)};
		for (int i = 0; i < prove.length; i++) {
			if (this.ciSta(prove[i], this.getYRot())) {
				this.setPos(prove[i]);
				if (i > 0) {
					this.fermati(); // strisciando contro la riva rallenta
				}
				return;
			}
		}
		this.fermati();
	}

	/** Non tocca blocchi e sotto ha l'acqua almeno come adesso (cosi' una nave arenata puo' tornare al largo). */
	@Override
	protected boolean ciSta(final Vec3 posizione, final float yaw) {
		if (!super.ciSta(posizione, yaw)) {
			return false;
		}
		if (this.volante()) {
			// in cielo si va dappertutto, ma non sotto il fondo o sopra il tetto del mondo
			double alta = this.getBoundingBox().maxY - this.getY();
			return posizione.y >= this.level().getMinY() && posizione.y + alta <= this.level().getMaxY();
		}
		return this.asciutti(posizione, yaw) <= this.asciutti(this.position(), this.getYRot());
	}

	/**
	 * Il galeone volante va avanti verso dove guarda il capitano: se guarda in su sale, se guarda in giu' scende. Nessuno
	 * lo tira giu': senza nessuno al timone resta fermo in aria. Contro un blocco scivola di lato, sopra o sotto.
	 */
	private void vola() {
		float beccheggio = this.getControllingPassenger() instanceof net.minecraft.world.entity.player.Player capitano ? capitano.getXRot() : 0.0F;
		Vec3 avanti = this.ruota(0.0, 0.0, 1.0, this.getYRot());
		double v = this.velocita();
		double dx = avanti.x * v;
		double dz = avanti.z * v;
		double dy = -Mth.sin(beccheggio * Mth.DEG_TO_RAD) * Math.abs(v) * SALITA;
		this.setDeltaMovement(dx, dy, dz);
		if (Math.abs(dx) + Math.abs(dy) + Math.abs(dz) < 1.0E-6) {
			return;
		}
		Vec3 qui = this.position();
		Vec3[] prove = {new Vec3(dx, dy, dz), new Vec3(dx, 0.0, dz), new Vec3(dx, dy, 0.0), new Vec3(0.0, dy, dz), new Vec3(dx, 0.0, 0.0),
			new Vec3(0.0, 0.0, dz), new Vec3(0.0, dy, 0.0)};
		for (int i = 0; i < prove.length; i++) {
			Vec3 d = prove[i];
			if (d.lengthSqr() < 1.0E-10 || !this.ciSta(qui.add(d), this.getYRot())) {
				continue;
			}
			this.setPos(qui.add(d));
			this.setDeltaMovement(d);
			if (i >= 2 && i <= 5) {
				this.fermati(); // strisciando di lato contro un muro rallenta
			}
			return; // (solo su o giu' contro un muro: continua a spingere, cosi' lo scavalca salendo)
		}
		this.fermati();
	}

	/** Quanto sale o scende il galeone volante rispetto alla velocita' (guardando dritto in su o in giu'). */
	public static final double SALITA = 1.0;

	/** La nave potrebbe spostarsi di {@code delta} (senza girarsi)? */
	public boolean puoAndare(final Vec3 delta) {
		return this.ciSta(this.position().add(delta), this.getYRot());
	}

	/** Quanti pezzi del fondo non hanno l'acqua (sono sulla terra o nell'aria). */
	public int asciutti(final Vec3 posizione, final float yaw) {
		this.aggiorna();
		Level level = this.level();
		int n = 0;
		for (float[] p : this.fondo) {
			Vec3 dove = posizione.add(this.ruota(p[0], 0.5, p[1], yaw));
			if (!level.getFluidState(BlockPos.containing(dove)).is(FluidTags.WATER)) {
				n++;
			}
		}
		return n;
	}

	// ================================================================ da sola (la nave dei pirati)

	/** Velocita' con cui esce dall'ormeggio e ci rientra. */
	private static final double VELOCITA_MANOVRA = 0.1;
	/** I pirati non corrono: al massimo cosi', anche con tante vele. */
	private static final float MAX_IN_ROTTA = 0.32F;
	/** Dopo tanti tick che qualcosa la blocca, la nave torna direttamente all'ormeggio. */
	private static final int TROPPO_FERMA = 200;

	private @org.jspecify.annotations.Nullable Rotta rotta;
	private double andatura;
	private int ferma;
	private boolean strada = true;
	/** Tick che mancano alla fine della sosta (0: non e' in sosta). */
	private int sosta;
	/** Il baule che ha in vista, e quanto era lontano l'ultima volta che si e' guardato: si scende nel punto piu' vicino. */
	private @org.jspecify.annotations.Nullable BlockPos tesoroInVista;
	private double tesoroLontano;
	/** Le monete prese in viaggio, da portare a casa. */
	private final List<net.minecraft.world.item.ItemStack> bottino = new ArrayList<>();

	public void sosta(final int tick) {
		this.sosta = tick;
	}

	public List<net.minecraft.world.item.ItemStack> bottino() {
		return this.bottino;
	}

	/** Il baule e' in vista: la nave ci si sta ancora avvicinando? (false: piu' vicino di cosi' non ci passa) */
	public boolean siAvvicina(final BlockPos tesoro) {
		double lontano = Math.sqrt(Mth.square(tesoro.getX() + 0.5 - this.getX()) + Mth.square(tesoro.getZ() + 0.5 - this.getZ()));
		boolean prima = !tesoro.equals(this.tesoroInVista);
		boolean siAvvicina = lontano > 9.0 && (prima || lontano < this.tesoroLontano - 0.2);
		this.tesoroInVista = tesoro;
		this.tesoroLontano = lontano;
		return siAvvicina;
	}

	/** Dove sono nel mondo i piedi di chi sta sul ponte (null: non ha un posto sul ponte). */
	public @org.jspecify.annotations.Nullable Vec3 postoSulPonte(final net.minecraft.world.entity.Entity entity) {
		AlBordo a = this.alBordo(entity);
		return a == null ? null : this.position().add(this.ruota(a.x(), a.y(), a.z(), this.getYRot()));
	}

	/** Salpa seguendo questa rotta (null: la rotta e' finita). */
	public void setRotta(final @org.jspecify.annotations.Nullable Rotta rotta) {
		this.rotta = rotta;
		this.entityData.set(DATA_IN_ROTTA, rotta != null);
	}

	public @org.jspecify.annotations.Nullable Rotta getRotta() {
		return this.rotta;
	}

	/** Naviga da sola con i pirati al timone? (vale anche sul client) */
	public boolean inRotta() {
		return this.entityData.get(DATA_IN_ROTTA);
	}

	@Override
	protected boolean vaDaSola() {
		return this.rotta != null;
	}

	/** Mentre guidano i pirati nessun giocatore a bordo comanda la nave: e' solo un ospite. */
	@Override
	public net.minecraft.world.entity.@org.jspecify.annotations.Nullable LivingEntity getControllingPassenger() {
		return this.inRotta() ? null : super.getControllingPassenger();
	}

	@Override
	public net.minecraft.world.InteractionResult interact(final net.minecraft.world.entity.player.Player player, final net.minecraft.world.InteractionHand hand, final Vec3 location) {
		if (this.inRotta() && this.alBordo(player) == null) {
			if (!this.level().isClientSide()) {
				player.sendOverlayMessage(net.minecraft.network.chat.Component.translatable("pirata.timone_nostro"));
			}
			return net.minecraft.world.InteractionResult.SUCCESS;
		}
		return super.interact(player, hand, location);
	}

	@Override
	protected void pilota(final ServerLevel level) {
		Rotta r = this.rotta;
		this.girati(0.0F);
		List<it.finello76.minecraft.addon.pirata.Pirata> ciurma = new ArrayList<>();
		for (net.minecraft.world.entity.Entity p : this.getPassengers()) {
			if (p instanceof it.finello76.minecraft.addon.pirata.Pirata pirata) {
				ciurma.add(pirata);
			}
		}
		if (this.sosta > 0) {
			// ferma davanti all'isolotto: aspetta chi e' sceso a prendere il tesoro
			this.andatura = 0.0;
			it.finello76.minecraft.addon.pirata.Tesoro.sosta(level, this, --this.sosta);
			return;
		}
		if (ciurma.isEmpty()) {
			this.senzaPirati(level);
			return;
		}
		if (this.tickCount % 20 == 0 && r.fase == Rotta.NAVIGA) {
			it.finello76.minecraft.addon.pirata.Tesoro.avvista(level, this, ciurma);
		}
		switch (r.fase) {
			case Rotta.ESCE -> {
				if (this.manovra(level, r.manovra.get(r.indice)) && ++r.indice >= r.manovra.size()) {
					this.passaA(Rotta.NAVIGA);
				}
			}
			case Rotta.NAVIGA -> {
				if (this.naviga(level, r.punti.get(r.indice))) {
					if (r.indice == r.saluto) {
						this.fuoco(level, true);
					}
					if (++r.indice >= r.punti.size()) {
						this.passaA(Rotta.RADDRIZZA);
					}
				}
			}
			case Rotta.RADDRIZZA -> {
				// si rimette proprio nel punto da cui era partita e si gira come all'ormeggio (qui intorno e' tutto libero)
				boolean dritta = this.gira(r.yawArrivo());
				if (this.manovra(level, r.rientro(0)) && dritta) {
					this.setYRot(r.yawArrivo());
					this.passaA(Rotta.RIENTRA);
				}
			}
			default -> {
				if (this.manovra(level, r.rientro(r.indice)) && ++r.indice >= r.passiDiRientro()) {
					this.attracca(r.rientro(r.passiDiRientro() - 1), r.yawArrivo());
				}
			}
		}
		if (this.ferma > TROPPO_FERMA && level.isPositionEntityTicking(BlockPos.containing(r.ormeggio()))) {
			this.attracca(this.rotta.ormeggio(), this.rotta.yaw);
		}
	}

	private void passaA(final int fase) {
		this.rotta.fase = fase;
		this.rotta.indice = 0;
		this.ferma = 0;
		this.strada = true;
	}

	/** Un passo dritto verso {@code meta}, senza girarsi; true quando ci arriva. */
	private boolean manovra(final ServerLevel level, final Vec3 meta) {
		this.andatura = 0.0;
		Vec3 manca = meta.subtract(this.position());
		double distanza = manca.length();
		if (distanza < 1.0E-6) {
			return true;
		}
		// all'ormeggio puo' toccare il fondo come prima di salpare: conta solo che non ci siano blocchi in mezzo
		if (!this.libera(level, meta, this.getYRot())) {
			return false;
		}
		boolean arrivata = distanza <= VELOCITA_MANOVRA;
		this.setPos(arrivata ? meta : this.position().add(manca.scale(VELOCITA_MANOVRA / distanza)));
		return arrivata;
	}

	/** Un tick di navigazione verso {@code meta}: gira la prua e va avanti, piano nelle curve; true quando ci arriva. */
	private boolean naviga(final ServerLevel level, final Vec3 meta) {
		double dx = meta.x - this.getX();
		double dz = meta.z - this.getZ();
		double distanza = Math.sqrt(dx * dx + dz * dz);
		if (distanza < 1.5) {
			return true;
		}
		float verso = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90.0F;
		this.gira(verso);
		float storta = Math.abs(Mth.wrapDegrees(verso - this.getYRot()));
		double voluta = storta > 25.0F ? 0.0 : Math.min(MAX_IN_ROTTA, this.maxAvanti()) * (1.0 - storta / 30.0);
		boolean ultima = this.rotta.indice == this.rotta.punti.size() - 1;
		if (ultima) {
			voluta = Math.min(voluta, 0.05 + distanza * 0.03); // arrivando rallenta
		}
		this.andatura += Mth.clamp(voluta - this.andatura, -0.02, 0.006);
		Vec3 avanti = this.ruota(0.0, 0.0, 1.0, this.getYRot());
		if (!this.libera(level, this.position().add(avanti.scale(this.andatura * 5.0 + 0.1)), this.getYRot())) {
			this.andatura = 0.0;
			return false;
		}
		this.setPos(this.position().add(avanti.scale(this.andatura)));
		return false;
	}

	/** Gira piano la prua verso {@code yaw}; true quando ci guarda. */
	private boolean gira(final float yaw) {
		float manca = Mth.wrapDegrees(yaw - this.getYRot());
		this.girati(Mth.clamp(manca, -1.2F, 1.2F));
		return Math.abs(manca) <= 1.2F;
	}

	/**
	 * Si puo' andare li'? Una nave ha migliaia di blocchi, quindi si controlla ogni 5 tick (guardando 5 tick avanti). Dove
	 * il mondo e' fermo, lontano dai giocatori, la nave aspetta.
	 */
	private boolean libera(final ServerLevel level, final Vec3 dove, final float yaw) {
		if (!level.isPositionEntityTicking(BlockPos.containing(dove))) {
			return false;
		}
		if (this.tickCount % 5 == 0) {
			this.strada = super.ciSta(dove, yaw);
		}
		this.ferma = this.strada ? 0 : this.ferma + 1;
		return this.strada;
	}

	/** Non c'e' piu' nessun pirata a bordo: se c'e' un giocatore la nave e' sua, se no torna da sola all'ormeggio. */
	private void senzaPirati(final ServerLevel level) {
		if (this.getFirstPassenger() instanceof net.minecraft.world.entity.player.Player giocatore) {
			this.bottino.forEach(pila -> giocatore.getInventory().placeItemBackInInventory(pila, net.minecraft.util.Prediction.SERVER_ONLY)); // la nave e' sua, e anche il bottino
			this.bottino.clear();
			this.setRotta(null);
		} else if (level.isPositionEntityTicking(BlockPos.containing(this.rotta.ormeggio()))) {
			this.attracca(this.rotta.ormeggio(), this.rotta.yaw);
		}
	}

	/** Finito il giro: la nave e' di nuovo esattamente dov'era, torna fatta di blocchi e scendono tutti. */
	private void attracca(final Vec3 dove, final float yaw) {
		this.setRotta(null);
		this.setPos(dove);
		this.setYRot(yaw);
		if (!this.bottino.isEmpty() && this.level() instanceof ServerLevel level) {
			it.finello76.minecraft.addon.pirata.Tesoro.portaACasa(level, this);
		}
		net.minecraft.world.entity.Entity primo = this.getFirstPassenger();
		if (primo != null) {
			primo.stopRiding(); // scende chi e' al comando: scendono tutti e la nave ormeggia
		} else {
			this.parcheggia(null);
		}
	}

	// ================================================================ cannoni

	/** Spazio: BUM! sparano tutti i cannoni della nave, ognuno dalla sua parte. Senza cannoni suona la campana. */
	@Override
	protected void clacson(final ServerLevel level) {
		this.fuoco(level, false);
	}

	private void fuoco(final ServerLevel level, final boolean aSalve) {
		if (this.tickCount - this.ultimoSparo < 12) {
			return;
		}
		this.ultimoSparo = this.tickCount;
		int sparati = 0;
		for (Carrozzeria.Pezzo pezzo : this.getCarrozzeria().pezzi()) {
			if (!(pezzo.stato().getBlock() instanceof CannoneBlock) || sparati >= MAX_CANNONI) {
				continue;
			}
			Direction verso = pezzo.stato().getValue(PezzoNaveBlock.FACING);
			Vec3 direzione = this.ruota(verso.getStepX(), 0.0, verso.getStepZ(), this.getYRot());
			Vec3 bocca = this.position().add(this.ruota(pezzo.x() + verso.getStepX() * 0.6, pezzo.y() + CannoneBlock.ALTEZZA_BOCCA,
				pezzo.z() + verso.getStepZ() * 0.6, this.getYRot()));
			if (aSalve) {
				CannoneBlock.salva(level, bocca);
			} else {
				CannoneBlock.spara(level, bocca, direzione, this.getControllingPassenger());
			}
			sparati++;
		}
		if (sparati == 0) {
			Vec3 timone = this.position().add(this.ruota(this.posti().getFirst().x(), this.posti().getFirst().y() + 1.0, this.posti().getFirst().z() + 1.0, this.getYRot()));
			level.playSound(null, timone.x, timone.y, timone.z, SoundEvents.BELL_BLOCK, SoundSource.NEUTRAL, 1.2F, 1.0F);
			level.sendParticles(ParticleTypes.NOTE, timone.x, timone.y + 0.6, timone.z, 1, 0.0, 0.0, 0.0, 0.0);
		}
	}

	@Override
	public void tick() {
		super.tick();
		// spruzzi d'acqua lungo i fianchi quando la nave va
		this.aggiorna();
		if (this.level().isClientSide() && !this.fondo.isEmpty()
			&& Math.max(this.getDeltaMovement().horizontalDistanceSqr(), Mth.square(this.getX() - this.xo) + Mth.square(this.getZ() - this.zo)) > 0.005) {
			for (int i = 0; i < 3; i++) {
				float[] p = this.fondo.get(this.random.nextInt(this.fondo.size()));
				float fuori = p[0] >= 0 ? 0.6F : -0.6F;
				Vec3 dove = this.position().add(this.ruota(p[0] + fuori, 0.9, p[1], this.getYRot()));
				if (this.volante && !this.level().getFluidState(BlockPos.containing(dove.x, this.getY() + 0.5, dove.z)).is(FluidTags.WATER)) {
					// il galeone volante lascia dietro di se' sbuffi di nuvola, sotto la chiglia
					Vec3 sotto = this.position().add(this.ruota(p[0], -0.2, p[1], this.getYRot()));
					this.level().addParticle(ParticleTypes.CLOUD, sotto.x, sotto.y, sotto.z, 0.0, -0.02, 0.0);
				} else {
					this.level().addParticle(ParticleTypes.SPLASH, dove.x, dove.y, dove.z, 0.0, 0.1, 0.0);
				}
			}
		}
	}

	/** Per il disegno: un leggero dondolio sulle onde (gradi di rollio e altezza). */
	public float rollio(final float partialTicks) {
		float t = this.tickCount + partialTicks;
		return Mth.sin(t * 0.07F) * 1.5F;
	}

	public float beccheggio(final float partialTicks) {
		float t = this.tickCount + partialTicks;
		return Mth.sin(t * 0.05F + 1.0F) * 0.7F;
	}

	public float onda(final float partialTicks) {
		float t = this.tickCount + partialTicks;
		return Mth.sin(t * 0.09F) * 0.04F;
	}
}
