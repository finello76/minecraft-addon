package it.finello76.minecraft.addon.nave;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.Shapes;

/**
 * Il timone: la ruota con le maniglie su un piedistallo. FACING = verso chi guida, che sta dietro alla ruota.
 * Clic destro: la nave salpa e tu ti metti al timone (vedi {@link Varo}).
 */
public class TimoneBlock extends PezzoNaveBlock {
	public TimoneBlock(final BlockBehaviour.Properties properties) {
		super(Shapes.or(Block.box(4, 0, 5, 12, 9, 13), Block.box(0, 2, 4, 16, 16, 6)), Verso.VERSO_DI_TE, properties);
	}

	@Override
	protected InteractionResult useWithoutItem(final BlockState state, final Level level, final BlockPos pos, final Player player, final BlockHitResult hitResult) {
		if (level instanceof ServerLevel serverLevel) {
			Varo.salpa(serverLevel, pos, player);
		}
		return InteractionResult.SUCCESS;
	}
}
