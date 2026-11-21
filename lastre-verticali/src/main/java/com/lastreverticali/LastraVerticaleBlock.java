package com.lastreverticali;

import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * Lastra verticale: mezzo blocco "in piedi", appoggiato su uno dei 4 lati (FACING = il lato dove sta la lastra).
 * Come le lastre normali, se ne metti una seconda nello stesso blocco diventano un blocco intero (DOPPIA).
 */
public class LastraVerticaleBlock extends Block implements SimpleWaterloggedBlock {
	public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
	public static final BooleanProperty DOPPIA = BooleanProperty.create("double");
	public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;

	/** Mezzo blocco sul lato nord (z da 0 a 8), poi ruotato per gli altri lati. */
	private static final Map<Direction, VoxelShape> FORME = Shapes.rotateHorizontal(Block.box(0, 0, 0, 16, 16, 8));

	public LastraVerticaleBlock(BlockBehaviour.Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH).setValue(DOPPIA, false).setValue(WATERLOGGED, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, DOPPIA, WATERLOGGED);
	}

	@Override
	protected boolean useShapeForLightOcclusion(BlockState state) {
		return !state.getValue(DOPPIA);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return state.getValue(DOPPIA) ? Shapes.block() : FORME.get(state.getValue(FACING));
	}

	@Override
	public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
		BlockPos pos = context.getClickedPos();
		BlockState presente = context.getLevel().getBlockState(pos);
		if (presente.is(this)) {
			// seconda lastra nello stesso blocco: blocco intero
			return presente.setValue(DOPPIA, true).setValue(WATERLOGGED, false);
		}

		boolean acqua = context.getLevel().getFluidState(pos).is(Fluids.WATER);
		return defaultBlockState().setValue(FACING, latoPerPosare(context)).setValue(WATERLOGGED, acqua);
	}

	/**
	 * Cliccando il fianco di un blocco la lastra si appoggia a quel blocco (perfetto per rivestire i muri).
	 * Cliccando sopra o sotto va verso il bordo piu' vicino al punto cliccato; al centro preciso, sul lato lontano da chi guarda.
	 */
	private static Direction latoPerPosare(BlockPlaceContext context) {
		Direction faccia = context.getClickedFace();
		if (faccia.getAxis().isHorizontal()) {
			return faccia.getOpposite();
		}

		BlockPos pos = context.getClickedPos();
		Vec3 click = context.getClickLocation();
		double x = click.x - pos.getX() - 0.5;
		double z = click.z - pos.getZ() - 0.5;
		if (Math.abs(x) < 0.1 && Math.abs(z) < 0.1) {
			return context.getHorizontalDirection();
		}
		if (Math.abs(x) > Math.abs(z)) {
			return x > 0 ? Direction.EAST : Direction.WEST;
		}
		return z > 0 ? Direction.SOUTH : Direction.NORTH;
	}

	@Override
	protected boolean canBeReplaced(BlockState state, BlockPlaceContext context) {
		if (state.getValue(DOPPIA) || !context.getItemInHand().is(asItem())) {
			return false;
		}
		if (!context.replacingClickedOnBlock()) {
			// lastra messa cliccando un blocco vicino, dentro lo spazio libero di questa
			return true;
		}

		Direction lato = state.getValue(FACING);
		Direction faccia = context.getClickedFace();
		if (faccia == lato.getOpposite()) {
			// faccia interna della lastra
			return true;
		}
		if (faccia.getAxis() == lato.getAxis()) {
			// faccia esterna: la nuova lastra va nel blocco accanto
			return false;
		}

		// fianco, sopra o sotto: dipende da quale meta' del blocco e' stata cliccata
		Vec3 click = context.getClickLocation();
		BlockPos pos = context.getClickedPos();
		double dentro = lato.getAxis().choose(click.x - pos.getX(), click.y - pos.getY(), click.z - pos.getZ());
		boolean metaVuota = lato.getAxisDirection() == Direction.AxisDirection.POSITIVE ? dentro < 0.5 : dentro > 0.5;
		return metaVuota;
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
	protected FluidState getFluidState(BlockState state) {
		return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
	}

	@Override
	public boolean placeLiquid(LevelAccessor level, BlockPos pos, BlockState state, FluidState fluidState) {
		return !state.getValue(DOPPIA) && SimpleWaterloggedBlock.super.placeLiquid(level, pos, state, fluidState);
	}

	@Override
	public boolean canPlaceLiquid(@Nullable LivingEntity user, BlockGetter level, BlockPos pos, BlockState state, Fluid type) {
		return !state.getValue(DOPPIA) && SimpleWaterloggedBlock.super.canPlaceLiquid(user, level, pos, state, type);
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
