package it.finello76.minecraft.addon.mare;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/** Il paguro: se lo tocchi o lo colpisci si chiude nella conchiglia, e li' dentro i colpi gli fanno molto meno male. */
public class Paguro extends AnimaleDiSpiaggia {
	public Paguro(final EntityType<? extends Paguro> type, final Level level) {
		super(type, level);
	}

	@Override
	public boolean hurtServer(final ServerLevel level, final DamageSource source, final float damage) {
		// /kill e il vuoto passano sempre
		boolean protetto = this.staFacendoIlGesto() && !source.is(DamageTypes.GENERIC_KILL) && !source.is(DamageTypes.FELL_OUT_OF_WORLD);
		boolean colpito = super.hurtServer(level, source, protetto ? damage * 0.25F : damage);
		if (colpito && this.isAlive()) {
			this.faiGesto();
		}
		return colpito;
	}
}
