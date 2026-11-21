package com.cubodeltempo.mixin;

import com.cubodeltempo.NeveOvunque;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Con la "neve ovunque" accesa, in ogni bioma dove puo' piovere invece nevica: fiocchi nel cielo (client) e neve che
 * si posa a terra (server). I deserti e le savane restano asciutti come sempre.
 */
@Mixin(Biome.class)
abstract class BiomeMixin {
	@Shadow
	public abstract boolean hasPrecipitation();

	@Inject(method = "getPrecipitationAt", at = @At("HEAD"), cancellable = true)
	private void cubodeltempo$neveOvunque(BlockPos pos, int seaLevel, CallbackInfoReturnable<Biome.Precipitation> cir) {
		if (NeveOvunque.attiva() && this.hasPrecipitation()) {
			cir.setReturnValue(Biome.Precipitation.SNOW);
		}
	}
}
