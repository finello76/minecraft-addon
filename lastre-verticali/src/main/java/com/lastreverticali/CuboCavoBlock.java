package com.lastreverticali;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Cubo cavo: un blocco con quattro pareti sottili, vuoto dentro e aperto sopra e sotto. Impilandone tanti viene un tronco
 * (o un camino) in cui il giocatore ci sta dentro: il "tronco" dell'albero nascosto. L'entrata e' {@link CuboCavoApertoBlock}.
 */
public class CuboCavoBlock extends Block implements SimpleWaterloggedBlock {
	public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;

	/** Quanto sono spesse le pareti da vedere (in pixel)... */
	protected static final double SPESSORE = 2;
	/** ...e quelle che fermano chi cammina: molto piu' sottili, cosi' si entra facilmente come in un normale passaggio largo un blocco. */
	protected static final double SPESSORE_URTO = 0.5;

	private static final VoxelShape PARETI = chiuse(SPESSORE);
	private static final VoxelShape URTO = chiuse(SPESSORE_URTO);

	private static VoxelShape chiuse(double s) {
	return Shapes.or(Block.box(0, 0, 0, 16, 16, s), Block.box(0, 0, 16 - s, 16, 16, 16), Block.box(0, 0, 0, s, 16, 16), Block.box(16 - s, 0, 0, 16, 16, 16));
}

public CuboCavoBlock(BlockBehaviour.Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(WATERLOGGED, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(WATERLOGGED);
	}

	/** Le pareti che fermano chi cammina. */
	protected VoxelShape urto(BlockState state) {
		return URTO;
	}

	/** Le pareti che si vedono, e che fermano la luce. */
	protected VoxelShape pareti(BlockState state) {
		return PARETI;
	}

	/**
	 * La forma da puntare col mouse. Da fuori e' un cubo intero, cosi' si impila cliccando sopra come un blocco normale
	 * (altrimenti si cliccherebbe nel buco). Chi e' dentro il tronco invece punta le pareti, e nel vuoto ci vede attraverso.
	 */
	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		if (context instanceof EntityCollisionContext c && c.getEntity() != null) {
			Entity chi = c.getEntity();
			if (chi.getBlockX() == pos.getX() && chi.getBlockZ() == pos.getZ()) {
				return pareti(state);
			}
		}
		return Shapes.block();
	}

	@Override
	protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return urto(state);
	}

	@Override
	protected VoxelShape getOcclusionShape(BlockState state) {
		return pareti(state);
	}

	@Override
	protected boolean useShapeForLightOcclusion(BlockState state) {
		return true;
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return defaultBlockState().setValue(WATERLOGGED, context.getLevel().getFluidState(context.getClickedPos()).is(Fluids.WATER));
	}

	@Override
	protected FluidState getFluidState(BlockState state) {
		return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
	}

	@Override
	protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
		Direction directionToNeighbour, BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
		if (state.getValue(WATERLOGGED)) {
			ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
		}
		return super.updateShape(state, level, ticks, pos, directionToNeighbour, neighbourPos, neighbourState, random);
	}

	@Override
	protected boolean isPathfindable(BlockState state, PathComputationType type) {
		return type == PathComputationType.WATER && state.getFluidState().is(FluidTags.WATER);
	}
}
