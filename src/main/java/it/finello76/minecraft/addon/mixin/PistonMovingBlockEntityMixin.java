package it.finello76.minecraft.addon.mixin;

import it.finello76.minecraft.addon.piston.Elevator;
import it.finello76.minecraft.addon.piston.ElevatorMovingBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.piston.PistonMovingBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** I blocchi spostati dall'ascensore, quando scendono, trascinano giu' anche chi ci sta sopra. */
@Mixin(PistonMovingBlockEntity.class)
public abstract class PistonMovingBlockEntityMixin implements ElevatorMovingBlock {
	@Shadow
	private float progress;

	@Shadow
	private float progressO;

	@Unique
	private boolean superpistoni$elevator;

	@Override
	public void superpistoni$setElevator(boolean elevator) {
		this.superpistoni$elevator = elevator;
	}

	@Override
	public boolean superpistoni$isElevator() {
		return this.superpistoni$elevator;
	}

	@Override
	public float superpistoni$lastStep() {
		return this.progress - this.progressO;
	}

	@Override
	public float superpistoni$progress() {
		return this.progress;
	}

	@Inject(method = "tick", at = @At("TAIL"))
	private static void superpistoni$carryRidersDown(Level level, BlockPos pos, BlockState state, PistonMovingBlockEntity entity, CallbackInfo ci) {
		ElevatorMovingBlock moving = (ElevatorMovingBlock) entity;
		if (moving.superpistoni$isElevator() && entity.getMovementDirection() == Direction.DOWN && moving.superpistoni$lastStep() > 0.0F) {
			Elevator.carryRidersDown(level, pos, entity.getMovedState(), moving.superpistoni$progress(), moving.superpistoni$lastStep());
		}
	}
}
