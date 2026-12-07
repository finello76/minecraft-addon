package it.finello76.minecraft.addon.arredamento;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Macchinina giocattolo: clic destro = suona "bip bip" e va avanti di un blocco (se davanti c'e' posto e c'e' un
 * pavimento sotto). Accovacciato + clic = si gira di un quarto.
 */
public class MacchininaBlock extends MobileBlock {
	public MacchininaBlock(BlockBehaviour.Properties properties) {
		super(properties, Block.box(3, 0, 2, 13, 8, 14));
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
		if (level instanceof ServerLevel server) {
			if (player.isShiftKeyDown()) {
				level.setBlock(pos, state.setValue(FACING, state.getValue(FACING).getClockWise()), Block.UPDATE_ALL);
				level.playSound(null, pos, SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.BLOCKS, 0.6F, 1.0F);
			} else {
				avanti(server, pos, state);
			}
		}
		return InteractionResult.SUCCESS;
	}

	/** Bip bip, e un blocco avanti se si puo'. Restituisce dove si trova ora. */
	public static BlockPos avanti(ServerLevel level, BlockPos pos, BlockState state) {
		level.playSound(null, pos, SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.BLOCKS, 0.7F, 1.6F);
		level.playSound(null, pos, SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.BLOCKS, 0.7F, 1.9F);
		Direction d = state.getValue(FACING);
		BlockPos dove = pos.relative(d);
		if (level.getBlockState(dove).canBeReplaced() && level.getFluidState(dove).isEmpty()
			&& level.getBlockState(dove.below()).isFaceSturdy(level, dove.below(), Direction.UP)) {
			level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
			level.setBlock(dove, state, Block.UPDATE_ALL);
			level.sendParticles(ParticleTypes.POOF, pos.getX() + 0.5, pos.getY() + 0.2, pos.getZ() + 0.5, 4, 0.2, 0.05, 0.2, 0.01);
			return dove;
		}
		return pos;
	}
}
