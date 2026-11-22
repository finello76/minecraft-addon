package it.finello76.minecraft.addon.auto;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Un pezzo della macchina che si unisce ai pezzi uguali messi di fianco (come i tavoli): due sportelli diventano uno
 * sportello lungo, due sedili un divanetto, due vetri un parabrezza unico.
 * <p>
 * SINISTRA e DESTRA dicono se di fianco c'e' un pezzo uguale girato allo stesso modo. Nel modello girato a nord la
 * destra e' a est (x = 16) e la sinistra a ovest (x = 0).
 */
public abstract class PezzoUnibileBlock extends Block {
	public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
	public static final BooleanProperty SINISTRA = BooleanProperty.create("sinistra");
	public static final BooleanProperty DESTRA = BooleanProperty.create("destra");

	protected PezzoUnibileBlock(final BlockBehaviour.Properties properties) {
		super(properties);
	}

	@Override
	protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, SINISTRA, DESTRA);
	}

	/** Da che parte guarda il pezzo appena piazzato. */
	protected abstract Direction facingPiazzato(BlockPlaceContext context);

	@Override
	public BlockState getStateForPlacement(final BlockPlaceContext context) {
		BlockState state = this.defaultBlockState().setValue(FACING, this.facingPiazzato(context));
		return this.collega(state, context.getLevel(), context.getClickedPos());
	}

	/** Ricalcola SINISTRA e DESTRA guardando i vicini. */
	protected BlockState collega(BlockState state, final BlockGetter level, final BlockPos pos) {
		state = state.setValue(SINISTRA, this.unibile(state, level.getBlockState(pos.relative(lato(state, false)))));
		return state.setValue(DESTRA, this.unibile(state, level.getBlockState(pos.relative(lato(state, true)))));
	}

	/** Si unisce solo a un pezzo uguale (stesso colore) girato dalla stessa parte. */
	protected boolean unibile(final BlockState state, final BlockState vicino) {
		return vicino.is(this) && vicino.getValue(FACING) == state.getValue(FACING);
	}

	@Override
	protected BlockState updateShape(
		final BlockState state, final LevelReader level, final ScheduledTickAccess ticks, final BlockPos pos,
		final Direction direction, final BlockPos neighbourPos, final BlockState neighbourState, final RandomSource random
	) {
		if (direction == lato(state, false)) {
			return state.setValue(SINISTRA, this.unibile(state, neighbourState));
		}
		if (direction == lato(state, true)) {
			return state.setValue(DESTRA, this.unibile(state, neighbourState));
		}
		return state;
	}

	/** La direzione del lato destro (o sinistro) del pezzo. */
	public static Direction lato(final BlockState state, final boolean destra) {
		Direction facing = state.getValue(FACING);
		return destra ? facing.getClockWise() : facing.getCounterClockWise();
	}

	@Override
	protected BlockState rotate(final BlockState state, final Rotation rotation) {
		return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
	}

	@Override
	protected BlockState mirror(final BlockState state, final Mirror mirror) {
		if (mirror == Mirror.NONE) {
			return state;
		}
		BlockState girato = state.setValue(FACING, mirror.mirror(state.getValue(FACING)));
		return girato.setValue(SINISTRA, state.getValue(DESTRA)).setValue(DESTRA, state.getValue(SINISTRA));
	}

	/** Una scatola (in pixel) descritta per il pezzo girato a nord, girata come {@code facing}. */
	public static VoxelShape scatola(final Direction facing, final double x0, final double y0, final double z0, final double x1, final double y1, final double z1) {
		return switch (facing) {
			case EAST -> Block.box(16 - z1, y0, x0, 16 - z0, y1, x1);
			case SOUTH -> Block.box(16 - x1, y0, 16 - z1, 16 - x0, y1, 16 - z0);
			case WEST -> Block.box(z0, y0, 16 - x1, z1, y1, 16 - x0);
			default -> Block.box(x0, y0, z0, x1, y1, z1);
		};
	}

	public static VoxelShape unisci(final VoxelShape a, final VoxelShape b) {
		return Shapes.or(a, b);
	}
}
