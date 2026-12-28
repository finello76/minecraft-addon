import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import javax.imageio.ImageIO;

/**
 * Genera texture, modelli, ricette e bottino della spiaggia: paguro, granchio, aragosta, cavalluccio marino (4 colori), le
 * loro uova, la palma a pezzi e la noce di cocco. Le scatole corrispondono ai modelli in client/mare/*Model.java.
 * Uso (dalla cartella del progetto): java tools/GenMare.java
 */
public class GenMare {
	static final Path ASSETS = Path.of("src/main/resources/assets/superpistoni");
	static final Path DATI = Path.of("src/main/resources/data/superpistoni");
	static Random r = new Random(7);

	enum F { SU, GIU, DESTRA, DAVANTI, SINISTRA, DIETRO }

	/** Colore di un pixel di una faccia larga w e alta h. */
	interface Pittore {
		int colore(F faccia, int x, int y, int w, int h);
	}

	public static void main(String[] args) throws IOException {
		granchio();
		aragosta();
		paguro();
		cavallucci();
		palma();
		dati();
		System.out.println("Fatto.");
	}

	// ---------------------------------------------------------------- animali

	static void granchio() throws IOException {
		BufferedImage img = nuova(64);
		int rosso = 0xE2502C, scuro = 0xB93A20, chiaro = 0xF7C08A;
		box(img, 0, 0, 9, 4, 6, (f, x, y, w, h) -> {
			if (f == F.GIU) return chiaro;
			if (f == F.DAVANTI && y == 2 && x >= 3 && x <= 5) return 0x5E1A10; // il sorriso
			if (f == F.DAVANTI && y == 1 && (x == 2 || x == 6)) return 0x5E1A10;
			if (f != F.SU && y == h - 1) return chiaro;
			if (f == F.SU && ((x * 3 + y * 5) % 11 == 0)) return 0xF58A5C; // macchioline
			return rosso;
		});
		box(img, 32, 0, 3, 2, 5, (f, x, y, w, h) -> f == F.DAVANTI ? (y == h - 1 ? 0xFBE3C4 : 0xF58A5C) : rosso);
		box(img, 32, 8, 3, 1, 4, (f, x, y, w, h) -> f == F.DAVANTI || (f == F.GIU && y == 0) ? 0xFBE3C4 : 0xF07A4E);
		box(img, 48, 0, 2, 2, 4, (f, x, y, w, h) -> scuro);
		box(img, 0, 12, 1, 2, 1, (f, x, y, w, h) -> scuro);
		occhio(img, 6, 12, 2);
		box(img, 16, 12, 4, 1, 1, (f, x, y, w, h) -> scuro);
		box(img, 28, 12, 1, 6, 1, (f, x, y, w, h) -> y >= 4 ? 0x7E2415 : rosso);
		salva(img, "entity/granchio");
		uovo("uovo_granchio", rosso, chiaro);
	}

	static void aragosta() throws IOException {
		BufferedImage img = nuova(64);
		int rosso = 0xC22A26, scuro = 0x8E1B1D, chiaro = 0xE8694A;
		box(img, 0, 0, 5, 4, 8, (f, x, y, w, h) -> {
			if (f == F.GIU) return 0xEFA27C;
			if (f == F.SU && y == 4) return scuro; // il solco della corazza
			if (f == F.SU && x == 2) return chiaro;
			if (f == F.DAVANTI && y == 2 && x >= 1 && x <= 3) return 0x4A0E10;
			if (f != F.SU && y == h - 1) return 0xEFA27C;
			return rosso;
		});
		Pittore anelli = (f, x, y, w, h) -> f == F.GIU ? 0xEFA27C : f == F.SU ? (y == 2 ? scuro : rosso) : f == F.DESTRA ? (x == 2 ? scuro : rosso)
			: f == F.SINISTRA ? (x == 0 ? scuro : rosso) : rosso;
		box(img, 28, 0, 4, 3, 3, anelli);
		box(img, 44, 0, 4, 3, 3, anelli);
		box(img, 28, 8, 3, 1, 4, (f, x, y, w, h) -> f == F.SU && (y == 0 || y == 3) ? chiaro : rosso);
		box(img, 44, 8, 3, 1, 3, (f, x, y, w, h) -> f == F.SU && (y == 0 || y == 2) ? chiaro : rosso);
		box(img, 0, 14, 2, 2, 4, (f, x, y, w, h) -> scuro);
		box(img, 14, 14, 3, 2, 6, (f, x, y, w, h) -> f == F.DAVANTI ? (y == h - 1 ? 0xF6CFA8 : chiaro) : f == F.SU && x == 1 ? chiaro : rosso);
		box(img, 34, 14, 3, 1, 5, (f, x, y, w, h) -> f == F.DAVANTI ? 0xF6CFA8 : chiaro);
		box(img, 0, 24, 1, 1, 11, (f, x, y, w, h) -> (x + y) % 4 == 0 ? chiaro : scuro);
		box(img, 52, 14, 1, 1, 1, (f, x, y, w, h) -> 0x121014);
		box(img, 52, 18, 3, 1, 1, (f, x, y, w, h) -> scuro);
		box(img, 26, 24, 1, 5, 1, (f, x, y, w, h) -> y >= 3 ? 0x5E1214 : rosso);
		box(img, 32, 24, 1, 1, 2, (f, x, y, w, h) -> chiaro);
		salva(img, "entity/aragosta");
		uovo("uovo_aragosta", rosso, 0x4A0E10);
	}

	static void paguro() throws IOException {
		BufferedImage img = nuova(64);
		int crema = 0xEBD3A6, banda = 0xB8764A, corpo = 0xE8793A, scuro = 0xB9501F;
		// anelli lungo la conchiglia (in profondita'): ogni giro ha la sua striscia
		Pittore guscio = (f, x, y, w, h) -> {
			int fondo = f == F.SU || f == F.GIU ? y : f == F.DESTRA ? x : f == F.SINISTRA ? w - 1 - x : 0; // 0 = dietro
			return fondo % 3 == 0 ? banda : fondo % 3 == 1 ? 0xD9B27E : crema;
		};
		box(img, 0, 0, 8, 8, 6, (f, x, y, w, h) -> {
			if (f == F.DAVANTI) { // l'apertura della conchiglia, col bordo rosa
				boolean bordo = x == 0 || y == 0 || x == w - 1 || y == h - 1;
				boolean rosa = x == 1 || y == 1 || x == w - 2 || y == h - 2;
				return bordo ? crema : rosa ? 0xE9A08E : 0x4A2A26;
			}
			return guscio.colore(f, x, y, w, h);
		});
		box(img, 30, 0, 6, 6, 3, guscio);
		box(img, 0, 16, 4, 4, 3, guscio);
		box(img, 16, 16, 2, 2, 2, (f, x, y, w, h) -> banda);
		box(img, 30, 12, 3, 3, 5, (f, x, y, w, h) -> f == F.DAVANTI && y == 1 && x == 1 ? 0x5E2410 : f == F.GIU ? 0xF6B98A : corpo);
		box(img, 26, 16, 1, 2, 1, (f, x, y, w, h) -> scuro);
		box(img, 48, 0, 1, 1, 1, (f, x, y, w, h) -> 0x121014);
		box(img, 48, 4, 1, 1, 5, (f, x, y, w, h) -> scuro);
		box(img, 0, 26, 2, 2, 3, (f, x, y, w, h) -> scuro);
		box(img, 12, 26, 3, 2, 4, (f, x, y, w, h) -> f == F.DAVANTI ? (y == h - 1 ? 0xFBE3C4 : 0xF39A5E) : corpo);
		box(img, 28, 26, 3, 1, 3, (f, x, y, w, h) -> f == F.DAVANTI ? 0xFBE3C4 : 0xF39A5E);
		box(img, 42, 26, 3, 1, 1, (f, x, y, w, h) -> scuro);
		box(img, 52, 26, 1, 5, 1, (f, x, y, w, h) -> y >= 3 ? 0x7A3312 : corpo);
		salva(img, "entity/paguro");
		uovo("uovo_paguro", crema, corpo);
	}

	static void cavallucci() throws IOException {
		// giallo, arancione, rosa, azzurro: corpo, anelli, pancia
		int[][] colori = { { 0xF4C531, 0xD59A1C, 0xFFF0A8 }, { 0xF08A35, 0xC9621B, 0xFFD3A0 }, { 0xEE7FB0, 0xC9558C, 0xFFD0E4 }, { 0x4FB6DE, 0x2D86B5, 0xC9F0FF } };
		for (int i = 0; i < colori.length; i++) {
			r = new Random(20 + i);
			int c = colori[i][0], anello = colori[i][1], pancia = colori[i][2];
			BufferedImage img = nuova(64);
			Pittore anelli = (f, x, y, w, h) -> f == F.SU || f == F.GIU ? c : f == F.DAVANTI ? (y % 2 == 1 ? c : pancia) : (y % 2 == 1 ? anello : c);
			box(img, 0, 0, 4, 6, 4, anelli);
			box(img, 18, 0, 3, 4, 3, anelli);
			box(img, 32, 0, 3, 3, 4, (f, x, y, w, h) -> {
				if (f == F.DESTRA && y <= 1 && (x == 2 || x == 1)) return x == 2 && y == 0 ? 0xFFFFFF : 0x15131A; // gli occhi, grandi, ai lati
				if (f == F.SINISTRA && y <= 1 && (x == 1 || x == 2)) return x == 1 && y == 0 ? 0xFFFFFF : 0x15131A;
				return c;
			});
			box(img, 48, 0, 1, 1, 3, (f, x, y, w, h) -> c);
			box(img, 48, 5, 1, 1, 1, (f, x, y, w, h) -> f == F.DAVANTI ? 0x6B3A3A : anello);
			box(img, 56, 0, 1, 2, 3, (f, x, y, w, h) -> anello);
			for (int[] p : new int[][] { { 0, 12, 3, 4 }, { 8, 12, 2, 2 } }) { // le pinne: piatte, a raggi, chiare
				for (int y = 0; y < p[2] + p[3]; y++) {
					for (int x = 0; x < p[2] * 2; x++) {
						img.setRGB(p[0] + x, p[1] + y, 0xFF000000 | (y % 2 == 0 ? pancia : anello));
					}
				}
			}
			box(img, 14, 12, 3, 3, 3, anelli);
			box(img, 28, 12, 2, 3, 2, anelli);
			box(img, 38, 12, 2, 3, 2, anelli);
			box(img, 48, 12, 1, 3, 1, anelli);
			box(img, 54, 12, 1, 2, 1, anelli);
			salva(img, "entity/cavalluccio_marino_" + i);
		}
		uovo("uovo_cavalluccio_marino", colori[0][0], colori[2][0]);
	}

	/** Occhio a cubetto di lato n: nero col riflesso bianco davanti. */
	static void occhio(BufferedImage img, int u, int v, int n) {
		box(img, u, v, n, n, n, (f, x, y, w, h) -> f == F.DAVANTI ? (x == 0 && y == 0 ? 0xFFFFFF : 0x15131A) : f == F.SU ? 0x3A2A2C : 0x15131A);
	}

	static void uovo(String nome, int base, int macchie) throws IOException {
		r = new Random(nome.hashCode());
		BufferedImage img = nuova(16);
		for (int y = 0; y < 16; y++) {
			for (int x = 0; x < 16; x++) {
				double dx = (x - 7.5) / 5.2;
				double dy = (y - 8.8) / (y < 9 ? 7.0 : 6.0);
				double d = dx * dx + dy * dy;
				if (d <= 1.0) {
					boolean macchia = ((x * 5 + y * 3) % 11 < 2) || (x == 6 && y == 5) || (x == 9 && y == 10) || (x == 5 && y == 11);
					double luce = d > 0.8 ? 0.72 : 1.12 - Math.hypot(x - 5.5, y - 5.0) / 40;
					img.setRGB(x, y, tinta(macchia ? macchie : base, luce));
				}
			}
		}
		salva(img, "item/" + nome);
		oggettoPiatto(nome);
	}

	// ---------------------------------------------------------------- palma

	static void palma() throws IOException {
		r = new Random(3);
		// corteccia: anelli orizzontali con le fibre
		BufferedImage img = nuova(16);
		for (int y = 0; y < 16; y++) {
			for (int x = 0; x < 16; x++) {
				double l = y % 8 == 0 ? 1.12 : y % 8 == 7 ? 0.68 : 0.98 - (y % 8) * 0.025;
				img.setRGB(x, y, tinta(0xA98058, l * (0.93 + r.nextDouble() * 0.12) * (x % 3 == 0 ? 0.93 : 1)));
			}
		}
		salva(img, "block/tronco_di_palma");
		img = nuova(16);
		for (int y = 0; y < 16; y++) {
			for (int x = 0; x < 16; x++) {
				int anello = (int) Math.max(Math.abs(x - 7.5), Math.abs(y - 7.5));
				img.setRGB(x, y, tinta(anello >= 4 ? 0xA98058 : 0xD9BC8C, (anello % 2 == 0 ? 1.0 : 0.88) * (0.96 + r.nextDouble() * 0.08)));
			}
		}
		salva(img, "block/tronco_di_palma_sopra");
		// il cuore verde da cui partono le foglie
		img = nuova(16);
		for (int y = 0; y < 16; y++) {
			for (int x = 0; x < 16; x++) {
				img.setRGB(x, y, tinta(y > 11 ? 0x9A7A4A : 0x6E9A3C, (x % 4 == 0 ? 0.8 : 1.0) * (0.92 + r.nextDouble() * 0.14)));
			}
		}
		salva(img, "block/cima_di_palma");
		// la foglia in 3 pezzi, dalla base (0) alla punta (2): costa in mezzo e foglioline a pettine rivolte verso la punta (y = 0)
		for (int pezzo = 0; pezzo < 3; pezzo++) {
			img = nuova(16);
			for (int y = 0; y < 16; y++) {
				double lungo = pezzo + (15 - y) / 16.0; // 0 = attaccatura, 3 = punta
				double largo = lungo < 0.6 ? 2 + lungo * 9 : lungo < 1.9 ? 7.8 : 7.8 * Math.sqrt(Math.max(0, (3.0 - lungo) / 1.1));
				for (int x = 0; x < 16; x++) {
					double dx = Math.abs(x - 7.5);
					if (dx < 1 && lungo < 2.8) {
						img.setRGB(x, y, tinta(0xB5C15A, x == 7 ? 1.05 : 0.9));
					} else if (dx <= largo) {
						int fase = Math.floorMod(y + (int) (dx * 0.8), 4);
						if (fase != 3) {
							img.setRGB(x, y, tinta(0x4E9B34, (fase == 0 ? 1.18 : fase == 1 ? 1.0 : 0.8) * (0.95 + r.nextDouble() * 0.1)));
						}
					}
				}
			}
			salva(img, "block/foglia_di_palma_" + pezzo);
		}
		// la noce di cocco appesa
		img = nuova(16);
		for (int y = 0; y < 16; y++) {
			for (int x = 0; x < 16; x++) {
				img.setRGB(x, y, tinta(0x7A4E2B, (r.nextInt(4) == 0 ? 0.78 : 1.0) * (0.92 + r.nextDouble() * 0.16) * (1.1 - y * 0.015)));
			}
		}
		salva(img, "block/noce_di_cocco");
		// la noce di cocco da mangiare: mezza noce aperta, guscio marrone, polpa bianca, l'acqua dentro
		img = nuova(16);
		for (int y = 0; y < 16; y++) {
			for (int x = 0; x < 16; x++) {
				double guscio = Math.hypot((x - 7.5) / 6.6, (y - 8.5) / 6.2);
				double bocca = Math.hypot((x - 7.5) / 6.6, (y - 6.3) / 3.9);
				if (bocca <= 1.0) {
					img.setRGB(x, y, bocca > 0.84 ? tinta(0x5A371D, 1) : bocca > 0.5 ? tinta(0xFBF8EE, y > 7 ? 1.0 : 0.94) : tinta(0xD5E6E4, y > 6 ? 1.0 : 0.92));
				} else if (guscio <= 1.0 && y > 5) {
					img.setRGB(x, y, tinta(0x7A4E2B, (r.nextInt(4) == 0 ? 0.8 : 1.0) * (guscio > 0.85 ? 0.7 : 1.08)));
				}
			}
		}
		salva(img, "item/noce_di_cocco");
		oggettoPiatto("noce_di_cocco");

		// tronco: due anelli per blocco, piu' larghi in cima
		List<String> e = new ArrayList<>();
		for (int i = 0; i < 2; i++) {
			e.add(scatola(4, i * 8, 4, 12, i * 8 + 5, 12, "#lato", "#sopra", null));
			e.add(scatola(3, i * 8 + 5, 3, 13, i * 8 + 8, 13, "#lato", "#sopra", null));
		}
		modello("tronco_di_palma", "\"lato\": \"superpistoni:block/tronco_di_palma\", \"sopra\": \"superpistoni:block/tronco_di_palma_sopra\", \"particle\": \"superpistoni:block/tronco_di_palma\"", e, null);
		scrivi(ASSETS.resolve("blockstates/tronco_di_palma.json"), """
			{
			  "variants": {
			    "axis=y": { "model": "superpistoni:block/tronco_di_palma" },
			    "axis=z": { "model": "superpistoni:block/tronco_di_palma", "x": 90 },
			    "axis=x": { "model": "superpistoni:block/tronco_di_palma", "x": 90, "y": 90 }
			  }
			}
			""");
		String tex = "\"f0\": \"superpistoni:block/foglia_di_palma_0\", \"f1\": \"superpistoni:block/foglia_di_palma_1\", \"f2\": \"superpistoni:block/foglia_di_palma_2\", "
			+ "\"cuore\": \"superpistoni:block/cima_di_palma\", \"cocco\": \"superpistoni:block/noce_di_cocco\", \"particle\": \"superpistoni:block/foglia_di_palma_1\"";

		// foglia: parte dal blocco dietro (z = 20, dentro la cima) e si piega in giu' verso nord
		e = new ArrayList<>();
		fronda(e, 8, 10, 20, 0, 16, new double[] { 13, 12, 11 }, new double[] { 18, -12, -48 });
		modello("foglia_di_palma", tex, e, "0.45");
		StringBuilder v = new StringBuilder("{\n  \"variants\": {\n");
		String[] versi = { "north", "east", "south", "west" };
		for (int i = 0; i < 4; i++) {
			v.append("    \"facing=" + versi[i] + "\": { \"model\": \"superpistoni:block/foglia_di_palma\"" + (i == 0 ? "" : ", \"y\": " + i * 90) + " }" + (i < 3 ? "," : "") + "\n");
		}
		scrivi(ASSETS.resolve("blockstates/foglia_di_palma.json"), v + "  }\n}\n");

		// cima: il cuore, 4 foglie in diagonale che ricadono e 4 giovani dritte
		e = new ArrayList<>();
		e.add(scatola(4, 0, 4, 12, 5, 12, "#cuore", "#cuore", null));
		e.add(scatola(5, 5, 5, 11, 10, 11, "#cuore", "#cuore", null));
		for (int i = 0; i < 4; i++) {
			fronda(e, 8, 9, 8, 45 + i * 90, 13, new double[] { 10, 11, 9 }, new double[] { 32, -8, -50 });
			fronda(e, 8, 9, 8, 20 + i * 90, 8, new double[] { 7, 6, 5 }, new double[] { 72, 52, 15 });
		}
		modello("cima_di_palma", tex, e, null);
		double[][] posti = { { 9.5, 9 }, { 1.5, 8 }, { 6, 1.5 } };
		for (int i = 0; i < 3; i++) {
			double x = posti[i][0] + (i == 0 ? 1.5 : 0), z = posti[i][1];
			List<String> c = new ArrayList<>();
			c.add(scatola(x, 0.5 + i * 0.4, z, x + 5, 5.5 + i * 0.4, z + 5, "#cocco", "#cocco", null));
			c.add(scatola(x + 0.6, 0 + i * 0.4, z + 0.6, x + 4.4, 6 + i * 0.4, z + 4.4, "#cocco", "#cocco", null));
			modello("cima_di_palma_cocco" + (i + 1), tex, c, null);
			// per l'oggetto: la cima si vede gia' con le noci
			e.addAll(c);
		}
		modello("cima_di_palma_oggetto", tex, e, "0.42");
		scrivi(ASSETS.resolve("blockstates/cima_di_palma.json"), """
			{
			  "multipart": [
			    { "apply": { "model": "superpistoni:block/cima_di_palma" } },
			    { "when": { "cocchi": "1|2|3" }, "apply": { "model": "superpistoni:block/cima_di_palma_cocco1" } },
			    { "when": { "cocchi": "2|3" }, "apply": { "model": "superpistoni:block/cima_di_palma_cocco2" } },
			    { "when": { "cocchi": "3" }, "apply": { "model": "superpistoni:block/cima_di_palma_cocco3" } }
			  ]
			}
			""");
		oggetto("tronco_di_palma", "block/tronco_di_palma");
		oggetto("foglia_di_palma", "block/foglia_di_palma");
		oggetto("cima_di_palma", "block/cima_di_palma_oggetto");
	}

	/**
	 * Una foglia curva fatta di 3 piani, dalla base (bx, by, bz) verso nord girata di "giro" gradi in senso antiorario; ogni
	 * piano ha la sua lunghezza e la sua salita in gradi (negativa = scende). Ogni piano e' disegnato piatto e poi ruotato
	 * attorno al punto dove finisce quello prima.
	 */
	static void fronda(List<String> e, double bx, double by, double bz, double giro, double largo, double[] lunghi, double[] salite) {
		double g = Math.toRadians(giro);
		double avanti = 0, su = 0;
		for (int i = 0; i < 3; i++) {
			double hx = bx - Math.sin(g) * avanti, hy = by + su, hz = bz - Math.cos(g) * avanti;
			String rot = String.format(Locale.ROOT, "{ \"origin\": [%.3f, %.3f, %.3f], \"x\": %.1f, \"y\": %.1f, \"z\": 0 }", hx, hy, hz, salite[i], giro > 180 ? giro - 360 : giro);
			double x0 = hx - largo / 2, x1 = hx + largo / 2, z0 = hz - lunghi[i] - 0.3, z1 = hz;
			if (Math.min(x0, z0) < -16 || Math.max(x1, z1) > 32 || hy < -16 || hy > 32) {
				throw new IllegalStateException("Fuori dai limiti del modello: " + x0 + " " + z0 + " " + x1 + " " + z1);
			}
			e.add(String.format(Locale.ROOT, "    { \"from\": [%.3f, %.3f, %.3f], \"to\": [%.3f, %.3f, %.3f], \"rotation\": %s, \"shade\": false, \"faces\": {"
				+ " \"up\": { \"uv\": [0, 0, 16, 16], \"texture\": \"#f%d\" }, \"down\": { \"uv\": [0, 16, 16, 0], \"texture\": \"#f%d\" } } }",
				x0, hy, z0, x1, hy, z1, rot, i, i));
			avanti += Math.cos(Math.toRadians(salite[i])) * lunghi[i];
			su += Math.sin(Math.toRadians(salite[i])) * lunghi[i];
		}
	}

	static String scatola(double x0, double y0, double z0, double x1, double y1, double z1, String lato, String sopra, String extra) {
		StringBuilder s = new StringBuilder(String.format(Locale.ROOT, "    { \"from\": [%.2f, %.2f, %.2f], \"to\": [%.2f, %.2f, %.2f], \"faces\": {", x0, y0, z0, x1, y1, z1));
		for (String f : new String[] { "north", "south", "east", "west" }) {
			double a = f.equals("north") || f.equals("south") ? x0 : z0, b = f.equals("north") || f.equals("south") ? x1 : z1;
			s.append(String.format(Locale.ROOT, " \"%s\": { \"uv\": [%.2f, %.2f, %.2f, %.2f], \"texture\": \"%s\" },", f, a, 16 - y1, b, 16 - y0, lato));
		}
		s.append(String.format(Locale.ROOT, " \"up\": { \"uv\": [%.2f, %.2f, %.2f, %.2f], \"texture\": \"%s\" },", x0, z0, x1, z1, sopra));
		s.append(String.format(Locale.ROOT, " \"down\": { \"uv\": [%.2f, %.2f, %.2f, %.2f], \"texture\": \"%s\" } } }", x0, z0, x1, z1, sopra));
		return s.toString();
	}

	static void modello(String nome, String texture, List<String> elementi, String scalaGui) throws IOException {
		String display = scalaGui == null ? "" : "  \"display\": { \"gui\": { \"rotation\": [30, 225, 0], \"translation\": [0, 0, 0], \"scale\": ["
			+ scalaGui + ", " + scalaGui + ", " + scalaGui + "] } },\n";
		scrivi(ASSETS.resolve("models/block/" + nome + ".json"), "{\n  \"parent\": \"minecraft:block/block\",\n  \"ambientocclusion\": false,\n  \"textures\": { " + texture
			+ " },\n" + display + "  \"elements\": [\n" + String.join(",\n", elementi) + "\n  ]\n}\n");
	}

	// ---------------------------------------------------------------- ricette e bottino

	static void dati() throws IOException {
		for (String b : new String[] { "tronco_di_palma", "cima_di_palma", "foglia_di_palma" }) {
			scrivi(DATI.resolve("loot_table/blocks/" + b + ".json"), """
				{
				  "type": "minecraft:block",
				  "pools": [
				    {
				      "condition": { "type": "minecraft:survives_explosion" },
				      "entries": [ { "type": "minecraft:item", "name": "superpistoni:%s" } ],
				      "rolls": 1
				    }
				  ],
				  "random_sequence": "superpistoni:blocks/%s"
				}
				""".formatted(b, b));
		}
		ricetta("tronco_di_palma", 4, "\"T\": \"minecraft:jungle_log\"", "T", "T");
		ricetta("foglia_di_palma", 4, "\"F\": \"minecraft:jungle_leaves\", \"B\": \"minecraft:stick\"", "FFF", " B ");
		ricetta("cima_di_palma", 1, "\"F\": \"superpistoni:foglia_di_palma\", \"C\": \"minecraft:cocoa_beans\", \"T\": \"superpistoni:tronco_di_palma\"", "FFF", "CCC", " T ");
	}

	static void ricetta(String nome, int quanti, String chiavi, String... righe) throws IOException {
		scrivi(DATI.resolve("recipe/" + nome + ".json"), "{\n  \"type\": \"minecraft:crafting_shaped\",\n  \"category\": \"building\",\n  \"key\": { " + chiavi
			+ " },\n  \"pattern\": [ \"" + String.join("\", \"", righe) + "\" ],\n  \"result\": { \"count\": " + quanti + ", \"id\": \"superpistoni:" + nome + "\" }\n}\n");
	}

	// ---------------------------------------------------------------- attrezzi

	static void oggettoPiatto(String nome) throws IOException {
		scrivi(ASSETS.resolve("models/item/" + nome + ".json"),
			"{\n  \"parent\": \"minecraft:item/generated\",\n  \"textures\": {\n    \"layer0\": \"superpistoni:item/" + nome + "\"\n  }\n}\n");
		oggetto(nome, "item/" + nome);
	}

	static void oggetto(String nome, String modello) throws IOException {
		scrivi(ASSETS.resolve("items/" + nome + ".json"),
			"{\n  \"model\": {\n    \"type\": \"minecraft:model\",\n    \"model\": \"superpistoni:" + modello + "\"\n  }\n}\n");
	}

	/** Colora le 6 facce di una scatola del modello (stessa disposizione di CubeListBuilder), un po' mosse e ombreggiate. */
	static void box(BufferedImage img, int u, int v, int w, int h, int d, Pittore p) {
		faccia(img, u + d, v, w, d, F.SU, p, 1.08);
		faccia(img, u + d + w, v, w, d, F.GIU, p, 0.9);
		faccia(img, u, v + d, d, h, F.DESTRA, p, 1.0);
		faccia(img, u + d, v + d, w, h, F.DAVANTI, p, 1.0);
		faccia(img, u + d + w, v + d, d, h, F.SINISTRA, p, 1.0);
		faccia(img, u + d + w + d, v + d, w, h, F.DIETRO, p, 1.0);
	}

	static void faccia(BufferedImage img, int u, int v, int w, int h, F f, Pittore p, double luce) {
		for (int y = 0; y < h; y++) {
			for (int x = 0; x < w; x++) {
				img.setRGB(u + x, v + y, tinta(p.colore(f, x, y, w, h), luce * (0.96 + r.nextDouble() * 0.08)));
			}
		}
	}

	static int tinta(int c, double l) {
		int a = 0xFF000000;
		for (int s = 0; s <= 16; s += 8) {
			a |= Math.max(0, Math.min(255, (int) Math.round(((c >> s) & 255) * l))) << s;
		}
		return a;
	}

	static BufferedImage nuova(int lato) {
		return new BufferedImage(lato, lato, BufferedImage.TYPE_INT_ARGB);
	}

	static void salva(BufferedImage img, String nome) throws IOException {
		File f = ASSETS.resolve("textures/" + nome + ".png").toFile();
		f.getParentFile().mkdirs();
		ImageIO.write(img, "png", f);
	}

	static void scrivi(Path p, String testo) throws IOException {
		Files.createDirectories(p.getParent());
		Files.writeString(p, testo);
	}
}
