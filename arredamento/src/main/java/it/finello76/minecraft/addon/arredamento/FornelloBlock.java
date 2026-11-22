package it.finello76.minecraft.addon.arredamento;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CampfireCookingRecipe;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipePropertySet;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.Shapes;
import org.jspecify.annotations.Nullable;

/**
 * Fornello della cucina con 4 fuochi, come nella vita vera: prima metti una padella su un fuoco, poi il cibo crudo nella
 * padella. A mani vuote accendi e spegni le fiamme (azzurre, come il gas); accovacciato a mani vuote riprendi il cibo
 * crudo e, quando le padelle sono vuote, le padelle. Acceso, il cibo cuoce e salta fuori davanti al fornello.
 */
public class FornelloBlock extends MobileBlock implements EntityBlock {
	public static final BooleanProperty ACCESO = BooleanProperty.create("acceso");
	/** Una padella su ciascuno dei 4 fuochi. */
	public static final BooleanProperty[] PADELLE = {
		BooleanProperty.create("padella_0"), BooleanProperty.create("padella_1"), BooleanProperty.create("padella_2"), BooleanProperty.create("padella_3") };

	/** Centri dei fuochi in pixel (x, z) nel modello girato a nord: devono restare uguali a tools/GenArredamento.java. */
	public static final double[][] FUOCHI = { { 4.5, 4.5 }, { 11.5, 4.5 }, { 4.5, 11.5 }, { 11.5, 11.5 } };

	public FornelloBlock(BlockBehaviour.Properties properties) {
		super(properties, Shapes.block());
		BlockState s = defaultBlockState().setValue(ACCESO, false);
		for (BooleanProperty p : PADELLE) {
			s = s.setValue(p, false);
		}
		registerDefaultState(s);
	}

	public static int luce(BlockState state) {
		return state.getValue(ACCESO) ? 7 : 0;
	}

	/** Centro del fuoco {@code i} in pixel (x, z) dentro al blocco, per il fornello girato verso {@code davanti}. */
	public static double[] centro(int i, Direction davanti) {
		double x = FUOCHI[i][0], z = FUOCHI[i][1];
		int giri = switch (davanti) {
			case EAST -> 1;
			case SOUTH -> 2;
			case WEST -> 3;
			default -> 0;
		};
		for (int g = 0; g < giri; g++) {
			// come "y": 90 negli stati: un quarto di giro in senso orario visto dall'alto
			double nx = 16 - z;
			z = x;
			x = nx;
		}
		return new double[] { x, z };
	}

	public static boolean padella(BlockState state, int i) {
		return state.getValue(PADELLE[i]);
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(ACCESO);
		builder.add(PADELLE);
	}

	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
		// la padella va su un fuoco libero
		if (stack.is(Arredamento.PADELLA)) {
			for (int i = 0; i < PADELLE.length; i++) {
				if (!padella(state, i)) {
					if (!level.isClientSide()) {
						level.setBlock(pos, state.setValue(PADELLE[i], true), Block.UPDATE_ALL);
						stack.consume(1, player);
						level.playSound(null, pos, SoundEvents.LANTERN_PLACE, SoundSource.BLOCKS, 0.8F, 1.3F);
					}
					return InteractionResult.SUCCESS;
				}
			}
			return InteractionResult.CONSUME; // ci sono gia' 4 padelle
		}
		// il cibo crudo va in una padella vuota
		if (level.getBlockEntity(pos) instanceof FornelloBlockEntity fornello
			&& level.recipeAccess().propertySet(RecipePropertySet.CAMPFIRE_INPUT).test(stack)) {
			if (level instanceof ServerLevel server) {
				int libera = -1;
				boolean qualchePadella = false;
				for (int i = 0; i < PADELLE.length && libera < 0; i++) {
					if (padella(state, i)) {
						qualchePadella = true;
						if (fornello.getItems().get(i).isEmpty()) {
							libera = i;
						}
					}
				}
				if (libera < 0) {
					player.sendOverlayMessage(Component.translatable(qualchePadella ? "arredamento.fornello.padelle_piene" : "arredamento.fornello.serve_padella"));
					return InteractionResult.CONSUME;
				}
				if (fornello.metti(server, player, stack, libera)) {
					level.playSound(null, pos, SoundEvents.CAMPFIRE_CRACKLE, SoundSource.BLOCKS, 0.6F, 1.4F);
					return InteractionResult.SUCCESS_SERVER;
				}
			}
			return InteractionResult.CONSUME;
		}
		return InteractionResult.TRY_WITH_EMPTY_HAND;
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
		if (level.isClientSide()) {
			return InteractionResult.SUCCESS;
		}
		if (player.isShiftKeyDown() && level.getBlockEntity(pos) instanceof FornelloBlockEntity fornello) {
			if (!fornello.vuoto()) {
				// prima il cibo crudo...
				fornello.riprendi().forEach(s -> dai(level, player, s));
				return InteractionResult.SUCCESS;
			}
			// ...poi le padelle vuote
			int padelle = 0;
			BlockState s = state;
			for (BooleanProperty p : PADELLE) {
				if (s.getValue(p)) {
					padelle++;
					s = s.setValue(p, false);
				}
			}
			if (padelle > 0) {
				level.setBlock(pos, s, Block.UPDATE_ALL);
				dai(level, player, new ItemStack(Arredamento.PADELLA, padelle));
				level.playSound(null, pos, SoundEvents.LANTERN_BREAK, SoundSource.BLOCKS, 0.6F, 1.3F);
				return InteractionResult.SUCCESS;
			}
		}
		boolean acceso = !state.getValue(ACCESO);
		level.setBlock(pos, state.setValue(ACCESO, acceso), Block.UPDATE_ALL);
		level.playSound(null, pos, acceso ? SoundEvents.FLINTANDSTEEL_USE : SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, acceso ? 0.8F : 0.3F, acceso ? 1.2F : 1.8F);
		return InteractionResult.SUCCESS;
	}

	private static void dai(Level level, Player player, ItemStack s) {
		if (!player.getInventory().add(s)) {
			Containers.dropItemStack(level, player.getX(), player.getY(), player.getZ(), s);
		}
	}

	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		if (!state.getValue(ACCESO)) {
			return;
		}
		boolean[] pieni = new boolean[FUOCHI.length];
		if (level.getBlockEntity(pos) instanceof FornelloBlockEntity fornello) {
			for (int i = 0; i < FUOCHI.length; i++) {
				pieni[i] = !fornello.getItems().get(i).isEmpty();
			}
		}
		Direction davanti = state.getValue(FACING);
		for (int i = 0; i < FUOCHI.length; i++) {
			double[] c = centro(i, davanti);
			double x = pos.getX() + c[0] / 16;
			double z = pos.getZ() + c[1] / 16;
			if (random.nextFloat() < 0.15F) {
				// fiammelle azzurre del gas (sotto la padella escono dai bordi)
				double a = random.nextDouble() * Math.PI * 2;
				double r = padella(state, i) ? 0.2 : 0.12;
				level.addParticle(ParticleTypes.SOUL_FIRE_FLAME, x + Math.cos(a) * r, pos.getY() + 1.03, z + Math.sin(a) * r, 0, 0.005, 0);
			}
			if (pieni[i] && random.nextFloat() < 0.3F) {
				// il cibo fuma mentre cuoce
				level.addParticle(ParticleTypes.SMOKE, x, pos.getY() + 1.2, z, 0, 0.01, 0);
			}
		}
		if ((pieni[0] || pieni[1] || pieni[2] || pieni[3]) && random.nextInt(5) == 0) {
			level.playLocalSound(pos, SoundEvents.CAMPFIRE_CRACKLE, SoundSource.BLOCKS, 0.6F, 1.6F + random.nextFloat() * 0.3F, false);
		}
	}

	@Override
	public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new FornelloBlockEntity(pos, state);
	}

	@Override
	@SuppressWarnings("unchecked")
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		if (!(level instanceof ServerLevel server) || type != Arredamento.FORNELLO_BE) {
			return null;
		}
		if (state.getValue(ACCESO)) {
			RecipeManager.CachedCheck<SingleRecipeInput, CampfireCookingRecipe> ricette = RecipeManager.createCheck(RecipeType.CAMPFIRE_COOKING);
			return (BlockEntityTicker<T>) (BlockEntityTicker<FornelloBlockEntity>) (l, p, s, be) -> FornelloBlockEntity.cuoci(server, p, s, be, ricette);
		}
		return (BlockEntityTicker<T>) (BlockEntityTicker<FornelloBlockEntity>) FornelloBlockEntity::raffredda;
	}
}
