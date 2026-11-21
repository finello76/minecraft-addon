package it.finello76.minecraft.addon.arredamento;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.ContainerUser;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.ContainerOpenersCounter;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** L'inventario dei mobili (come un barile): la grandezza la decide il blocco, e mentre e' aperto il mobile si apre. */
public class MobileContenitoreBlockEntity extends RandomizableContainerBlockEntity {
	private static final MenuType<?>[] MENU = {
		MenuType.GENERIC_9x1, MenuType.GENERIC_9x2, MenuType.GENERIC_9x3, MenuType.GENERIC_9x4, MenuType.GENERIC_9x5, MenuType.GENERIC_9x6 };

	private final int righe;
	private NonNullList<ItemStack> items;

	private final ContainerOpenersCounter aperture = new ContainerOpenersCounter() {
		@Override
		protected void onOpen(Level level, BlockPos pos, BlockState state) {
			suona(state, true);
			cambia(state, true);
		}

		@Override
		protected void onClose(Level level, BlockPos pos, BlockState state) {
			suona(state, false);
			cambia(state, false);
		}

		@Override
		protected void openerCountChanged(Level level, BlockPos pos, BlockState blockState, int previous, int current) {
		}

		@Override
		public boolean isOwnContainer(Player player) {
			return player.containerMenu instanceof ChestMenu menu && menu.getContainer() == MobileContenitoreBlockEntity.this;
		}
	};

	public MobileContenitoreBlockEntity(BlockPos pos, BlockState state) {
		super(Arredamento.CONTENITORE, pos, state);
		this.righe = state.getBlock() instanceof Contenitore c ? c.righe() : 3;
		this.items = NonNullList.withSize(righe * 9, ItemStack.EMPTY);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		if (!trySaveLootTable(output)) {
			ContainerHelper.saveAllItems(output, items);
		}
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		items = NonNullList.withSize(getContainerSize(), ItemStack.EMPTY);
		if (!tryLoadLootTable(input)) {
			ContainerHelper.loadAllItems(input, items);
		}
	}

	@Override
	public int getContainerSize() {
		return righe * 9;
	}

	@Override
	protected NonNullList<ItemStack> getItems() {
		return items;
	}

	@Override
	protected void setItems(NonNullList<ItemStack> items) {
		this.items = items;
	}

	@Override
	protected Component getDefaultName() {
		return Component.translatable(getBlockState().getBlock().getDescriptionId());
	}

	@Override
	protected AbstractContainerMenu createMenu(int containerId, Inventory inventory) {
		return new ChestMenu(MENU[righe - 1], containerId, inventory, this, righe);
	}

	@Override
	public void startOpen(ContainerUser user) {
		if (!remove && !user.getLivingEntity().isSpectator()) {
			aperture.incrementOpeners(user.getLivingEntity(), getLevel(), getBlockPos(), getBlockState(), user.getContainerInteractionRange());
		}
	}

	@Override
	public void stopOpen(ContainerUser user) {
		if (!remove && !user.getLivingEntity().isSpectator()) {
			aperture.decrementOpeners(user.getLivingEntity(), getLevel(), getBlockPos(), getBlockState());
		}
	}

	@Override
	public List<ContainerUser> getEntitiesWithContainerOpen() {
		return aperture.getEntitiesWithContainerOpen(getLevel(), getBlockPos());
	}

	public void ricontrolla() {
		if (!remove) {
			aperture.recheckOpeners(getLevel(), getBlockPos(), getBlockState());
		}
	}

	private void cambia(BlockState state, boolean aperto) {
		if (state.hasProperty(Contenitore.OPEN)) {
			level.setBlockAndUpdate(getBlockPos(), state.setValue(Contenitore.OPEN, aperto));
		}
	}

	private void suona(BlockState state, boolean apri) {
		if (!(state.getBlock() instanceof Contenitore c)) {
			return;
		}
		SoundEvent suono = apri ? c.suonoApri() : c.suonoChiudi();
		Direction d = Contenitore.davanti(state);
		double x = worldPosition.getX() + 0.5 + d.getStepX() / 2.0;
		double y = worldPosition.getY() + 0.5;
		double z = worldPosition.getZ() + 0.5 + d.getStepZ() / 2.0;
		level.playSound(null, x, y, z, suono, SoundSource.BLOCKS, 0.5F, level.getRandom().nextFloat() * 0.1F + 0.9F);
	}
}
