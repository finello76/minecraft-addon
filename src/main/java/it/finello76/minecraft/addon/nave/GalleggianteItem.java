package it.finello76.minecraft.addon.nave;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * I blocchi galleggianti si possono piazzare direttamente sull'acqua: cliccando sul mare il blocco prende il posto
 * dell'acqua della superficie e resta li' a galleggiare. Cosi' si comincia lo scafo della nave in mezzo al mare.
 * Cliccando su un blocco si piazza come un blocco normale.
 */
public class GalleggianteItem extends BlockItem {
	public GalleggianteItem(final Block block, final Properties properties) {
		super(block, properties);
	}

	@Override
	public InteractionResult use(final Level level, final Player player, final InteractionHand hand) {
		BlockHitResult hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.ANY);
		if (hit.getType() != HitResult.Type.BLOCK) {
			return InteractionResult.PASS;
		}
		BlockPos pos = hit.getBlockPos();
		if (!level.getFluidState(pos).is(FluidTags.WATER) || !level.getBlockState(pos).canBeReplaced()) {
			return InteractionResult.PASS;
		}
		// come se avessimo cliccato proprio sull'acqua: BlockPlaceContext allora piazza li' al posto dell'acqua
		BlockHitResult sullAcqua = new BlockHitResult(hit.getLocation(), hit.getDirection(), pos, false);
		return this.place(new BlockPlaceContext(player, hand, player.getItemInHand(hand), sullAcqua));
	}
}
