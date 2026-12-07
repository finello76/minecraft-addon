package it.finello76.minecraft.addon.arredamento;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * Cosa alta 3 blocchi (il pacco di Natale, l'albero): PARTE 0 = in basso, 2 = in alto. Si piazza con un clic se sopra c'e'
 * posto, e se ne sparisce un pezzo spariscono anche gli altri. Il bottino esce solo dalla parte 0.
 */
public class TriploBlock extends Block {
	public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
	public static final IntegerProperty PARTE = IntegerProperty.create("parte", 0, 2);

	private final VoxelShape[] forme;

	public TriploBlock(BlockBehaviour.Properties properties, VoxelShape... forme) {
		super(properties);
		this.forme = forme.length == 3 ? forme : new VoxelShape[] { Shapes.block(), Shapes.block(), Shapes.block() };
		registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH).setValue(PARTE, 0));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, PARTE);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return forme[state.getValue(PARTE)];
	}

	public static BlockPos basso(BlockState state, BlockPos pos) {
		return pos.below(state.getValue(PARTE));
	}

	@Override
	public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
		BlockPos pos = context.getClickedPos();
		Level level = context.getLevel();
		if (pos.getY() + 2 > level.getMaxY()
			|| !level.getBlockState(pos.above()).canBeReplaced(context) || !level.getBlockState(pos.above(2)).canBeReplaced(context)) {
			return null;
		}
		return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
	}

	@Override
	public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity by, ItemStack itemStack) {
		level.setBlockAndUpdate(pos.above(), state.setValue(PARTE, 1));
		level.setBlockAndUpdate(pos.above(2), state.setValue(PARTE, 2));
	}

	/** Mette in piedi tutti e 3 i pezzi a partire da {@code basso} (se c'e' posto). */
	public static boolean costruisci(Level level, BlockPos basso, BlockState stato) {
		for (int i = 0; i < 3; i++) {
			if (!level.getBlockState(basso.above(i)).canBeReplaced()) {
				return false;
			}
		}
		for (int i = 0; i < 3; i++) {
			level.setBlock(basso.above(i), stato.setValue(PARTE, i), Block.UPDATE_ALL);
		}
		return true;
	}

	@Override
	protected BlockState updateShape(
		BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
		Direction directionToNeighbour, BlockPos neighbourPos, BlockState neighbourState, RandomSource random
	) {
		int parte = state.getValue(PARTE);
		if (directionToNeighbour == Direction.UP && parte < 2 || directionToNeighbour == Direction.DOWN && parte > 0) {
			int attesa = parte + (directionToNeighbour == Direction.UP ? 1 : -1);
			if (!neighbourState.is(this) || neighbourState.getValue(PARTE) != attesa) {
				return Blocks.AIR.defaultBlockState();
			}
		}
		return super.updateShape(state, level, ticks, pos, directionToNeighbour, neighbourPos, neighbourState, random);
	}

	@Override
	protected BlockState rotate(BlockState state, Rotation rotation) {
		return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
	}

	@Override
	protected BlockState mirror(BlockState state, Mirror mirror) {
		return state.rotate(mirror.getRotation(state.getValue(FACING)));
	}
}
