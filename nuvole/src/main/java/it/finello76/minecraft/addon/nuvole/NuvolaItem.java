package it.finello76.minecraft.addon.nuvole;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Le nuvole non hanno bisogno di appoggiarsi a niente: col clic destro nel vuoto la nuvola compare davanti a te,
 * a {@link #DISTANZA} blocchi dagli occhi, e resta sospesa in aria. Cliccando su un blocco si piazza come un blocco normale.
 */
public class NuvolaItem extends BlockItem {
	/** Quanto lontano dagli occhi compare la nuvola (in blocchi). */
	public static final double DISTANZA = 3.0;

	public NuvolaItem(final Block block, final Properties properties) {
		super(block, properties);
	}

	@Override
	public InteractionResult use(final Level level, final Player player, final InteractionHand hand) {
		BlockPos pos = davanti(player);
		if (!level.isInWorldBounds(pos) || !level.getBlockState(pos).canBeReplaced()) {
			return InteractionResult.PASS;
		}
		// come se avessimo cliccato proprio su quel punto d'aria: BlockPlaceContext allora piazza li' e non accanto
		BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
		return place(new BlockPlaceContext(player, hand, player.getItemInHand(hand), hit));
	}

	/** Il blocco d'aria davanti agli occhi del giocatore, nella direzione in cui guarda. */
	public static BlockPos davanti(final Player player) {
		return BlockPos.containing(player.getEyePosition().add(player.getViewVector(1.0F).scale(DISTANZA)));
	}
}
