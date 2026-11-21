package it.finello76.minecraft.addon.casa;

import it.finello76.minecraft.addon.amico.Frase;
import net.minecraft.network.chat.Component;

/** Una costruzione che un cubo sa fare: un tipo di casa o di castello. */
public interface Modello {
	String id();

	Component nome();

	/** Un progetto nuovo (si rifa' ogni volta). */
	Progetto progetto();

	/** Il messaggio quando e' finita: %s = il nome. */
	String messaggioFatto();

	/** Cosa dice Gattodoro quando la vede nascere. */
	Frase frase();

	/** Larghezza, profondita' e colonna della porta (per i test e le foto). */
	default int[] misure() {
		Progetto p = this.progetto();
		return new int[] {p.larghezza, p.profondita, p.portaX};
	}
}
