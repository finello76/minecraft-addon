package it.finello76.minecraft.addon.piston;

import it.finello76.minecraft.addon.block.ElevatorCabinBlock;
import it.finello76.minecraft.addon.block.SuperGlueBlock;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Regole di "appiccicosita'" condivise dai pistoni vanilla (via mixin) e dai super pistoni. */
public final class Glue {
	/** Limite vanilla di blocchi spostabili da un pistone. */
	public static final int NORMAL_LIMIT = 12;
	/** Limite quando nella struttura c'e' almeno un blocco di super colla. */
	public static final int GLUE_LIMIT = 64;

	private Glue() {
	}

	public static boolean isGlue(BlockState state) {
		return state.getBlock() instanceof SuperGlueBlock;
	}

	/**
	 * La cabina dell'ascensore conta come "appiccicosa" solo verso colla, slime e miele: cosi' si porta dietro
	 * la piattaforma incollata, ma non le pareti del vano.
	 */
	public static boolean isCabin(BlockState state) {
		return state.getBlock() instanceof ElevatorCabinBlock;
	}

	public static boolean isSticky(BlockState state) {
		return state.is(Blocks.SLIME_BLOCK) || state.is(Blocks.HONEY_BLOCK) || isGlue(state) || isCabin(state);
	}

	public static boolean canStickToEachOther(BlockState a, BlockState b) {
		if (isCabin(a) || isCabin(b)) {
			BlockState other = isCabin(a) ? b : a;
			return isGlue(other) || other.is(Blocks.SLIME_BLOCK) || other.is(Blocks.HONEY_BLOCK);
		}
		if (isGlue(a) || isGlue(b)) {
			return true;
		}
		if (a.is(Blocks.HONEY_BLOCK) && b.is(Blocks.SLIME_BLOCK)) {
			return false;
		}
		if (a.is(Blocks.SLIME_BLOCK) && b.is(Blocks.HONEY_BLOCK)) {
			return false;
		}
		return isSticky(a) || isSticky(b);
	}

	/**
	 * Regola per la piattaforma dell'ascensore: si attaccano tra loro solo cabina, super colla, slime e miele.
	 * Cosi' la piattaforma non si porta dietro le pareti del vano o il pavimento su cui appoggia.
	 */
	public static boolean canStickOnPlatform(BlockState a, BlockState b) {
		return isSticky(a) && isSticky(b) && canStickToEachOther(a, b);
	}

	public static boolean containsGlue(Level level, List<BlockPos> positions) {
		for (BlockPos pos : positions) {
			if (isGlue(level.getBlockState(pos))) {
				return true;
			}
		}
		return false;
	}
}
