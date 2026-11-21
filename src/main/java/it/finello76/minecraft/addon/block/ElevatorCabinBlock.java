package it.finello76.minecraft.addon.block;

import it.finello76.minecraft.addon.piston.Elevator;
import it.finello76.minecraft.addon.piston.PistonMover;
import it.finello76.minecraft.addon.piston.SuperStructureResolver;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/**
 * Cabina dell'ascensore: il blocco su cui sali. Si muove di un blocco ogni 3 tick, portando con se' chi ci sta
 * sopra, i blocchi incollati con la super colla e gli oggetti appoggiati (pulsanti, torce...).
 * Lo stato del viaggio sta nelle proprieta' del blocco, cosi' viaggia insieme alla cabina.
 */
public class ElevatorCabinBlock extends Block {
	public enum Motion implements StringRepresentable {
		STOPPED("ferma"),
		UP("sale"),
		DOWN("scende");

		private final String name;

		Motion(String name) {
			this.name = name;
		}

		@Override
		public String getSerializedName() {
			return this.name;
		}
	}

	public static final EnumProperty<Motion> MOTION = EnumProperty.create("moto", Motion.class);
	/** true = si ferma al primo piano che incontra (pulsanti Su/Giu'); false = solo ai piani chiamati. */
	public static final BooleanProperty NEXT_FLOOR = BooleanProperty.create("prossimo");
	/** true = sta per partire (non controllare se e' gia' arrivata). */
	public static final BooleanProperty DEPARTING = BooleanProperty.create("partenza");

	private static final int EVENT_STEP = 0;

	public ElevatorCabinBlock(BlockBehaviour.Properties properties) {
		super(properties);
		this.registerDefaultState(this.stateDefinition.any().setValue(MOTION, Motion.STOPPED).setValue(NEXT_FLOOR, false).setValue(DEPARTING, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(MOTION, NEXT_FLOOR, DEPARTING);
	}

	@Override
	protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
		// appena arrivata un blocco piu' in la': decide se fermarsi o continuare
		if (!level.isClientSide() && movedByPiston && state.getValue(MOTION) != Motion.STOPPED) {
			level.scheduleTick(pos, this, 1);
		}
	}

	@Override
	protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		Motion motion = state.getValue(MOTION);
		if (motion == Motion.STOPPED) {
			return;
		}
		Direction direction = motion == Motion.UP ? Direction.UP : Direction.DOWN;

		if (state.getValue(DEPARTING)) {
			state = state.setValue(DEPARTING, false);
			level.setBlock(pos, state, Block.UPDATE_CLIENTS);
			level.playSound(null, pos, SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 0.3F, 1.4F);
		} else {
			boolean arrived = false;
			for (BlockPos floor : Elevator.floorsAt(level, pos)) {
				BlockState floorState = level.getBlockState(floor);
				if (floorState.getValue(ElevatorFloorBlock.CALLED)) {
					level.setBlock(floor, floorState.setValue(ElevatorFloorBlock.CALLED, false), 3);
					arrived = true;
				} else if (state.getValue(NEXT_FLOOR)) {
					arrived = true;
				}
			}
			if (arrived) {
				this.stop(level, pos, state, false);
				return;
			}
			if (!Elevator.hasFloorAhead(level, pos, direction)) {
				this.stop(level, pos, state, true);
				return;
			}
		}

		level.blockEvent(pos, this, EVENT_STEP, direction.get3DDataValue());
	}

	@Override
	protected boolean triggerEvent(BlockState state, Level level, BlockPos pos, int b0, int b1) {
		if (b0 != EVENT_STEP) {
			return false;
		}
		Direction direction = Direction.from3DDataValue(b1);
		SuperStructureResolver step = Elevator.planStep(level, pos, direction);
		if (step == null) {
			if (level instanceof ServerLevel serverLevel) {
				this.stop(serverLevel, pos, state, true);
			}
			return false;
		}
		PistonMover.move(level, pos.relative(direction.getOpposite()), List.of(step), true, null, null, true);
		return true;
	}

	private void stop(ServerLevel level, BlockPos pos, BlockState state, boolean blocked) {
		level.setBlock(pos, state.setValue(MOTION, Motion.STOPPED).setValue(NEXT_FLOOR, false).setValue(DEPARTING, false), 3);
		if (blocked) {
			// bloccata (o nessun piano in quella direzione): spegne le chiamate per non lasciarle accese per sempre
			Elevator.clearCalls(level, pos);
			level.playSound(null, pos, SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.BLOCKS, 0.8F, 0.6F);
			return;
		}

		level.playSound(null, pos.above(), SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.BLOCKS, 1.0F, 1.2F);
		// altre chiamate in attesa? dopo una breve pausa riparte verso la piu' vicina
		BlockPos next = Elevator.nearestCalledFloor(level, pos);
		if (next != null) {
			Elevator.start(level, pos, next.getY() - 1 > pos.getY() ? Direction.UP : Direction.DOWN, false, Elevator.PAUSE_BETWEEN_CALLS);
		}
	}
}
