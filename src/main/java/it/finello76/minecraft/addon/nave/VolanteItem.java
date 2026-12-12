package it.finello76.minecraft.addon.nave;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Il cubo volante si piazza dappertutto: sull'acqua come il cubo galleggiante, e anche nel vuoto: col clic destro in
 * aria compare davanti a te (a {@link #DISTANZA} blocchi dagli occhi) e resta sospeso, cosi' si comincia lo scafo del
 * galeone volante in mezzo al cielo. Cliccando su un blocco si piazza come un blocco normale.
 */
public class VolanteItem extends GalleggianteItem {
	/** Quanto lontano dagli occhi compare il cubo nel vuoto (in blocchi). */
	public static final double DISTANZA = 3.0;

	public VolanteItem(final Block block, final Properties properties) {
		super(block, properties);
	}

	@Override
	public InteractionResult use(final Level level, final Player player, final InteractionHand hand) {
		InteractionResult sullAcqua = super.use(level, player, hand);
		if (sullAcqua != InteractionResult.PASS) {
			return sullAcqua;
		}
		BlockPos pos = BlockPos.containing(player.getEyePosition().add(player.getViewVector(1.0F).scale(DISTANZA)));
		if (!level.isInWorldBounds(pos) || !level.getBlockState(pos).canBeReplaced()) {
			return InteractionResult.PASS;
		}
		// come se avessimo cliccato proprio su quel punto d'aria: BlockPlaceContext allora piazza li' e non accanto
		BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
		return this.place(new BlockPlaceContext(player, hand, player.getItemInHand(hand), hit));
	}
}
