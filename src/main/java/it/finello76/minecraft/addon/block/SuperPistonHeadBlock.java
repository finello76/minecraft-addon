package it.finello76.minecraft.addon.block;

import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.piston.MovingPistonBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.level.redstone.ExperimentalRedstoneUtils;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/** Testa (braccio esteso) dei super pistoni. Copia di {@code PistonHeadBlock} che riconosce le basi del mod. */
public class SuperPistonHeadBlock extends DirectionalBlock {
	public static final BooleanProperty SHORT = BlockStateProperties.SHORT;
	/** Solo estetica: la testa del pistone delicato ha il legno azzurro. */
	public static final BooleanProperty GENTLE = BooleanProperty.create("delicata");

	private static final VoxelShape SHAPE_PLATFORM = Block.boxZ(16.0, 0.0, 4.0);
	private static final Map<Direction, VoxelShape> SHAPES_SHORT = Shapes.rotateAll(Shapes.or(SHAPE_PLATFORM, Block.boxZ(4.0, 4.0, 16.0)));
	private static final Map<Direction, VoxelShape> SHAPES = Shapes.rotateAll(Shapes.or(SHAPE_PLATFORM, Block.boxZ(4.0, 4.0, 20.0)));

	public SuperPistonHeadBlock(BlockBehaviour.Properties properties) {
		super(properties);
		this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(SHORT, false).setValue(GENTLE, false));
	}

	@Override
	protected boolean useShapeForLightOcclusion(BlockState state) {
		return true;
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return (state.getValue(SHORT) ? SHAPES_SHORT : SHAPES).get(state.getValue(FACING));
	}

	private static boolean isFittingBase(BlockState head, BlockState base) {
		return base.getBlock() instanceof SuperPistonBaseBlock pistonBase
			&& base.getValue(SuperPistonBaseBlock.EXTENDED)
			&& pistonBase.getArmDirections(base).contains(head.getValue(FACING));
	}

	@Override
	public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
		if (!level.isClientSide() && player.preventsBlockDrops()) {
			BlockPos basePos = pos.relative(state.getValue(FACING).getOpposite());
			if (isFittingBase(state, level.getBlockState(basePos))) {
				level.destroyBlock(basePos, false);
			}
		}
		return super.playerWillDestroy(level, pos, state, player);
	}

	@Override
	protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
		// Se rompi una testa si rompe anche il pistone (e lascia cadere l'oggetto), come in vanilla.
		BlockPos basePos = pos.relative(state.getValue(FACING).getOpposite());
		if (isFittingBase(state, level.getBlockState(basePos))) {
			level.destroyBlock(basePos, true);
		}
	}

	@Override
	protected BlockState updateShape(
		BlockState state,
		LevelReader level,
		ScheduledTickAccess ticks,
		BlockPos pos,
		Direction directionToNeighbour,
		BlockPos neighbourPos,
		BlockState neighbourState,
		RandomSource random
	) {
		if (directionToNeighbour.getOpposite() == state.getValue(FACING)) {
			if (!state.canSurvive(level, pos)) {
				return Blocks.AIR.defaultBlockState();
			}
			if (state.getValue(SHORT) && isFittingBase(state, neighbourState)) {
				return state.setValue(SHORT, false);
			}
		}
		return super.updateShape(state, level, ticks, pos, directionToNeighbour, neighbourPos, neighbourState, random);
	}

	@Override
	protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
		BlockState base = level.getBlockState(pos.relative(state.getValue(FACING).getOpposite()));
		return isFittingBase(state, base) || base.is(Blocks.MOVING_PISTON) && base.getValue(MovingPistonBlock.FACING) == state.getValue(FACING);
	}

	@Override
	protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, @Nullable Orientation orientation, boolean movedByPiston) {
		if (state.canSurvive(level, pos)) {
			level.neighborChanged(
				pos.relative(state.getValue(FACING).getOpposite()), block, ExperimentalRedstoneUtils.withFront(orientation, state.getValue(FACING).getOpposite())
			);
		}
	}

	@Override
	protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
		BlockState base = level.getBlockState(pos.relative(state.getValue(FACING).getOpposite()));
		return base.getBlock() instanceof SuperPistonBaseBlock ? new ItemStack(base.getBlock()) : ItemStack.EMPTY;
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
		builder.add(FACING, SHORT, GENTLE);
	}

	@Override
	protected boolean isPathfindable(BlockState state, PathComputationType type) {
		return false;
	}
}
