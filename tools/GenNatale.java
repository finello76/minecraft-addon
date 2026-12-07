import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.util.Random;
import javax.imageio.ImageIO;

/**
 * Le texture di Natale: Babbo Natale, l'elfo, la renna (sul disegno del cavallo), la slitta, le uova e l'icona della
 * slitta, piu' i json degli oggetti. Le coordinate (texOffs) devono restare uguali a quelle di
 * src/client/.../natale/NataleModelli.java.
 * Si lancia dalla cartella del progetto: java tools/GenNatale.java
 */
public class GenNatale {
	static final String RES = "src/main/resources/assets/superpistoni/";

	// colori
	static final int ROSSO = rgb(200, 28, 40), ROSSO_SCURO = rgb(150, 18, 28), BIANCO = rgb(246, 246, 242), GRIGINO = rgb(218, 218, 214);
	static final int PELLE = rgb(242, 200, 168), GUANCE = rgb(232, 140, 132), NERO = rgb(32, 30, 30), ORO = rgb(232, 182, 48), ORO_SCURO = rgb(176, 128, 28);
	static final int VERDE = rgb(46, 140, 64), VERDE_SCURO = rgb(30, 100, 44);

	public static void main(String[] args) throws Exception {
		File ent = new File(RES + "textures/entity/natale");
		ent.mkdirs();
		ImageIO.write(babbo(), "png", new File(ent, "babbo_natale.png"));
		ImageIO.write(elfo(), "png", new File(ent, "elfo.png"));
		ImageIO.write(renna(), "png", new File(ent, "renna.png"));
		ImageIO.write(slitta(), "png", new File(ent, "slitta.png"));

		File item = new File(RES + "textures/item");
		ImageIO.write(uovo(ROSSO, BIANCO, 0), "png", new File(item, "uovo_babbo_natale.png"));
		ImageIO.write(uovo(VERDE, ROSSO, 1), "png", new File(item, "uovo_elfo.png"));
		ImageIO.write(uovo(rgb(120, 85, 55), rgb(228, 212, 182), 2), "png", new File(item, "uovo_renna.png"));
		ImageIO.write(iconaSlitta(), "png", new File(item, "slitta.png"));
		for (String nome : new String[] { "uovo_babbo_natale", "uovo_elfo", "uovo_renna", "slitta" }) {
			scrivi(RES + "items/" + nome + ".json",
				"{\n  \"model\": {\n    \"type\": \"minecraft:model\",\n    \"model\": \"superpistoni:item/" + nome + "\"\n  }\n}\n");
			scrivi(RES + "models/item/" + nome + ".json",
				"{\n  \"parent\": \"minecraft:item/generated\",\n  \"textures\": {\n    \"layer0\": \"superpistoni:item/" + nome + "\"\n  }\n}\n");
		}
		System.out.println("Fatto: texture di Natale.");
	}

	// ================================================================ pittore di scatole

	/** Facce di una scatola nella texture (come le mette Minecraft). */
	enum F { SU, GIU, DESTRA, DAVANTI, SINISTRA, DIETRO }

	interface Colore {
		/** x, y dentro la faccia (0..larghezza-1, 0..altezza-1); 0 = trasparente. */
		int di(F f, int x, int y, int w, int h);
	}

	/** Dipinge la scatola con texOffs (u, v) e misure w x h x d. DESTRA e' accanto al DAVANTI col bordo destro. */
	static void box(BufferedImage img, int u, int v, int w, int h, int d, Colore c) {
		faccia(img, F.SU, u + d, v, w, d, c);
		faccia(img, F.GIU, u + d + w, v, w, d, c);
		faccia(img, F.DESTRA, u, v + d, d, h, c);
		faccia(img, F.DAVANTI, u + d, v + d, w, h, c);
		faccia(img, F.SINISTRA, u + d + w, v + d, d, h, c);
		faccia(img, F.DIETRO, u + 2 * d + w, v + d, w, h, c);
	}

	static void faccia(BufferedImage img, F f, int x0, int y0, int w, int h, Colore c) {
		for (int y = 0; y < h; y++) {
			for (int x = 0; x < w; x++) {
				int px = x0 + x, py = y0 + y;
				if (px < img.getWidth() && py < img.getHeight()) {
					img.setRGB(px, py, c.di(f, x, y, w, h));
				}
			}
		}
	}

	static Colore tinta(int col) {
		Random r = new Random(col);
		return (f, x, y, w, h) -> vari(col, r, 0.05);
	}

	static int vari(int col, Random r, double quanto) {
		double k = 1.0 + (r.nextDouble() - 0.5) * 2 * quanto;
		return rgb(cl((col >> 16 & 255) * k), cl((col >> 8 & 255) * k), cl((col & 255) * k));
	}

	// ================================================================ Babbo Natale

	static BufferedImage babbo() {
		BufferedImage img = new BufferedImage(128, 64, BufferedImage.TYPE_INT_ARGB);
		Random r = new Random(7);
		// testa: viso, capelli bianchi ai lati e dietro
		box(img, 0, 0, 8, 8, 8, (f, x, y, w, h) -> {
			if (f == F.DAVANTI) {
				if (y < 2) return vari(BIANCO, r, 0.03);
				if (y == 2 && (x == 1 || x == 2 || x == 5 || x == 6)) return BIANCO; // sopracciglia
				if (y == 3 && (x == 2 || x == 5)) return NERO; // occhi
				if (y == 3 && (x == 1 || x == 6)) return BIANCO;
				if (y == 4 && (x == 1 || x == 6)) return GUANCE;
				if (y == 4 && (x == 3 || x == 4)) return rgb(226, 160, 140); // naso
				if (y >= 5) return BIANCO; // sotto c'e' la barba
				return PELLE;
			}
			if ((f == F.DESTRA && x == w - 1 || f == F.SINISTRA && x == 0) && y >= 2 && y < 5) return PELLE;
			return vari(BIANCO, r, 0.04);
		});
		cappello(img, r, ROSSO, ROSSO_SCURO, BIANCO, BIANCO);
		// barba, baffi, mento
		box(img, 64, 24, 8, 7, 2, (f, x, y, w, h) -> {
			if (f == F.DAVANTI && y == 1 && (x == 3 || x == 4)) return rgb(200, 90, 90); // bocca
			return (x + y) % 3 == 0 ? GRIGINO : vari(BIANCO, r, 0.03);
		});
		box(img, 84, 24, 7, 1, 1, (f, x, y, w, h) -> vari(BIANCO, r, 0.03));
		box(img, 104, 24, 6, 2, 2, (f, x, y, w, h) -> (x + y) % 2 == 0 ? GRIGINO : BIANCO);
		// corpo: giacca rossa, pelo bianco al centro, cinturone, orlo bianco
		box(img, 16, 16, 8, 12, 4, (f, x, y, w, h) -> {
			if (f == F.SU) return x >= 2 && x <= 5 ? BIANCO : ROSSO;
			if (f == F.GIU) return BIANCO;
			if (y == 7 || y == 8) return cintura(f, x, w);
			if (y == 11) return vari(BIANCO, r, 0.03);
			if (f == F.DAVANTI && (x == 3 || x == 4)) return vari(BIANCO, r, 0.03);
			return vari(ROSSO, r, 0.04);
		});
		// pancione (si vede davanti al corpo)
		box(img, 64, 34, 9, 8, 2, (f, x, y, w, h) -> {
			if (f == F.SU) return ROSSO;
			if (f == F.GIU || y == 7) return vari(BIANCO, r, 0.03);
			if (y == 3 || y == 4) return f == F.DAVANTI && x >= 3 && x <= 5 ? (x == 4 && y == 3 || x == 4 && y == 4 ? NERO : ORO) : NERO;
			if (f == F.DAVANTI && x == 4) return vari(BIANCO, r, 0.03);
			if (f == F.DAVANTI && (y == 1 || y == 6) && x == 4) return NERO;
			return vari(ROSSO, r, 0.04);
		});
		// braccia: manica rossa, polsino bianco, guanti neri
		box(img, 40, 16, 4, 12, 4, (f, x, y, w, h) -> {
			if (f == F.SU) return ROSSO;
			if (f == F.GIU || y >= 10) return NERO;
			if (y >= 8) return vari(BIANCO, r, 0.03);
			return vari(ROSSO, r, 0.04);
		});
		// gambe: pantaloni rossi, pelo, stivali neri
		box(img, 0, 16, 4, 12, 4, (f, x, y, w, h) -> {
			if (f == F.SU) return ROSSO;
			if (f == F.GIU || y >= 8) return y == 11 ? rgb(20, 18, 18) : NERO;
			if (y >= 6) return vari(BIANCO, r, 0.03);
			return vari(ROSSO, r, 0.04);
		});
		return img;
	}

	static int cintura(F f, int x, int w) {
		if (f == F.DAVANTI && x >= 2 && x <= 5) {
			return x == 2 || x == 5 ? ORO : ORO_SCURO; // fibbia
		}
		return NERO;
	}

	/** Cappello a punta (stessi pezzi per Babbo Natale e per l'elfo). */
	static void cappello(BufferedImage img, Random r, int colore, int scuro, int bordo, int ponpon) {
		box(img, 64, 0, 9, 2, 9, (f, x, y, w, h) -> vari(bordo, r, 0.04));
		Colore stoffa = (f, x, y, w, h) -> f == F.GIU ? scuro : vari(y == h - 1 ? scuro : colore, r, 0.05);
		box(img, 64, 12, 7, 3, 7, stoffa);
		box(img, 92, 12, 5, 3, 5, stoffa);
		box(img, 112, 12, 3, 2, 3, stoffa);
		box(img, 100, 0, 3, 3, 3, (f, x, y, w, h) -> vari(ponpon, r, 0.06));
	}

	// ================================================================ elfo

	static BufferedImage elfo() {
		BufferedImage img = new BufferedImage(128, 64, BufferedImage.TYPE_INT_ARGB);
		Random r = new Random(11);
		int capelli = rgb(150, 90, 40), pelle = rgb(246, 210, 178), lentiggini = rgb(214, 150, 110);
		box(img, 0, 0, 8, 8, 8, (f, x, y, w, h) -> {
			if (f == F.DAVANTI) {
				if (y < 2) return capelli;
				if (y == 3 && (x == 2 || x == 5)) return NERO;
				if (y == 3 && (x == 1 || x == 6)) return BIANCO;
				if (y == 4 && (x == 1 || x == 6)) return GUANCE;
				if (y == 4 && (x == 2 || x == 5)) return lentiggini;
				if (y == 5 && (x == 3 || x == 4)) return rgb(230, 170, 150);
				if (y == 6 && (x == 2 || x == 5)) return rgb(170, 60, 60);
				if (y == 7 && x >= 3 && x <= 4) return rgb(170, 60, 60); // sorriso
				return pelle;
			}
			if (f == F.SU || f == F.DIETRO || y < 3) return vari(capelli, r, 0.06);
			if ((f == F.DESTRA && x < 4 || f == F.SINISTRA && x > 3)) return vari(capelli, r, 0.06);
			return pelle;
		});
		box(img, 64, 24, 1, 3, 1, (f, x, y, w, h) -> pelle);
		box(img, 68, 24, 1, 3, 1, (f, x, y, w, h) -> y == 0 ? rgb(236, 190, 160) : pelle);
		cappello(img, r, VERDE, VERDE_SCURO, ROSSO, ORO);
		// tunica verde col colletto a punte rosso, bottoni d'oro e cintura
		box(img, 16, 16, 8, 12, 4, (f, x, y, w, h) -> {
			if (f == F.SU) return ROSSO;
			if (f == F.GIU) return VERDE_SCURO;
			if (y == 0 || y == 1 && x % 2 == 0) return ROSSO;
			if (y == 7) return cintura(f, x, w);
			if (y >= 10 && (x + y) % 2 == 0) return ROSSO; // orlo a zig zag
			if (f == F.DAVANTI && (x == 3 || x == 4) && (y == 3 || y == 5)) return ORO;
			return vari(VERDE, r, 0.05);
		});
		box(img, 40, 16, 4, 12, 4, (f, x, y, w, h) -> {
			if (f == F.SU) return VERDE;
			if (f == F.GIU || y >= 10) return pelle;
			if (y >= 8) return ROSSO;
			return vari(VERDE, r, 0.05);
		});
		// calze a righe e scarpette verdi
		box(img, 0, 16, 4, 12, 4, (f, x, y, w, h) -> {
			if (f == F.SU) return VERDE;
			if (f == F.GIU || y >= 10) return VERDE_SCURO;
			return y / 2 % 2 == 0 ? ROSSO : BIANCO;
		});
		return img;
	}

	// ================================================================ renna (sul cavallo)

	static BufferedImage renna() {
		BufferedImage img = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
		Random r = new Random(3);
		int marrone = rgb(122, 86, 56), scuro = rgb(82, 56, 36), crema = rgb(228, 212, 182), pelo = rgb(240, 234, 222);
		int corno = rgb(206, 186, 150), cornoScuro = rgb(168, 144, 108);
		// corpo: marrone sopra, pancia chiara, petto e sedere chiari
		box(img, 0, 32, 10, 10, 22, (f, x, y, w, h) -> {
			if (f == F.GIU) return vari(crema, r, 0.04);
			if (f == F.SU) return vari(marrone, r, 0.06);
			if (f == F.DAVANTI) return vari(y < 3 ? marrone : pelo, r, 0.04);
			if (f == F.DIETRO) return vari(y < 2 ? marrone : crema, r, 0.04);
			return vari(y >= 7 ? crema : marrone, r, 0.06);
		});
		// collo con la pelliccia bianca
		box(img, 0, 35, 4, 12, 7, (f, x, y, w, h) -> vari(f == F.DIETRO || f == F.SU ? crema : pelo, r, 0.05));
		box(img, 56, 36, 2, 16, 2, (f, x, y, w, h) -> vari(pelo, r, 0.05));
		// testa con gli occhi sui lati (vicino al davanti)
		box(img, 0, 13, 6, 5, 7, (f, x, y, w, h) -> {
			if (f == F.DESTRA && x == w - 2 && y == 2 || f == F.SINISTRA && x == 1 && y == 2) return NERO;
			if (f == F.DESTRA && x == w - 3 && y == 2 || f == F.SINISTRA && x == 2 && y == 2) return BIANCO;
			return vari(marrone, r, 0.05);
		});
		box(img, 0, 25, 4, 5, 5, (f, x, y, w, h) -> {
			if (f == F.DAVANTI && y == h - 2 && x > 0 && x < w - 1) return NERO; // bocca
			return vari(y >= 3 && f != F.SU ? crema : scuro, r, 0.05);
		});
		box(img, 26, 13, 3, 2, 1, (f, x, y, w, h) -> f == F.DAVANTI && x == 0 && y == 0 ? rgb(90, 90, 96) : rgb(28, 24, 24));
		box(img, 19, 16, 2, 3, 1, (f, x, y, w, h) -> f == F.DAVANTI ? rgb(210, 170, 150) : marrone);
		// zampe: marrone, pelo chiaro sopra gli zoccoli
		box(img, 48, 21, 4, 11, 4, (f, x, y, w, h) -> {
			if (f == F.GIU || y == 10) return rgb(46, 40, 38);
			if (y >= 8) return vari(pelo, r, 0.04);
			return vari(y >= 5 ? scuro : marrone, r, 0.05);
		});
		// coda corta e bianca (il resto della coda del cavallo e' trasparente)
		box(img, 42, 36, 3, 14, 4, (f, x, y, w, h) -> f == F.SU || y < 4 ? vari(pelo, r, 0.04) : 0);
		// corna
		for (int y = 0; y < 12; y++) {
			for (int x = 26; x < 48; x++) {
				img.setRGB(x, y, (x * 7 + y * 3) % 5 == 0 ? cornoScuro : vari(corno, r, 0.05));
			}
		}
		return img;
	}

	// ================================================================ slitta

	static BufferedImage slitta() {
		BufferedImage img = new BufferedImage(128, 128, BufferedImage.TYPE_INT_ARGB);
		Random r = new Random(5);
		Colore oro = (f, x, y, w, h) -> vari(x == 0 || y == 0 ? rgb(250, 214, 96) : ORO, r, 0.04);
		box(img, 0, 0, 2, 2, 36, oro);
		box(img, 76, 0, 2, 17, 2, oro);
		box(img, 86, 0, 2, 2, 5, oro);
		box(img, 100, 0, 2, 4, 2, oro);
		box(img, 76, 13, 22, 3, 3, oro);
		// fondo: assi di legno sopra, rosso ai lati
		box(img, 0, 38, 22, 3, 38, (f, x, y, w, h) -> {
			if (f == F.SU) return vari(x % 4 == 0 ? rgb(96, 56, 30) : rgb(132, 80, 44), r, 0.05);
			if (f == F.GIU) return ROSSO_SCURO;
			return y == 0 ? ORO : vari(ROSSO, r, 0.04);
		});
		// fianchi, davanti e dietro: rossi col bordo d'oro e un motivo di puntini d'oro
		Colore parete = (f, x, y, w, h) -> {
			if (f == F.SU) return ORO;
			if (y == 0 || y == h - 1) return ORO;
			if (f == F.GIU) return ROSSO_SCURO;
			if ((x + 2) % 5 == 0 && y == h / 2) return rgb(250, 214, 96);
			if (x == 0 || x == w - 1) return ORO;
			return vari(ROSSO, r, 0.04);
		};
		box(img, 0, 79, 2, 7, 38, parete);
		box(img, 80, 79, 22, 11, 2, parete);
		box(img, 80, 92, 22, 13, 2, parete);
		// panche di velluto verde
		Colore velluto = (f, x, y, w, h) -> f == F.SU && y == 0 ? ORO : vari(rgb(32, 112, 62), r, 0.07);
		box(img, 80, 107, 18, 4, 5, velluto);
		box(img, 80, 116, 18, 6, 2, (f, x, y, w, h) -> f == F.SU || y == 0 ? ORO : vari(rgb(32, 112, 62), r, 0.07));
		// i pacchi, ognuno col suo nastro
		pacco(img, 76, 19, 6, 6, 6, rgb(50, 90, 200), ORO);
		pacco(img, 100, 19, 5, 4, 5, VERDE, ROSSO);
		pacco(img, 100, 28, 4, 6, 4, rgb(240, 200, 50), ROSSO);
		pacco(img, 108, 0, 5, 5, 5, rgb(140, 70, 190), BIANCO);
		pacco(img, 76, 31, 3, 3, 3, ROSSO, BIANCO);
		return img;
	}

	static void pacco(BufferedImage img, int u, int v, int w, int h, int d, int carta, int nastro) {
		box(img, u, v, w, h, d, (f, x, y, fw, fh) -> x == fw / 2 || y == fh / 2 ? nastro : carta);
	}

	// ================================================================ oggetti

	/** Un uovo a due colori: 0 = fascia bianca (Babbo Natale), 1 = righe (elfo), 2 = macchie e cornini (renna). */
	static BufferedImage uovo(int base, int segno, int tipo) {
		BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		int[] mezza = { 2, 3, 4, 4, 5, 5, 5, 5, 5, 5, 4, 3 };
		int y0 = 3;
		boolean[][] in = new boolean[18][18];
		for (int i = 0; i < mezza.length; i++) {
			for (int x = 8 - mezza[i]; x < 8 + mezza[i]; x++) {
				in[y0 + i][x] = true;
			}
		}
		int bordo = rgb(60, 40, 40);
		for (int y = 0; y < 16; y++) {
			for (int x = 0; x < 16; x++) {
				if (!in[y][x]) continue;
				boolean b = y == 0 || !in[y - 1][x] || !in[y + 1][x] || x == 0 || !in[y][x - 1] || !in[y][x + 1];
				int c = base;
				int ry = y - y0;
				if (tipo == 0 && (ry == 6 || ry == 7)) c = segno;
				if (tipo == 0 && ry == 1) c = segno;
				if (tipo == 1 && ry % 3 == 0) c = segno;
				if (tipo == 2 && (x * 3 + y * 5) % 7 == 0) c = segno;
				if (x > 9) c = mix(c, NERO, 0.15);
				img.setRGB(x, y, b ? mix(c, bordo, 0.5) : c);
			}
		}
		if (tipo == 2) { // cornini
			int corno = rgb(206, 186, 150);
			for (int[] p : new int[][] { { 5, 2 }, { 4, 1 }, { 4, 0 }, { 10, 2 }, { 11, 1 }, { 11, 0 }, { 3, 1 }, { 12, 1 } }) {
				img.setRGB(p[0], p[1], corno);
			}
		}
		img.setRGB(6, y0 + 1, mix(img.getRGB(6, y0 + 1), 0xFFFFFFFF, 0.5));
		return img;
	}

	/** L'icona della slitta: di fianco, rossa coi pattini d'oro e un pacco. */
	static BufferedImage iconaSlitta() {
		String[] disegno = {
			"................",
			"................",
			"................",
			"...........bb...",
			"..r........bb...",
			".rr.......pbbp..",
			".rRrrrrrrrrrrr..",
			".rRrrrrrrrrrrr..",
			".rRrrgggggrrrr..",
			"..rrrrrrrrrrrr..",
			"...rrrrrrrrrr...",
			"....o...o...o...",
			"o...o...o...o...",
			".oooooooooooooo.",
			"................",
			"................",
		};
		BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		for (int y = 0; y < 16; y++) {
			for (int x = 0; x < 16; x++) {
				char c = disegno[y].charAt(x);
				int col = switch (c) {
					case 'r' -> ROSSO;
					case 'R' -> ROSSO_SCURO;
					case 'o' -> ORO;
					case 'g' -> ORO;
					case 'b' -> rgb(50, 90, 200);
					case 'p' -> VERDE;
					default -> 0;
				};
				img.setRGB(x, y, col);
			}
		}
		return img;
	}

	// ================================================================ varie

	static void scrivi(String path, String testo) throws Exception {
		File f = new File(path);
		f.getParentFile().mkdirs();
		Files.writeString(f.toPath(), testo);
	}

	static int cl(double v) {
		return (int) Math.max(0, Math.min(255, Math.round(v)));
	}

	static int rgb(int r, int g, int b) {
		return 0xFF000000 | r << 16 | g << 8 | b;
	}

	static int mix(int a, int b, double t) {
		int r = (int) ((a >> 16 & 255) + ((b >> 16 & 255) - (a >> 16 & 255)) * t);
		int g = (int) ((a >> 8 & 255) + ((b >> 8 & 255) - (a >> 8 & 255)) * t);
		int bl = (int) ((a & 255) + ((b & 255) - (a & 255)) * t);
		return rgb(r, g, bl);
	}
}
