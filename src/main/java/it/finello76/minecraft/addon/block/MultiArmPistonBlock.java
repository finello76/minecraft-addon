package it.finello76.minecraft.addon.block;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/**
 * Pistone appiccicoso con piu' lati che spingono (solo orizzontale).
 * Come il pistone vanilla, quando lo piazzi il lato "avanti" guarda verso di te;
 * "sinistra" e "destra" sono la tua sinistra e la tua destra mentre lo piazzi.
 */
public class MultiArmPistonBlock extends SuperPistonBaseBlock {
	public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;

	public enum Arm {
		FRONT,
		LEFT,
		RIGHT;

		Direction toWorld(Direction facing) {
			return switch (this) {
				case FRONT -> facing;
				case LEFT -> facing.getClockWise();
				case RIGHT -> facing.getCounterClockWise();
			};
		}
	}

	private final Arm[] arms;

	public MultiArmPistonBlock(BlockBehaviour.Properties properties, Arm... arms) {
		super(properties, false);
		this.arms = arms;
		this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(EXTENDED, false));
		this.buildShapes();
	}

	@Override
	public Direction getFacing(BlockState state) {
		return state.getValue(FACING);
	}

	@Override
	public List<Direction> getArmDirections(BlockState state) {
		Direction facing = state.getValue(FACING);
		List<Direction> list = new ArrayList<>(this.arms.length);
		for (Arm arm : this.arms) {
			list.add(arm.toWorld(facing));
		}
		return list;
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite()).setValue(EXTENDED, false);
	}

	@Override
	protected BlockState rotate(BlockState state, Rotation rotation) {
		return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
	}

	@Override
	protected BlockState mirror(BlockState state, Mirror mirror) {
		return state.rotate(mirror.getRotation(state.getValue(FACING)));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, EXTENDED);
	}
}
