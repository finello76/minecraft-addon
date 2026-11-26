package it.finello76.minecraft.addon.amico;

import net.minecraft.util.RandomSource;

/**
 * I tipi di frase che Rotellino puo' dire nel fumetto. I testi sono nei file di lingua
 * (assets/superpistoni/lang/*.json) con le chiavi "rotellino.frase.<tipo>.<numero>", numerate da 1 a {@link #quante}.
 */
public enum Frase {
	/** Appena nato (o rimesso in piedi): %1$s = giocatore, %2$s = nome del robot. */
	SALUTO("saluto", 3),
	/** Quando torni dopo essere stato lontano: %1$s = giocatore. */
	RITORNO("ritorno", 3),
	/** Chiacchiere spontanee ogni tanto: %1$s = giocatore. */
	CHIACCHIERA("chiacchiera", 14),
	NOTTE("notte", 3),
	GIORNO("giorno", 3),
	PIOGGIA("pioggia", 3),
	TEMPORALE("temporale", 2),
	/** Un mostro vicino: %1$s = nome del mostro. */
	PERICOLO("pericolo", 3),
	/** Il padrone ha pochi cuori: %1$s = giocatore. */
	FERITO("ferito", 3),
	/** Il padrone ha fame: %1$s = giocatore. */
	FAME("fame", 3),
	GROTTA("grotta", 3),
	ACQUA("acqua", 2),
	/** Gli dici di aspettare (si siede). */
	ASPETTA("aspetta", 3),
	/** Gli dici di seguirti (si alza). */
	ANDIAMO("andiamo", 3),
	/** Colpito per sbaglio dal suo amico. */
	COLPITO("colpito", 3),
	/** Colpito da qualcun altro. */
	AHIA("ahia", 3),
	/** Gli dai la redstone e si ricarica. */
	PAPPA("pappa", 3),
	/** Gli dai la redstone ma e' gia' carico. */
	CARICO("carico", 2),
	/** Lo colori con una tintura. */
	COLORE("colore", 3),
	/** Gli metti una maglietta. */
	MAGLIETTA("maglietta", 2),
	/** Gli dai un nome con il cartellino: %1$s = nuovo nome. */
	NOME("nome", 2),
	/** Torna nell'uovo. */
	UOVO("uovo", 2),
	/** Lo tocca un altro giocatore: %1$s = il suo amico. */
	ESTRANEO("estraneo", 2),
	/** Tira fuori un gadget dallo zainetto: %1$s = nome del gadget. */
	ZAINO("zaino", 3),
	/** Lo zainetto e' vuoto: hai gia' tutti i gadget. */
	TUTTI("tutti", 2),
	/** Hai appena gonfiato qualcosa con la pompa. */
	GONFIA("gonfia", 3),
	/** Siete arrivati in un posto nuovo con il portale. */
	PORTALE("portale", 3),
	/** Siete tornati a casa con il portale di ritorno. */
	CASA("casa", 2),
	/** Il suo amico vola con il cappello a elica. */
	VOLO("volo", 3),
	/** Il suo amico ha appena fatto nascere una casa con il Cubo Casa: %1$s = giocatore. */
	CASETTA("casetta", 3),
	/** Il suo amico ha appena fatto nascere un castello con il Cubo Castello: %1$s = giocatore. */
	CASTELLO("castello", 3),
	/** Si mette anche lui il cappello a elica: %1$s = giocatore. */
	CAPPELLO("cappello", 2),
	/** Accovacciato + clic con un cartellino scritto: %1$s = il nome con cui ti chiamera'. */
	CHIAMAMI("chiamami", 3),
	/** Accovacciato + clic con un cartellino vuoto: torna al nome del giocatore, %1$s. */
	DIMENTICA("dimentica", 2),
	/** Hai appena sgonfiato qualcosa con la pompa. */
	SGONFIA("sgonfia", 3),
	/** Hai appena incollato qualcosa con il Timbro Copiaincolla. */
	INCOLLA("incolla", 3);

	private final String id;
	private final int quante;

	Frase(final String id, final int quante) {
		this.id = id;
		this.quante = quante;
	}

	public int quante() {
		return this.quante;
	}

	public String chiave(final int numero) {
		return "rotellino.frase." + this.id + "." + numero;
	}

	public String chiaveCasuale(final RandomSource random) {
		return this.chiave(1 + random.nextInt(this.quante));
	}
}
