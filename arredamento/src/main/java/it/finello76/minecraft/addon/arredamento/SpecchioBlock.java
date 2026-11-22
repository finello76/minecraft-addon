package it.finello76.minecraft.addon.arredamento;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import org.jspecify.annotations.Nullable;

/**
 * Specchio da muro: un pannello sottile (come un vetro) appoggiato al muro, con la cornice. Specchi vicini e girati uguali
 * si uniscono in uno specchio grande (la cornice resta solo sul bordo esterno). Chi sta davanti si vede riflesso: lo
 * disegna SpecchioRenderer.
 */
public class SpecchioBlock extends MobileBlock implements EntityBlock {
	public static final BooleanProperty UP = BlockStateProperties.UP;
	public static final BooleanProperty DOWN = BlockStateProperties.DOWN;
	/** Unito allo specchio a x piu' piccola / piu' grande del modello girato a nord. */
	public static final BooleanProperty SX = BooleanProperty.create("sx");
	public static final BooleanProperty DX = BooleanProperty.create("dx");
	/** Distanza della superficie dal davanti del blocco, in pixel: il pannello e' spesso 1 pixel e sta dietro. */
	public static final double SUPERFICIE = 15;

	public SpecchioBlock(BlockBehaviour.Properties properties) {
		super(properties, Block.box(0, 0, 15, 16, 16, 16));
		registerDefaultState(defaultBlockState().setValue(UP, false).setValue(DOWN, false).setValue(SX, false).setValue(DX, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(UP, DOWN, SX, DX);
	}

	@Override
	public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
		// si attacca al muro cliccato; cliccando per terra guarda verso di te
		Direction faccia = context.getClickedFace();
		Direction verso = faccia.getAxis().isHorizontal() ? faccia : context.getHorizontalDirection().getOpposite();
		return unisci(defaultBlockState().setValue(FACING, verso), context.getLevel(), context.getClickedPos());
	}

	@Override
	protected BlockState updateShape(
		BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
		Direction directionToNeighbour, BlockPos neighbourPos, BlockState neighbourState, RandomSource random
	) {
		return unisci(state, level, pos);
	}

	/** Lati del modello: -x del modello e' a sinistra di chi guarda il muro... dal muro. */
	static Direction latoSx(Direction davanti) {
		return davanti.getCounterClockWise();
	}

	private BlockState unisci(BlockState state, BlockGetter level, BlockPos pos) {
		Direction d = state.getValue(FACING);
		return state
			.setValue(UP, uguale(level, pos.above(), d))
			.setValue(DOWN, uguale(level, pos.below(), d))
			.setValue(SX, uguale(level, pos.relative(latoSx(d)), d))
			.setValue(DX, uguale(level, pos.relative(latoSx(d).getOpposite()), d));
	}

	/** Vero se in {@code p} c'e' uno specchio girato come questo. */
	public static boolean uguale(BlockGetter level, BlockPos p, Direction davanti) {
		BlockState s = level.getBlockState(p);
		return s.getBlock() instanceof SpecchioBlock && s.getValue(FACING) == davanti;
	}

	@Override
	public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new SpecchioBlockEntity(pos, state);
	}
}
