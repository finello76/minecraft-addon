package it.finello76.minecraft.addon.natale;

import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.Level;

/** Babbo Natale e gli elfi: personaggi che parlano nei fumetti (come Gattodoro) e non spariscono mai. */
public abstract class PersonaggioNatale extends PathfinderMob {
	public static final int DURATA_FRASE = 70;
	private static final EntityDataAccessor<Component> DATA_FRASE = SynchedEntityData.defineId(PersonaggioNatale.class, EntityDataSerializers.COMPONENT);
	private static final EntityDataAccessor<Integer> DATA_NUMERO_FRASE = SynchedEntityData.defineId(PersonaggioNatale.class, EntityDataSerializers.INT);

	private int inizioFrase = -1000;
	private int tickFraseServer;

	protected PersonaggioNatale(final EntityType<? extends PathfinderMob> type, final Level level) {
		super(type, level);
		this.setPersistenceRequired();
	}

	@Override
	protected void defineSynchedData(final SynchedEntityData.Builder entityData) {
		super.defineSynchedData(entityData);
		entityData.define(DATA_FRASE, Component.empty());
		entityData.define(DATA_NUMERO_FRASE, 0);
	}

	/** Dice una delle frasi {@code chiave.1 .. chiave.quante} (a caso) nel fumetto. */
	public void dici(final String chiave, final int quante, final Object... args) {
		String k = quante > 1 ? chiave + "." + (1 + this.random.nextInt(quante)) : chiave;
		this.entityData.set(DATA_FRASE, Component.translatable(k, args));
		this.entityData.set(DATA_NUMERO_FRASE, this.entityData.get(DATA_NUMERO_FRASE) + 1);
		this.tickFraseServer = this.tickCount;
	}

	/** Da quanto non parla (sul server), in tick. */
	public int silenzioDa() {
		return this.tickCount - this.tickFraseServer;
	}

	public Component getFrase() {
		return this.entityData.get(DATA_FRASE);
	}

	/** Da quanti tick (sul client) e' cominciata la frase. */
	public float etaFrase(final float partialTicks) {
		return this.tickCount - this.inizioFrase + partialTicks;
	}

	@Override
	public void onSyncedDataUpdated(final EntityDataAccessor<?> accessor) {
		super.onSyncedDataUpdated(accessor);
		if (DATA_NUMERO_FRASE.equals(accessor)) {
			this.inizioFrase = this.tickCount;
		}
	}

	@Override
	public boolean removeWhenFarAway(final double distSqr) {
		return false;
	}
}
