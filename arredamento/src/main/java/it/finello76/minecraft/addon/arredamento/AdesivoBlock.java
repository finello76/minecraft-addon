package it.finello76.minecraft.addon.arredamento;

import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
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
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * Adesivo: un foglietto sottilissimo che si attacca su qualunque faccia di qualunque blocco (muri, pavimento, soffitto,
 * mobili, vetro...). FACING = da che parte guarda il disegno; il blocco a cui e' attaccato sta dietro. Se togli quel
 * blocco l'adesivo si stacca e cade.
 */
public class AdesivoBlock extends Block {
	public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;
	private static final Map<Direction, VoxelShape> FORME = new EnumMap<>(Direction.class);

	static {
		FORME.put(Direction.NORTH, Block.box(1, 1, 15, 15, 15, 16));
		FORME.put(Direction.SOUTH, Block.box(1, 1, 0, 15, 15, 1));
		FORME.put(Direction.EAST, Block.box(0, 1, 1, 1, 15, 15));
		FORME.put(Direction.WEST, Block.box(15, 1, 1, 16, 15, 15));
		FORME.put(Direction.UP, Block.box(1, 0, 1, 15, 1, 15));
		FORME.put(Direction.DOWN, Block.box(1, 15, 1, 15, 16, 15));
	}

	public AdesivoBlock(BlockBehaviour.Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return FORME.get(state.getValue(FACING));
	}

	@Override
	protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
		// "si attacca su tutto": basta che dietro ci sia qualcosa
		return !level.getBlockState(pos.relative(state.getValue(FACING).getOpposite())).isAir();
	}

	@Override
	public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
		BlockState s = defaultBlockState().setValue(FACING, context.getClickedFace());
		return s.canSurvive(context.getLevel(), context.getClickedPos()) ? s : null;
	}

	@Override
	protected BlockState updateShape(
		BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
		Direction directionToNeighbour, BlockPos neighbourPos, BlockState neighbourState, RandomSource random
	) {
		if (directionToNeighbour == state.getValue(FACING).getOpposite() && !state.canSurvive(level, pos)) {
			return Blocks.AIR.defaultBlockState();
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
