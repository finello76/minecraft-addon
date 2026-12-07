package it.finello76.minecraft.addon.arredamento;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Giocattoli da appoggiare (orsacchiotto, bambola, pappagallo di peluche, matite colorate): se li coccoli (clic destro)
 * fanno il loro verso e, i peluche, escono i cuoricini.
 */
public class GiocattoloBlock extends MobileBlock {
	private final SoundEvent verso;
	private final float tono;
	private final boolean cuori;

	public GiocattoloBlock(BlockBehaviour.Properties properties, VoxelShape formaNord) {
		this(properties, formaNord, SoundEvents.WOOL_PLACE, 1.4F, true);
	}

	public GiocattoloBlock(BlockBehaviour.Properties properties, VoxelShape formaNord, SoundEvent verso, float tono, boolean cuori) {
		super(properties, formaNord);
		this.verso = verso;
		this.tono = tono;
		this.cuori = cuori;
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
		if (level instanceof ServerLevel server) {
			if (cuori) {
				server.sendParticles(ParticleTypes.HEART, pos.getX() + 0.5, pos.getY() + 0.9, pos.getZ() + 0.5, 3, 0.25, 0.15, 0.25, 0.0);
			}
			level.playSound(null, pos, verso, SoundSource.BLOCKS, 0.8F, tono);
		}
		return InteractionResult.SUCCESS;
	}
}
