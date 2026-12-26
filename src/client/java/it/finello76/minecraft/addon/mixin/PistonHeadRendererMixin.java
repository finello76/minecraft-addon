package it.finello76.minecraft.addon.mixin;

import it.finello76.minecraft.addon.block.LongPistonBlock;
import net.minecraft.client.renderer.blockentity.PistonHeadRenderer;
import net.minecraft.client.renderer.blockentity.state.PistonHeadRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.piston.PistonHeadBlock;
import net.minecraft.world.level.block.piston.PistonMovingBlockEntity;
import net.minecraft.world.level.block.state.properties.PistonType;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Quando il pistone lungo si richiude, Minecraft gli disegna la testa di legno: qui torna quella appiccicosa. */
@Mixin(PistonHeadRenderer.class)
public abstract class PistonHeadRendererMixin {
	@Inject(
		method = "extractRenderState(Lnet/minecraft/world/level/block/piston/PistonMovingBlockEntity;Lnet/minecraft/client/renderer/blockentity/state/PistonHeadRenderState;FLnet/minecraft/world/phys/Vec3;Lnet/minecraft/client/renderer/feature/ModelFeatureRenderer$CrumblingOverlay;)V",
		at = @At("TAIL")
	)
	private void superpistoni$stickyHead(
		PistonMovingBlockEntity blockEntity, PistonHeadRenderState state, float partialTicks, Vec3 camera,
		ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress, CallbackInfo ci
	) {
		if (state.block != null && state.block.blockState.is(Blocks.PISTON_HEAD) && blockEntity.getMovedState().getBlock() instanceof LongPistonBlock) {
			state.block.blockState = state.block.blockState.setValue(PistonHeadBlock.TYPE, PistonType.STICKY);
		}
	}
}
