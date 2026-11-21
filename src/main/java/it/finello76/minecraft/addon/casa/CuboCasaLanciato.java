package it.finello76.minecraft.addon.casa;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Il Cubo Casa in volo: quando tocca terra costruisce la casa. */
public class CuboCasaLanciato extends ThrowableItemProjectile {
	public CuboCasaLanciato(final EntityType<? extends CuboCasaLanciato> type, final Level level) {
		super(type, level);
	}

	public CuboCasaLanciato(final ServerLevel level, final LivingEntity owner, final ItemStack stack) {
		super(ModCasa.CUBO_CASA_LANCIATO, owner, level, stack);
	}

	@Override
	protected Item getDefaultItem() {
		return ModCasa.CUBO_CASA;
	}

	@Override
	protected void onHit(final HitResult hitResult) {
		super.onHit(hitResult);
		if (!(this.level() instanceof ServerLevel level) || this.isRemoved()) {
			return;
		}

		ServerPlayer lanciatore = this.getOwner() instanceof ServerPlayer p ? p : null;
		TipoCasa tipo = CuboCasaItem.tipo(this.getItem());
		if (tipo == null) {
			tipo = TipoCasa.casuale(level.getRandom());
		}
		BlockPos terreno = terreno(level, hitResult);
		boolean fatto = terreno != null && Cantiere.costruisci(level, lanciatore, terreno, this.verso(), tipo, false);
		if (!fatto && lanciatore != null) {
			lanciatore.sendOverlayMessage(Component.translatable("superpistoni.casa.nessun_posto"));
		}
		level.sendParticles(ParticleTypes.POOF, this.getX(), this.getY(), this.getZ(), 10, 0.2, 0.2, 0.2, 0.02);
		this.discard();
	}

	/** Verso dove volava il cubo: la casa si allunga da quella parte, con la porta verso chi l'ha lanciato. */
	private Direction verso() {
		Vec3 v = this.getDeltaMovement();
		if (v.x * v.x + v.z * v.z > 1.0E-6) {
			return Direction.getApproximateNearest(v.x, 0.0, v.z);
		}
		return this.getOwner() != null ? this.getOwner().getDirection() : Direction.SOUTH;
	}

	/** Il blocco di terreno su cui appoggiare il gradino della porta: si scende oltre erba, fiori, foglie e tronchi. */
	static @Nullable BlockPos terreno(final ServerLevel level, final HitResult hit) {
		BlockPos pos;
		if (hit instanceof BlockHitResult b && hit.getType() == HitResult.Type.BLOCK) {
			pos = b.getDirection() == Direction.UP ? b.getBlockPos() : b.getBlockPos().relative(b.getDirection());
		} else {
			pos = BlockPos.containing(hit.getLocation());
		}
		for (int i = 0; i < 48 && passabile(level, pos, level.getBlockState(pos)); i++) {
			pos = pos.below();
			if (pos.getY() < level.getMinY()) {
				return null;
			}
		}
		if (passabile(level, pos, level.getBlockState(pos))) {
			return null;
		}
		// caduto in un lago: la casa sta a pelo d'acqua, sulle fondamenta
		for (int i = 0; i < Cantiere.FONDAMENTA_MAX && level.getFluidState(pos.above()).is(FluidTags.WATER); i++) {
			pos = pos.above();
		}
		return pos;
	}

	private static boolean passabile(final ServerLevel level, final BlockPos pos, final BlockState stato) {
		return Cantiere.morbido(level, pos, stato) || stato.is(BlockTags.LOGS);
	}
}
