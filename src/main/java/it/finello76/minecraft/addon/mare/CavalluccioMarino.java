package it.finello76.minecraft.addon.mare;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomSwimmingGoal;
import net.minecraft.world.entity.animal.fish.AbstractFish;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/**
 * Il cavalluccio marino: nuota piano, dritto in piedi, e non scappa dai giocatori. Nasce di uno dei 4 colori. Toccato a mano
 * vuota fa una giravolta. Fuori dall'acqua saltella come i pesci, ma non soffoca: basta spingerlo in acqua.
 */
public class CavalluccioMarino extends AbstractFish implements Gestuale {
	public static final int COLORI = 4;
	private static final int DURATA = 20;
	private static final EntityDataAccessor<Integer> COLORE = SynchedEntityData.defineId(CavalluccioMarino.class, EntityDataSerializers.INT);

	private int gesto;

	public CavalluccioMarino(final EntityType<? extends CavalluccioMarino> type, final Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 6.0).add(Attributes.MOVEMENT_SPEED, 0.4);
	}

	@Override
	protected void registerGoals() {
		// niente AvoidEntityGoal dei pesci: e' un amico
		this.goalSelector.addGoal(0, new PanicGoal(this, 1.5));
		this.goalSelector.addGoal(4, new RandomSwimmingGoal(this, 1.0, 40));
	}

	@Override
	protected void defineSynchedData(final SynchedEntityData.Builder entityData) {
		super.defineSynchedData(entityData);
		entityData.define(COLORE, 0);
	}

	public int getColore() {
		return Mth.clamp(this.entityData.get(COLORE), 0, COLORI - 1);
	}

	public void setColore(final int colore) {
		this.entityData.set(COLORE, colore);
	}

	@Override
	protected void addAdditionalSaveData(final ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putInt("Colore", this.getColore());
	}

	@Override
	protected void readAdditionalSaveData(final ValueInput input) {
		super.readAdditionalSaveData(input);
		this.setColore(input.getIntOr("Colore", 0));
	}

	@Override
	public @Nullable SpawnGroupData finalizeSpawn(final ServerLevelAccessor level, final DifficultyInstance difficulty, final EntitySpawnReason spawnReason,
		final @Nullable SpawnGroupData groupData) {
		this.setColore(this.random.nextInt(COLORI));
		return super.finalizeSpawn(level, difficulty, spawnReason, groupData);
	}

	@Override
	public void tick() {
		super.tick();
		if (this.gesto > 0) {
			this.gesto--;
		}
	}

	/** Da 1 (inizio della giravolta) a 0 (finita). */
	@Override
	public float gesto(final float partialTicks) {
		return this.gesto == 0 ? 0.0F : (this.gesto - partialTicks) / DURATA;
	}

	@Override
	public void handleEntityEvent(final byte id) {
		if (id == EVENTO_GESTO) {
			this.gesto = DURATA;
		} else {
			super.handleEntityEvent(id);
		}
	}

	/** Non si prende col secchio (non c'e' un secchio col cavalluccio): a mano vuota fa la giravolta. */
	@Override
	protected InteractionResult mobInteract(final Player player, final InteractionHand hand) {
		if (hand == InteractionHand.MAIN_HAND && player.getItemInHand(hand).isEmpty()) {
			if (this.level() instanceof ServerLevel level) {
				level.broadcastEntityEvent(this, EVENTO_GESTO);
				this.playSound(SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, 0.8F, 1.4F);
			}
			return InteractionResult.SUCCESS;
		}
		return InteractionResult.PASS;
	}

	@Override
	public ItemStack getBucketItemStack() {
		return new ItemStack(Items.WATER_BUCKET);
	}

	@Override
	protected void handleAirSupply(final ServerLevel level, final int preTickAirSupply) {
		this.setAirSupply(this.getMaxAirSupply());
	}

	@Override
	public boolean removeWhenFarAway(final double distSqr) {
		return false;
	}

	@Override
	protected SoundEvent getHurtSound(final DamageSource source) {
		return SoundEvents.TROPICAL_FISH_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return SoundEvents.TROPICAL_FISH_DEATH;
	}

	@Override
	protected SoundEvent getFlopSound() {
		return SoundEvents.TROPICAL_FISH_FLOP;
	}
}
