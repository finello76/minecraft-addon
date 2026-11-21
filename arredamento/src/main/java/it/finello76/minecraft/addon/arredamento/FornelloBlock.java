package it.finello76.minecraft.addon.arredamento;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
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
 * Fornello della cucina con 4 fuochi: col cibo crudo in mano lo appoggi su un fuoco libero, a mani vuote accendi e spegni
 * le fiamme (azzurre, come il gas), accovacciato a mani vuote riprendi il cibo. Acceso, il cibo cuoce e salta fuori
 * davanti al fornello.
 */
public class FornelloBlock extends MobileBlock implements EntityBlock {
	public static final BooleanProperty ACCESO = BooleanProperty.create("acceso");

	/** Centri dei fuochi in pixel (x, z): sono simmetrici, valgono per ogni verso del fornello. */
	public static final double[][] FUOCHI = { { 4.5, 4.5 }, { 11.5, 4.5 }, { 4.5, 11.5 }, { 11.5, 11.5 } };

	public FornelloBlock(BlockBehaviour.Properties properties) {
		super(properties, Shapes.block());
		registerDefaultState(defaultBlockState().setValue(ACCESO, false));
	}

	public static int luce(BlockState state) {
		return state.getValue(ACCESO) ? 7 : 0;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(ACCESO);
	}

	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
		if (level.getBlockEntity(pos) instanceof FornelloBlockEntity fornello
			&& level.recipeAccess().propertySet(RecipePropertySet.CAMPFIRE_INPUT).test(stack)) {
			if (level instanceof ServerLevel server && fornello.metti(server, player, stack)) {
				level.playSound(null, pos, SoundEvents.CAMPFIRE_CRACKLE, SoundSource.BLOCKS, 0.6F, 1.4F);
				return InteractionResult.SUCCESS_SERVER;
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
		if (player.isShiftKeyDown() && level.getBlockEntity(pos) instanceof FornelloBlockEntity fornello && !fornello.vuoto()) {
			for (ItemStack s : fornello.riprendi()) {
				if (!player.getInventory().add(s)) {
					net.minecraft.world.Containers.dropItemStack(level, player.getX(), player.getY(), player.getZ(), s);
				}
			}
			return InteractionResult.SUCCESS;
		}
		boolean acceso = !state.getValue(ACCESO);
		level.setBlock(pos, state.setValue(ACCESO, acceso), Block.UPDATE_ALL);
		level.playSound(null, pos, acceso ? SoundEvents.FLINTANDSTEEL_USE : SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, acceso ? 0.8F : 0.3F, acceso ? 1.2F : 1.8F);
		return InteractionResult.SUCCESS;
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
		for (int i = 0; i < FUOCHI.length; i++) {
			double x = pos.getX() + FUOCHI[i][0] / 16;
			double z = pos.getZ() + FUOCHI[i][1] / 16;
			if (random.nextFloat() < 0.15F) {
				// fiammelle azzurre del gas
				double a = random.nextDouble() * Math.PI * 2;
				level.addParticle(ParticleTypes.SOUL_FIRE_FLAME, x + Math.cos(a) * 0.12, pos.getY() + 1.03, z + Math.sin(a) * 0.12, 0, 0.005, 0);
			}
			if (pieni[i] && random.nextFloat() < 0.3F) {
				// il cibo fuma mentre cuoce
				level.addParticle(ParticleTypes.SMOKE, x, pos.getY() + 1.15, z, 0, 0.01, 0);
			}
		}
		if ((pieni[0] || pieni[1] || pieni[2] || pieni[3]) && random.nextInt(6) == 0) {
			level.playLocalSound(pos, SoundEvents.CAMPFIRE_CRACKLE, SoundSource.BLOCKS, 0.5F, 1.5F + random.nextFloat() * 0.3F, false);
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
