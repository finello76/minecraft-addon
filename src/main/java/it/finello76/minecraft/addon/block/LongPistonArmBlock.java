package it.finello76.minecraft.addon.block;

import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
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
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.level.redstone.ExperimentalRedstoneUtils;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/** Un pezzo del braccio del {@link LongPistonBlock}: l'asta oppure, in fondo, la testa appiccicosa. */
public class LongPistonArmBlock extends DirectionalBlock {
	public enum Part implements StringRepresentable {
		/** Solo l'asta. */
		ARM("asta"),
		HEAD("testa"),
		/** Testa in movimento mentre esce: l'asta e' corta, dietro c'e' gia' il pezzo fermo. */
		HEAD_LEAVING("testa_esce"),
		/** Testa in movimento mentre rientra: l'asta e' lunga, perche' il pezzo dietro e' appena sparito. */
		HEAD_RETURNING("testa_rientra");

		private final String name;

		Part(String name) {
			this.name = name;
		}

		@Override
		public String getSerializedName() {
			return this.name;
		}
	}

	public static final EnumProperty<Part> PART = EnumProperty.create("pezzo", Part.class);

	private static final VoxelShape PLATFORM = Block.boxZ(16.0, 0.0, 4.0);
	private static final Map<Direction, VoxelShape> ARM_SHAPES = Shapes.rotateAll(Block.boxZ(4.0, 0.0, 20.0));
	private static final Map<Direction, VoxelShape> HEAD_SHAPES = Shapes.rotateAll(Shapes.or(PLATFORM, Block.boxZ(4.0, 4.0, 20.0)));
	private static final Map<Direction, VoxelShape> MOVING_HEAD_SHAPES = Shapes.rotateAll(Shapes.or(PLATFORM, Block.boxZ(4.0, 4.0, 16.0)));

	public LongPistonArmBlock(BlockBehaviour.Properties properties) {
		super(properties);
		this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(PART, Part.HEAD));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, PART);
	}

	/** true se {@code state} e' un pezzo di braccio che guarda verso {@code front}. */
	public static boolean isPart(BlockState state, Direction front) {
		return state.getBlock() instanceof LongPistonArmBlock && state.getValue(FACING) == front;
	}

	@Override
	protected boolean useShapeForLightOcclusion(BlockState state) {
		return true;
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return (switch (state.getValue(PART)) {
			case ARM -> ARM_SHAPES;
			case HEAD -> HEAD_SHAPES;
			default -> MOVING_HEAD_SHAPES;
		}).get(state.getValue(FACING));
	}

	// ---------------------------------------------------------------- il braccio sta insieme alla sua base

	/** Risale il braccio fino alla base; null se non c'e' piu'. */
	private static @Nullable BlockPos findBase(BlockGetter level, BlockPos pos, Direction front) {
		for (int i = 1; i <= LongPistonBlock.MAX_LENGTH; i++) {
			BlockPos behind = pos.relative(front.getOpposite(), i);
			BlockState state = level.getBlockState(behind);
			if (state.getBlock() instanceof LongPistonBlock) {
				return state.getValue(LongPistonBlock.FACING) == front && state.getValue(LongPistonBlock.OUT) >= i ? behind : null;
			}
			if (!isPart(state, front)) {
				return null;
			}
		}
		return null;
	}

	/** Dietro ci dev'essere la base aperta, un pezzo di asta oppure un pezzo ancora in movimento. */
	private static boolean isHeldBy(BlockState behind, Direction front) {
		return behind.getBlock() instanceof LongPistonBlock && behind.getValue(LongPistonBlock.EXTENDED) && behind.getValue(LongPistonBlock.FACING) == front
			|| isPart(behind, front) && behind.getValue(PART) == Part.ARM
			|| behind.is(Blocks.MOVING_PISTON) && behind.getValue(MovingPistonBlock.FACING) == front;
	}

	@Override
	protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
		Direction front = state.getValue(FACING);
		return isHeldBy(level.getBlockState(pos.relative(front.getOpposite())), front);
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
			if (!isHeldBy(neighbourState, state.getValue(FACING))) {
				return Blocks.AIR.defaultBlockState();
			}
			if (state.getValue(PART) != Part.ARM) {
				return state.setValue(PART, Part.HEAD); // arrivata: da "in movimento" a testa normale
			}
		}
		return super.updateShape(state, level, ticks, pos, directionToNeighbour, neighbourPos, neighbourState, random);
	}

	@Override
	public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
		if (!level.isClientSide() && player.preventsBlockDrops()) {
			BlockPos base = findBase(level, pos, state.getValue(FACING));
			if (base != null) {
				level.destroyBlock(base, false);
			}
		}
		return super.playerWillDestroy(level, pos, state, player);
	}

	@Override
	protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
		// Se rompi un pezzo qualsiasi si rompe tutto il pistone (e lascia cadere l'oggetto), come in vanilla.
		BlockPos base = movedByPiston ? null : findBase(level, pos, state.getValue(FACING));
		if (base != null) {
			level.destroyBlock(base, true);
		}
	}

	@Override
	protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, @Nullable Orientation orientation, boolean movedByPiston) {
		// passa la voce alla base: cosi' un braccio bloccato riparte appena la strada si libera
		if (state.canSurvive(level, pos)) {
			Direction back = state.getValue(FACING).getOpposite();
			level.neighborChanged(pos.relative(back), block, ExperimentalRedstoneUtils.withFront(orientation, back));
		}
	}

	@Override
	protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
		BlockPos base = findBase(level, pos, state.getValue(FACING));
		return base == null ? ItemStack.EMPTY : new ItemStack(level.getBlockState(base).getBlock());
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
	protected boolean isPathfindable(BlockState state, PathComputationType type) {
		return false;
	}
}
