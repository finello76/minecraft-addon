package it.finello76.minecraft.addon.nave;

import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.navigation.WallClimberNavigation;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * La scimmietta, un'amica come Gattodoro: nasce dall'uovo gia' amica di chi la fa nascere, la segue dappertutto e si
 * siede quando la clicchi. Si arrampica su qualsiasi blocco come i ragni, e ogni tanto per gioco va in cima a un
 * albero della nave, su un pennone o sul punto piu' alto che trova li' vicino, e resta un po' lassu' a guardare.
 * Mangia mele, bacche e fette di anguria; non si fa mai male cadendo.
 */
public class Scimmia extends TamableAnimal {
	private static final EntityDataAccessor<Boolean> DATA_ARRAMPICA = SynchedEntityData.defineId(Scimmia.class, EntityDataSerializers.BOOLEAN);

	/** Tick in cui resta seduta dove si trova (per esempio in cima all'albero appena ormeggiati). Solo sul server. */
	private int riposo;

	public Scimmia(final EntityType<? extends Scimmia> type, final Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Animal.createAnimalAttributes()
			.add(Attributes.MAX_HEALTH, 16.0)
			.add(Attributes.MOVEMENT_SPEED, 0.27)
			.add(Attributes.FOLLOW_RANGE, 32.0);
	}

	@Override
	protected void registerGoals() {
		this.goalSelector.addGoal(1, new FloatGoal(this));
		this.goalSelector.addGoal(2, new SitWhenOrderedToGoal(this));
		this.goalSelector.addGoal(2, new Riposo());
		this.goalSelector.addGoal(3, new TamableAnimal.TamableAnimalPanicGoal(1.4));
		this.goalSelector.addGoal(4, new SegueAmico());
		this.goalSelector.addGoal(5, new Arrampicata());
		this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8));
		this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8.0F));
		this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
	}

	@Override
	protected void defineSynchedData(final SynchedEntityData.Builder entityData) {
		super.defineSynchedData(entityData);
		entityData.define(DATA_ARRAMPICA, false);
	}

	// ================================================================ arrampicarsi (come i ragni)

	@Override
	protected PathNavigation createNavigation(final Level level) {
		return new WallClimberNavigation(this, level);
	}

	@Override
	public void tick() {
		super.tick();
		if (!this.level().isClientSide()) {
			this.entityData.set(DATA_ARRAMPICA, this.horizontalCollision && !this.isOrderedToSit());
		}
	}

	@Override
	public boolean onClimbable() {
		return this.staArrampicando() || super.onClimbable();
	}

	public boolean staArrampicando() {
		return this.entityData.get(DATA_ARRAMPICA);
	}

	@Override
	public boolean causeFallDamage(final double fallDistance, final float damageModifier, final DamageSource damageSource) {
		return false;
	}

	/** Resta seduta dov'e' per un po'. */
	public void riposa(final int tick) {
		this.riposo = Math.max(this.riposo, tick);
	}

	/** Scendendo dalla nave che ormeggia resta un po' seduta sul suo trespolo in cima all'albero. */
	@Override
	public void removeVehicle() {
		boolean daNave = this.getVehicle() instanceof Nave;
		super.removeVehicle();
		if (daNave && !this.level().isClientSide()) {
			this.setDeltaMovement(Vec3.ZERO);
			this.riposa(300);
		}
	}

	// ================================================================ amicizia

	/** Appena nata dall'uovo: amica di chi l'ha fatta nascere, e lo guarda. */
	void nasce(final @Nullable Player player) {
		if (player != null) {
			this.tame(player);
			float yaw = (float) (Mth.atan2(player.getZ() - this.getZ(), player.getX() - this.getX()) * Mth.RAD_TO_DEG) - 90.0F;
			this.setYRot(yaw);
			this.yHeadRot = yaw;
			this.yBodyRot = yaw;
			if (this.level() instanceof ServerLevel level) {
				level.sendParticles(ParticleTypes.HEART, this.getX(), this.getY() + 0.9, this.getZ(), 5, 0.3, 0.2, 0.3, 0.0);
			}
		}
	}

	@Override
	public InteractionResult mobInteract(final Player player, final InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		boolean server = !this.level().isClientSide();
		if (!this.isTame()) {
			// una scimmia senza amico (per esempio evocata con /summon) diventa amica di chi la tocca
			if (server) {
				this.nasce(player);
			}
			return InteractionResult.SUCCESS;
		}
		if (!this.isOwnedBy(player)) {
			return InteractionResult.PASS;
		}
		if (this.isFood(stack)) {
			if (this.getHealth() < this.getMaxHealth()) {
				if (server) {
					this.heal(6.0F);
					stack.consume(1, player);
					this.playSound(SoundEvents.GENERIC_EAT.value(), 0.8F, 1.5F);
					((ServerLevel) this.level()).sendParticles(ParticleTypes.HEART, this.getX(), this.getY() + 0.9, this.getZ(), 3, 0.3, 0.2, 0.3, 0.0);
				}
				return InteractionResult.SUCCESS;
			}
			InteractionResult r = super.mobInteract(player, hand); // piena: magari ha voglia di fare un cucciolo
			if (r.consumesAction()) {
				return r;
			}
		}
		// mani vuote (o altro in mano): siediti / alzati
		if (server) {
			boolean siede = !this.isOrderedToSit();
			this.setOrderedToSit(siede);
			this.setInSittingPose(siede);
			this.getNavigation().stop();
			this.playSound(this.getAmbientSound(), 0.8F, siede ? 1.0F : 1.3F);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public boolean isFood(final ItemStack itemStack) {
		return itemStack.is(Items.APPLE) || itemStack.is(Items.SWEET_BERRIES) || itemStack.is(Items.MELON_SLICE) || itemStack.is(Items.GLOW_BERRIES);
	}

	@Override
	public @Nullable AgeableMob getBreedOffspring(final ServerLevel level, final AgeableMob partner) {
		Scimmia piccola = ModNave.SCIMMIA.create(level, net.minecraft.world.entity.EntitySpawnReason.BREEDING);
		if (piccola != null && this.getOwnerReference() != null) {
			piccola.setOwnerReference(this.getOwnerReference());
			piccola.setTame(true, true);
		}
		return piccola;
	}

	@Override
	public boolean removeWhenFarAway(final double distSqr) {
		return false;
	}

	// ================================================================ versi

	@Override
	protected SoundEvent getAmbientSound() {
		return SoundEvents.PARROT_AMBIENT;
	}

	@Override
	public float getVoicePitch() {
		return super.getVoicePitch() * 1.4F;
	}

	@Override
	protected SoundEvent getHurtSound(final DamageSource source) {
		return SoundEvents.PARROT_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return SoundEvents.PARROT_DEATH;
	}

	@Override
	protected void playStepSound(final BlockPos pos, final BlockState state) {
		this.playSound(SoundEvents.PARROT_STEP, 0.15F, 1.2F);
	}

	// ================================================================ obiettivi

	/** Segue l'amico come Gattodoro, ma non mentre lui naviga (resterebbe in mezzo al mare). */
	private final class SegueAmico extends FollowOwnerGoal {
		SegueAmico() {
			super(Scimmia.this, 1.2, 6.0F, 2.0F);
		}

		@Override
		public boolean canUse() {
			LivingEntity amico = Scimmia.this.getOwner();
			return (amico == null || !(amico.getVehicle() instanceof Nave)) && super.canUse();
		}
	}

	/** Seduta e ferma finche' dura il riposo. */
	private final class Riposo extends Goal {
		Riposo() {
			this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.JUMP));
		}

		@Override
		public boolean canUse() {
			return Scimmia.this.riposo > 0 && !Scimmia.this.isPassenger();
		}

		@Override
		public boolean requiresUpdateEveryTick() {
			return true;
		}

		@Override
		public void tick() {
			Scimmia.this.riposo--;
			Scimmia.this.getNavigation().stop();
			// ferma davvero: niente slancio (per esempio quello della nave appena ormeggiata) e niente passi
			Scimmia.this.getMoveControl().setWantedPosition(Scimmia.this.getX(), Scimmia.this.getY(), Scimmia.this.getZ(), 0.0);
			Scimmia.this.setZza(0.0F);
			Scimmia.this.setXxa(0.0F);
			Scimmia.this.setDeltaMovement(0.0, Math.min(0.0, Scimmia.this.getDeltaMovement().y), 0.0);
			Scimmia.this.setInSittingPose(true);
		}

		@Override
		public void stop() {
			Scimmia.this.riposo = 0;
			if (!Scimmia.this.isOrderedToSit()) {
				Scimmia.this.setInSittingPose(false);
			}
		}
	}

	/**
	 * Per gioco: sceglie il punto piu' alto li' vicino (meglio se e' un albero o un pennone della nave), ci si
	 * arrampica e resta un po' lassu'.
	 */
	private final class Arrampicata extends Goal {
		private @Nullable BlockPos cima;
		private int lassu;
		private int tentativo;
		/** Quanto resta lassu' (tick). */
		private int quanto;
		private int riprova;

		Arrampicata() {
			this.setFlags(EnumSet.of(Goal.Flag.MOVE));
		}

		@Override
		public boolean canUse() {
			if (Scimmia.this.isOrderedToSit() || Scimmia.this.isPassenger() || Scimmia.this.getRandom().nextInt(900) != 0) {
				return false;
			}
			this.cima = this.cercaCima();
			return this.cima != null;
		}

		@Override
		public void start() {
			this.lassu = 0;
			this.tentativo = 0;
			this.riprova = 0;
			this.quanto = 400 + Scimmia.this.getRandom().nextInt(400);
			BlockPos c = this.cima;
			if (!Scimmia.this.getNavigation().moveTo(c.getX() + 0.5, c.getY() + 1.0, c.getZ() + 0.5, 0.9)) {
				this.cima = null; // non sa come arrivarci: lascia perdere
			}
		}

		@Override
		public boolean canContinueToUse() {
			return this.cima != null && !Scimmia.this.isOrderedToSit() && !Scimmia.this.isPassenger() && this.tentativo < 240 && this.lassu < this.quanto;
		}

		@Override
		public void tick() {
			if (this.cima == null) {
				return;
			}
			BlockPos c = this.cima;
			this.tentativo++;
			Vec3 sopra = Vec3.atBottomCenterOf(c.above());
			if (this.lassu > 0 || Scimmia.this.position().distanceToSqr(sopra) < 1.2 && Scimmia.this.onGround()) {
				// arrivata: si siede tranquilla lassu' e si guarda intorno
				this.lassu++;
				Scimmia.this.getNavigation().stop();
				Scimmia.this.setInSittingPose(true);
			} else if (Scimmia.this.getNavigation().isDone()) {
				// al massimo un paio di nuovi tentativi, poi lascia perdere (invece di girare in tondo)
				if (++this.riprova > 2 || !Scimmia.this.getNavigation().moveTo(sopra.x, sopra.y, sopra.z, 0.9)) {
					this.cima = null;
				}
			}
		}

		@Override
		public void stop() {
			this.cima = null;
			if (!Scimmia.this.isOrderedToSit()) {
				Scimmia.this.setInSittingPose(false);
			}
		}

		/** Il blocco piu' alto con l'aria sopra, fino a 8 blocchi di distanza e 14 di altezza; alberi e pennoni valgono di piu'. */
		private @Nullable BlockPos cercaCima() {
			Level level = Scimmia.this.level();
			BlockPos qui = Scimmia.this.blockPosition();
			BlockPos migliore = null;
			int punti = Integer.MIN_VALUE;
			for (int i = 0; i < 60; i++) {
				int x = qui.getX() + Scimmia.this.getRandom().nextInt(17) - 8;
				int z = qui.getZ() + Scimmia.this.getRandom().nextInt(17) - 8;
				for (int y = qui.getY() + 14; y > qui.getY(); y--) {
					BlockPos pos = new BlockPos(x, y, z);
					BlockState stato = level.getBlockState(pos);
					if (!stato.getCollisionShape(level, pos).isEmpty()) {
						if (level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty()
							&& level.getBlockState(pos.above(2)).getCollisionShape(level, pos.above(2)).isEmpty()) {
							int p = y - qui.getY() + (stato.is(ModNave.ALBERO) ? 6 : 0);
							if (p > punti && p >= 3) {
								punti = p;
								migliore = pos;
							}
						}
						break;
					}
				}
			}
			return migliore;
		}
	}
}
