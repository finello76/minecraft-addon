package com.cubodeltempo;

/**
 * Interruttore "neve ovunque": quando e' acceso, dove dovrebbe piovere invece nevica, in tutti i biomi.
 * Lo legge il mixin sul bioma sia nel server (neve che si posa a terra) sia nel client (fiocchi nel cielo);
 * in singolo giocatore server e client sono lo stesso programma e condividono questo valore.
 * Sta in una classe a parte e senza altro dentro perche' il mixin lo puo' chiedere molto presto durante l'avvio.
 */
public final class NeveOvunque {
	private static volatile boolean attiva;

	private NeveOvunque() {
	}

	public static boolean attiva() {
		return attiva;
	}

	public static void imposta(boolean valore) {
		attiva = valore;
	}
}
