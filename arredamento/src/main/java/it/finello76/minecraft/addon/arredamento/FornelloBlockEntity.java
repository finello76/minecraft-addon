package it.finello76.minecraft.addon.arredamento;

import com.mojang.logging.LogUtils;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.Clearable;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CampfireCookingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.slf4j.Logger;

/**
 * I 4 fuochi del fornello: come sul falo', il cibo crudo (nelle padelle) quando il fornello e' acceso si cuoce (3 volte piu'
 * in fretta del falo') e salta fuori davanti al fornello.
 */
public class FornelloBlockEntity extends BlockEntity implements Clearable {
	private static final Logger LOGGER = LogUtils.getLogger();
	public static final int FUOCHI = 4;
	/** Il fornello cuoce piu' in fretta del falo'. */
	public static final int VELOCITA = 3;

	private final NonNullList<ItemStack> items = NonNullList.withSize(FUOCHI, ItemStack.EMPTY);
	private final int[] progresso = new int[FUOCHI];
	private final int[] tempo = new int[FUOCHI];

	public FornelloBlockEntity(BlockPos pos, BlockState state) {
		super(Arredamento.FORNELLO_BE, pos, state);
	}

	public NonNullList<ItemStack> getItems() {
		return items;
	}

	/** Ogni tick a fornello acceso: il cibo cuoce e quando e' pronto salta fuori davanti. */
	public static void cuoci(ServerLevel level, BlockPos pos, BlockState state, FornelloBlockEntity be,
		RecipeManager.CachedCheck<SingleRecipeInput, CampfireCookingRecipe> ricette) {
		boolean cambiato = false;
		for (int i = 0; i < FUOCHI; i++) {
			ItemStack crudo = be.items.get(i);
			if (crudo.isEmpty()) {
				continue;
			}
			cambiato = true;
			be.progresso[i]++;
			if (be.progresso[i] >= be.tempo[i]) {
				SingleRecipeInput input = new SingleRecipeInput(crudo);
				ItemStack cotto = ricette.getRecipeFor(input, level).map(r -> r.value().assemble(input)).orElse(crudo);
				if (cotto.isItemEnabled(level.enabledFeatures())) {
					Direction davanti = state.getValue(MobileBlock.FACING);
					ItemEntity e = new ItemEntity(level, pos.getX() + 0.5 + davanti.getStepX() * 0.7, pos.getY() + 1.0, pos.getZ() + 0.5 + davanti.getStepZ() * 0.7, cotto,
						davanti.getStepX() * 0.08, 0.2, davanti.getStepZ() * 0.08);
					e.setDefaultPickUpDelay();
					level.addFreshEntity(e);
					be.items.set(i, ItemStack.EMPTY);
					level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.3F, 1.6F);
					level.sendBlockUpdated(pos, state, state, 3);
					level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(state));
				}
			}
		}
		if (cambiato) {
			setChanged(level, pos, state);
		}
	}

	/** A fornello spento il cibo si raffredda piano piano (come sul falo'). */
	public static void raffredda(Level level, BlockPos pos, BlockState state, FornelloBlockEntity be) {
		boolean cambiato = false;
		for (int i = 0; i < FUOCHI; i++) {
			if (be.progresso[i] > 0) {
				cambiato = true;
				be.progresso[i] = Mth.clamp(be.progresso[i] - 2, 0, be.tempo[i]);
			}
		}
		if (cambiato) {
			setChanged(level, pos, state);
		}
	}

	/** Mette un pezzo di cibo crudo nella padella del fuoco {@code i}; falso se non si cuoce o la padella e' piena. */
	public boolean metti(ServerLevel level, LivingEntity chi, ItemStack cibo, int i) {
		if (!items.get(i).isEmpty()) {
			return false;
		}
		Optional<RecipeHolder<CampfireCookingRecipe>> ricetta = level.recipeAccess()
			.getRecipeFor(RecipeType.CAMPFIRE_COOKING, new SingleRecipeInput(cibo), level);
		if (ricetta.isEmpty()) {
			return false;
		}
		tempo[i] = Math.max(20, ricetta.get().value().cookingTime() / VELOCITA);
		progresso[i] = 0;
		items.set(i, cibo.consumeAndReturn(1, chi));
		level.gameEvent(GameEvent.BLOCK_CHANGE, getBlockPos(), GameEvent.Context.of(chi, getBlockState()));
		aggiorna();
		return true;
	}

	/** Toglie tutto il cibo dai fuochi (accovacciato a mani vuote). */
	public List<ItemStack> riprendi() {
		List<ItemStack> r = new ArrayList<>();
		for (int i = 0; i < FUOCHI; i++) {
			if (!items.get(i).isEmpty()) {
				r.add(items.get(i));
				items.set(i, ItemStack.EMPTY);
				progresso[i] = 0;
			}
		}
		if (!r.isEmpty()) {
			aggiorna();
		}
		return r;
	}

	public boolean vuoto() {
		return items.stream().allMatch(ItemStack::isEmpty);
	}

	private void aggiorna() {
		setChanged();
		getLevel().sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), 3);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		items.clear();
		ContainerHelper.loadAllItems(input, items);
		input.getIntArray("Progresso").ifPresentOrElse(a -> System.arraycopy(a, 0, progresso, 0, Math.min(FUOCHI, a.length)), () -> Arrays.fill(progresso, 0));
		input.getIntArray("Tempo").ifPresentOrElse(a -> System.arraycopy(a, 0, tempo, 0, Math.min(FUOCHI, a.length)), () -> Arrays.fill(tempo, 0));
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		ContainerHelper.saveAllItems(output, items, true);
		output.putIntArray("Progresso", progresso);
		output.putIntArray("Tempo", tempo);
	}

	@Override
	public ClientboundBlockEntityDataPacket getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	@Override
	public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
		// al client basta sapere cosa c'e' sui fuochi, per disegnarlo
		try (ProblemReporter.ScopedCollector reporter = new ProblemReporter.ScopedCollector(problemPath(), LOGGER)) {
			TagValueOutput output = TagValueOutput.createWithContext(reporter, registries);
			ContainerHelper.saveAllItems(output, items, true);
			return output.buildResult();
		}
	}

	@Override
	public void clearContent() {
		items.clear();
	}

	@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState state) {
		if (level != null) {
			Containers.dropContents(level, pos, items);
			// e le padelle che c'erano sui fuochi
			int padelle = 0;
			for (int i = 0; i < FUOCHI; i++) {
				if (state.hasProperty(FornelloBlock.PADELLE[i]) && FornelloBlock.padella(state, i)) {
					padelle++;
				}
			}
			if (padelle > 0) {
				Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), new ItemStack(Arredamento.PADELLA, padelle));
			}
		}
	}
}
