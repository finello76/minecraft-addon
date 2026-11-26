package it.finello76.minecraft.addon.coniglio;

import net.minecraft.util.RandomSource;

/**
 * Le frasi del Coniglio Magichino. I testi sono nei file di lingua (assets/superpistoni/lang/*.json)
 * con le chiavi "coniglio.frase.<tipo>.<numero>", numerate da 1 a {@link #quante}.
 */
public enum FraseConiglio {
	/** Appena nato: %1$s = giocatore, %2$s = nome del coniglio. */
	SALUTO("saluto", 3),
	/** Appena nato, quando ti regala anche il cappello: %1$s = giocatore. */
	REGALO("regalo", 2),
	/** Quando torni dopo essere stato lontano: %1$s = giocatore. */
	RITORNO("ritorno", 2),
	/** Chiacchiere spontanee ogni tanto: %1$s = giocatore. */
	CHIACCHIERA("chiacchiera", 10),
	NOTTE("notte", 2),
	PIOGGIA("pioggia", 2),
	/** Un mostro vicino: %1$s = nome del mostro. */
	PERICOLO("pericolo", 2),
	ASPETTA("aspetta", 2),
	ANDIAMO("andiamo", 2),
	/** Colpito per sbaglio dal suo amico. */
	COLPITO("colpito", 2),
	/** Colpito da qualcun altro. */
	AHIA("ahia", 2),
	/** Gli dai una carota. */
	PAPPA("pappa", 3),
	/** Gli dai una carota ma sta gia' bene. */
	SAZIO("sazio", 2),
	COLORE("colore", 2),
	/** Gli metti una maglietta. */
	MAGLIETTA("maglietta", 2),
	/** Gli dai un nome con il cartellino: %1$s = nuovo nome. */
	NOME("nome", 2),
	UOVO("uovo", 2),
	/** Lo tocca un altro giocatore: %1$s = il suo amico. */
	ESTRANEO("estraneo", 2),
	/** Hai messo il cappello per terra: corre a fare la magia. */
	ARRIVO("arrivo", 3),
	/** Le parole magiche, mentre agita la bacchetta. */
	MAGIA("magia", 4),
	/** Dal cappello e' uscito un animale: %1$s = nome dell'animale. */
	ANIMALE("animale", 4),
	/** Dal cappello e' uscito un coniglio vero. */
	CUGINO("cugino", 2),
	/** Dal cappello sono usciti dei fiori. */
	FIORI("fiori", 3),
	/** Intorno al cappello e' spuntato un giardino. */
	GIARDINO("giardino", 2),
	/** Dal cappello sono usciti dei dolcetti. */
	DOLCI("dolci", 3),
	/** Dal cappello e' uscito un tesoro: %1$s = nome del tesoro. */
	TESORO("tesoro", 2),
	/** La magia non e' riuscita (solo un po' di fumo). */
	OPS("ops", 3),
	/** Qualcuno ha tolto il cappello prima della magia. */
	SPARITO("sparito", 2);

	private final String id;
	private final int quante;

	FraseConiglio(final String id, final int quante) {
		this.id = id;
		this.quante = quante;
	}

	public int quante() {
		return this.quante;
	}

	public String chiave(final int numero) {
		return "coniglio.frase." + this.id + "." + numero;
	}

	public String chiaveCasuale(final RandomSource random) {
		return this.chiave(1 + random.nextInt(this.quante));
	}
}
