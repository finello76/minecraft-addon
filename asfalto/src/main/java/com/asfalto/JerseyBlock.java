package com.asfalto;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Jersey (spartitraffico): largo in basso e stretto in alto. Come l'asfalto con la riga, si allunga nella direzione in
 * cui guardi quando lo piazzi, cosi' tanti jersey in fila fanno un muretto continuo.
 */
public class JerseyBlock extends AsfaltoRigaBlock {
	/** Profilo per il jersey lungo z (da nord a sud); per x si scambiano le coordinate. Alto 13/16 come quello vero (80 cm). */
	private static final VoxelShape LUNGO_Z = profilo(false);
	private static final VoxelShape LUNGO_X = profilo(true);

	public JerseyBlock(BlockBehaviour.Properties properties) {
		super(properties);
	}

	private static VoxelShape profilo(boolean lungoX) {
		double[][] gradini = { { 1, 0, 2 }, { 3, 2, 5 }, { 4.5, 5, 8 }, { 5.5, 8, 13 } }; // { margine, y da, y a }
		VoxelShape forma = Shapes.empty();
		for (double[] g : gradini) {
			forma = Shapes.or(forma, lungoX
				? Block.box(0, g[1], g[0], 16, g[2], 16 - g[0])
				: Block.box(g[0], g[1], 0, 16 - g[0], g[2], 16));
		}
		return forma;
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return state.getValue(AXIS) == Direction.Axis.X ? LUNGO_X : LUNGO_Z;
	}
}
