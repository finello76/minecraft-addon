package it.finello76.minecraft.addon.block;

import it.finello76.minecraft.addon.piston.PistonMover;
import it.finello76.minecraft.addon.piston.SuperStructureResolver;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Cubo appiccicoso: sulle facce ha i numeri 1, 2, 3 e 4. Premi un numero e il cubo va avanti (verso la faccia verde) di
 * quei blocchi; accovacciato, o premendo la faccia verde, torna indietro. La faccia verde e' appiccicosa: spinge il
 * blocco che ha davanti e, tornando, se lo riporta dietro. Colla, slime e miele attaccati a qualsiasi lato vengono con lui.
 * Un segnale redstone vale come premere l'ultimo numero scelto (se arriva dalla faccia verde, torna indietro).
 * Lo stato del viaggio sta nelle proprieta' del blocco, cosi' viaggia insieme al cubo.
 */
public class StickyCubeBlock extends Block {
	/** Dove guarda la faccia verde, cioe' "avanti". */
	public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;
	/** Ultimo numero premuto (quello illuminato). */
	public static final IntegerProperty STEPS = IntegerProperty.create("passi", 1, 4);
	/** Blocchi ancora da fare in questo viaggio. */
	public static final IntegerProperty REMAINING = IntegerProperty.create("mancano", 0, 4);
	public static final BooleanProperty MOVING = BooleanProperty.create("in_moto");
	/** true = il viaggio in corso e' all'indietro. */
	public static final BooleanProperty BACKWARD = BooleanProperty.create("indietro");
	public static final BooleanProperty POWERED = BlockStateProperties.POWERED;

	private static final int EVENT_STEP = 0;

	public StickyCubeBlock(BlockBehaviour.Properties properties) {
		super(properties);
		this.registerDefaultState(
			this.stateDefinition.any()
				.setValue(FACING, Direction.NORTH)
				.setValue(STEPS, 1)
				.setValue(REMAINING, 0)
				.setValue(MOVING, false)
				.setValue(BACKWARD, false)
				.setValue(POWERED, false)
		);
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, STEPS, REMAINING, MOVING, BACKWARD, POWERED);
	}

	/** "Avanti" e' dove stai guardando; se guardi il pavimento (o il soffitto) su cui lo appoggi, resta in orizzontale. */
	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		Level level = context.getLevel();
		BlockPos pos = context.getClickedPos();
		Direction front = context.getNearestLookingDirection();
		if (front.getAxis().isVertical() && !level.getBlockState(pos.relative(front)).canBeReplaced()) {
			front = context.getHorizontalDirection();
		}
		return this.defaultBlockState().setValue(FACING, front).setValue(POWERED, level.hasNeighborSignal(pos));
	}

	// ---------------------------------------------------------------- comandi

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
		if (level instanceof ServerLevel serverLevel) {
			Direction front = state.getValue(FACING);
			boolean onFront = hitResult.getDirection() == front;
			int steps = onFront ? state.getValue(STEPS) : numberAt(front, hitResult.getDirection(), hitResult.getLocation().subtract(Vec3.atCenterOf(pos)));
			start(serverLevel, pos, state, steps, onFront || player.isShiftKeyDown());
		}
		return InteractionResult.SUCCESS;
	}

	/**
	 * Numero disegnato nel punto cliccato: 1 e 2 sopra, 3 e 4 sotto.
	 *
	 * @param offset punto cliccato rispetto al centro del cubo
	 */
	public static int numberAt(Direction front, Direction face, Vec3 offset) {
		// "su" e "destra" del disegno, per chi guarda la faccia da fuori (come nei modelli di tools/GenCuboAppiccicoso.java)
		Direction up = Direction.UP;
		Direction right;
		if (face.getAxis().isVertical()) {
			up = front.getAxis().isVertical() ? Direction.NORTH : front;
			right = face == Direction.UP ? up.getClockWise() : up.getCounterClockWise();
		} else {
			right = face.getCounterClockWise();
		}
		boolean lower = offset.dot(Vec3.atLowerCornerOf(up.getUnitVec3i())) < 0.0;
		boolean rightSide = offset.dot(Vec3.atLowerCornerOf(right.getUnitVec3i())) > 0.0;
		return 1 + (rightSide ? 1 : 0) + (lower ? 2 : 0);
	}

	/** Fa partire il cubo, se e' fermo. */
	public static void start(ServerLevel level, BlockPos pos, BlockState state, int steps, boolean backward) {
		if (state.getValue(MOVING)) {
			return;
		}
		level.setBlock(
			pos,
			state.setValue(STEPS, steps).setValue(REMAINING, steps).setValue(BACKWARD, backward).setValue(MOVING, true),
			Block.UPDATE_CLIENTS
		);
		level.playSound(null, pos, SoundEvents.STONE_BUTTON_CLICK_ON, SoundSource.BLOCKS, 0.5F, 0.8F + steps * 0.15F);
		level.scheduleTick(pos, state.getBlock(), 1);
	}

	@Override
	protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, @Nullable Orientation orientation, boolean movedByPiston) {
		if (!(level instanceof ServerLevel serverLevel) || state.getValue(MOVING)) {
			return; // in viaggio non ascolta la redstone: la ricontrolla quando si ferma
		}
		boolean powered = level.hasNeighborSignal(pos);
		if (powered != state.getValue(POWERED)) {
			state = state.setValue(POWERED, powered);
			level.setBlock(pos, state, Block.UPDATE_CLIENTS);
			if (powered) {
				Direction front = state.getValue(FACING);
				start(serverLevel, pos, state, state.getValue(STEPS), level.hasSignal(pos.relative(front), front));
			}
		}
	}

	// ---------------------------------------------------------------- viaggio

	@Override
	protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
		// appena arrivato un blocco piu' in la': decide se fermarsi o continuare
		if (!level.isClientSide() && state.getValue(MOVING) && !oldState.is(this)) {
			level.scheduleTick(pos, this, 1);
		}
	}

	@Override
	protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		if (!state.getValue(MOVING)) {
			return;
		}
		int remaining = state.getValue(REMAINING);
		if (remaining == 0) {
			stop(level, pos, state, false);
			return;
		}
		SuperStructureResolver step = planStep(level, pos, state);
		if (step == null) {
			stop(level, pos, state, true);
			return;
		}
		releaseButtons(level, step);
		level.setBlock(pos, state.setValue(REMAINING, remaining - 1), Block.UPDATE_CLIENTS);
		level.playSound(null, pos, SoundEvents.SLIME_BLOCK_PLACE, SoundSource.BLOCKS, 0.6F, 0.9F + random.nextFloat() * 0.2F);
		level.blockEvent(pos, this, EVENT_STEP, 0);
	}

	@Override
	protected boolean triggerEvent(BlockState state, Level level, BlockPos pos, int b0, int b1) {
		if (b0 != EVENT_STEP) {
			return false;
		}
		SuperStructureResolver step = planStep(level, pos, state);
		if (step == null) {
			if (level instanceof ServerLevel serverLevel) {
				stop(serverLevel, pos, state, true);
			}
			return false;
		}
		PistonMover.move(level, pos.relative(step.getPushDirection().getOpposite()), List.of(step), true, null, null, true);
		return true;
	}

	private static @Nullable SuperStructureResolver planStep(Level level, BlockPos pos, BlockState state) {
		Direction front = state.getValue(FACING);
		SuperStructureResolver step = SuperStructureResolver.forStickyCube(level, pos, front, state.getValue(BACKWARD) ? front.getOpposite() : front);
		return step.resolve() ? step : null;
	}

	/** I pulsanti premuti che viaggiano col cubo scattano subito: il loro "rilascio" programmato resterebbe al punto di partenza. */
	private static void releaseButtons(ServerLevel level, SuperStructureResolver step) {
		for (BlockPos pos : step.getAttached()) {
			BlockState state = level.getBlockState(pos);
			if (state.getBlock() instanceof ButtonBlock && state.getValue(ButtonBlock.POWERED)) {
				level.setBlockAndUpdate(pos, state.setValue(ButtonBlock.POWERED, false));
			}
		}
	}

	private static void stop(ServerLevel level, BlockPos pos, BlockState state, boolean blocked) {
		level.setBlock(
			pos,
			state.setValue(MOVING, false).setValue(REMAINING, 0).setValue(BACKWARD, false).setValue(POWERED, level.hasNeighborSignal(pos)),
			Block.UPDATE_ALL
		);
		if (blocked) {
			level.playSound(null, pos, SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.BLOCKS, 0.8F, 0.6F);
		}
	}
}
