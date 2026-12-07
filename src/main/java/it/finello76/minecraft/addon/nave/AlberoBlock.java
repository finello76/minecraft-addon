package it.finello76.minecraft.addon.nave;

import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Albero della nave: un palo di legno largo 6 pixel. In piedi e' l'albero maestro; piazzato cliccando sul fianco di un
 * blocco si mette coricato e diventa il pennone (il palo orizzontale che regge le vele) o il bompresso a prua.
 * <p>
 * Si collega in orizzontale agli alberi accanto, come le staccionate: dal centro parte un braccio verso ogni albero o
 * pennone vicino (nord, sud, est, ovest), cosi' il pennone si attacca all'albero maestro senza buchi e i pennoni
 * incrociati si uniscono.
 */
public class AlberoBlock extends RotatedPillarBlock {
	public static final BooleanProperty NORTH = BlockStateProperties.NORTH;
	public static final BooleanProperty EAST = BlockStateProperties.EAST;
	public static final BooleanProperty SOUTH = BlockStateProperties.SOUTH;
	public static final BooleanProperty WEST = BlockStateProperties.WEST;
	private static final Map<Direction, BooleanProperty> LATI = Map.of(Direction.NORTH, NORTH, Direction.EAST, EAST, Direction.SOUTH, SOUTH, Direction.WEST, WEST);

	private static final Map<Direction.Axis, VoxelShape> PALI = Map.of(
		Direction.Axis.X, Block.box(0, 5, 5, 16, 11, 11),
		Direction.Axis.Y, Block.box(5, 0, 5, 11, 16, 11),
		Direction.Axis.Z, Block.box(5, 5, 0, 11, 11, 16));
	/** I bracci verso i vicini, all'altezza dei pennoni (da 5 a 11 pixel). */
	private static final Map<Direction, VoxelShape> BRACCI = Shapes.rotateHorizontal(Block.box(5, 5, 0, 11, 11, 5));

	/** Le forme gia' calcolate: [asse][nord est sud ovest come bit]. */
	private final VoxelShape[][] forme = new VoxelShape[3][16];

	public AlberoBlock(final BlockBehaviour.Properties properties) {
		super(properties);
		this.registerDefaultState(this.defaultBlockState().setValue(NORTH, false).setValue(EAST, false).setValue(SOUTH, false).setValue(WEST, false));
		for (Direction.Axis asse : Direction.Axis.values()) {
			for (int bit = 0; bit < 16; bit++) {
				VoxelShape forma = PALI.get(asse);
				int i = 0;
				for (Direction d : Direction.Plane.HORIZONTAL) {
					if ((bit & (1 << i)) != 0) {
						forma = Shapes.or(forma, BRACCI.get(d));
					}
					i++;
				}
				this.forme[asse.ordinal()][bit] = forma;
			}
		}
	}

	@Override
	protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(NORTH, EAST, SOUTH, WEST);
	}

	@Override
	protected VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext context) {
		int bit = 0;
		int i = 0;
		for (Direction d : Direction.Plane.HORIZONTAL) {
			if (state.getValue(LATI.get(d))) {
				bit |= 1 << i;
			}
			i++;
		}
		return this.forme[state.getValue(AXIS).ordinal()][bit];
	}

	@Override
	public BlockState getStateForPlacement(final BlockPlaceContext context) {
		BlockState stato = super.getStateForPlacement(context);
		for (Direction d : Direction.Plane.HORIZONTAL) {
			stato = stato.setValue(LATI.get(d), collega(stato, d, context.getLevel().getBlockState(context.getClickedPos().relative(d))));
		}
		return stato;
	}

	@Override
	protected BlockState updateShape(final BlockState state, final LevelReader level, final ScheduledTickAccess ticks, final BlockPos pos,
		final Direction direction, final BlockPos neighbourPos, final BlockState neighbour, final RandomSource random) {
		if (direction.getAxis().isHorizontal()) {
			return state.setValue(LATI.get(direction), collega(state, direction, neighbour));
		}
		return state;
	}

	/**
	 * Ci si collega solo agli altri alberi e pennoni, e solo di lato: nella direzione del palo stesso (un pennone accanto
	 * a un altro pennone in fila) il palo arriva gia' al bordo, e un braccio disegnato sopra al palo sfarfallerebbe.
	 */
	private static boolean collega(final BlockState stato, final Direction verso, final BlockState vicino) {
		return verso.getAxis() != stato.getValue(AXIS) && vicino.getBlock() instanceof AlberoBlock;
	}

	@Override
	protected BlockState rotate(final BlockState state, final Rotation rotation) {
		BlockState girato = super.rotate(state, rotation);
		for (Direction d : Direction.Plane.HORIZONTAL) {
			girato = girato.setValue(LATI.get(rotation.rotate(d)), state.getValue(LATI.get(d)));
		}
		return girato;
	}

	@Override
	protected BlockState mirror(final BlockState state, final Mirror mirror) {
		BlockState specchiato = state;
		for (Direction d : Direction.Plane.HORIZONTAL) {
			specchiato = specchiato.setValue(LATI.get(mirror.mirror(d)), state.getValue(LATI.get(d)));
		}
		return specchiato;
	}
}
