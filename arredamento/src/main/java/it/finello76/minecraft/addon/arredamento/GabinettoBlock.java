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
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Water: clic destro per sederti; da seduto, clic destro di nuovo per tirare lo sciacquone. */
public class GabinettoBlock extends MobileBlock implements Sedile {
	static final VoxelShape FORMA = Shapes.or(
		Block.box(3, 0, 1, 13, 8, 13),
		Block.box(2, 0, 12, 14, 16, 16));

	public GabinettoBlock(BlockBehaviour.Properties properties) {
		super(properties, FORMA);
	}

	@Override
	public double altezzaSeduta() {
		return 0.5;
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
		if (Seduta.sedutoSu(player, pos) || player.isShiftKeyDown()) {
			if (level instanceof ServerLevel server) {
				sciacquone(server, pos, state.getValue(FACING));
			}
			return InteractionResult.SUCCESS;
		}
		return Seduta.siedi(level, pos, player, altezzaSeduta(), state.getValue(FACING));
	}

	static void sciacquone(ServerLevel level, BlockPos pos, Direction davanti) {
		level.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 1.0F, 0.8F);
		level.playSound(null, pos, SoundEvents.PLAYER_SPLASH, SoundSource.BLOCKS, 0.5F, 1.2F);
		double x = pos.getX() + 0.5 + davanti.getStepX() * 0.1;
		double z = pos.getZ() + 0.5 + davanti.getStepZ() * 0.1;
		level.sendParticles(ParticleTypes.BUBBLE_POP, x, pos.getY() + 0.5, z, 20, 0.15, 0.05, 0.15, 0.02);
		level.sendParticles(ParticleTypes.SPLASH, x, pos.getY() + 0.55, z, 30, 0.15, 0.02, 0.15, 0.1);
	}
}
