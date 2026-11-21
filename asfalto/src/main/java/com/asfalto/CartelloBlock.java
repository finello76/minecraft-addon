package com.asfalto;

import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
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
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * Cartello stradale alto 2 blocchi: sotto il palo, sopra il palo con il cartello. FACING = dove guarda il disegno
 * (verso chi l'ha piazzato). I cartelli "girevoli" (curva, senso unico) col clic destro girano il disegno a sinistra/destra.
 */
public class CartelloBlock extends Block {
	public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
	public static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;
	public static final BooleanProperty SPECCHIO = BooleanProperty.create("specchio");

	private static final VoxelShape PALO = Block.box(7, 0, 7, 9, 16, 9);
	/** Parte alta con il cartello verso nord (z piccola), poi ruotata. */
	private static final Map<Direction, VoxelShape> ALTO = Shapes.rotateHorizontal(Shapes.or(Block.box(7, 0, 7, 9, 14, 9), Block.box(1, 2, 6, 15, 16, 7)));

	private final boolean girevole;

	public CartelloBlock(BlockBehaviour.Properties properties, boolean girevole) {
		super(properties);
		this.girevole = girevole;
		registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH).setValue(HALF, DoubleBlockHalf.LOWER).setValue(SPECCHIO, false));
	}

	public boolean girevole() {
		return girevole;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, HALF, SPECCHIO);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return state.getValue(HALF) == DoubleBlockHalf.LOWER ? PALO : ALTO.get(state.getValue(FACING));
	}

	@Override
	public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
		BlockPos pos = context.getClickedPos();
		Level level = context.getLevel();
		if (pos.getY() >= level.getMaxY() || !level.getBlockState(pos.above()).canBeReplaced(context)) {
			return null;
		}
		// il disegno guarda verso chi lo piazza
		return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
	}

	@Override
	public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity by, ItemStack itemStack) {
		level.setBlockAndUpdate(pos.above(), state.setValue(HALF, DoubleBlockHalf.UPPER));
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
		if (!girevole) {
			return InteractionResult.PASS;
		}
		if (!level.isClientSide()) {
			BlockPos basso = state.getValue(HALF) == DoubleBlockHalf.LOWER ? pos : pos.below();
			BlockState stato = level.getBlockState(basso);
			if (stato.is(this)) {
				// prima la meta' bassa: l'alta la segue da sola (updateShape)
				level.setBlockAndUpdate(basso, stato.cycle(SPECCHIO));
				level.playSound(null, pos, SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 0.6F, 1.4F);
			}
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	protected BlockState updateShape(
		BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
		Direction directionToNeighbour, BlockPos neighbourPos, BlockState neighbourState, RandomSource random
	) {
		DoubleBlockHalf half = state.getValue(HALF);
		if (directionToNeighbour.getAxis() == Direction.Axis.Y && (half == DoubleBlockHalf.LOWER) == (directionToNeighbour == Direction.UP)) {
			// l'altra meta': se sparisce, sparisce anche questa; se cambia (specchio), la copia
			return neighbourState.is(this) && neighbourState.getValue(HALF) != half
				? neighbourState.setValue(HALF, half)
				: Blocks.AIR.defaultBlockState();
		}
		return super.updateShape(state, level, ticks, pos, directionToNeighbour, neighbourPos, neighbourState, random);
	}

	@Override
	public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
		// in creativa, rompendo la meta' alta la bassa non deve lasciare l'oggetto (come le porte)
		if (!level.isClientSide() && player.preventsBlockDrops() && state.getValue(HALF) == DoubleBlockHalf.UPPER) {
			BlockPos sotto = pos.below();
			BlockState statoSotto = level.getBlockState(sotto);
			if (statoSotto.is(this) && statoSotto.getValue(HALF) == DoubleBlockHalf.LOWER) {
				level.setBlock(sotto, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
				level.levelEvent(player, 2001, sotto, Block.getId(statoSotto));
			}
		}
		return super.playerWillDestroy(level, pos, state, player);
	}

	@Override
	protected BlockState rotate(BlockState state, Rotation rotation) {
		return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
	}

	@Override
	protected BlockState mirror(BlockState state, Mirror mirror) {
		return mirror == Mirror.NONE ? state : state.rotate(mirror.getRotation(state.getValue(FACING))).cycle(SPECCHIO);
	}
}
