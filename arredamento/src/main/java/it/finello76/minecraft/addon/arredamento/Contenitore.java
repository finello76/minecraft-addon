package it.finello76.minecraft.addon.arredamento;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/** Un mobile con dentro un inventario (cassetti, frigorifero, armadio). OPEN = aperto mentre qualcuno ci guarda dentro. */
public interface Contenitore extends EntityBlock {
	BooleanProperty OPEN = BlockStateProperties.OPEN;

	/** Righe da 9 caselle (da 1 a 6). */
	int righe();

	SoundEvent suonoApri();

	SoundEvent suonoChiudi();

	static InteractionResult apri(Level level, BlockPos pos, Player player) {
		if (level instanceof ServerLevel && level.getBlockEntity(pos) instanceof MobileContenitoreBlockEntity mobile) {
			player.openMenu(mobile);
		}
		return InteractionResult.SUCCESS;
	}

	static void ricontrolla(ServerLevel level, BlockPos pos) {
		if (level.getBlockEntity(pos) instanceof MobileContenitoreBlockEntity mobile) {
			mobile.ricontrolla();
		}
	}

	static int segnale(Level level, BlockPos pos) {
		return AbstractContainerMenu.getRedstoneSignalFromBlockEntity(level.getBlockEntity(pos));
	}

	/** Usato per far partire il suono davanti al mobile. */
	static Direction davanti(BlockState state) {
		return state.hasProperty(MobileBlock.FACING) ? state.getValue(MobileBlock.FACING) : Direction.NORTH;
	}
}
