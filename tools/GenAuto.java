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
		write(pulsante(rgb(70, 200, 70), rgb(150, 240, 140), rgb(30, 120, 36), true), new File(block, "auto_pulsante_avanti.png"));
		write(pulsante(rgb(220, 50, 46), rgb(255, 140, 130), rgb(130, 24, 24), false), new File(block, "auto_pulsante_indietro.png"));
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

	/** Bottone rotondo colorato con una freccia bianca (su per Avanti, giu' per Indietro). */
	static BufferedImage pulsante(int colore, int chiaro, int scuro, boolean su) {
		BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		for (int y = 0; y < 16; y++) {
			for (int x = 0; x < 16; x++) {
				double dx = x + 0.5 - 8;
				double dy = y + 0.5 - 8;
				double d = Math.hypot(dx, dy);
				int c;
				if (d > 6.6) {
					c = scuro;
				} else if (d > 5.6) {
					c = dx + dy < 0 ? chiaro : scuro;
				} else {
					c = colore;
				}
				img.setRGB(x, y, c);
			}
		}
		int bianco = rgb(250, 250, 250);
		// freccia che punta in alto (verso il "davanti" della texture), poi eventualmente capovolta:
		// una punta a triangolo larga e un gambo largo 2
		for (int riga = 0; riga < 4; riga++) {
			for (int x = 7 - riga; x <= 8 + riga; x++) {
				int y = 3 + riga;
				img.setRGB(x, su ? y : 15 - y, bianco);
			}
		}
		for (int y = 7; y <= 11; y++) {
			for (int x = 7; x <= 8; x++) {
				img.setRGB(x, su ? y : 15 - y, bianco);
			}
		}
		return img;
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
