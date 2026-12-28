package it.finello76.minecraft.addon.girevole;

import it.finello76.minecraft.addon.girevole.Struttura.Sede;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.DismountHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * Un posto invisibile che gira con la ruota: su un sedile (ci si sale con un clic anche mentre gira) o dove qualcuno era in
 * piedi quando la ruota e' partita. La posizione la ricava dall'angolo del pistone, sia nel server sia nel client.
 */
public class PostoGirevole extends Entity {
	private static final EntityDataAccessor<BlockPos> PISTONE = SynchedEntityData.defineId(PostoGirevole.class, EntityDataSerializers.BLOCK_POS);
	private static final EntityDataAccessor<Integer> INDICE = SynchedEntityData.defineId(PostoGirevole.class, EntityDataSerializers.INT);

	/** Di quanto e' girato in questo tick (solo con l'asse verticale): chi e' seduto gira la testa insieme al sedile. */
	private float girata;

	public PostoGirevole(final EntityType<? extends PostoGirevole> type, final Level level) {
		super(type, level);
		this.noPhysics = true;
		this.setNoGravity(true);
	}

	void assegna(final BlockPos pistone, final int indice) {
		this.entityData.set(PISTONE, pistone);
		this.entityData.set(INDICE, indice);
	}

	int indice() {
		return this.entityData.get(INDICE);
	}

	@Override
	protected void defineSynchedData(final SynchedEntityData.Builder builder) {
		builder.define(PISTONE, BlockPos.ZERO);
		builder.define(INDICE, 0);
	}

	void vaiAlPosto(final PistoneGirevoleBlockEntity pistone, final double gradi) {
		Struttura struttura = pistone.struttura();
		if (this.indice() >= struttura.sedi().size()) {
			return;
		}
		Sede sede = struttura.sedi().get(this.indice());
		Direction fronte = pistone.fronte();
		this.setPos(Vec3.atCenterOf(pistone.getBlockPos()).add(struttura.posizione(sede.punto(), sede.gruppo(), fronte, gradi)));
		this.setYRot(sede.yaw() - (float) gradi * fronte.getStepY());
	}

	@Override
	public void tick() {
		super.tick();
		BlockPos pos = this.entityData.get(PISTONE);
		if (!this.level().isLoaded(pos)) {
			return;
		}
		if (!(this.level().getBlockEntity(pos) instanceof PistoneGirevoleBlockEntity pistone) || !pistone.gira()) {
			if (!this.level().isClientSide()) {
				this.discard();
			}
			return;
		}
		if (!this.level().isClientSide() && (!pistone.registra(this) || !this.isVehicle() && !this.libero(pistone))) {
			this.discard();
			return;
		}
		float prima = this.getYRot();
		this.vaiAlPosto(pistone, pistone.gradiProssimi());
		this.girata = Mth.wrapDegrees(this.getYRot() - prima);
	}

	private boolean libero(final PistoneGirevoleBlockEntity pistone) {
		return this.indice() < pistone.struttura().sedi().size() && pistone.struttura().sedi().get(this.indice()).libero();
	}

	// ---------------------------------------------------------------- salire e scendere

	@Override
	public boolean isPickable() {
		return !this.isRemoved() && !this.isVehicle();
	}

	@Override
	public InteractionResult interact(final Player player, final InteractionHand hand, final Vec3 location) {
		if (player.isSecondaryUseActive() || player.isPassenger() || this.isVehicle()) {
			return InteractionResult.PASS;
		}
		if (!this.level().isClientSide()) {
			if (!player.startRiding(this, true, true)) {
				return InteractionResult.PASS;
			}
			player.setYRot(this.getYRot());
			player.setYHeadRot(this.getYRot());
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	protected Vec3 getPassengerAttachmentPoint(final Entity passenger, final EntityDimensions dimensions, final float scale) {
		return Vec3.ZERO;
	}

	@Override
	protected void positionRider(final Entity passenger, final Entity.MoveFunction moveFunction) {
		super.positionRider(passenger, moveFunction);
		if (this.girata != 0.0F && (!(passenger instanceof Player) || passenger.isLocalInstanceAuthoritative())) {
			passenger.setYRot(passenger.getYRot() + this.girata);
			passenger.setYHeadRot(passenger.getYHeadRot() + this.girata);
		}
		this.girata = 0.0F;
	}

	/** Scende vicino a dov'e', se c'e' un posto dove mettere i piedi; altrimenti in aria (ma cade piano). */
	@Override
	public Vec3 getDismountLocationForPassenger(final LivingEntity passenger) {
		BlockPos qui = this.blockPosition();
		for (int giu = 0; giu <= 2; giu++) {
			for (Direction verso : new Direction[] {Direction.DOWN, Direction.SOUTH, Direction.NORTH, Direction.EAST, Direction.WEST}) {
				BlockPos pos = verso == Direction.DOWN ? qui.below(giu) : qui.relative(verso).below(giu);
				Vec3 trovato = DismountHelper.findSafeDismountLocation(passenger.getType(), this.level(), pos, true);
				if (trovato != null) {
					return trovato;
				}
			}
		}
		return this.position();
	}

	@Override
	protected void removePassenger(final Entity passenger) {
		super.removePassenger(passenger);
		if (!this.level().isClientSide() && !this.isRemoved() && passenger instanceof LivingEntity chi && chi.isAlive()
			&& this.level().getBlockEntity(this.entityData.get(PISTONE)) instanceof PistoneGirevoleBlockEntity pistone && pistone.gira()) {
			chi.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 200, 0, false, false, true));
		}
	}

	// ---------------------------------------------------------------- varie

	@Override
	public boolean hurtServer(final ServerLevel level, final DamageSource source, final float damage) {
		return false;
	}

	@Override
	protected void readAdditionalSaveData(final ValueInput input) {
		this.assegna(input.read("Pistone", BlockPos.CODEC).orElse(BlockPos.ZERO), input.getIntOr("Indice", 0));
	}

	@Override
	protected void addAdditionalSaveData(final ValueOutput output) {
		output.store("Pistone", BlockPos.CODEC, this.entityData.get(PISTONE));
		output.putInt("Indice", this.indice());
	}
}
