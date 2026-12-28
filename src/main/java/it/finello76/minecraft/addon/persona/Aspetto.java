package it.finello76.minecraft.addon.persona;

import java.util.Random;

/**
 * Com'e' fatta una persona, tutto chiuso in un solo numero (cosi' si salva e si manda al client facilmente), e il pittore
 * che ne disegna la pelle 64x64 con la disposizione delle skin dei giocatori (quella di Steve e Alex).
 * <p>
 * Qui non c'e' niente di Minecraft: i colori sono int ARGB e la pelle e' un int[64*64].
 */
public final class Aspetto {
	// ---------------------------------------------------------------- le caratteristiche

	public static final int[] PELLI = {
		rgb(255, 224, 200), rgb(241, 194, 160), rgb(224, 172, 130), rgb(198, 140, 95), rgb(150, 100, 65), rgb(105, 68, 45) };
	public static final int[] OCCHI = { rgb(95, 60, 30), rgb(60, 110, 200), rgb(60, 140, 70), rgb(40, 30, 25), rgb(140, 110, 50) };
	public static final int[] CAPELLI = {
		rgb(30, 25, 25), rgb(70, 45, 25), rgb(120, 80, 45), rgb(225, 190, 100), rgb(190, 85, 35), rgb(150, 150, 150) };
	public static final int[] VESTITI = {
		rgb(200, 40, 40), rgb(40, 90, 200), rgb(60, 160, 70), rgb(240, 200, 50), rgb(150, 70, 190), rgb(240, 130, 40),
		rgb(240, 130, 170), rgb(70, 190, 210), rgb(245, 245, 245), rgb(50, 50, 55), rgb(120, 85, 55), rgb(40, 50, 100) };
	public static final int[] SCARPE = { rgb(35, 30, 30), rgb(240, 240, 240), rgb(110, 70, 40), rgb(200, 40, 40), rgb(40, 80, 180) };

	/** Forme dei capelli: 0..3 da maschio, 4..7 da femmina. */
	public static final String[] FORME_CAPELLI = { "corti", "rasati", "ricci", "ciuffo", "lunghi", "coda", "caschetto", "trecce" };
	/** Sopra: 0 maglietta, 1 maniche lunghe, 2 felpa, 3 canottiera (maschi) o vestito (femmine). */
	public static final String[] SOPRA = { "maglietta", "maniche lunghe", "felpa", "canottiera/vestito" };
	/** Sotto: 0 pantaloni lunghi, 1 pantaloncini, 2 gonna (alle femmine; ai maschi diventano pantaloni). */
	public static final String[] SOTTO = { "pantaloni", "pantaloncini", "gonna" };

	public final boolean femmina;
	public final int pelle, occhi, occhiali, capelli, coloreCapelli, sopra, coloreSopra, sotto, coloreSotto, scarpe;
	public final boolean righe;

	public Aspetto(int codice) {
		femmina = (codice & 1) != 0;
		pelle = (codice >>> 1 & 7) % PELLI.length;
		occhi = (codice >>> 4 & 7) % OCCHI.length;
		occhiali = codice >>> 7 & 3;
		capelli = (codice >>> 9 & 3) + (femmina ? 4 : 0);
		coloreCapelli = (codice >>> 11 & 7) % CAPELLI.length;
		sopra = codice >>> 14 & 3;
		coloreSopra = (codice >>> 16 & 15) % VESTITI.length;
		int s = (codice >>> 20 & 3) % SOTTO.length;
		sotto = !femmina && s == 2 ? 0 : s;
		coloreSotto = (codice >>> 22 & 15) % VESTITI.length;
		scarpe = (codice >>> 26 & 7) % SCARPE.length;
		righe = (codice >>> 29 & 1) != 0;
	}

	/** Una persona a caso; i bambini non hanno i capelli grigi. */
	public static int aCaso(Random r, boolean bambino) {
		int capelli = r.nextInt(CAPELLI.length - (bambino ? 1 : 0));
		int occhiali = r.nextInt(10) < 7 ? 0 : 1 + r.nextInt(3);
		int sotto = r.nextInt(3);
		int coloreSotto = r.nextInt(VESTITI.length);
		return (r.nextBoolean() ? 1 : 0)
			| r.nextInt(PELLI.length) << 1
			| r.nextInt(OCCHI.length) << 4
			| occhiali << 7
			| r.nextInt(4) << 9
			| capelli << 11
			| r.nextInt(4) << 14
			| r.nextInt(VESTITI.length) << 16
			| sotto << 20
			| coloreSotto << 22
			| r.nextInt(SCARPE.length) << 26
			| (r.nextInt(4) == 0 ? 1 : 0) << 29;
	}

	public boolean braccia3() {
		return femmina;
	}

	// ---------------------------------------------------------------- il pittore

	private final int[] px = new int[64 * 64];

	/**
	 * Una scatola della skin: (u, v) e' l'angolo in alto a sinistra del suo pezzo di texture, w larghezza, h altezza, d
	 * profondita'. Le facce: sopra, sotto, destra, davanti, sinistra, dietro.
	 */
	private record Scatola(int u, int v, int w, int h, int d) {
	}

	private static final Scatola TESTA = new Scatola(0, 0, 8, 8, 8), CAPPELLO = new Scatola(32, 0, 8, 8, 8);
	private static final Scatola BUSTO = new Scatola(16, 16, 8, 12, 4), GIACCA = new Scatola(16, 32, 8, 12, 4);
	private static final Scatola GAMBA_D = new Scatola(0, 16, 4, 12, 4), PANT_D = new Scatola(0, 32, 4, 12, 4);
	private static final Scatola GAMBA_S = new Scatola(16, 48, 4, 12, 4), PANT_S = new Scatola(0, 48, 4, 12, 4);

	private Scatola braccioD() {
		return new Scatola(40, 16, braccia3() ? 3 : 4, 12, 4);
	}

	private Scatola manicaD() {
		return new Scatola(40, 32, braccia3() ? 3 : 4, 12, 4);
	}

	private Scatola braccioS() {
		return new Scatola(32, 48, braccia3() ? 3 : 4, 12, 4);
	}

	private Scatola manicaS() {
		return new Scatola(48, 48, braccia3() ? 3 : 4, 12, 4);
	}

	private void p(int x, int y, int c) {
		if (x >= 0 && y >= 0 && x < 64 && y < 64) {
			px[y * 64 + x] = c;
		}
	}

	/** Tutte le facce laterali della scatola, righe da y0 a y1 (0 = in alto). */
	private void giro(Scatola s, int y0, int y1, int c) {
		int giro = 2 * (s.w + s.d);
		for (int y = Math.max(0, y0); y <= Math.min(s.h - 1, y1); y++) {
			for (int x = 0; x < giro; x++) {
				p(s.u + x, s.v + s.d + y, c);
			}
		}
	}

	private void sopra(Scatola s, int c) {
		for (int z = 0; z < s.d; z++) {
			for (int x = 0; x < s.w; x++) {
				p(s.u + s.d + x, s.v + z, c);
			}
		}
	}

	private void sotto(Scatola s, int c) {
		for (int z = 0; z < s.d; z++) {
			for (int x = 0; x < s.w; x++) {
				p(s.u + s.d + s.w + x, s.v + z, c);
			}
		}
	}

	/** Un pixel sulla faccia davanti (x 0 = a sinistra guardando la persona). */
	private void davanti(Scatola s, int x, int y, int c) {
		p(s.u + s.d + x, s.v + s.d + y, c);
	}

	private void dietro(Scatola s, int x, int y, int c) {
		p(s.u + 2 * s.d + s.w + x, s.v + s.d + y, c);
	}

	/** Faccia destra della persona (a sinistra guardandola), x 0 = verso il dietro. */
	private void latoDestro(Scatola s, int x, int y, int c) {
		p(s.u + x, s.v + s.d + y, c);
	}

	/** Faccia sinistra della persona, x 0 = verso il davanti. */
	private void latoSinistro(Scatola s, int x, int y, int c) {
		p(s.u + s.d + s.w + x, s.v + s.d + y, c);
	}

	private void tutta(Scatola s, int c) {
		giro(s, 0, s.h - 1, c);
		sopra(s, c);
		sotto(s, c);
	}

	/** Disegna la pelle (64x64, ARGB, trasparente dove non c'e' niente negli strati sopra). */
	public int[] dipingi() {
		java.util.Arrays.fill(px, 0);
		int pel = PELLI[pelle];
		for (Scatola s : new Scatola[] { TESTA, BUSTO, braccioD(), braccioS(), GAMBA_D, GAMBA_S }) {
			tutta(s, pel);
		}
		faccia(pel);
		vestiti(pel);
		capelli();
		occhiali();
		return px;
	}

	// ---------------------------------------------------------------- i pirati

	private static final int[] RIGHE_PIRATA = { rgb(190, 40, 40), rgb(35, 55, 120), rgb(40, 40, 48), rgb(35, 105, 70) };
	private static final int[] STOFFE_PIRATA = { rgb(95, 65, 40), rgb(45, 45, 55), rgb(40, 50, 85), rgb(110, 35, 35), rgb(110, 105, 85) };
	private static final int[] BANDANE = { rgb(200, 35, 40), rgb(35, 35, 40), rgb(35, 80, 170), rgb(130, 45, 130) };

	/**
	 * La stessa persona vestita da pirata: maglia a righe, fascia con la fibbia d'oro, pantaloni strappati e stivali; qualcuno
	 * ha il gilet, i maschi quasi sempre la barba. Senza cappello ha la bandana e a volte la benda sull'occhio (il cappello da
	 * pirata ha la sua).
	 */
	public int[] dipingiPirata(boolean cappello) {
		java.util.Arrays.fill(px, 0);
		int pel = PELLI[pelle];
		for (Scatola s : new Scatola[] { TESTA, BUSTO, braccioD(), braccioS(), GAMBA_D, GAMBA_S }) {
			tutta(s, pel);
		}
		faccia(pel);
		vestitiPirata(pel);
		capelli();
		if (!femmina) {
			barba();
		}
		if (!cappello) {
			bandana();
			if (occhiali != 0 || occhi % 2 == 0) {
				benda();
			}
		}
		// orecchino d'oro
		latoSinistro(CAPPELLO, 3, 5, rgb(240, 200, 70));
		return px;
	}

	private void vestitiPirata(int pel) {
		int riga = RIGHE_PIRATA[coloreSopra % RIGHE_PIRATA.length];
		int panna = rgb(236, 228, 208);
		for (int y = 0; y < 12; y++) {
			giro(BUSTO, y, y, y / 2 % 2 == 0 ? panna : riga);
		}
		sopra(BUSTO, panna);
		davanti(BUSTO, 3, 0, pel);
		davanti(BUSTO, 4, 0, pel);
		davanti(BUSTO, 3, 1, mix(pel, 0xFF000000, 0.1));
		int manica = sopra == 0 ? 5 : 8; // qualcuno ha le maniche rimboccate
		for (Scatola b : new Scatola[] { braccioD(), braccioS() }) {
			for (int y = 0; y <= manica; y++) {
				giro(b, y, y, y / 2 % 2 == 0 ? panna : riga);
			}
			sopra(b, panna);
			for (int x = 0; x < 4; x += 2) {
				davanti(b, x, manica + 1, riga); // orlo sfrangiato
				dietro(b, x, manica + 1, riga);
			}
		}
		int oro = rgb(240, 200, 70);
		if (sopra >= 2) {
			// gilet aperto davanti, coi bottoni d'oro
			int gilet = STOFFE_PIRATA[(coloreSopra + 1) % STOFFE_PIRATA.length];
			int orlo = mix(gilet, 0xFF000000, 0.3);
			for (int y = 0; y < 9; y++) {
				int c = y == 8 ? orlo : gilet;
				for (int x : new int[] { 0, 1, 6, 7 }) {
					davanti(GIACCA, x, y, x == 1 || x == 6 ? orlo : c);
				}
				for (int x = 0; x < 8; x++) {
					dietro(GIACCA, x, y, c);
				}
				for (int x = 0; x < 4; x++) {
					latoDestro(GIACCA, x, y, c);
					latoSinistro(GIACCA, x, y, c);
				}
			}
			davanti(GIACCA, 1, 3, oro);
			davanti(GIACCA, 1, 6, oro);
			davanti(GIACCA, 6, 3, oro);
			davanti(GIACCA, 6, 6, oro);
		}
		// fascia in vita con la fibbia
		int fascia = righe ? rgb(225, 175, 50) : BANDANE[(coloreSotto + 1) % BANDANE.length];
		giro(GIACCA, 9, 9, fascia);
		giro(GIACCA, 10, 10, mix(fascia, 0xFF000000, 0.25));
		for (int y = 9; y <= 10; y++) {
			davanti(GIACCA, 3, y, oro);
			davanti(GIACCA, 4, y, oro);
		}
		// pantaloni e stivali col risvolto
		int g = STOFFE_PIRATA[coloreSotto % STOFFE_PIRATA.length];
		int gs = mix(g, 0xFF000000, 0.25);
		giro(BUSTO, 11, 11, g);
		int cuoio = rgb(60, 38, 24);
		Scatola[] sopraGambe = { PANT_D, PANT_S };
		int n = 0;
		for (Scatola s : new Scatola[] { GAMBA_D, GAMBA_S }) {
			giro(s, 0, 7, g);
			sopra(s, g);
			for (int y = 1; y < 7; y += 2) {
				latoDestro(s, 2, y, gs);
				latoSinistro(s, 1, y, gs);
			}
			davanti(s, 1 + n, 4, gs); // una toppa
			giro(s, 8, 11, cuoio);
			sotto(s, mix(cuoio, 0xFF000000, 0.4));
			giro(sopraGambe[n], 7, 8, mix(cuoio, 0xFFFFFFFF, 0.15));
			n++;
		}
	}

	private void barba() {
		int c = CAPELLI[coloreCapelli];
		int sc = mix(c, 0xFF000000, 0.2);
		int tipo = sotto + (righe ? 1 : 0); // 0 barba piena, 1 baffi e pizzetto, 2 barba e baffi lunghi, 3 solo un velo
		if (tipo == 3) {
			int velo = mix(c, PELLI[pelle], 0.55);
			for (int x = 0; x < 8; x++) {
				davanti(TESTA, x, 7, velo);
			}
			davanti(TESTA, 1, 6, velo);
			davanti(TESTA, 6, 6, velo);
			return;
		}
		for (int x = 2; x <= 5; x++) {
			davanti(TESTA, x, 5, c); // baffi
		}
		davanti(TESTA, 2, 6, sc);
		davanti(TESTA, 5, 6, sc);
		for (int x = tipo == 1 ? 3 : 0; x <= (tipo == 1 ? 4 : 7); x++) {
			davanti(TESTA, x, 7, x % 2 == 0 ? c : sc);
			davanti(CAPPELLO, x, 7, x % 2 == 0 ? c : sc);
		}
		if (tipo == 1) {
			return;
		}
		for (int y = 5; y <= 7; y++) {
			davanti(TESTA, 0, y, c);
			davanti(TESTA, 7, y, c);
			if (y > 5) {
				davanti(TESTA, 1, y, c);
				davanti(TESTA, 6, y, c);
			}
			for (int x = 0; x < 3; x++) {
				latoDestro(TESTA, 7 - x, y, c);
				latoSinistro(TESTA, x, y, c);
			}
		}
	}

	/** La bandana: copre la fronte e la testa, annodata dietro. */
	private void bandana() {
		int c = BANDANE[scarpe % BANDANE.length];
		int sc = mix(c, 0xFF000000, 0.25);
		int puntino = mix(c, 0xFFFFFFFF, 0.75);
		for (Scatola s : new Scatola[] { TESTA, CAPPELLO }) {
			sopra(s, c);
			giro(s, 0, 1, c);
			giro(s, 2, 2, sc);
		}
		for (int x = 1; x < 32; x += 4) {
			p(CAPPELLO.u + x, CAPPELLO.v + CAPPELLO.d + (x / 4) % 2, puntino);
		}
		for (int z = 1; z < 8; z += 3) {
			for (int x = z % 2 + 1; x < 8; x += 3) {
				p(CAPPELLO.u + CAPPELLO.d + x, CAPPELLO.v + z, puntino);
			}
		}
		// il nodo e le due code sulla nuca
		dietro(CAPPELLO, 3, 3, sc);
		dietro(CAPPELLO, 4, 3, sc);
		dietro(CAPPELLO, 2, 4, c);
		dietro(CAPPELLO, 5, 4, c);
		dietro(CAPPELLO, 2, 5, c);
		dietro(CAPPELLO, 5, 5, sc);
	}

	/** La benda nera su un occhio. */
	private void benda() {
		int nero = rgb(22, 20, 24);
		for (int x = 5; x <= 6; x++) {
			for (int y = 3; y <= 5; y++) {
				davanti(CAPPELLO, x, y, y == 5 && x == 6 ? 0 : nero);
			}
		}
		for (int x = 0; x < 5; x++) {
			davanti(CAPPELLO, x, 3, nero);
		}
		davanti(CAPPELLO, 7, 3, nero);
		for (int x = 0; x < 8; x++) {
			latoDestro(CAPPELLO, x, 3, nero);
			latoSinistro(CAPPELLO, x, 3, nero);
		}
	}

	private void faccia(int pel) {
		int ombra = mix(pel, 0xFF000000, 0.12);
		// occhi: bianco fuori, colore dentro (niente nasone: solo un'ombra leggerissima)
		int bianco = rgb(250, 250, 250);
		davanti(TESTA, 1, 4, bianco);
		davanti(TESTA, 2, 4, OCCHI[occhi]);
		davanti(TESTA, 5, 4, OCCHI[occhi]);
		davanti(TESTA, 6, 4, bianco);
		if (femmina) {
			// ciglia
			davanti(TESTA, 1, 3, rgb(40, 30, 30));
			davanti(TESTA, 6, 3, rgb(40, 30, 30));
			davanti(TESTA, 1, 5, mix(pel, rgb(240, 120, 120), 0.35)); // guance
			davanti(TESTA, 6, 5, mix(pel, rgb(240, 120, 120), 0.35));
		}
		davanti(TESTA, 3, 5, ombra);
		davanti(TESTA, 4, 5, ombra);
		// bocca
		int bocca = femmina ? mix(pel, rgb(200, 60, 80), 0.55) : mix(pel, rgb(120, 50, 40), 0.45);
		davanti(TESTA, 3, 6, bocca);
		davanti(TESTA, 4, 6, bocca);
		if (!femmina) {
			davanti(TESTA, 2, 6, mix(pel, bocca, 0.4));
			davanti(TESTA, 5, 6, mix(pel, bocca, 0.4));
		}
		// orecchie un pelo piu' scure
		latoDestro(TESTA, 4, 4, ombra);
		latoSinistro(TESTA, 3, 4, ombra);
	}

	private void vestiti(int pel) {
		int c = VESTITI[coloreSopra];
		int scuro = mix(c, 0xFF000000, 0.25);
		int chiaro = mix(c, 0xFFFFFFFF, 0.45);
		boolean vestito = femmina && sopra == 3;
		boolean canottiera = !femmina && sopra == 3;
		// busto
		giro(BUSTO, 0, 11, c);
		sopra(BUSTO, c);
		sotto(BUSTO, c);
		if (righe) {
			for (int y = 1; y < 12; y += 3) {
				giro(BUSTO, y, y, chiaro);
			}
		}
		// scollo
		davanti(BUSTO, 3, 0, pel);
		davanti(BUSTO, 4, 0, pel);
		if (canottiera) {
			for (int x : new int[] { 0, 1, 6, 7 }) {
				davanti(BUSTO, x, 0, pel);
				dietro(BUSTO, x, 0, pel);
			}
			davanti(BUSTO, 2, 0, pel);
			davanti(BUSTO, 5, 0, pel);
		}
		// maniche
		int maniche = switch (sopra) {
			case 0 -> 3;          // maglietta: maniche corte
			case 1, 2 -> 9;       // lunghe (le mani restano scoperte)
			default -> vestito ? 2 : -1;
		};
		for (Scatola b : new Scatola[] { braccioD(), braccioS() }) {
			if (maniche >= 0) {
				giro(b, 0, maniche, c);
				sopra(b, c);
				if (righe) {
					for (int y = 1; y <= maniche; y += 3) {
						giro(b, y, y, chiaro);
					}
				}
				if (maniche > 3) {
					giro(b, maniche, maniche, scuro); // polsino
				}
			}
		}
		if (sopra == 2) {
			// felpa: tasca a marsupio, lacci del cappuccio e cappuccio dietro sulla giacca
			for (int x = 2; x <= 5; x++) {
				davanti(BUSTO, x, 8, scuro);
				davanti(BUSTO, x, 9, scuro);
			}
			davanti(BUSTO, 3, 1, chiaro);
			davanti(BUSTO, 3, 2, chiaro);
			davanti(BUSTO, 4, 1, chiaro);
			davanti(BUSTO, 4, 2, chiaro);
			for (int x = 1; x <= 6; x++) {
				dietro(GIACCA, x, 0, scuro);
				dietro(GIACCA, x, 1, scuro);
				if (x > 1 && x < 6) {
					dietro(GIACCA, x, 2, scuro);
				}
			}
			giro(BUSTO, 11, 11, scuro);
		}
		if (vestito) {
			// il vestito continua sulle gambe come gonna (strato sopra, un po' piu' largo)
			for (Scatola g : new Scatola[] { PANT_D, PANT_S }) {
				giro(g, 0, 5, c);
				giro(g, 5, 5, scuro);
			}
			giro(BUSTO, 7, 7, scuro); // cintura del vestito
		}

		// gambe
		int g = VESTITI[coloreSotto];
		int gs = mix(g, 0xFF000000, 0.25);
		int altezzaSotto = switch (sotto) {
			case 0 -> 10;
			case 1 -> 4;
			default -> -1;
		};
		if (!vestito) {
			for (Scatola s : new Scatola[] { GAMBA_D, GAMBA_S }) {
				if (altezzaSotto >= 0) {
					giro(s, 0, altezzaSotto, g);
					sopra(s, g);
				}
			}
			if (sotto == 2) {
				for (Scatola s : new Scatola[] { PANT_D, PANT_S }) {
					giro(s, 0, 4, g);
					giro(s, 4, 4, gs);
				}
				giro(BUSTO, 11, 11, g);
			} else if (sopra != 2) {
				giro(BUSTO, 11, 11, mix(g, 0xFF000000, 0.4)); // cintura
				davanti(BUSTO, 3, 11, rgb(200, 170, 60));
			}
			if (sotto == 0) {
				// cucitura in mezzo ai pantaloni
				for (int y = 1; y < 10; y++) {
					latoDestro(GAMBA_D, 2, y, gs);
					latoSinistro(GAMBA_S, 1, y, gs);
				}
			}
		}
		// scarpe
		int sc = SCARPE[scarpe];
		for (Scatola s : new Scatola[] { GAMBA_D, GAMBA_S }) {
			giro(s, 11, 11, sc);
			sotto(s, mix(sc, 0xFF000000, 0.3));
			davanti(s, 0, 10, sc);
			davanti(s, 1, 10, sc);
			davanti(s, 2, 10, sc);
			davanti(s, 3, 10, sc);
		}
	}

	private void capelli() {
		int c = CAPELLI[coloreCapelli];
		int sc = mix(c, 0xFF000000, 0.2);
		int ch = mix(c, 0xFFFFFFFF, 0.2);
		// sopracciglia
		davanti(TESTA, 1, 3, femmina ? rgb(40, 30, 30) : sc);
		davanti(TESTA, 2, 3, sc);
		davanti(TESTA, 5, 3, sc);
		davanti(TESTA, 6, 3, femmina ? rgb(40, 30, 30) : sc);
		if (femmina) {
			davanti(TESTA, 2, 3, mix(sc, PELLI[pelle], 0.3));
			davanti(TESTA, 5, 3, mix(sc, PELLI[pelle], 0.3));
		}

		sopra(TESTA, c);
		switch (capelli) {
			case 0 -> { // corti
				frangia(TESTA, 1, c, sc);
				lati(TESTA, 2, c);
				basette(c);
				nuca(TESTA, 4, c);
			}
			case 1 -> { // rasati: un velo di capelli
				int r = mix(c, PELLI[pelle], 0.45);
				sopra(TESTA, r);
				frangia(TESTA, 0, r, r);
				lati(TESTA, 1, r);
				nuca(TESTA, 3, r);
			}
			case 2 -> { // ricci, gonfi (anche sullo strato sopra)
				frangia(TESTA, 1, c, sc);
				lati(TESTA, 3, c);
				nuca(TESTA, 5, c);
				sopra(CAPPELLO, c);
				for (int x = 0; x < 8; x++) {
					if (x % 2 == 0) {
						davanti(CAPPELLO, x, 0, ch);
					}
					for (int y = 0; y < 4; y++) {
						if ((x + y) % 2 == 0) {
							latoDestro(CAPPELLO, x, y, c);
							latoSinistro(CAPPELLO, x, y, c);
						}
					}
					for (int y = 0; y < 6; y++) {
						if ((x + y) % 2 == 0) {
							dietro(CAPPELLO, x, y, y % 3 == 0 ? ch : c);
						}
					}
				}
			}
			case 3 -> { // ciuffo all'insu'
				frangia(TESTA, 1, c, sc);
				lati(TESTA, 2, c);
				basette(c);
				nuca(TESTA, 4, c);
				for (int x = 2; x <= 5; x++) {
					davanti(CAPPELLO, x, 0, ch);
				}
				davanti(CAPPELLO, 3, 1, c);
				davanti(CAPPELLO, 4, 1, c);
				for (int z = 0; z < 4; z++) {
					for (int x = 2; x <= 5; x++) {
						p(CAPPELLO.u + CAPPELLO.d + x, CAPPELLO.v + z, c);
					}
				}
			}
			case 4 -> { // lunghi e sciolti
				frangiaDivisa(c, sc);
				lati(TESTA, 7, c);
				nuca(TESTA, 7, c);
				volume(7, c, ch);
				// scendono sulle spalle e sulla schiena
				for (int x = 0; x < 8; x++) {
					for (int y = 0; y < 5; y++) {
						dietro(GIACCA, x, y, y == 4 ? sc : c);
					}
				}
				for (int y = 0; y < 3; y++) {
					davanti(GIACCA, 0, y, c);
					davanti(GIACCA, 7, y, c);
				}
			}
			case 5 -> { // coda di cavallo
				frangiaDivisa(c, sc);
				lati(TESTA, 3, c);
				nuca(TESTA, 7, c);
				dietro(CAPPELLO, 3, 3, rgb(220, 50, 80)); // elastico
				dietro(CAPPELLO, 4, 3, rgb(220, 50, 80));
				for (int y = 4; y < 8; y++) {
					dietro(CAPPELLO, 3, y, c);
					dietro(CAPPELLO, 4, y, ch);
				}
				for (int y = 0; y < 5; y++) {
					dietro(GIACCA, 3, y, c);
					dietro(GIACCA, 4, y, y == 4 ? sc : ch);
				}
			}
			case 6 -> { // caschetto
				frangia(TESTA, 1, c, sc);
				lati(TESTA, 5, c);
				nuca(TESTA, 6, c);
				volume(5, c, ch);
				davanti(CAPPELLO, 0, 4, c);
				davanti(CAPPELLO, 7, 4, c);
				davanti(CAPPELLO, 0, 5, sc);
				davanti(CAPPELLO, 7, 5, sc);
			}
			default -> { // due trecce sulle spalle
				frangiaDivisa(c, sc);
				lati(TESTA, 7, c);
				nuca(TESTA, 7, c);
				for (int y = 0; y < 7; y++) {
					int t = y % 2 == 0 ? c : sc;
					davanti(GIACCA, 0, y, t);
					davanti(GIACCA, 7, y, t);
				}
				davanti(GIACCA, 0, 7, rgb(220, 50, 80));
				davanti(GIACCA, 7, 7, rgb(220, 50, 80));
			}
		}
	}

	private void frangia(Scatola s, int righe, int c, int sc) {
		for (int y = 0; y <= righe && y < 2; y++) {
			for (int x = 0; x < 8; x++) {
				davanti(s, x, y, y == righe ? sc : c);
			}
		}
		if (righe == 0) {
			for (int x = 0; x < 8; x++) {
				davanti(s, x, 0, c);
			}
		}
	}

	/** Frangia con la riga in mezzo, che scende ai lati del viso. */
	private void frangiaDivisa(int c, int sc) {
		for (int x = 0; x < 8; x++) {
			davanti(TESTA, x, 0, c);
		}
		for (int x : new int[] { 0, 1, 2, 5, 6, 7 }) {
			davanti(TESTA, x, 1, c);
		}
		davanti(TESTA, 3, 1, sc);
		for (int y = 2; y < 7; y++) {
			davanti(TESTA, 0, y, c);
			davanti(TESTA, 7, y, c);
		}
	}

	private void lati(Scatola s, int fino, int c) {
		for (int y = 0; y <= fino; y++) {
			for (int x = 0; x < 8; x++) {
				latoDestro(s, x, y, c);
				latoSinistro(s, x, y, c);
			}
		}
	}

	private void basette(int c) {
		latoDestro(TESTA, 6, 3, c);
		latoDestro(TESTA, 7, 3, c);
		latoSinistro(TESTA, 0, 3, c);
		latoSinistro(TESTA, 1, 3, c);
	}

	private void nuca(Scatola s, int fino, int c) {
		for (int y = 0; y <= fino; y++) {
			for (int x = 0; x < 8; x++) {
				dietro(s, x, y, c);
			}
		}
	}

	/** Capelli gonfi: anche lo strato sopra la testa, ai lati e dietro (davanti libero per il viso). */
	private void volume(int fino, int c, int ch) {
		sopra(CAPPELLO, c);
		for (int y = 0; y <= fino; y++) {
			for (int x = 0; x < 8; x++) {
				int t = (x + y * 3) % 5 == 0 ? ch : c;
				latoDestro(CAPPELLO, x, y, t);
				latoSinistro(CAPPELLO, x, y, t);
				dietro(CAPPELLO, x, y, t);
			}
		}
		for (int x = 0; x < 8; x++) {
			davanti(CAPPELLO, x, 0, c);
		}
	}

	private void occhiali() {
		if (occhiali == 0) {
			return;
		}
		int montatura = switch (occhiali) {
			case 1 -> rgb(25, 25, 30);
			case 2 -> rgb(200, 40, 50);
			default -> rgb(20, 20, 20);
		};
		boolean sole = occhiali == 3;
		int lente = sole ? rgb(30, 30, 40) : 0;
		// sullo strato sopra, davanti agli occhi: cosi' stanno un po' staccati dalla faccia
		for (int x : new int[] { 1, 2, 5, 6 }) {
			davanti(CAPPELLO, x, 3, montatura);
			davanti(CAPPELLO, x, 5, montatura);
			if (sole) {
				davanti(CAPPELLO, x, 4, lente);
			}
		}
		davanti(CAPPELLO, 0, 4, montatura);
		davanti(CAPPELLO, 3, 4, montatura);
		davanti(CAPPELLO, 4, 4, montatura);
		davanti(CAPPELLO, 7, 4, montatura);
		// stanghette
		for (int x = 4; x < 8; x++) {
			latoDestro(CAPPELLO, x, 4, montatura);
		}
		for (int x = 0; x < 4; x++) {
			latoSinistro(CAPPELLO, x, 4, montatura);
		}
	}

	// ---------------------------------------------------------------- colori

	public static int rgb(int r, int g, int b) {
		return 0xFF000000 | (r & 255) << 16 | (g & 255) << 8 | b & 255;
	}

	public static int mix(int a, int b, double t) {
		int r = (int) Math.round((a >> 16 & 255) + ((b >> 16 & 255) - (a >> 16 & 255)) * t);
		int g = (int) Math.round((a >> 8 & 255) + ((b >> 8 & 255) - (a >> 8 & 255)) * t);
		int bl = (int) Math.round((a & 255) + ((b & 255) - (a & 255)) * t);
		return rgb(r, g, bl);
	}
}
