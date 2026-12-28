package it.finello76.minecraft.addon.mare;

import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Il tronco della palma, sottile e ad anelli; sul fianco di un blocco si mette coricato. */
public class TroncoDiPalmaBlock extends RotatedPillarBlock implements Palma.Pezzo {
	private static final Map<Direction.Axis, VoxelShape> FORME = Map.of(
		Direction.Axis.X, Block.box(0, 3, 3, 16, 13, 13),
		Direction.Axis.Y, Block.box(3, 0, 3, 13, 16, 13),
		Direction.Axis.Z, Block.box(3, 3, 0, 13, 13, 16));

	public TroncoDiPalmaBlock(final BlockBehaviour.Properties properties) {
		super(properties);
	}

	@Override
	protected VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext context) {
		return FORME.get(state.getValue(AXIS));
	}

	@Override
	protected InteractionResult useItemOn(final ItemStack stack, final BlockState state, final Level level, final BlockPos pos, final Player player,
		final InteractionHand hand, final BlockHitResult hit) {
		return Palma.conOggetto(stack, hand);
	}

	@Override
	protected InteractionResult useWithoutItem(final BlockState state, final Level level, final BlockPos pos, final Player player, final BlockHitResult hit) {
		return Palma.tocca(level, pos, player);
	}

	@Override
	protected void attack(final BlockState state, final Level level, final BlockPos pos, final Player player) {
		Palma.tocca(level, pos, player);
	}
}
