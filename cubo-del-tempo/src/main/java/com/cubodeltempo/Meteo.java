package com.cubodeltempo;

import net.minecraft.util.StringRepresentable;

/**
 * Quello che mostra il Cubo del Tempo. SOLE e LUNA sono tutti e due "sereno": di notte il sole diventa la luna.
 */
public enum Meteo implements StringRepresentable {
	SOLE("sole", 1),
	LUNA("luna", 2),
	PIOGGIA("pioggia", 3),
	TEMPORALE("temporale", 4),
	NEVE("neve", 5);

	private final String nome;
	private final int segnale;

	Meteo(String nome, int segnale) {
		this.nome = nome;
		this.segnale = segnale;
	}

	@Override
	public String getSerializedName() {
		return this.nome;
	}

	/** Forza del segnale letto da un comparatore attaccato al cubo (1 = sole ... 5 = neve). */
	public int segnale() {
		return this.segnale;
	}

	public boolean sereno() {
		return this == SOLE || this == LUNA;
	}

	/** Il tempo che arriva cliccando col tasto destro: sole -> pioggia -> temporale -> neve -> sole. */
	public Meteo prossimo() {
		return switch (this) {
			case SOLE, LUNA -> PIOGGIA;
			case PIOGGIA -> TEMPORALE;
			case TEMPORALE -> NEVE;
			case NEVE -> SOLE;
		};
	}

	/** Chiave della traduzione del nome (it_it.json / en_us.json). */
	public String chiaveNome() {
		return "meteo.cubodeltempo." + this.nome;
	}
}
