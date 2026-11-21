package com.cubodeltempo.mixin;

import com.cubodeltempo.MeteoGlobale;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** La neve caduta nei biomi caldi si scioglie al sole quando smette di nevicare (vedi MeteoGlobale.forseSciogliNeve). */
@Mixin(SnowLayerBlock.class)
abstract class SnowLayerBlockMixin {
	@Inject(method = "randomTick", at = @At("TAIL"))
	private void cubodeltempo$sciogliAlSole(BlockState state, ServerLevel level, BlockPos pos, RandomSource random, CallbackInfo ci) {
		MeteoGlobale.forseSciogliNeve(level, pos);
	}
}
