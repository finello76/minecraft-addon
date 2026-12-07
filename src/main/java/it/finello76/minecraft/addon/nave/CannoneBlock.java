package it.finello76.minecraft.addon.nave;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.throwableitemprojectile.Snowball;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Il cannone sull'affusto di legno. FACING = dove punta la bocca. Clic destro (o Spazio mentre guidi la nave): BUM!
 * Esce una palla di cannone che non fa male a nessuno, solo tanto fumo e rumore.
 */
public class CannoneBlock extends PezzoNaveBlock {
	/** Da quanto in alto esce la palla (centro della canna, in blocchi). */
	public static final double ALTEZZA_BOCCA = 7.5 / 16.0;

	public CannoneBlock(final BlockBehaviour.Properties properties) {
		super(Block.box(2, 0, 0, 14, 11, 16), Verso.DAVANTI, properties);
	}

	@Override
	protected InteractionResult useWithoutItem(final BlockState state, final Level level, final BlockPos pos, final Player player, final BlockHitResult hitResult) {
		if (level instanceof ServerLevel serverLevel) {
			Direction verso = state.getValue(FACING);
			Vec3 bocca = Vec3.atBottomCenterOf(pos).add(verso.getStepX() * 0.6, ALTEZZA_BOCCA, verso.getStepZ() * 0.6);
			spara(serverLevel, bocca, new Vec3(verso.getStepX(), 0.0, verso.getStepZ()), player);
		}
		return InteractionResult.SUCCESS;
	}

	/** BUM: fumo, fiammata e una palla di cannone che vola in quella direzione. */
	public static void spara(final ServerLevel level, final Vec3 bocca, final Vec3 direzione, final @Nullable Entity chi) {
		level.playSound(null, bocca.x, bocca.y, bocca.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 1.0F, 1.4F);
		level.sendParticles(ParticleTypes.LARGE_SMOKE, bocca.x, bocca.y, bocca.z, 12, 0.15, 0.15, 0.15, 0.03);
		level.sendParticles(ParticleTypes.FLAME, bocca.x, bocca.y, bocca.z, 6, 0.05, 0.05, 0.05, 0.05);
		level.sendParticles(ParticleTypes.POOF, bocca.x, bocca.y, bocca.z, 4, 0.1, 0.1, 0.1, 0.02);
		Snowball palla = new Snowball(level, bocca.x, bocca.y, bocca.z, new ItemStack(ModNave.PALLA_DI_CANNONE));
		if (chi != null) {
			palla.setOwner(chi);
		}
		palla.shoot(direzione.x, 0.12, direzione.z, 1.8F, 1.0F);
		level.addFreshEntity(palla);
	}
}
