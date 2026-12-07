package it.finello76.minecraft.addon.mixin;

import it.finello76.minecraft.addon.auto.AutoParcheggiate;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Un blocco messo cliccando proprio su una macchina parcheggiata diventa un pezzo della macchina (vedi
 * {@link AutoParcheggiate}); un blocco messo li' vicino cliccando su altro (un muro del garage...) no.
 */
@Mixin(BlockItem.class)
public abstract class BlockItemMixin {
	@Inject(method = "place", at = @At("RETURN"))
	private void superpistoni$pezzoDellaMacchina(final BlockPlaceContext context, final CallbackInfoReturnable<InteractionResult> cir) {
		if (cir.getReturnValue() == InteractionResult.SUCCESS && context.getLevel() instanceof ServerLevel level
			&& context.getPlayer() != null && !context.replacingClickedOnBlock()) {
			BlockPos pos = context.getClickedPos();
			AutoParcheggiate.di(level).bloccoMesso(pos, pos.relative(context.getClickedFace().getOpposite()));
		}
	}
}
