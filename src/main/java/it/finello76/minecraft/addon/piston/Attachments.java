package it.finello76.minecraft.addon.piston;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.BaseCoralWallFanBlock;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.HangingRootsBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.RedstoneWallTorchBlock;
import net.minecraft.world.level.block.SporeBlossomBlock;
import net.minecraft.world.level.block.TripWireHookBlock;
import net.minecraft.world.level.block.WallTorchBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.PushReaction;
import org.jspecify.annotations.Nullable;

/** Riconosce gli oggetti "appoggiati" che il pistone delicato si porta dietro, e capisce a quale blocco sono attaccati. */
public final class Attachments {
	private Attachments() {
	}

	/** Oggetti che un pistone normale romperebbe (torce, redstone, leve, pulsanti, fiori...) piu' i binari. */
	public static boolean isFragile(BlockState state, Level level, BlockPos pos) {
		// (acqua, lava, erba alta, neve sottile... sono "sostituibili": il pistone li puo' semplicemente rompere)
		if (state.isAir() || state.canBeReplaced() || state.hasBlockEntity()) {
			return false;
		}
		if (state.is(BlockTags.FIRE) || state.getDestroySpeed(level, pos) < 0.0F) {
			return false;
		}
		// Porte, fiori alti, letti...: sono fatti di due blocchi che non si possono spostare uno alla volta.
		if (state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF) || state.hasProperty(BlockStateProperties.BED_PART)) {
			return false;
		}
		return state.getPistonPushReaction() == PushReaction.POPPED || state.getBlock() instanceof BaseRailBlock;
	}

	/** Direzione (dall'oggetto) del blocco che lo sostiene. */
	public static @Nullable Direction supportDirection(BlockState state) {
		Block block = state.getBlock();

		// Leve, pulsanti, mole: possono stare sul pavimento, sul soffitto o su un muro.
		if (state.hasProperty(BlockStateProperties.ATTACH_FACE) && state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
			return switch (state.getValue(BlockStateProperties.ATTACH_FACE)) {
				case FLOOR -> Direction.DOWN;
				case CEILING -> Direction.UP;
				case WALL -> state.getValue(BlockStateProperties.HORIZONTAL_FACING).getOpposite();
			};
		}

		// Il cacao guarda verso il tronco a cui e' attaccato.
		if (block instanceof CocoaBlock) {
			return state.getValue(BlockStateProperties.HORIZONTAL_FACING);
		}

		// Oggetti da muro: torce a muro, scale a pioli, ganci per fili, ventagli di corallo.
		if (block instanceof WallTorchBlock
			|| block instanceof RedstoneWallTorchBlock
			|| block instanceof LadderBlock
			|| block instanceof TripWireHookBlock
			|| block instanceof BaseCoralWallFanBlock) {
			return state.getValue(BlockStateProperties.HORIZONTAL_FACING).getOpposite();
		}

		if (block instanceof AmethystClusterBlock) {
			return state.getValue(BlockStateProperties.FACING).getOpposite();
		}

		// Lanterne: appese sotto un blocco o appoggiate sopra.
		if (state.hasProperty(BlockStateProperties.HANGING)) {
			return state.getValue(BlockStateProperties.HANGING) ? Direction.UP : Direction.DOWN;
		}

		if (block instanceof SporeBlossomBlock || block instanceof HangingRootsBlock) {
			return Direction.UP;
		}

		// Tutto il resto (torce, polvere di redstone, ripetitori, binari, fiori, tappeti, piastre...) sta sopra un blocco.
		return Direction.DOWN;
	}
}
