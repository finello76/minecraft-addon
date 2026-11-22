import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Random;

/**
 * Genera le texture dei pezzi per le automobili: telaio, gomma della ruota, cerchione, volante, clacson e i pulsanti
 * Avanti (verde) e Indietro (rosso). Sempre uguali a ogni esecuzione (numeri casuali con seme fisso).
 *
 * Uso: java tools/GenAuto.java src/main/resources/assets/superpistoni/textures
 */
public class GenAuto {
	public static void main(String[] args) throws Exception {
		File block = new File(new File(args[0]), "block");
		block.mkdirs();
		write(telaio(), new File(block, "auto_telaio.png"));
		write(cruscotto(), new File(block, "auto_cruscotto.png"));
		write(gomma(), new File(block, "auto_gomma.png"));
		write(battistrada(), new File(block, "auto_battistrada.png"));
		write(cerchione(), new File(block, "auto_cerchione.png"));
		write(volante(), new File(block, "auto_volante.png"));
		write(clacson(), new File(block, "auto_clacson.png"));
		for (String[] c : new String[][] {{"rosso", "214,40,40"}, {"blu", "40,92,214"}, {"giallo", "246,196,34"}}) {
			String[] v = c[1].split(",");
			int colore = rgb(Integer.parseInt(v[0]), Integer.parseInt(v[1]), Integer.parseInt(v[2]));
			write(vernice(colore, false), new File(block, "auto_vernice_" + c[0] + ".png"));
			write(vernice(colore, true), new File(block, "auto_baule_" + c[0] + ".png"));
		}
		write(sedile(rgb(44, 44, 50)), new File(block, "auto_sedile_nero.png"));
		write(sedile(rgb(226, 206, 170)), new File(block, "auto_sedile_crema.png"));
		write(cromo(), new File(block, "auto_cromo.png"));
		write(vetro(), new File(block, "auto_vetro.png"));
	}

	/** Lamiera grigia con il bordo e i bulloni agli angoli. */
	static BufferedImage telaio() {
		Random r = new Random(11);
		BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		for (int y = 0; y < 16; y++) {
			for (int x = 0; x < 16; x++) {
				int v = 148 + r.nextInt(10) - (y / 4);
				img.setRGB(x, y, rgb(v - 6, v, v + 8));
			}
		}
		for (int i = 0; i < 16; i++) {
			img.setRGB(i, 0, rgb(186, 192, 202));
			img.setRGB(0, i, rgb(186, 192, 202));
			img.setRGB(i, 15, rgb(92, 96, 106));
			img.setRGB(15, i, rgb(92, 96, 106));
		}
		int[][] bulloni = {{2, 2}, {13, 2}, {2, 13}, {13, 13}};
		for (int[] b : bulloni) {
			img.setRGB(b[0], b[1], rgb(210, 214, 222));
			img.setRGB(b[0] + 1, b[1], rgb(120, 124, 134));
			img.setRGB(b[0], b[1] + 1, rgb(120, 124, 134));
		}
		return img;
	}

	/** Plastica scura del cruscotto, con una righina in mezzo. */
	static BufferedImage cruscotto() {
		Random r = new Random(12);
		BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		for (int y = 0; y < 16; y++) {
			for (int x = 0; x < 16; x++) {
				int v = 54 + r.nextInt(8);
				img.setRGB(x, y, rgb(v, v + 2, v + 6));
			}
		}
		for (int i = 0; i < 16; i++) {
			img.setRGB(i, 0, rgb(86, 90, 98));
			img.setRGB(0, i, rgb(86, 90, 98));
			img.setRGB(i, 15, rgb(32, 34, 38));
			img.setRGB(15, i, rgb(32, 34, 38));
		}
		return img;
	}

	/** Il fianco della gomma: un cerchio nero con il bordo un po' piu' chiaro. */
	static BufferedImage gomma() {
		BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		for (int y = 0; y < 16; y++) {
			for (int x = 0; x < 16; x++) {
				double d = Math.hypot(x + 0.5 - 8, y + 0.5 - 8);
				int c;
				if (d > 7.0) {
					c = rgb(44, 44, 48);
				} else if (d > 5.6) {
					c = rgb(30, 30, 33);
				} else {
					c = rgb(22, 22, 24);
				}
				img.setRGB(x, y, c);
			}
		}
		// scritta sul fianco (puntini chiari)
		int[][] punti = {{3, 8}, {8, 3}, {12, 8}, {8, 12}};
		for (int[] p : punti) {
			img.setRGB(p[0], p[1], rgb(70, 70, 76));
		}
		return img;
	}

	/** Il battistrada: righe a spina di pesce. */
	static BufferedImage battistrada() {
		BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		for (int y = 0; y < 16; y++) {
			for (int x = 0; x < 16; x++) {
				int fase = (y + Math.abs(x - 8) / 2) % 4;
				img.setRGB(x, y, fase == 0 ? rgb(14, 14, 16) : rgb(40, 40, 44));
			}
		}
		return img;
	}

	/** Cerchione argentato con 5 raggi e il bullone in mezzo (usato nella zona 4..12). */
	static BufferedImage cerchione() {
		BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		for (int y = 0; y < 16; y++) {
			for (int x = 0; x < 16; x++) {
				double dx = x + 0.5 - 8;
				double dy = y + 0.5 - 8;
				double d = Math.hypot(dx, dy);
				double a = Math.atan2(dy, dx);
				int c;
				if (d > 3.4) {
					c = rgb(196, 200, 208); // bordo del cerchione
				} else if (d < 1.2) {
					c = rgb(120, 124, 132); // bullone
				} else {
					double raggio = Math.abs(Math.sin(a * 2.5));
					c = raggio < 0.45 ? rgb(226, 230, 238) : rgb(70, 72, 80);
				}
				if (d > 3.4 && (x + y) % 5 == 0) {
					c = rgb(232, 236, 242);
				}
				img.setRGB(x, y, c);
			}
		}
		return img;
	}

	/** Pelle nera del volante con le cuciture. */
	static BufferedImage volante() {
		Random r = new Random(13);
		BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		for (int y = 0; y < 16; y++) {
			for (int x = 0; x < 16; x++) {
				int v = 36 + r.nextInt(10);
				img.setRGB(x, y, rgb(v, v, v + 4));
			}
		}
		for (int i = 1; i < 16; i += 3) {
			img.setRGB(i, 7, rgb(110, 110, 118));
			img.setRGB(7, i, rgb(110, 110, 118));
		}
		return img;
	}

	/** Il clacson al centro del volante: rosso con una trombetta gialla (zona 6..10). */
	static BufferedImage clacson() {
		BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		for (int y = 0; y < 16; y++) {
			for (int x = 0; x < 16; x++) {
				img.setRGB(x, y, rgb(206, 38, 36));
			}
		}
		for (int i = 0; i < 16; i++) {
			img.setRGB(i, 5, rgb(150, 20, 20));
			img.setRGB(5, i, rgb(150, 20, 20));
			img.setRGB(i, 10, rgb(240, 90, 80));
			img.setRGB(10, i, rgb(240, 90, 80));
		}
		// trombetta
		int g = rgb(255, 214, 40);
		img.setRGB(6, 8, g);
		img.setRGB(7, 8, g);
		img.setRGB(8, 7, g);
		img.setRGB(8, 8, g);
		img.setRGB(8, 9, g);
		img.setRGB(9, 6, g);
		img.setRGB(9, 7, g);
		img.setRGB(9, 8, g);
		img.setRGB(9, 9, g);
		return img;
	}

	/**
	 * Lamiera verniciata e lucida (sportelli, portabagagli): piu' chiara in alto, con un riflesso.
	 * baule = con la riga del coperchio del portabagagli.
	 */
	static BufferedImage vernice(int colore, boolean baule) {
		Random r = new Random(colore);
		BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		for (int y = 0; y < 16; y++) {
			for (int x = 0; x < 16; x++) {
				double luce = 1.12 - y * 0.018 + (r.nextDouble() - 0.5) * 0.04;
				img.setRGB(x, y, scala(colore, luce));
			}
		}
		// riflesso obliquo
		for (int i = 0; i < 16; i++) {
			int x = 13 - i / 2;
			if (x >= 0 && i < 12) {
				img.setRGB(x, i, scala(colore, 1.32));
			}
		}
		if (baule) {
			for (int x = 0; x < 16; x++) {
				img.setRGB(x, 4, scala(colore, 0.55));
				img.setRGB(x, 5, scala(colore, 1.25));
			}
		}
		return img;
	}

	/** Stoffa del sedile con le cuciture. */
	static BufferedImage sedile(int colore) {
		Random r = new Random(colore);
		BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		for (int y = 0; y < 16; y++) {
			for (int x = 0; x < 16; x++) {
				double luce = 1.0 + (r.nextDouble() - 0.5) * 0.1 + ((x + y) % 2 == 0 ? 0.03 : -0.03);
				img.setRGB(x, y, scala(colore, luce));
			}
		}
		// cuciture a righe (le "imbottiture")
		for (int y = 0; y < 16; y++) {
			for (int x : new int[] {4, 11}) {
				img.setRGB(x, y, scala(colore, y % 2 == 0 ? 0.6 : 0.8));
			}
		}
		for (int x = 0; x < 16; x++) {
			img.setRGB(x, 0, scala(colore, 0.75));
			img.setRGB(x, 15, scala(colore, 0.7));
		}
		return img;
	}

	/** Cromo lucido (maniglie, serratura). */
	static BufferedImage cromo() {
		BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		for (int y = 0; y < 16; y++) {
			for (int x = 0; x < 16; x++) {
				int v = 200 + (int) (40 * Math.sin((x + y) * 0.7));
				img.setRGB(x, y, rgb(v - 6, v, v + 6));
			}
		}
		return img;
	}

	/** Vetro azzurrino trasparente con qualche riflesso bianco (semitrasparente: Minecraft lo disegna trasparente). */
	static BufferedImage vetro() {
		BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		for (int y = 0; y < 16; y++) {
			for (int x = 0; x < 16; x++) {
				img.setRGB(x, y, argb(110, 170, 214, 240));
			}
		}
		for (int i = 0; i < 16; i++) {
			int x = 3 + i - 6;
			if (x >= 0 && x < 16 && i > 1 && i < 12) {
				img.setRGB(x, i, argb(170, 240, 250, 255));
			}
			int x2 = 8 + i - 6;
			if (x2 >= 0 && x2 < 16 && i > 3 && i < 9) {
				img.setRGB(x2, i, argb(150, 230, 245, 255));
			}
		}
		return img;
	}

	static int scala(int colore, double f) {
		int r = (int) (((colore >> 16) & 0xFF) * f);
		int g = (int) (((colore >> 8) & 0xFF) * f);
		int b = (int) ((colore & 0xFF) * f);
		return rgb(r, g, b);
	}

	static int argb(int a, int r, int g, int b) {
		return (a << 24) | (clamp(r) << 16) | (clamp(g) << 8) | clamp(b);
	}

	static int rgb(int r, int g, int b) {
		return 0xFF000000 | (clamp(r) << 16) | (clamp(g) << 8) | clamp(b);
	}

	static int clamp(int v) {
		return Math.max(0, Math.min(255, v));
	}

	static void write(BufferedImage img, File file) throws Exception {
		ImageIO.write(img, "png", file);
	}
}
