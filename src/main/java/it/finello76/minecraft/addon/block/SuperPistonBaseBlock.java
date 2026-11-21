package it.finello76.minecraft.addon.block;

import it.finello76.minecraft.addon.piston.PistonMover;
import it.finello76.minecraft.addon.piston.SuperStructureResolver;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.SignalGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.piston.PistonMovingBlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * Base comune dei super pistoni (tutti appiccicosi).
 * A differenza del pistone vanilla puo' avere piu' bracci, che escono e rientrano tutti insieme:
 * se anche un solo braccio e' bloccato (ossidiana, troppi blocchi...) il pistone non si estende.
 * <p>
 * Il blocco base resta fermo anche quando si ritrae (il vanilla invece lo trasforma in un blocco in movimento):
 * cosi' funziona con qualsiasi numero di bracci.
 */
public abstract class SuperPistonBaseBlock extends Block {
	public static final BooleanProperty EXTENDED = BlockStateProperties.EXTENDED;
	public static final int TRIGGER_EXTEND = 0;
	public static final int TRIGGER_CONTRACT = 1;

	private final boolean gentle;
	private final Map<BlockState, VoxelShape> extendedShapes = new HashMap<>();

	protected SuperPistonBaseBlock(BlockBehaviour.Properties properties, boolean gentle) {
		super(properties);
		this.gentle = gentle;
	}

	/** Direzione "avanti" del pistone. */
	public abstract Direction getFacing(BlockState state);

	/** Direzioni (nel mondo) dei bracci che spingono. */
	public abstract List<Direction> getArmDirections(BlockState state);

	public boolean isGentle() {
		return this.gentle;
	}

	/** Da chiamare nel costruttore delle sottoclassi, dopo {@code registerDefaultState}. */
	protected void buildShapes() {
		for (BlockState state : this.stateDefinition.getPossibleStates()) {
			if (state.getValue(EXTENDED)) {
				this.extendedShapes.put(state, recessedShape(this.getArmDirections(state)));
			}
		}
	}

	/** Da esteso il blocco base e' "scavato" di 4 pixel su ogni lato da cui esce un braccio. */
	private static VoxelShape recessedShape(List<Direction> arms) {
		return Block.box(
			arms.contains(Direction.WEST) ? 4 : 0,
			arms.contains(Direction.DOWN) ? 4 : 0,
			arms.contains(Direction.NORTH) ? 4 : 0,
			arms.contains(Direction.EAST) ? 12 : 16,
			arms.contains(Direction.UP) ? 12 : 16,
			arms.contains(Direction.SOUTH) ? 12 : 16
		);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return state.getValue(EXTENDED) ? this.extendedShapes.getOrDefault(state, Shapes.block()) : Shapes.block();
	}

	@Override
	protected boolean useShapeForLightOcclusion(BlockState state) {
		return state.getValue(EXTENDED);
	}

	@Override
	protected boolean isPathfindable(BlockState state, PathComputationType type) {
		return false;
	}

	// ---------------------------------------------------------------- redstone

	@Override
	public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity by, ItemStack itemStack) {
		if (!level.isClientSide()) {
			this.checkIfExtend(level, pos, state);
		}
	}

	@Override
	protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, @Nullable Orientation orientation, boolean movedByPiston) {
		if (!level.isClientSide()) {
			this.checkIfExtend(level, pos, state);
		}
	}

	@Override
	protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
		if (!oldState.is(state.getBlock())) {
			if (!level.isClientSide() && level.getBlockEntity(pos) == null) {
				this.checkIfExtend(level, pos, state);
			}
		}
	}

	private void checkIfExtend(Level level, BlockPos pos, BlockState state) {
		boolean powered = this.hasNeighborSignal(level, pos, state);
		if (powered && !state.getValue(EXTENDED)) {
			if (this.planExtension(level, pos, state) != null) {
				level.blockEvent(pos, this, TRIGGER_EXTEND, 0);
			}
		} else if (!powered && state.getValue(EXTENDED)) {
			level.blockEvent(pos, this, TRIGGER_CONTRACT, 0);
		}
	}

	/** Come il pistone vanilla (compresa la "quasi-connettivita'" dal blocco sopra), ma ignora i lati con un braccio. */
	private boolean hasNeighborSignal(SignalGetter level, BlockPos pos, BlockState state) {
		List<Direction> arms = this.getArmDirections(state);
		for (Direction direction : Direction.values()) {
			if (!arms.contains(direction) && level.hasSignal(pos.relative(direction), direction)) {
				return true;
			}
		}

		if (level.hasSignal(pos, Direction.DOWN)) {
			return true;
		}

		BlockPos above = pos.above();
		for (Direction direction : Direction.values()) {
			if (direction != Direction.DOWN && level.hasSignal(above.relative(direction), direction)) {
				return true;
			}
		}

		return false;
	}

	// ---------------------------------------------------------------- movimento

	@Override
	protected boolean triggerEvent(BlockState state, Level level, BlockPos pos, int b0, int b1) {
		BlockState extendedState = state.setValue(EXTENDED, true);
		if (!level.isClientSide()) {
			boolean powered = this.hasNeighborSignal(level, pos, state);
			if (powered && b0 == TRIGGER_CONTRACT) {
				level.setBlock(pos, extendedState, 2);
				return false;
			}
			if (!powered && b0 == TRIGGER_EXTEND) {
				return false;
			}
		}

		RandomSource random = level.getRandom();
		if (b0 == TRIGGER_EXTEND) {
			if (state.getValue(EXTENDED)) {
				return false;
			}
			List<SuperStructureResolver> plan = this.planExtension(level, pos, state);
			if (plan == null) {
				return false;
			}

			PistonMover.move(level, pos, plan, true, this::movingHeadState, this.headBlock(), false);
			level.setBlock(pos, extendedState, 67);
			level.playSound(null, pos, SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 0.5F, random.nextFloat() * 0.25F + 0.6F);
			level.gameEvent(GameEvent.BLOCK_ACTIVATE, pos, GameEvent.Context.of(extendedState));
		} else if (b0 == TRIGGER_CONTRACT) {
			if (!state.getValue(EXTENDED)) {
				return false;
			}
			BlockState retracted = this.retract(level, pos, state);
			level.playSound(null, pos, SoundEvents.PISTON_CONTRACT, SoundSource.BLOCKS, 0.5F, random.nextFloat() * 0.15F + 0.6F);
			level.gameEvent(GameEvent.BLOCK_DEACTIVATE, pos, GameEvent.Context.of(retracted));
		}

		return true;
	}

	/** Calcola la spinta di tutti i bracci; null se anche uno solo non puo' spingere. */
	private @Nullable List<SuperStructureResolver> planExtension(Level level, BlockPos pos, BlockState state) {
		List<SuperStructureResolver> resolvers = new ArrayList<>();
		List<BlockPos> heads = new ArrayList<>();
		for (Direction direction : this.getArmDirections(state)) {
			SuperStructureResolver resolver = new SuperStructureResolver(level, pos, direction, true, this.gentle);
			if (!resolver.resolve()) {
				return null;
			}
			resolvers.add(resolver);
			heads.add(pos.relative(direction));
		}
		return SuperStructureResolver.compatible(resolvers, heads) ? resolvers : null;
	}

	private BlockState retract(Level level, BlockPos pos, BlockState state) {
		List<Direction> arms = this.getArmDirections(state);

		// Impulso brevissimo: se una testa sta ancora uscendo, la animazione viene chiusa subito.
		for (Direction direction : arms) {
			if (level.getBlockEntity(pos.relative(direction)) instanceof PistonMovingBlockEntity moving) {
				moving.finalTick();
			}
		}

		// Prima si "spegne" la base (senza aggiornare le forme, altrimenti le teste si romperebbero con le particelle)...
		BlockState retracted = state.setValue(EXTENDED, false);
		level.setBlock(pos, retracted, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);

		// ...poi si tolgono le teste e si decide quali bracci tirano indietro un blocco.
		List<Direction> pullingArms = new ArrayList<>();
		for (Direction direction : arms) {
			BlockPos armPos = pos.relative(direction);
			BlockPos pulledPos = pos.relative(direction, 2);
			BlockState pulled = level.getBlockState(pulledPos);
			boolean pull = false;

			if (this.gentle
				&& pulled.is(Blocks.MOVING_PISTON)
				&& level.getBlockEntity(pulledPos) instanceof PistonMovingBlockEntity riding
				&& riding.getDirection() == direction
				&& riding.isExtending()
				&& isRiderState(riding.getMovedState(), level, pulledPos, direction)) {
				// impulso brevissimo mentre una torcia stava salendo sulla testa: la rimette subito sulla base
				BlockState rider = riding.getMovedState();
				level.setBlock(pulledPos, Blocks.AIR.defaultBlockState(), 276);
				level.setBlock(armPos, rider, Block.UPDATE_ALL);
				continue;
			}

			if (pulled.is(Blocks.MOVING_PISTON)
				&& level.getBlockEntity(pulledPos) instanceof PistonMovingBlockEntity moving
				&& moving.getDirection() == direction
				&& moving.isExtending()) {
				// il blocco spinto non era ancora arrivato: lo lascia li' (come il pistone appiccicoso vanilla)
				moving.finalTick();
			} else if (!pulled.isAir()
				&& SuperStructureResolver.isPushable(pulled, level, pulledPos, direction.getOpposite(), false, direction)
				&& (pulled.getPistonPushReaction() == PushReaction.PUSH_PULL || pulled.is(Blocks.PISTON) || pulled.is(Blocks.STICKY_PISTON))) {
				pull = true;
			} else if (this.gentle && SuperStructureResolver.hasRiderOnHead(level, pos, direction)) {
				// pistone delicato: la torcia (o leva, redstone...) appoggiata sulla testa torna giu' sulla base
				pull = true;
			}

			BlockState armState = level.getBlockState(armPos);
			boolean ownHead = armState.getBlock() instanceof SuperPistonHeadBlock && armState.getValue(SuperPistonHeadBlock.FACING) == direction;
			if (pull) {
				if (ownHead) {
					level.setBlock(armPos, Blocks.AIR.defaultBlockState(), 276);
				}
				pullingArms.add(direction);
			} else if (ownHead) {
				level.removeBlock(armPos, false);
			}
		}

		List<SuperStructureResolver> pulls = new ArrayList<>();
		for (Direction direction : pullingArms) {
			SuperStructureResolver resolver = new SuperStructureResolver(level, pos, direction, false, this.gentle);
			if (resolver.resolve()) {
				pulls.add(resolver);
				if (!SuperStructureResolver.compatible(pulls, List.of())) {
					pulls.remove(pulls.size() - 1);
				}
			}
		}
		if (!pulls.isEmpty()) {
			PistonMover.move(level, pos, pulls, false, null, this.headBlock(), false);
		}

		level.updateNeighborsAt(pos, this);
		retracted.updateNeighbourShapes(level, pos, 2);
		return retracted;
	}

	/** Oggetto fragile che (arrivato in {@code pos}) starebbe attaccato alla testa del braccio {@code direction}. */
	private static boolean isRiderState(BlockState state, Level level, BlockPos pos, Direction direction) {
		if (!it.finello76.minecraft.addon.piston.Attachments.isFragile(state, level, pos)) {
			return false;
		}
		Direction supportDir = it.finello76.minecraft.addon.piston.Attachments.supportDirection(state);
		return supportDir == direction.getOpposite();
	}

	private BlockState movingHeadState(Direction direction) {
		// La testa viaggia "corta" (senza il pezzo di braccio che entra nella base); diventa lunga quando arriva.
		return this.headBlock()
			.defaultBlockState()
			.setValue(SuperPistonHeadBlock.FACING, direction)
			.setValue(SuperPistonHeadBlock.SHORT, true)
			.setValue(SuperPistonHeadBlock.GENTLE, this.gentle);
	}

	private Block headBlock() {
		return it.finello76.minecraft.addon.ModBlocks.TESTA_PISTONE;
	}
}
