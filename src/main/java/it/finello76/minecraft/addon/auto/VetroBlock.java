package it.finello76.minecraft.addon.auto;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Parabrezza (o lunotto): un vetro un po' inclinato con la cornice di gomma. La parte alta pende verso chi lo piazza
 * (FACING), quindi si mette stando dentro la macchina: davanti per il parabrezza, dietro per il lunotto. Piu' vetri
 * vicini diventano un vetro unico.
 */
public class VetroBlock extends PezzoUnibileBlock {
	public VetroBlock(final BlockBehaviour.Properties properties) {
		super(properties);
		this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(SINISTRA, false).setValue(DESTRA, false));
	}

	@Override
	protected Direction facingPiazzato(final BlockPlaceContext context) {
		return context.getHorizontalDirection().getOpposite();
	}

	@Override
	protected VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext context) {
		return scatola(state.getValue(FACING), 0, 0, 9, 16, 16, 16);
	}
}
