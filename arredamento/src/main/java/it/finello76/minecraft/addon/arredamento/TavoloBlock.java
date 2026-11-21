package it.finello76.minecraft.addon.arredamento;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Tavolo che si unisce ai tavoli vicini: le gambe restano solo negli angoli liberi, cosi' con tanti tavoli in fila (o in
 * quadrato) viene un tavolo lungo unico.
 */
public class TavoloBlock extends Block {
	public static final BooleanProperty NORTH = BlockStateProperties.NORTH;
	public static final BooleanProperty EAST = BlockStateProperties.EAST;
	public static final BooleanProperty SOUTH = BlockStateProperties.SOUTH;
	public static final BooleanProperty WEST = BlockStateProperties.WEST;

	private static final VoxelShape PIANO = Block.box(0, 14, 0, 16, 16, 16);
	private static final VoxelShape GAMBA_NO = Block.box(1, 0, 1, 3, 14, 3);
	private static final VoxelShape GAMBA_NE = Block.box(13, 0, 1, 15, 14, 3);
	private static final VoxelShape GAMBA_SO = Block.box(1, 0, 13, 3, 14, 15);
	private static final VoxelShape GAMBA_SE = Block.box(13, 0, 13, 15, 14, 15);
	/** Indice: n + 2e + 4s + 8o. */
	private static final VoxelShape[] FORME = new VoxelShape[16];

	static {
		for (int i = 0; i < 16; i++) {
			boolean n = (i & 1) != 0, e = (i & 2) != 0, s = (i & 4) != 0, o = (i & 8) != 0;
			VoxelShape f = PIANO;
			if (!n && !o) f = Shapes.or(f, GAMBA_NO);
			if (!n && !e) f = Shapes.or(f, GAMBA_NE);
			if (!s && !o) f = Shapes.or(f, GAMBA_SO);
			if (!s && !e) f = Shapes.or(f, GAMBA_SE);
			FORME[i] = f;
		}
	}

	public TavoloBlock(BlockBehaviour.Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(NORTH, false).setValue(EAST, false).setValue(SOUTH, false).setValue(WEST, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(NORTH, EAST, SOUTH, WEST);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		int i = (state.getValue(NORTH) ? 1 : 0) + (state.getValue(EAST) ? 2 : 0) + (state.getValue(SOUTH) ? 4 : 0) + (state.getValue(WEST) ? 8 : 0);
		return FORME[i];
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		BlockState s = defaultBlockState();
		for (Direction d : Direction.Plane.HORIZONTAL) {
			s = s.setValue(lato(d), context.getLevel().getBlockState(context.getClickedPos().relative(d)).getBlock() instanceof TavoloBlock);
		}
		return s;
	}

	@Override
	protected BlockState updateShape(
		BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
		Direction directionToNeighbour, BlockPos neighbourPos, BlockState neighbourState, RandomSource random
	) {
		if (directionToNeighbour.getAxis().isHorizontal()) {
			return state.setValue(lato(directionToNeighbour), neighbourState.getBlock() instanceof TavoloBlock);
		}
		return state;
	}

	private static BooleanProperty lato(Direction d) {
		return switch (d) {
			case NORTH -> NORTH;
			case EAST -> EAST;
			case SOUTH -> SOUTH;
			default -> WEST;
		};
	}
}
