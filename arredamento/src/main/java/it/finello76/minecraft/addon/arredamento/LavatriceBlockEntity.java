package it.finello76.minecraft.addon.arredamento;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Clearable;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Il cestello della lavatrice: i panni che ci sono dentro e quanto manca alla fine del lavaggio. */
public class LavatriceBlockEntity extends BlockEntity implements Clearable {
	/** Quanti vestiti ci stanno. */
	public static final int POSTI = 9;
	/** Un lavaggio dura 15 secondi. */
	public static final int DURATA = 300;

	private final NonNullList<ItemStack> items = NonNullList.withSize(POSTI, ItemStack.EMPTY);
	private int tempo;

	public LavatriceBlockEntity(BlockPos pos, BlockState state) {
		super(Arredamento.LAVATRICE_BE, pos, state);
	}

	public NonNullList<ItemStack> getItems() {
		return items;
	}

	/** Parte un lavaggio nuovo. */
	public void avvia() {
		tempo = DURATA;
		setChanged();
	}

	/** Ogni tick a lavatrice accesa: alla fine suona, luccica e si spegne da sola. */
	public static void lava(ServerLevel level, BlockPos pos, BlockState state, LavatriceBlockEntity be) {
		if (be.tempo <= 0) {
			be.tempo = DURATA; // accesa senza passare dal pulsante
		}
		if (--be.tempo == 0) {
			level.setBlock(pos, state.setValue(LavatriceBlock.ACCESA, false), Block.UPDATE_ALL);
			level.playSound(null, pos, SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.BLOCKS, 1.0F, 1.5F);
			Direction d = state.getValue(MobileBlock.FACING);
			level.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5 + d.getStepX() * 0.6, pos.getY() + 0.45, pos.getZ() + 0.5 + d.getStepZ() * 0.6,
				8, 0.25, 0.25, 0.25, 0);
		}
		setChanged(level, pos, state);
	}

	/** Mette un vestito nel cestello; falso se e' pieno. */
	public boolean metti(ItemStack vestito, LivingEntity chi) {
		for (int i = 0; i < POSTI; i++) {
			if (items.get(i).isEmpty()) {
				items.set(i, vestito.consumeAndReturn(1, chi));
				setChanged();
				return true;
			}
		}
		return false;
	}

	/** Toglie tutti i panni dal cestello. */
	public List<ItemStack> riprendi() {
		List<ItemStack> r = new ArrayList<>();
		for (int i = 0; i < POSTI; i++) {
			if (!items.get(i).isEmpty()) {
				r.add(items.get(i));
				items.set(i, ItemStack.EMPTY);
			}
		}
		setChanged();
		return r;
	}

	public boolean vuota() {
		return items.stream().allMatch(ItemStack::isEmpty);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		items.clear();
		ContainerHelper.loadAllItems(input, items);
		tempo = input.getIntOr("Tempo", 0);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		ContainerHelper.saveAllItems(output, items, true);
		output.putInt("Tempo", tempo);
	}

	@Override
	public void clearContent() {
		items.clear();
	}

	@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState state) {
		if (level != null) {
			Containers.dropContents(level, pos, items);
		}
	}
}
