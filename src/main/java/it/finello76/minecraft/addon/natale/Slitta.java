package it.finello76.minecraft.addon.natale;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.Leashable;
import net.minecraft.world.entity.LinearInterpolationHandler;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * La slitta di Babbo Natale: due posti (davanti chi guida, dietro un passeggero) e dietro il cassone per i regali
 * (27 posti, si apre con sneak + click). Vola solo se ci sono renne attaccate col guinzaglio.
 * <ul>
 * <li>Guidata da Babbo Natale: la muove lui (sul server) nel giro dei regali.</li>
 * <li>Guidata da un giocatore: W avanti nella direzione in cui guardi (guardi in su = sali), S indietro, spazio = su,
 * la slitta gira verso dove guardi.</li>
 * <li>Senza nessuno che guida: scende piano piano a terra (o resta ferma in aria se Babbo Natale e' sceso dal camino).</li>
 * </ul>
 */
public class Slitta extends Entity {
	public static final int POSTI_REGALI = 27;
	private static final EntityDataAccessor<Integer> DATA_REGALI = SynchedEntityData.defineId(Slitta.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Boolean> DATA_ATTESA = SynchedEntityData.defineId(Slitta.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<Integer> DATA_SCOSSA = SynchedEntityData.defineId(Slitta.class, EntityDataSerializers.INT);
	/** Quanti colpi di fila servono per smontare la slitta (cosi' non si rompe per sbaglio). */
	public static final int COLPI_PER_ROMPERE = 3;

	/** Posto davanti (chi guida) e dietro (passeggero), in blocchi rispetto al centro, z = avanti. */
	public static final double ALTEZZA_SEDILE = 0.8;
	public static final double Z_GUIDA = 0.3;
	public static final double Z_PASSEGGERO = -0.5;

	private static final double VELOCITA_GIOCATORE = 0.55;
	/**
	 * Da ferma a terra spinge appena in giu': con velocita' 0 il gioco la crede sollevata un tick si' e uno no, e meta' degli
	 * elfi (quelli che guardano nel tick sbagliato) non le portava mai i giocattoli.
	 */
	private static final double A_TERRA = -0.04;

	private final SimpleContainer regali = new SimpleContainer(POSTI_REGALI) {
		@Override
		public void setChanged() {
			super.setChanged();
			Slitta.this.aggiornaRegali();
		}
	};

	/** Il comando di Babbo Natale (velocita' voluta), dato a ogni tick. */
	private Vec3 comando = Vec3.ZERO;
	private int tickSenzaRenne;
	private int colpi;
	private int tickUltimoColpo = -1000;

	private List<Renna> squadraCache = List.of();
	private long tickSquadra = Long.MIN_VALUE;

	public Slitta(final EntityType<? extends Slitta> type, final Level level) {
		super(type, level);
		this.blocksBuilding = true;
	}

	@Override
	protected void defineSynchedData(final SynchedEntityData.Builder builder) {
		builder.define(DATA_REGALI, 0);
		builder.define(DATA_ATTESA, false);
		builder.define(DATA_SCOSSA, 0);
	}

	// ================================================================ regali

	public SimpleContainer getRegali() {
		return this.regali;
	}

	/** Quanti posti del cassone hanno qualcosa (il client li disegna come pacchi). */
	public int quantiRegali() {
		return this.entityData.get(DATA_REGALI);
	}

	private void aggiornaRegali() {
		if (!this.level().isClientSide()) {
			int n = 0;
			for (ItemStack s : this.regali.getItems()) {
				if (!s.isEmpty()) {
					n++;
				}
			}
			this.entityData.set(DATA_REGALI, n);
		}
	}

	/** Toglie un regalo dal cassone (uno solo, anche se c'e' una pila): vuoto se non ce ne sono piu'. */
	public ItemStack prendiRegalo() {
		for (int i = 0; i < this.regali.getContainerSize(); i++) {
			ItemStack s = this.regali.getItem(i);
			if (!s.isEmpty()) {
				ItemStack uno = this.regali.removeItem(i, 1);
				this.regali.setChanged();
				return uno;
			}
		}
		return ItemStack.EMPTY;
	}

	public boolean haRegali() {
		return !this.regali.isEmpty();
	}

	// ================================================================ renne

	/**
	 * Le renne attaccate: prima quelle legate alla slitta, poi quelle legate a loro, e cosi' via (in ordine di numero
	 * dell'entita', uguale su server e client). Calcolato una volta per tick.
	 */
	public List<Renna> squadra() {
		long ora = this.level().getGameTime();
		if (ora != this.tickSquadra) {
			this.tickSquadra = ora;
			List<Renna> tutte = this.level().getEntitiesOfClass(Renna.class, this.getBoundingBox().inflate(48.0), r -> r.isAlive() && r.isLeashed());
			List<Renna> squadra = new ArrayList<>();
			List<Entity> capi = new ArrayList<>(List.of(this));
			for (int giro = 0; giro < 32 && !capi.isEmpty(); giro++) {
				List<Entity> prossimi = new ArrayList<>();
				for (Renna r : tutte) {
					if (!squadra.contains(r) && capi.contains(r.getLeashHolder()) && !r.isVehicle()) {
						prossimi.add(r);
					}
				}
				prossimi.sort(Comparator.comparingInt(Entity::getId));
				for (Entity e : prossimi) {
					squadra.add((Renna) e);
				}
				capi = prossimi;
			}
			this.squadraCache = squadra;
		}
		return this.squadraCache;
	}

	public boolean haRenne() {
		return !this.squadra().isEmpty();
	}

	/** Il posto della renna numero {@code i} (di {@code n}): a due a due davanti alla slitta. */
	public Vec3 postoRenna(final int i, final int n) {
		int fila = i / 2;
		boolean sola = i == n - 1 && n % 2 == 1;
		double lato = sola ? 0.0 : (i % 2 == 0 ? -0.8 : 0.8);
		double avanti = 2.6 + fila * 2.3;
		return this.position().add(locale(lato, 0.0, avanti, this.getYRot()));
	}

	/** Da coordinate della slitta (x = sinistra, z = avanti) a coordinate del mondo (senza la posizione). */
	public static Vec3 locale(final double x, final double y, final double z, final float yRot) {
		float r = yRot * Mth.DEG_TO_RAD;
		double sin = Mth.sin(r), cos = Mth.cos(r);
		return new Vec3(x * cos - z * sin, y, x * sin + z * cos);
	}

	// ================================================================ volo

	/** Babbo Natale dice dove andare (velocita' in blocchi per tick). */
	public void vola(final Vec3 velocita) {
		this.comando = velocita;
	}

	/** Babbo Natale e' sceso dal camino: la slitta lo aspetta ferma in aria (e chi e' seduto dietro non la guida). */
	public void setInAttesa(final boolean attesa) {
		this.entityData.set(DATA_ATTESA, attesa);
	}

	public boolean isInAttesa() {
		return this.entityData.get(DATA_ATTESA);
	}

	@Override
	public void tick() {
		super.tick();
		LivingEntity guida = this.getControllingPassenger();
		if (this.isLocalInstanceAuthoritative()) {
			if (guida instanceof BabboNatale) {
				// Babbo Natale vola dritto: e' magia, passa anche attraverso le foglie
				this.noPhysics = true;
				this.setDeltaMovement(this.comando);
				this.giraVerso(this.comando, 8.0F);
				this.move(MoverType.SELF, this.getDeltaMovement());
				this.comando = this.comando.scale(0.9);
			} else {
				this.noPhysics = false;
				if (guida instanceof Player giocatore && this.level().isClientSide()) {
					this.guidaGiocatore(giocatore);
				} else if (this.isInAttesa()) {
					this.setDeltaMovement(Vec3.ZERO);
				} else {
					this.senzaGuida();
				}
				this.move(MoverType.SELF, this.getDeltaMovement());
			}
		} else {
			this.setDeltaMovement(Vec3.ZERO);
		}

		if (this.level() instanceof ServerLevel server) {
			this.tickServer(server, guida);
		} else if (!this.onGround() && this.haRenne() && this.tickCount % 3 == 0) {
			// polvere di stelle dietro la slitta in volo
			Vec3 dietro = this.position().add(locale(this.random.nextFloat() - 0.5, 0.2, -1.3, this.getYRot()));
			this.level().addParticle(ParticleTypes.END_ROD, dietro.x, dietro.y, dietro.z, 0.0, -0.02, 0.0);
		}
	}

	private void giraVerso(final Vec3 direzione, final float max) {
		if (direzione.horizontalDistanceSqr() > 1.0E-4) {
			float voluto = (float) (Mth.atan2(direzione.z, direzione.x) * Mth.RAD_TO_DEG) - 90.0F;
			float delta = Mth.clamp(Mth.wrapDegrees(voluto - this.getYRot()), -max, max);
			this.setYRot(this.getYRot() + delta);
		}
	}

	/** Sul computer di chi guida: vola verso dove guarda. */
	private void guidaGiocatore(final Player giocatore) {
		boolean renne = this.haRenne();
		Vec3 v = this.getDeltaMovement();
		if (!renne) {
			// senza renne non si muove: cade e resta li'
			this.setDeltaMovement(v.x * 0.5, this.onGround() ? A_TERRA : Math.max(-1.0, v.y - 0.06), v.z * 0.5);
			return;
		}
		// la slitta si gira piano piano verso dove guarda il giocatore
		float delta = Mth.clamp(Mth.wrapDegrees(giocatore.getYRot() - this.getYRot()), -6.0F, 6.0F);
		this.setYRot(this.getYRot() + delta);

		Vec3 voluto = Vec3.ZERO;
		if (giocatore.zza > 0.1F) {
			voluto = giocatore.getLookAngle().scale(VELOCITA_GIOCATORE);
		} else if (giocatore.zza < -0.1F) {
			voluto = Vec3.directionFromRotation(0.0F, this.getYRot()).scale(-VELOCITA_GIOCATORE * 0.4);
		}
		if (giocatore.isJumping()) {
			voluto = new Vec3(voluto.x, 0.35, voluto.z);
		}
		// accelera e frena dolcemente
		this.setDeltaMovement(v.add(voluto.subtract(v).scale(0.12)));
	}

	private void senzaGuida() {
		Vec3 v = this.getDeltaMovement();
		if (this.onGround()) {
			this.setDeltaMovement(v.x * 0.5, A_TERRA, v.z * 0.5);
		} else if (this.haRenne()) {
			// le renne la portano giu' piano piano
			this.setDeltaMovement(v.x * 0.9, Math.max(-0.15, v.y - 0.02), v.z * 0.9);
		} else {
			this.setDeltaMovement(v.x * 0.98, Math.max(-2.0, v.y - 0.06), v.z * 0.98);
		}
	}

	private void tickServer(final ServerLevel level, final @Nullable LivingEntity guida) {
		if (this.getScossa() > 0) {
			this.entityData.set(DATA_SCOSSA, this.getScossa() - 1);
		}
		if (guida instanceof ServerPlayer giocatore) {
			if (!this.haRenne()) {
				if (this.tickSenzaRenne++ % 60 == 0) {
					giocatore.sendOverlayMessage(Component.translatable("natale.slitta.senza_renne"));
				}
			} else {
				if (this.tickSenzaRenne > 0 || this.tickCount % 400 == 1) {
					giocatore.sendOverlayMessage(Component.translatable("natale.slitta.comandi"));
				}
				this.tickSenzaRenne = 0;
			}
		}
		// i campanelli delle renne quando vola
		if (!this.onGround() && this.haRenne() && this.tickCount % 16 == 0) {
			level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.NEUTRAL, 0.35F,
				1.6F + this.random.nextFloat() * 0.3F);
		}
	}

	// ================================================================ passeggeri

	@Override
	public @Nullable LivingEntity getControllingPassenger() {
		for (Entity p : this.getPassengers()) {
			if (p instanceof BabboNatale b) {
				return b;
			}
		}
		if (this.isInAttesa()) {
			return null; // Babbo Natale e' giu' dal camino: si aspetta lui
		}
		return this.getFirstPassenger() instanceof Player player ? player : null;
	}

	@Override
	protected boolean canAddPassenger(final Entity passenger) {
		return this.getPassengers().size() < 2;
	}

	public boolean canAddPassengerPublic(final Entity passenger) {
		return this.canAddPassenger(passenger);
	}

	/** Davanti guida Babbo Natale (o il primo giocatore salito); dietro il passeggero. */
	public boolean postoDiGuida(final Entity passenger) {
		if (passenger instanceof BabboNatale) {
			return true;
		}
		for (Entity p : this.getPassengers()) {
			if (p instanceof BabboNatale) {
				return false;
			}
		}
		return !this.isInAttesa() && passenger == this.getFirstPassenger();
	}

	@Override
	protected Vec3 getPassengerAttachmentPoint(final Entity passenger, final EntityDimensions dimensions, final float scale) {
		return locale(0.0, ALTEZZA_SEDILE, this.postoDiGuida(passenger) ? Z_GUIDA : Z_PASSEGGERO, this.getYRot());
	}

	@Override
	protected void positionRider(final Entity passenger, final Entity.MoveFunction moveFunction) {
		super.positionRider(passenger, moveFunction);
		if (passenger instanceof LivingEntity vivo) {
			vivo.setYBodyRot(this.getYRot());
			if (!(passenger instanceof Player)) {
				vivo.setYRot(this.getYRot());
				vivo.setYHeadRot(this.getYRot());
			}
		}
	}

	@Override
	public InteractionResult interact(final Player player, final InteractionHand hand, final Vec3 location) {
		// renne al guinzaglio: con un click qualsiasi (anche senza Shift) si attaccano alla slitta
		if (attaccaRenne(this, player)) {
			return InteractionResult.SUCCESS;
		}
		if (player.isSecondaryUseActive()) {
			// Shift senza renne: si apre il cassone dei regali
			if (!this.level().isClientSide()) {
				player.openMenu(new SimpleMenuProvider((id, inv, p) -> ChestMenu.threeRows(id, inv, this.regali),
					Component.translatable("natale.slitta.regali")));
			}
			return InteractionResult.SUCCESS;
		}
		if (player.isPassenger() || !this.canAddPassenger(player)) {
			return InteractionResult.PASS;
		}
		if (!this.level().isClientSide()) {
			return player.startRiding(this) ? InteractionResult.SUCCESS : InteractionResult.PASS;
		}
		return InteractionResult.SUCCESS;
	}

	/**
	 * Le renne che {@code player} tiene al guinzaglio si legano a {@code capo} (la slitta o un'altra renna).
	 * @return true se ce n'era almeno una
	 */
	public static boolean attaccaRenne(final Entity capo, final Player player) {
		List<Leashable> alGuinzaglio = Leashable.leashableInArea(capo, l -> l != capo && l instanceof Renna && l.getLeashHolder() == player && !inCatena(capo, (Entity) l));
		if (alGuinzaglio.isEmpty()) {
			return false;
		}
		if (!capo.level().isClientSide()) {
			for (Leashable l : alGuinzaglio) {
				l.setLeashedTo(capo, true);
			}
			capo.playSound(SoundEvents.LEAD_TIED, 1.0F, 1.0F);
			capo.level().gameEvent(GameEvent.ENTITY_ACTION, capo.blockPosition(), GameEvent.Context.of(player));
		}
		return true;
	}

	/** {@code renna} e' gia' davanti a {@code capo} nella catena dei guinzagli? (cosi' non si fanno cerchi) */
	private static boolean inCatena(final Entity capo, final Entity renna) {
		Entity e = capo;
		for (int i = 0; i < 32 && e instanceof Leashable l; i++) {
			e = l.getLeashHolder();
			if (e == renna) {
				return true;
			}
		}
		return false;
	}

	/** Si clicca la slitta dappertutto: anche sulle sbarre, sui pattini e sui riccioli (che escono dalla scatola). */
	@Override
	public float getPickRadius() {
		return 0.65F;
	}

	// ================================================================ rompere, salvare

	/** Quanto traballa ancora dopo un colpo (10 = appena colpita, 0 = ferma). */
	public int getScossa() {
		return this.entityData.get(DATA_SCOSSA);
	}

	/** Clic sinistro con le renne al guinzaglio: si attaccano alla slitta invece di colpirla. */
	@Override
	public boolean skipAttackInteraction(final Entity source) {
		if (source instanceof Player player && attaccaRenne(this, player)) {
			return true;
		}
		return super.skipAttackInteraction(source);
	}

	@Override
	public boolean hurtServer(final ServerLevel level, final DamageSource source, final float damage) {
		if (this.isRemoved() || !(source.getEntity() instanceof Player player) || this.hasPassenger(player)) {
			return false;
		}
		// ci vogliono 3 colpi di fila: ai primi la slitta traballa e dice quanti ne mancano
		if (this.tickCount - this.tickUltimoColpo > 60) {
			this.colpi = 0;
		}
		this.colpi++;
		this.tickUltimoColpo = this.tickCount;
		if (this.colpi < COLPI_PER_ROMPERE) {
			this.entityData.set(DATA_SCOSSA, 10);
			this.playSound(SoundEvents.WOOD_HIT, 1.0F, 1.0F);
			if (player instanceof ServerPlayer sp) {
				sp.sendOverlayMessage(Component.translatable("natale.slitta.rompi", COLPI_PER_ROMPERE - this.colpi));
			}
			return true;
		}
		if (!player.getAbilities().instabuild) {
			this.spawnAtLocation(level, new ItemStack(ModNatale.SLITTA_ITEM));
		}
		for (ItemStack s : this.regali.removeAllItems()) {
			this.spawnAtLocation(level, s);
		}
		for (Leashable l : Leashable.leashableLeashedTo(this)) {
			l.dropLeash();
		}
		this.ejectPassengers();
		this.playSound(SoundEvents.WOOD_BREAK, 1.0F, 1.0F);
		this.discard();
		return true;
	}

	@Override
	public void remove(final Entity.RemovalReason reason) {
		if (!this.level().isClientSide() && reason.shouldDestroy()) {
			for (Leashable l : Leashable.leashableLeashedTo(this)) {
				l.dropLeash();
			}
		}
		super.remove(reason);
	}

	@Override
	protected void addAdditionalSaveData(final ValueOutput output) {
		ContainerHelper.saveAllItems(output, this.regali.getItems());
	}

	@Override
	protected void readAdditionalSaveData(final ValueInput input) {
		this.regali.clearContent();
		ContainerHelper.loadAllItems(input, this.regali.getItems());
		this.aggiornaRegali();
	}

	@Override
	public boolean isPickable() {
		return !this.isRemoved();
	}

	@Override
	public boolean canBeCollidedWith(final @Nullable Entity other) {
		return !(other instanceof Renna);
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

	@Override
	public ItemStack getPickResult() {
		return new ItemStack(ModNatale.SLITTA_ITEM);
	}
}
