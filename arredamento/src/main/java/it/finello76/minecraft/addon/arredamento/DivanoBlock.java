package it.finello76.minecraft.addon.arredamento;

import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * Divano: un posto a sedere per blocco. Messi in fila guardando dalla stessa parte si uniscono in un divano lungo (i
 * braccioli restano solo alle due punte). Ci si siede col clic destro e ci si puo' saltare sopra: rimbalza come un letto.
 * SX e DX sono la sinistra e la destra di chi e' seduto (nel modello, girato a nord: ovest ed est).
 */
public class DivanoBlock extends MobileBlock implements Sedile {
	public static final BooleanProperty UNITO_SX = BooleanProperty.create("unito_sx");
	public static final BooleanProperty UNITO_DX = BooleanProperty.create("unito_dx");

	// Devono restare simili alle scatole di tools/GenSalotto.java (modello girato a nord, schienale a sud).
	private static final VoxelShape SEDUTA = Block.box(0, 0, 1, 16, 8, 16);
	private static final VoxelShape SCHIENALE = Block.box(0, 8, 12, 16, 16, 16);
	private static final VoxelShape BRACCIOLO_SX = Block.box(0, 8, 1, 3, 12, 12);
	private static final VoxelShape BRACCIOLO_DX = Block.box(13, 8, 1, 16, 12, 12);

	/** Indice: (unito a sinistra ? 1 : 0) + (unito a destra ? 2 : 0). */
	@SuppressWarnings("unchecked")
	private static final Map<Direction, VoxelShape>[] FORME = new Map[4];

	static {
		for (int i = 0; i < 4; i++) {
			VoxelShape f = Shapes.or(SEDUTA, SCHIENALE);
			if ((i & 1) == 0) {
				f = Shapes.or(f, BRACCIOLO_SX);
			}
			if ((i & 2) == 0) {
				f = Shapes.or(f, BRACCIOLO_DX);
			}
			FORME[i] = Shapes.rotateHorizontal(f);
		}
	}

	public DivanoBlock(BlockBehaviour.Properties properties) {
		super(properties, Shapes.block());
		registerDefaultState(defaultBlockState().setValue(UNITO_SX, false).setValue(UNITO_DX, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(UNITO_SX, UNITO_DX);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		int i = (state.getValue(UNITO_SX) ? 1 : 0) + (state.getValue(UNITO_DX) ? 2 : 0);
		return FORME[i].get(state.getValue(FACING));
	}

	@Override
	public double altezzaSeduta() {
		return 0.5;
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
		return Seduta.siedi(level, pos, player, altezzaSeduta(), state.getValue(FACING));
	}

	/** Dove sta la sinistra di chi e' seduto su un divano che guarda verso {@code davanti}. */
	public static Direction sinistra(Direction davanti) {
		return davanti.getCounterClockWise();
	}

	public static Direction destra(Direction davanti) {
		return davanti.getClockWise();
	}

	/** Si unisce solo a un divano accanto che guarda dalla stessa parte (anche di un altro colore). */
	private static boolean siUnisce(BlockState io, BlockState vicino) {
		return vicino.getBlock() instanceof DivanoBlock && vicino.getValue(FACING) == io.getValue(FACING);
	}

	private static BlockState unisci(BlockState s, LevelReader level, BlockPos pos) {
		Direction d = s.getValue(FACING);
		return s.setValue(UNITO_SX, siUnisce(s, level.getBlockState(pos.relative(sinistra(d)))))
			.setValue(UNITO_DX, siUnisce(s, level.getBlockState(pos.relative(destra(d)))));
	}

	@Override
	public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
		BlockState s = super.getStateForPlacement(context);
		return s == null ? null : unisci(s, context.getLevel(), context.getClickedPos());
	}

	@Override
	protected BlockState updateShape(
		BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
		Direction directionToNeighbour, BlockPos neighbourPos, BlockState neighbourState, RandomSource random
	) {
		Direction d = state.getValue(FACING);
		if (directionToNeighbour == sinistra(d)) {
			return state.setValue(UNITO_SX, siUnisce(state, neighbourState));
		}
		if (directionToNeighbour == destra(d)) {
			return state.setValue(UNITO_DX, siUnisce(state, neighbourState));
		}
		return state;
	}
}
