package it.finello76.minecraft.addon.natale;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/**
 * L'elfo: piccolo aiutante di Babbo Natale. Gli sta dietro e, di giorno, costruisce giocattoli (pacchi regalo,
 * orsacchiotti, bambole, macchinine, mattoncini...) col martelletto e li mette nel cassone della slitta, finche' c'e'
 * posto.
 */
public class Elfo extends PersonaggioNatale {
	private int pausaGiocattolo;

	public Elfo(final EntityType<? extends PathfinderMob> type, final Level level) {
		super(type, level);
		this.pausaGiocattolo = 200 + this.random.nextInt(400);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return PathfinderMob.createMobAttributes()
			.add(Attributes.MAX_HEALTH, 20.0)
			.add(Attributes.MOVEMENT_SPEED, 0.32)
			.add(Attributes.FOLLOW_RANGE, 32.0);
	}

	@Override
	protected void registerGoals() {
		this.goalSelector.addGoal(0, new FloatGoal(this));
		this.goalSelector.addGoal(1, new PanicGoal(this, 1.3));
		this.goalSelector.addGoal(2, new FaiGiocattolo());
		this.goalSelector.addGoal(3, new SeguiBabbo());
		this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
		this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
		this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
	}

	@Override
	protected InteractionResult mobInteract(final Player player, final InteractionHand hand) {
		if (!this.level().isClientSide()) {
			this.dici("natale.elfo.ciao", 5);
			this.playSound(SoundEvents.NOTE_BLOCK_BELL.value(), 0.5F, 2.0F);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public float getVoicePitch() {
		return super.getVoicePitch() * 1.6F;
	}

	@Override
	protected net.minecraft.sounds.@Nullable SoundEvent getAmbientSound() {
		return null;
	}

	@Override
	protected net.minecraft.sounds.SoundEvent getHurtSound(final net.minecraft.world.damagesource.DamageSource source) {
		return SoundEvents.PLAYER_HURT;
	}

	@Override
	protected net.minecraft.sounds.SoundEvent getDeathSound() {
		return SoundEvents.PLAYER_DEATH;
	}

	/** Costruisce un giocattolo vicino alla slitta (di giorno, se il cassone ha posto) e ce lo mette dentro. */
	private final class FaiGiocattolo extends Goal {
		private @Nullable Slitta slitta;
		private int lavoro;

		FaiGiocattolo() {
			this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
		}

		@Override
		public boolean canUse() {
			if (--pausaGiocattolo > 0 || BabboNatale.notte(level())) {
				return false;
			}
			pausaGiocattolo = 40;
			List<Slitta> slitte = level().getEntitiesOfClass(Slitta.class, getBoundingBox().inflate(16.0),
				s -> s.isAlive() && !s.isVehicle() && s.onGround() && s.getRegali().getItems().stream().anyMatch(ItemStack::isEmpty));
			slitte.sort(Comparator.comparingDouble(Elfo.this::distanceToSqr));
			this.slitta = slitte.isEmpty() ? null : slitte.getFirst();
			return this.slitta != null;
		}

		@Override
		public void start() {
			this.lavoro = 0;
		}

		@Override
		public boolean canContinueToUse() {
			return this.slitta != null && this.slitta.isAlive() && this.lavoro >= 0 && this.lavoro < 400;
		}

		@Override
		public boolean requiresUpdateEveryTick() {
			return true;
		}

		@Override
		public void stop() {
			this.slitta = null;
			getNavigation().stop();
			pausaGiocattolo = 600 + random.nextInt(900);
		}

		@Override
		public void tick() {
			Slitta s = this.slitta;
			if (s == null) {
				return;
			}
			getLookControl().setLookAt(s);
			if (distanceTo(s) > 3.2F) {
				if (this.lavoro % 10 == 0) {
					getNavigation().moveTo(s, 1.0);
				}
				this.lavoro++;
				return;
			}
			getNavigation().stop();
			this.lavoro = Math.max(this.lavoro, 300);
			this.lavoro++;
			// martellate!
			if (this.lavoro % 8 == 0 && level() instanceof ServerLevel server) {
				swingForAttack(InteractionHand.MAIN_HAND);
				server.playSound(null, getX(), getY(), getZ(), SoundEvents.WOOD_HIT, SoundSource.NEUTRAL, 0.6F, 1.4F + random.nextFloat() * 0.3F);
			}
			if (this.lavoro == 350 && level() instanceof ServerLevel server) {
				ItemStack giocattolo = Regali.giocattoloACaso(random);
				ItemStack resto = s.getRegali().addItem(giocattolo);
				if (resto.getCount() < giocattolo.getCount()) {
					server.sendParticles(ParticleTypes.HAPPY_VILLAGER, s.getX(), s.getY() + 1.0, s.getZ(), 10, 0.5, 0.3, 0.5, 0.0);
					server.playSound(null, s.getX(), s.getY(), s.getZ(), SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.NEUTRAL, 0.6F, 1.8F);
					if (silenzioDa() > 200) {
						dici("natale.elfo.giocattolo", 3);
					}
				}
				this.lavoro = -1;
			}
		}
	}

	/** Sta vicino a Babbo Natale. */
	private final class SeguiBabbo extends Goal {
		private @Nullable BabboNatale babbo;

		SeguiBabbo() {
			this.setFlags(EnumSet.of(Goal.Flag.MOVE));
		}

		@Override
		public boolean canUse() {
			if (random.nextInt(20) != 0) {
				return false;
			}
			List<BabboNatale> b = level().getEntitiesOfClass(BabboNatale.class, getBoundingBox().inflate(32.0), e -> e.isAlive() && !e.isPassenger());
			b.sort(Comparator.comparingDouble(Elfo.this::distanceToSqr));
			this.babbo = b.isEmpty() ? null : b.getFirst();
			return this.babbo != null && distanceTo(this.babbo) > 6.0F;
		}

		@Override
		public boolean canContinueToUse() {
			return this.babbo != null && this.babbo.isAlive() && !this.babbo.isPassenger() && distanceTo(this.babbo) > 3.0F && !getNavigation().isDone();
		}

		@Override
		public void start() {
			getNavigation().moveTo(this.babbo, 1.1);
		}

		@Override
		public void stop() {
			this.babbo = null;
			getNavigation().stop();
		}
	}
}
