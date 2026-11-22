package it.finello76.minecraft.addon.auto;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Sportello della macchina: un pannello colorato con il finestrino e la maniglia, sul lato esterno del blocco (FACING =
 * verso fuori, cioe' verso chi lo piazza stando fuori dalla macchina). Clic destro: si apre girando sul cardine verso
 * l'interno, cosi' si passa per salire sul sedile. Due sportelli uguali vicini diventano uno sportello unico e si aprono
 * insieme (come una porta doppia).
 */
public class SportelloBlock extends PezzoUnibileBlock {
	public static final BooleanProperty APERTO = BlockStateProperties.OPEN;
	/** Il lato del cardine (LEFT = sinistra, RIGHT = destra, come SINISTRA/DESTRA). */
	public static final EnumProperty<DoorHingeSide> CERNIERA = BlockStateProperties.DOOR_HINGE;

	private final ColoreAuto colore;

	public SportelloBlock(final ColoreAuto colore, final BlockBehaviour.Properties properties) {
		super(properties);
		this.colore = colore;
		this.registerDefaultState(this.stateDefinition.any()
			.setValue(FACING, Direction.NORTH).setValue(SINISTRA, false).setValue(DESTRA, false)
			.setValue(APERTO, false).setValue(CERNIERA, DoorHingeSide.LEFT));
	}

	public ColoreAuto colore() {
		return this.colore;
	}

	@Override
	protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(APERTO, CERNIERA);
	}

	@Override
	protected Direction facingPiazzato(final BlockPlaceContext context) {
		return context.getHorizontalDirection().getOpposite();
	}

	@Override
	public BlockState getStateForPlacement(final BlockPlaceContext context) {
		BlockState state = super.getStateForPlacement(context);
		// il cardine dalla parte del blocco dove hai cliccato
		Direction destra = lato(state, true);
		BlockPos pos = context.getClickedPos();
		double verso = (context.getClickLocation().x - pos.getX() - 0.5) * destra.getStepX()
			+ (context.getClickLocation().z - pos.getZ() - 0.5) * destra.getStepZ();
		state = state.setValue(CERNIERA, verso > 0 ? DoorHingeSide.RIGHT : DoorHingeSide.LEFT);
		return cardine(state);
	}

	@Override
	protected BlockState collega(final BlockState state, final BlockGetter level, final BlockPos pos) {
		return cardine(super.collega(state, level, pos));
	}

	@Override
	protected BlockState updateShape(
		final BlockState state, final LevelReader level, final ScheduledTickAccess ticks, final BlockPos pos,
		final Direction direction, final BlockPos neighbourPos, final BlockState neighbourState, final RandomSource random
	) {
		return cardine(super.updateShape(state, level, ticks, pos, direction, neighbourPos, neighbourState, random));
	}

	/** In uno sportello doppio i cardini stanno alle estremita' (come una porta doppia). */
	private static BlockState cardine(final BlockState state) {
		boolean sx = state.getValue(SINISTRA);
		boolean dx = state.getValue(DESTRA);
		if (sx && !dx) {
			return state.setValue(CERNIERA, DoorHingeSide.RIGHT);
		}
		if (dx && !sx) {
			return state.setValue(CERNIERA, DoorHingeSide.LEFT);
		}
		return state;
	}

	@Override
	protected VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext context) {
		Direction f = state.getValue(FACING);
		if (!state.getValue(APERTO)) {
			return scatola(f, 0, 0, 0, 16, 16, 2);
		}
		return state.getValue(CERNIERA) == DoorHingeSide.LEFT ? scatola(f, 0, 0, 0, 2, 16, 16) : scatola(f, 14, 0, 0, 16, 16, 16);
	}

	@Override
	protected InteractionResult useWithoutItem(final BlockState state, final Level level, final BlockPos pos, final Player player, final BlockHitResult hitResult) {
		if (!level.isClientSide()) {
			boolean apri = !state.getValue(APERTO);
			for (BlockPos p : fila(level, pos, state)) {
				level.setBlock(p, level.getBlockState(p).setValue(APERTO, apri), Block.UPDATE_ALL);
			}
			level.playSound(null, pos, apri ? SoundEvents.IRON_DOOR_OPEN : SoundEvents.IRON_DOOR_CLOSE, SoundSource.BLOCKS, 0.8F, 1.25F);
		}
		return InteractionResult.SUCCESS;
	}

	/** Tutti gli sportelli uniti a questo (lui compreso). */
	public static List<BlockPos> fila(final BlockGetter level, final BlockPos pos, final BlockState state) {
		List<BlockPos> fila = new ArrayList<>();
		fila.add(pos);
		for (boolean destra : new boolean[] {false, true}) {
			Direction d = lato(state, destra);
			BlockPos p = pos.relative(d);
			while (fila.size() < 16 && level.getBlockState(p).is(state.getBlock()) && level.getBlockState(p).getValue(FACING) == state.getValue(FACING)) {
				fila.add(p);
				p = p.relative(d);
			}
		}
		return fila;
	}
}
