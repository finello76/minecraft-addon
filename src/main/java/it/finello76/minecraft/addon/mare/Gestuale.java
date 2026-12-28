package it.finello76.minecraft.addon.mare;

/** Un animale di mare che fa il suo gesto quando lo tocchi (o quando si spaventa): 1 = gesto pieno, 0 = niente. */
public interface Gestuale {
	/** Evento mandato dal server ai giocatori vicini: parte il gesto. */
	byte EVENTO_GESTO = 110;

	float gesto(float partialTicks);
}
