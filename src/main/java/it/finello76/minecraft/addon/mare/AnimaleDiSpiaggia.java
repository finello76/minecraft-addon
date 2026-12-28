package it.finello76.minecraft.addon.mare;

import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathType;

/**
 * Granchio, aragosta e paguro: animaletti tranquilli che camminano sulla sabbia e anche sul fondo del mare (respirano
 * sott'acqua e non galleggiano). Toccati a mano vuota fanno il loro gesto: il granchio alza le chele, l'aragosta sbatte la
 * coda, il paguro si chiude nella conchiglia.
 */
public class AnimaleDiSpiaggia extends PathfinderMob implements Gestuale {
	/** Quanto dura il gesto, in tick. */
	private static final int DURATA = 60;

	private int gesto;
	private float ampiezza;
	private float ampiezzaPrima;

	public AnimaleDiSpiaggia(final EntityType<? extends AnimaleDiSpiaggia> type, final Level level) {
		super(type, level);
		this.setPathfindingMalus(PathType.WATER, 0.0F);
		this.setPathfindingMalus(PathType.WATER_BORDER, 0.0F);
	}

	public static AttributeSupplier.Builder createAttributes(final double vita, final double velocita) {
		return Mob.createMobAttributes()
			.add(Attributes.MAX_HEALTH, vita)
			.add(Attributes.MOVEMENT_SPEED, velocita)
			.add(Attributes.STEP_HEIGHT, 1.0)
			.add(Attributes.WATER_MOVEMENT_EFFICIENCY, 1.0);
	}

	@Override
	protected void registerGoals() {
		this.goalSelector.addGoal(0, new StaFermo());
		this.goalSelector.addGoal(1, new PanicGoal(this, 1.6));
		this.goalSelector.addGoal(5, new RandomStrollGoal(this, 1.0, 60, false));
		this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 6.0F));
	}

	@Override
	public void tick() {
		super.tick();
		if (this.gesto > 0) {
			this.gesto--;
		}
		this.ampiezzaPrima = this.ampiezza;
		this.ampiezza = Mth.approach(this.ampiezza, this.gesto > 0 ? 1.0F : 0.0F, 0.15F);
	}

	@Override
	public float gesto(final float partialTicks) {
		return Mth.lerp(partialTicks, this.ampiezzaPrima, this.ampiezza);
	}

	public boolean staFacendoIlGesto() {
		return this.gesto > 0;
	}

	/** Fa partire il gesto, per tutti quelli che lo vedono. */
	public void faiGesto() {
		if (this.level() instanceof ServerLevel level) {
			this.gesto = DURATA;
			level.broadcastEntityEvent(this, EVENTO_GESTO);
			this.playSound(SoundEvents.ARMADILLO_ROLL, 0.5F, 1.6F);
		}
	}

	@Override
	public void handleEntityEvent(final byte id) {
		if (id == EVENTO_GESTO) {
			this.gesto = DURATA;
		} else {
			super.handleEntityEvent(id);
		}
	}

	@Override
	protected InteractionResult mobInteract(final Player player, final InteractionHand hand) {
		if (hand == InteractionHand.MAIN_HAND && player.getItemInHand(hand).isEmpty()) {
			this.faiGesto();
			return InteractionResult.SUCCESS;
		}
		return super.mobInteract(player, hand);
	}

	@Override
	public boolean canBreatheUnderwater() {
		return true;
	}

	@Override
	public boolean isPushedByFluid() {
		return false;
	}

	@Override
	public boolean removeWhenFarAway(final double distSqr) {
		return false;
	}

	@Override
	protected SoundEvent getHurtSound(final DamageSource source) {
		return SoundEvents.COD_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return SoundEvents.COD_DEATH;
	}

	@Override
	protected void playStepSound(final BlockPos pos, final BlockState blockState) {
		this.playSound(SoundEvents.SPIDER_STEP, 0.06F, 1.8F);
	}

	/** Durante il gesto non cammina. */
	private class StaFermo extends Goal {
		StaFermo() {
			this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.JUMP, Goal.Flag.LOOK));
		}

		@Override
		public boolean canUse() {
			return AnimaleDiSpiaggia.this.staFacendoIlGesto();
		}

		@Override
		public void start() {
			AnimaleDiSpiaggia.this.getNavigation().stop();
		}
	}
}
