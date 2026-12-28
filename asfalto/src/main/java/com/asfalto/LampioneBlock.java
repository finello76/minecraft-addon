package com.asfalto;

import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * Lampione alto 4 blocchi: base, 2 pezzi di palo e la testa con il braccio e la lampada. Si piazza tutto insieme con un
 * clic; rompendo un pezzo qualsiasi sparisce tutto e cade un solo lampione. La testa controlla ogni 2 secondi se e'
 * buio (notte o temporale) e si accende.
 */
public class LampioneBlock extends Block {
	public enum Pezzo implements StringRepresentable {
		BASE("base"), PALO("palo"), TESTA("testa");

		private final String nome;

		Pezzo(String nome) {
			this.nome = nome;
		}

		@Override
		public String getSerializedName() {
			return nome;
		}
	}

	public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
	public static final EnumProperty<Pezzo> PEZZO = EnumProperty.create("pezzo", Pezzo.class);
	public static final BooleanProperty ACCESO = BooleanProperty.create("acceso");
	/** Quanti blocchi sopra la base: 2 pali e la testa. */
	public static final int ALTEZZA = 4;
	private static final int CONTROLLO = 40;

	private static final VoxelShape BASE = Shapes.or(Block.box(6, 0, 6, 10, 4, 10), Block.box(7, 4, 7, 9, 16, 9));
	private static final VoxelShape PALO = Block.box(7, 0, 7, 9, 16, 9);
	/** Testa con il braccio verso nord, poi ruotata. */
	private static final Map<Direction, VoxelShape> TESTA = Shapes.rotateHorizontal(Shapes.or(Block.box(7, 0, 7, 9, 11, 9), Block.box(7, 8, 0, 9, 10, 7)));

	public LampioneBlock(BlockBehaviour.Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH).setValue(PEZZO, Pezzo.BASE).setValue(ACCESO, false));
	}

	/** Luce: solo la testa, solo quando e' accesa. */
	public static int luce(BlockState state) {
		return state.getValue(PEZZO) == Pezzo.TESTA && state.getValue(ACCESO) ? 15 : 0;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, PEZZO, ACCESO);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return switch (state.getValue(PEZZO)) {
			case BASE -> BASE;
			case PALO -> PALO;
			case TESTA -> TESTA.get(state.getValue(FACING));
		};
	}

	// ---------------------------------------------------------------- piazzamento: 4 blocchi in un colpo

	@Override
	public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
		BlockPos pos = context.getClickedPos();
		Level level = context.getLevel();
		if (pos.getY() + ALTEZZA - 1 > level.getMaxY()) {
			return null;
		}
		for (int i = 1; i < ALTEZZA; i++) {
			if (!level.getBlockState(pos.above(i)).canBeReplaced(context)) {
				return null;
			}
		}
		// il braccio va verso chi lo piazza: la lampada sta sopra la strada dove sei tu
		return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
	}

	@Override
	public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity by, ItemStack itemStack) {
		for (int i = 1; i < ALTEZZA - 1; i++) {
			level.setBlockAndUpdate(pos.above(i), state.setValue(PEZZO, Pezzo.PALO));
		}
		level.setBlockAndUpdate(pos.above(ALTEZZA - 1), state.setValue(PEZZO, Pezzo.TESTA).setValue(ACCESO, level.isDarkOutside()));
	}

	// ---------------------------------------------------------------- acceso di notte

	@Override
	protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
		if (state.getValue(PEZZO) == Pezzo.TESTA && !level.getBlockTicks().hasScheduledTick(pos, this)) {
			level.scheduleTick(pos, this, CONTROLLO);
		}
		// acceso: lucine intorno per una luce piu' forte sulla strada (vedi LuceDiffusa)
		LuceDiffusa.cambiata(level, pos, oldState, state);
	}

	@Override
	protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		if (state.getValue(PEZZO) != Pezzo.TESTA) {
			return;
		}
		boolean buio = level.isDarkOutside();
		if (state.getValue(ACCESO) != buio) {
			level.setBlock(pos, state.setValue(ACCESO, buio), Block.UPDATE_ALL);
		}
		level.scheduleTick(pos, this, CONTROLLO);
	}

	/** Tolto un pezzo: se la testa era accesa via le lucine (gli altri pezzi spariscono senza passare di qui). */
	@Override
	protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
		super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
		for (int i = 0; i < ALTEZZA; i++) {
			BlockPos p = pos.above(i);
			BlockState s = i == 0 ? state : level.getBlockState(p);
			if (!s.is(this)) {
				break;
			}
			if (s.getValue(PEZZO) == Pezzo.TESTA) {
				if (s.getValue(ACCESO)) {
					LuceDiffusa.tolta(level, p);
				}
				break;
			}
		}
	}

	// ---------------------------------------------------------------- i pezzi stanno insieme

	@Override
	protected BlockState updateShape(
		BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
		Direction directionToNeighbour, BlockPos neighbourPos, BlockState neighbourState, RandomSource random
	) {
		Pezzo pezzo = state.getValue(PEZZO);
		boolean serveSopra = pezzo != Pezzo.TESTA;
		boolean serveSotto = pezzo != Pezzo.BASE;
		if ((directionToNeighbour == Direction.UP && serveSopra && !pezzoSopra(neighbourState))
			|| (directionToNeighbour == Direction.DOWN && serveSotto && !pezzoSotto(neighbourState))) {
			// un pezzo vicino e' sparito: sparisce anche questo (cade il lampione solo dalla base, vedi bottino)
			return Blocks.AIR.defaultBlockState();
		}
		return super.updateShape(state, level, ticks, pos, directionToNeighbour, neighbourPos, neighbourState, random);
	}

	private boolean pezzoSopra(BlockState s) {
		return s.is(this) && s.getValue(PEZZO) != Pezzo.BASE;
	}

	private boolean pezzoSotto(BlockState s) {
		return s.is(this) && s.getValue(PEZZO) != Pezzo.TESTA;
	}

	@Override
	public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
		// in creativa la base non deve lasciare l'oggetto quando rompi un pezzo piu' in alto
		if (!level.isClientSide() && player.preventsBlockDrops() && state.getValue(PEZZO) != Pezzo.BASE) {
			BlockPos sotto = pos.below();
			while (level.getBlockState(sotto).is(this) && level.getBlockState(sotto).getValue(PEZZO) != Pezzo.BASE) {
				sotto = sotto.below();
			}
			BlockState base = level.getBlockState(sotto);
			if (base.is(this)) {
				level.setBlock(sotto, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
				level.levelEvent(player, 2001, sotto, Block.getId(base));
			}
		}
		return super.playerWillDestroy(level, pos, state, player);
	}

	@Override
	protected BlockState rotate(BlockState state, Rotation rotation) {
		return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
	}

	@Override
	protected BlockState mirror(BlockState state, Mirror mirror) {
		return state.rotate(mirror.getRotation(state.getValue(FACING)));
	}
}
