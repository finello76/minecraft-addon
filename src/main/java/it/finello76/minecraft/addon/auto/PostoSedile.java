package it.finello76.minecraft.addon.auto;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.DismountHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Il "posto a sedere" invisibile su un sedile della macchina parcheggiata: il giocatore ci sale come su una barca.
 * Quando si alza (accovacciati), o il sedile sparisce (la macchina parte e lo porta con se'), si cancella da solo.
 */
public class PostoSedile extends Entity {
	public PostoSedile(final EntityType<? extends PostoSedile> type, final Level level) {
		super(type, level);
		this.noPhysics = true;
		this.setNoGravity(true);
	}

	/** Fa sedere il giocatore sul sedile in {@code pos}, girato verso {@code verso}. */
	public static InteractionResult siedi(final Level level, final BlockPos pos, final Player player, final Direction verso) {
		if (level.isClientSide()) {
			return InteractionResult.SUCCESS;
		}
		if (player.isPassenger() || !level.getEntitiesOfClass(PostoSedile.class, new AABB(pos)).isEmpty()) {
			return InteractionResult.CONSUME; // sei gia' seduto, oppure il posto e' occupato
		}
		PostoSedile posto = new PostoSedile(ModAuto.POSTO_SEDILE, level);
		posto.setPos(pos.getX() + 0.5, pos.getY() + SedileBlock.ALTEZZA, pos.getZ() + 0.5);
		posto.setYRot(verso.toYRot());
		level.addFreshEntity(posto);
		if (player.startRiding(posto, true, true)) {
			player.setYRot(verso.toYRot());
			player.setYHeadRot(verso.toYRot());
		} else {
			posto.discard();
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public void tick() {
		super.tick();
		if (!this.level().isClientSide() && (!this.isVehicle() || !(this.level().getBlockState(this.blockPosition()).getBlock() instanceof SedileBlock))) {
			this.discard();
		}
	}

	@Override
	protected Vec3 getPassengerAttachmentPoint(final Entity passenger, final EntityDimensions dimensions, final float scale) {
		return Vec3.ZERO;
	}

	@Override
	public Vec3 getDismountLocationForPassenger(final LivingEntity passenger) {
		// ci si alza davanti al sedile, oppure di lato, oppure dietro, oppure in piedi sopra
		BlockPos pos = this.blockPosition();
		Direction davanti = Direction.fromYRot(this.getYRot());
		for (Direction d : new Direction[] {davanti, davanti.getClockWise(), davanti.getCounterClockWise(), davanti.getOpposite()}) {
			Vec3 posto = DismountHelper.findSafeDismountLocation(passenger.getType(), this.level(), pos.relative(d), true);
			if (posto != null) {
				return posto;
			}
		}
		return new Vec3(this.getX(), pos.getY() + SedileBlock.ALTEZZA, this.getZ());
	}

	@Override
	protected void defineSynchedData(final SynchedEntityData.Builder builder) {
	}

	@Override
	public boolean hurtServer(final ServerLevel level, final DamageSource source, final float damage) {
		return false;
	}

	@Override
	protected void readAdditionalSaveData(final ValueInput input) {
	}

	@Override
	protected void addAdditionalSaveData(final ValueOutput output) {
	}
}
