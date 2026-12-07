package it.finello76.minecraft.addon.nave;

import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Albero della nave: un palo di legno largo 6 pixel. In piedi e' l'albero maestro; piazzato cliccando sul fianco di un
 * blocco si mette coricato e diventa il pennone (il palo orizzontale che regge le vele) o il bompresso a prua.
 */
public class AlberoBlock extends RotatedPillarBlock {
	private static final Map<Direction.Axis, VoxelShape> FORME = Map.of(
		Direction.Axis.X, Block.box(0, 5, 5, 16, 11, 11),
		Direction.Axis.Y, Block.box(5, 0, 5, 11, 16, 11),
		Direction.Axis.Z, Block.box(5, 5, 0, 11, 11, 16));

	public AlberoBlock(final BlockBehaviour.Properties properties) {
		super(properties);
	}

	@Override
	protected VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext context) {
		return FORME.get(state.getValue(AXIS));
	}
}
