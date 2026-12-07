package it.finello76.minecraft.addon.persona;

import java.util.Random;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/**
 * Una persona: si comporta come un villico (gira per il villaggio, dorme, lavora, commercia se ha un mestiere) ma ha
 * l'aspetto di un giocatore, senza nasone. Ognuna e' diversa: maschio o femmina, pelle, occhi, occhiali, capelli e
 * vestiti scelti a caso alla nascita (vedi {@link Aspetto}).
 */
public class Persona extends Villager {
	private static final EntityDataAccessor<Integer> DATA_ASPETTO = SynchedEntityData.defineId(Persona.class, EntityDataSerializers.INT);
	/** -1 = ancora da scegliere (lo si sceglie alla nascita). */
	private static final int NESSUNO = -1;

	public Persona(final EntityType<? extends Villager> type, final Level level) {
		super(type, level);
	}

	@Override
	protected void defineSynchedData(final SynchedEntityData.Builder entityData) {
		super.defineSynchedData(entityData);
		entityData.define(DATA_ASPETTO, NESSUNO);
	}

	public int getCodiceAspetto() {
		return this.entityData.get(DATA_ASPETTO);
	}

	public void setCodiceAspetto(final int codice) {
		this.entityData.set(DATA_ASPETTO, codice);
	}

	public Aspetto getAspetto() {
		int c = getCodiceAspetto();
		return new Aspetto(c == NESSUNO ? getId() : c);
	}

	/** Sceglie a caso com'e' fatta, se non e' ancora stato scelto. */
	public void scegliAspetto() {
		if (getCodiceAspetto() == NESSUNO) {
			setCodiceAspetto(Aspetto.aCaso(new Random(this.random.nextLong()), this.isBaby()) & 0x7FFFFFFF);
		}
	}

	/** Dall'uovo del bambino: resta bambino per sempre (come col dente di leone d'oro) e ha un aspetto da bambino. */
	public void diventaBambino() {
		this.setAge(-24000);
		this.setAgeLocked(true);
		setCodiceAspetto(Aspetto.aCaso(new Random(this.random.nextLong()), true) & 0x7FFFFFFF);
	}

	@Override
	public @Nullable SpawnGroupData finalizeSpawn(
		final ServerLevelAccessor level, final DifficultyInstance difficulty, final EntitySpawnReason spawnReason, final @Nullable SpawnGroupData groupData
	) {
		SpawnGroupData r = super.finalizeSpawn(level, difficulty, spawnReason, groupData);
		scegliAspetto();
		return r;
	}

	@Override
	public void tick() {
		super.tick();
		if (!this.level().isClientSide()) {
			scegliAspetto(); // per quelle evocate con /summon
		}
	}

	@Override
	protected void addAdditionalSaveData(final ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putInt("Aspetto", getCodiceAspetto());
	}

	@Override
	protected void readAdditionalSaveData(final ValueInput input) {
		super.readAdditionalSaveData(input);
		setCodiceAspetto(input.getIntOr("Aspetto", NESSUNO));
	}

	/**
	 * Le persone non fanno i versi dei villici ("hmm", si', no, commercio, festa): quei suoni si buttano via. Restano
	 * solo i rumori del lavoro (il martello del fabbro, ecc.) e i versi da giocatore quando si fanno male.
	 */
	@Override
	public void playSound(final net.minecraft.sounds.SoundEvent sound, final float volume, final float pitch) {
		String nome = sound.location().getPath();
		if (nome.startsWith("entity.villager.") && !nome.startsWith("entity.villager.work_")) {
			return;
		}
		super.playSound(sound, volume, pitch);
	}

	@Override
	protected net.minecraft.sounds.@Nullable SoundEvent getAmbientSound() {
		return null;
	}

	@Override
	protected net.minecraft.sounds.SoundEvent getHurtSound(final net.minecraft.world.damagesource.DamageSource source) {
		return net.minecraft.sounds.SoundEvents.PLAYER_HURT;
	}

	@Override
	protected net.minecraft.sounds.SoundEvent getDeathSound() {
		return net.minecraft.sounds.SoundEvents.PLAYER_DEATH;
	}

	/** Se mai due persone fanno un bambino, e' una persona anche lui (con un aspetto tutto suo). */
	@Override
	public @Nullable Villager getBreedOffspring(final ServerLevel level, final AgeableMob partner) {
		Persona figlio = ModPersona.PERSONA.create(level, EntitySpawnReason.BREEDING);
		if (figlio != null) {
			figlio.setAge(-24000);
			figlio.scegliAspetto();
		}
		return figlio;
	}

	/** Niente nome di mestiere sopra la testa quando la colpisci: e' "Persona" (o "Bambino"). */
	@Override
	protected Component getTypeName() {
		Component mestiere = super.getTypeName();
		return mestiere.getString().isEmpty() || this.getVillagerData().profession().is(net.minecraft.world.entity.npc.villager.VillagerProfession.NONE)
			? Component.translatable(isBaby() ? "entity.superpistoni.bambino" : "entity.superpistoni.persona")
			: mestiere;
	}
}
