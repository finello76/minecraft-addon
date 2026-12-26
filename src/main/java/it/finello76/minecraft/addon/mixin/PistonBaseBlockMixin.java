package it.finello76.minecraft.addon.mixin;

import it.finello76.minecraft.addon.block.LongPistonBlock;
import it.finello76.minecraft.addon.block.SuperPistonBaseBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Un super pistone esteso (come un pistone vanilla esteso) non puo' essere spostato. */
@Mixin(PistonBaseBlock.class)
public abstract class PistonBaseBlockMixin {
	@Inject(method = "isPushable", at = @At("HEAD"), cancellable = true)
	private static void superpistoni$extendedSuperPistonIsImmovable(
		BlockState state, Level level, BlockPos pos, Direction direction, boolean allowDestroyable, Direction connectionDirection,
		CallbackInfoReturnable<Boolean> cir
	) {
		if ((state.getBlock() instanceof SuperPistonBaseBlock || state.getBlock() instanceof LongPistonBlock) && state.getValue(SuperPistonBaseBlock.EXTENDED)) {
			cir.setReturnValue(false);
		}
	}
}
