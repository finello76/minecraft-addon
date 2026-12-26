package it.finello76.minecraft.addon.block;

import it.finello76.minecraft.addon.ModBlocks;
import it.finello76.minecraft.addon.block.LongPistonArmBlock.Part;
import it.finello76.minecraft.addon.piston.PistonMover;
import it.finello76.minecraft.addon.piston.SuperStructureResolver;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.piston.MovingPistonBlock;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.piston.PistonMovingBlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.PistonType;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * Pistone appiccicoso che si allunga di 1, 2, 3 o 4 blocchi. Si piazza e si accende come quello normale; un clic a mani
 * vuote cambia la lunghezza (il numero sui lati).
 * <p>
 * Il braccio esce e rientra un blocco alla volta: a ogni passo la testa avanza (o arretra) come quella di un pistone
 * normale e dietro di lei resta (o sparisce) un pezzo di {@link LongPistonArmBlock}. Se trova un ostacolo si ferma li'
 * e riprova quando cambia qualcosa intorno. Estende il pistone vanilla per averne forma e collisioni.
 */
public class LongPistonBlock extends PistonBaseBlock {
	public static final int MAX_LENGTH = 4;
	/** Lunghezza scelta. */
	public static final IntegerProperty LENGTH = IntegerProperty.create("lunghezza", 1, MAX_LENGTH);
	/** Di quanti blocchi e' fuori adesso il braccio (EXTENDED vale sempre OUT &gt; 0). */
	public static final IntegerProperty OUT = IntegerProperty.create("fuori", 0, MAX_LENGTH);

	/** Durata di un passo: 2 tick di movimento piu' quello in cui la testa torna un blocco vero. */
	private static final int STEP_TICKS = 3;
	/** Cambia il blocco senza avvisare i vicini, che altrimenti farebbero cadere il braccio a meta' del passo. */
	private static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

	public LongPistonBlock(BlockBehaviour.Properties properties) {
		super(true, properties);
		this.registerDefaultState(this.defaultBlockState().setValue(LENGTH, 1).setValue(OUT, 0));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(LENGTH, OUT);
	}

	/** Leve e pulsanti attaccati ai lati non si staccano quando il pistone si apre. */
	@Override
	protected VoxelShape getBlockSupportShape(BlockState state, BlockGetter level, BlockPos pos) {
		return Shapes.block();
	}

	// ---------------------------------------------------------------- scelta della lunghezza

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
		if (!player.getMainHandItem().isEmpty()) {
			return InteractionResult.PASS; // con una leva in mano la si attacca al pistone
		}
		if (level instanceof ServerLevel) {
			int length = state.getValue(LENGTH) % MAX_LENGTH + 1;
			level.setBlock(pos, state.setValue(LENGTH, length), Block.UPDATE_CLIENTS);
			level.playSound(null, pos, SoundEvents.COMPARATOR_CLICK, SoundSource.BLOCKS, 0.3F, 0.5F + length * 0.1F);
			player.sendOverlayMessage(Component.translatable("superpistoni.pistone_lungo.lunghezza", length));
			level.scheduleTick(pos, this, 1);
		}
		return InteractionResult.SUCCESS;
	}

	// ---------------------------------------------------------------- redstone

	@Override
	public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity by, ItemStack itemStack) {
		// ci pensa onPlace
	}

	@Override
	protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
		if (!oldState.is(this)) {
			this.check(level, pos, state);
		}
	}

	@Override
	protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, @Nullable Orientation orientation, boolean movedByPiston) {
		this.check(level, pos, state);
	}

	private void check(Level level, BlockPos pos, BlockState state) {
		if (!level.isClientSide() && state.getValue(OUT) != targetLength(level, pos, state)) {
			level.scheduleTick(pos, this, 1);
		}
	}

	private static int targetLength(Level level, BlockPos pos, BlockState state) {
		return hasSignal(level, pos, state.getValue(FACING)) ? state.getValue(LENGTH) : 0;
	}

	/** Come il pistone vanilla, compresa la "quasi-connettivita'" dal blocco sopra. */
	private static boolean hasSignal(Level level, BlockPos pos, Direction front) {
		BlockPos above = pos.above();
		for (Direction direction : Direction.values()) {
			if (direction != front && level.hasSignal(pos.relative(direction), direction)
				|| direction != Direction.DOWN && level.hasSignal(above.relative(direction), direction)) {
				return true;
			}
		}
		return level.hasSignal(pos, Direction.DOWN);
	}

	// ---------------------------------------------------------------- movimento

	@Override
	protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		int out = state.getValue(OUT);
		if (out > 0) {
			BlockPos headPos = pos.relative(state.getValue(FACING), out);
			if (level.getBlockEntity(headPos) instanceof PistonMovingBlockEntity) {
				level.scheduleTick(pos, this, 1); // il passo precedente non e' ancora finito
				return;
			}
			if (!LongPistonArmBlock.isPart(level.getBlockState(headPos), state.getValue(FACING))) {
				// la testa non c'e' piu' (tolta con un comando, per esempio): si richiude
				level.setBlock(pos, withOut(state, 0), Block.UPDATE_ALL);
				level.scheduleTick(pos, this, 1);
				return;
			}
		}

		int target = targetLength(level, pos, state);
		if (out > target) {
			level.blockEvent(pos, this, TRIGGER_CONTRACT, out);
		} else if (out < target && planPush(level, pos, state) != null) {
			level.blockEvent(pos, this, TRIGGER_EXTEND, out);
		}
	}

	@Override
	protected boolean triggerEvent(BlockState state, Level level, BlockPos pos, int b0, int b1) {
		int out = state.getValue(OUT);
		if (out != b1) {
			return false;
		}
		if (!level.isClientSide()) {
			int target = targetLength(level, pos, state);
			if (b0 == TRIGGER_EXTEND ? out >= target : out <= target) {
				level.scheduleTick(pos, this, 1);
				return false;
			}
		}

		float pitch = level.getRandom().nextFloat() * 0.2F + 0.6F;
		if (b0 == TRIGGER_EXTEND) {
			SuperStructureResolver push = planPush(level, pos, state);
			if (push == null) {
				return false;
			}
			extendOne(level, pos, state, push);
			level.playSound(null, pos, SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, out == 0 ? 0.5F : 0.3F, pitch + out * 0.05F);
			level.gameEvent(GameEvent.BLOCK_ACTIVATE, pos, GameEvent.Context.of(state));
		} else {
			retractOne(level, pos, state);
			level.playSound(null, pos, SoundEvents.PISTON_CONTRACT, SoundSource.BLOCKS, out == 1 ? 0.5F : 0.3F, pitch + out * 0.05F);
			level.gameEvent(GameEvent.BLOCK_DEACTIVATE, pos, GameEvent.Context.of(state));
		}
		if (!level.isClientSide()) {
			level.scheduleTick(pos, this, STEP_TICKS);
		}
		return true;
	}

	/** La spinta del prossimo passo: come quella di un pistone normale che stesse dove adesso c'e' la testa. */
	private static @Nullable SuperStructureResolver planPush(Level level, BlockPos pos, BlockState state) {
		Direction front = state.getValue(FACING);
		SuperStructureResolver push = new SuperStructureResolver(level, pos.relative(front, state.getValue(OUT)), front, true, false);
		return push.resolve() ? push : null;
	}

	private static void extendOne(Level level, BlockPos pos, BlockState state, SuperStructureResolver push) {
		int out = state.getValue(OUT);
		BlockPos headPos = pos.relative(state.getValue(FACING), out);
		PistonMover.move(level, headPos, List.of(push), true, front -> part(front, Part.HEAD_LEAVING), ModBlocks.BRACCIO_PISTONE_LUNGO, false);
		if (out > 0) {
			level.setBlock(headPos, part(state.getValue(FACING), Part.ARM), QUIET);
		}
		level.setBlock(pos, withOut(state, out + 1), Block.UPDATE_ALL | Block.UPDATE_MOVE_BY_PISTON);
	}

	private void retractOne(Level level, BlockPos pos, BlockState state) {
		Direction front = state.getValue(FACING);
		int out = state.getValue(OUT);
		BlockPos headPos = pos.relative(front, out);
		BlockPos innerPos = pos.relative(front, out - 1);
		BlockPos pulledPos = headPos.relative(front);
		if (level.getBlockEntity(pulledPos) instanceof PistonMovingBlockEntity moving && moving.getDirection() == front) {
			moving.finalTick();
		}

		BlockState movingState = Blocks.MOVING_PISTON
			.defaultBlockState()
			.setValue(MovingPistonBlock.FACING, front)
			.setValue(MovingPistonBlock.TYPE, PistonType.STICKY);
		boolean last = out == 1;
		if (!last) {
			level.setBlock(pos, withOut(state, out - 1), QUIET);
		}
		level.setBlock(headPos, Blocks.AIR.defaultBlockState(), 276);
		// la testa arretra di un blocco; all'ultimo passo e' la base a diventare "in movimento", come nel pistone vanilla
		level.setBlock(innerPos, movingState, 276);
		level.setBlockEntity(
			MovingPistonBlock.newMovingBlockEntity(innerPos, movingState, last ? withOut(state, 0) : part(front, Part.HEAD_RETURNING), front, false, last)
		);
		level.updateNeighborsAt(innerPos, movingState.getBlock());

		BlockState pulled = level.getBlockState(pulledPos);
		if (!pulled.isAir()
			&& SuperStructureResolver.isPushable(pulled, level, pulledPos, front.getOpposite(), false, front)
			&& (pulled.getPistonPushReaction() == PushReaction.PUSH_PULL || pulled.is(Blocks.PISTON) || pulled.is(Blocks.STICKY_PISTON))) {
			SuperStructureResolver pull = new SuperStructureResolver(level, innerPos, front, false, false);
			if (pull.resolve()) {
				PistonMover.move(level, innerPos, List.of(pull), false, null, null, false);
			}
		}
		level.updateNeighborsAt(headPos, ModBlocks.BRACCIO_PISTONE_LUNGO);
		level.getBlockState(headPos).updateNeighbourShapes(level, headPos, Block.UPDATE_CLIENTS);
	}

	private static BlockState withOut(BlockState state, int out) {
		return state.setValue(OUT, out).setValue(EXTENDED, out > 0);
	}

	private static BlockState part(Direction front, Part part) {
		return ModBlocks.BRACCIO_PISTONE_LUNGO.defaultBlockState().setValue(LongPistonArmBlock.FACING, front).setValue(LongPistonArmBlock.PART, part);
	}
}
