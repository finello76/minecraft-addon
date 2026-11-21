package it.finello76.minecraft.addon.arredamento;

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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Il "posto a sedere" invisibile: un'entita' senza corpo piazzata sulla seduta di una sedia (o del water) su cui il
 * giocatore sale come su una barca. Quando il giocatore si alza (accovacciati) o il mobile sparisce, si cancella da sola.
 */
public class Seduta extends Entity {
	public Seduta(EntityType<? extends Seduta> type, Level level) {
		super(type, level);
		this.noPhysics = true;
		setNoGravity(true);
	}

	/** Fa sedere il giocatore sul mobile in {@code pos}, girato verso {@code verso}. */
	public static InteractionResult siedi(Level level, BlockPos pos, Player player, double altezza, Direction verso) {
		if (level.isClientSide()) {
			return InteractionResult.SUCCESS;
		}
		if (player.isPassenger() || !level.getEntitiesOfClass(Seduta.class, new AABB(pos)).isEmpty()) {
			// sei gia' seduto, oppure il posto e' occupato
			return InteractionResult.CONSUME;
		}
		Seduta seduta = new Seduta(Arredamento.SEDUTA, level);
		seduta.setPos(pos.getX() + 0.5, pos.getY() + altezza, pos.getZ() + 0.5);
		seduta.setYRot(verso.toYRot());
		level.addFreshEntity(seduta);
		if (player.startRiding(seduta, true, true)) {
			player.setYRot(verso.toYRot());
			player.setYHeadRot(verso.toYRot());
		} else {
			seduta.discard();
		}
		return InteractionResult.SUCCESS;
	}

	/** Vero se il giocatore e' seduto proprio sul mobile in {@code pos}. */
	public static boolean sedutoSu(Player player, BlockPos pos) {
		return player.getVehicle() instanceof Seduta s && s.blockPosition().equals(pos);
	}

	@Override
	public void tick() {
		super.tick();
		if (!level().isClientSide() && (!isVehicle() || !(level().getBlockState(blockPosition()).getBlock() instanceof Sedile))) {
			discard();
		}
	}

	@Override
	protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
		// il punto dove si appoggia il sedere e' proprio dove sta la seduta
		return Vec3.ZERO;
	}

	@Override
	public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
		// ci si alza davanti al mobile, oppure di lato, oppure dietro
		BlockPos pos = blockPosition();
		BlockState state = level().getBlockState(pos);
		Direction davanti = state.hasProperty(MobileBlock.FACING) ? state.getValue(MobileBlock.FACING) : passenger.getDirection();
		for (Direction d : new Direction[] { davanti, davanti.getClockWise(), davanti.getCounterClockWise(), davanti.getOpposite() }) {
			Vec3 posto = DismountHelper.findSafeDismountLocation(passenger.getType(), level(), pos.relative(d), true);
			if (posto != null) {
				return posto;
			}
		}
		return super.getDismountLocationForPassenger(passenger);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder entityData) {
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		return false;
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
	}
}
