package it.finello76.minecraft.addon.arredamento;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/** Una lampada di casa: si accende col clic destro o con l'interruttore della stanza. */
public interface Lampada {
	BooleanProperty ACCESA = BooleanProperty.create("accesa");

	/** Luce data dal blocco: le lampade alte 2 fanno luce solo dalla meta' con il paralume. */
	static int luce(BlockState state) {
		return state.getValue(ACCESA) ? 15 : 0;
	}

	static void accendi(Level level, BlockPos pos, BlockState state, boolean accesa) {
		if (state.getValue(ACCESA) != accesa) {
			level.setBlock(pos, state.setValue(ACCESA, accesa), Block.UPDATE_ALL);
		}
	}

	static void click(Level level, BlockPos pos, boolean accesa) {
		level.playSound(null, pos, SoundEvents.STONE_BUTTON_CLICK_ON, SoundSource.BLOCKS, 0.4F, accesa ? 1.2F : 0.9F);
	}
}
