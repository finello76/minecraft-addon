package it.finello76.minecraft.addon.amico.gadget;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/** Ricorda dov'e' il portale gemello (nella meta' bassa del portale). */
public class PortaleBlockEntity extends BlockEntity {
	private @Nullable BlockPos gemello;

	public PortaleBlockEntity(final BlockPos pos, final BlockState state) {
		super(ModGadget.PORTALE_BLOCK_ENTITY, pos, state);
	}

	public @Nullable BlockPos getGemello() {
		return this.gemello;
	}

	public void setGemello(final @Nullable BlockPos gemello) {
		this.gemello = gemello == null ? null : gemello.immutable();
		this.setChanged();
	}

	@Override
	protected void saveAdditional(final ValueOutput output) {
		super.saveAdditional(output);
		output.storeNullable("Gemello", BlockPos.CODEC, this.gemello);
	}

	@Override
	protected void loadAdditional(final ValueInput input) {
		super.loadAdditional(input);
		this.gemello = input.read("Gemello", BlockPos.CODEC).orElse(null);
	}
}
