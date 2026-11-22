import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.util.Random;

/**
 * Genera le texture dei gadget di Gattodoro: Pompa Gonfiacubi, Portale Chissadove (cornice di rame e vortice animato)
 * e Cappello a elica (spicchi colorati ed elica animata).
 *
 * Uso: java tools/GenGadget.java src/main/resources/assets/superpistoni/textures
 */
public class GenGadget {
	static final int GRAPHITE = rgb(62, 68, 82);
	static final int GRAPHITE_LIGHT = rgb(98, 106, 124);
	static final int GRAPHITE_DARK = rgb(38, 42, 52);
	static final int ORANGE = rgb(244, 166, 42);
	static final int ORANGE_LIGHT = rgb(255, 204, 110);
	static final int ORANGE_DARK = rgb(196, 118, 20);
	static final int BRASS = rgb(228, 186, 76);
	static final int BRASS_LIGHT = rgb(255, 232, 150);
	static final int COPPER = rgb(196, 108, 62);
	static final int COPPER_LIGHT = rgb(232, 150, 96);
	static final int COPPER_DARK = rgb(136, 68, 38);
	static final int[] SPICCHI = {rgb(222, 52, 52), rgb(250, 200, 40), rgb(48, 110, 222), rgb(58, 172, 72)};

	public static void main(String[] args) throws Exception {
		File out = new File(args[0]);
		File item = new File(out, "item");
		File block = new File(out, "block");
		item.mkdirs();
		block.mkdirs();

		write(pompa(false), new File(item, "pompa_gonfiacubi.png"));
		write(pompa(true), new File(item, "pompa_sgonfiacubi.png"));
		write(timbro(), new File(item, "timbro_copiaincolla.png"));
		write(iconaPortale(), new File(item, "portale_chissadove.png"));
		write(cornice(), new File(block, "portale_cornice.png"));
		animated(vortice(false), new File(block, "portale_vortice.png"), 2);
		animated(vortice(true), new File(block, "portale_vortice_ritorno.png"), 2);
		write(spicchi(), new File(item, "cappello_spicchi.png"));
		write(cima(), new File(item, "cappello_cima.png"));
		write(perno(), new File(item, "cappello_perno.png"));
		animated(elica(), new File(item, "elica.png"), 1);
	}

	// ------------------------------------------------------------------ pompa

	/** Timbro di gomma: pomello rosso, manico di legno, gomma scura e sotto due quadratini azzurri uguali (la copia). */
	static BufferedImage timbro() {
		BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		int rosso = rgb(220, 60, 50);
		int rossoChiaro = rgb(255, 140, 120);
		int legno = rgb(170, 116, 64);
		int legnoChiaro = rgb(206, 156, 98);
		int legnoScuro = rgb(122, 80, 42);
		int azzurro = rgb(70, 170, 230);
		int azzurroChiaro = rgb(150, 215, 250);
		int[][] pomello = {{7, 1}, {8, 1}, {6, 2}, {7, 2}, {8, 2}, {9, 2}, {6, 3}, {7, 3}, {8, 3}, {9, 3}, {7, 4}, {8, 4}};
		for (int[] p : pomello) {
			img.setRGB(p[0], p[1], rosso);
		}
		img.setRGB(7, 2, rossoChiaro);
		for (int y = 5; y <= 6; y++) {
			img.setRGB(7, y, legnoChiaro);
			img.setRGB(8, y, legnoScuro);
		}
		for (int y = 7; y <= 10; y++) {
			for (int x = 4; x <= 11; x++) {
				img.setRGB(x, y, x <= 5 ? legnoChiaro : x == 11 ? legnoScuro : legno);
			}
		}
		for (int x = 3; x <= 12; x++) {
			img.setRGB(x, 11, GRAPHITE);
			img.setRGB(x, 12, GRAPHITE_DARK);
		}
		for (int ox : new int[] {4, 9}) {
			for (int y = 13; y <= 15; y++) {
				for (int x = ox; x <= ox + 2; x++) {
					img.setRGB(x, y, x == ox && y == 13 ? azzurroChiaro : azzurro);
				}
			}
		}
		return img;
	}

	/** sgonfia = cilindro azzurro con un cubetto piccolo, invece che arancione con il cubetto grande. */
	static BufferedImage pompa(boolean sgonfia) {
		int corpo = sgonfia ? rgb(70, 170, 210) : ORANGE;
		int corpoChiaro = sgonfia ? rgb(150, 220, 245) : ORANGE_LIGHT;
		int corpoScuro = sgonfia ? rgb(36, 112, 150) : ORANGE_DARK;
		BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		// maniglia a T
		for (int x = 4; x <= 11; x++) {
			img.setRGB(x, 1, GRAPHITE_LIGHT);
			img.setRGB(x, 2, GRAPHITE);
		}
		// asta
		for (int y = 3; y <= 4; y++) {
			img.setRGB(7, y, rgb(200, 204, 212));
			img.setRGB(8, y, rgb(150, 156, 168));
		}
		// cilindro arancione
		for (int y = 5; y <= 12; y++) {
			for (int x = 5; x <= 10; x++) {
				int c = x <= 6 ? corpoChiaro : x == 10 ? corpoScuro : corpo;
				if (y == 5) {
					c = BRASS_LIGHT;
				} else if (y == 8) {
					c = x <= 6 ? BRASS_LIGHT : BRASS;
				}
				img.setRGB(x, y, c);
			}
		}
		// un cubetto disegnato sul cilindro
		img.setRGB(7, 10, rgb(255, 246, 225));
		img.setRGB(8, 10, rgb(240, 226, 196));
		img.setRGB(7, 11, rgb(240, 226, 196));
		img.setRGB(8, 11, rgb(214, 196, 160));
		if (sgonfia) {
			// cubetto piccolo piccolo: un pixel solo
			img.setRGB(8, 10, corpo);
			img.setRGB(7, 11, corpo);
			img.setRGB(8, 11, corpo);
		}
		// piede
		for (int x = 4; x <= 11; x++) {
			img.setRGB(x, 13, GRAPHITE);
			img.setRGB(x, 14, GRAPHITE_DARK);
		}
		// tubo e beccuccio
		int[][] tubo = {{11, 12}, {12, 12}, {13, 11}, {13, 10}, {14, 9}, {14, 8}};
		for (int[] p : tubo) {
			img.setRGB(p[0], p[1], GRAPHITE_DARK);
		}
		img.setRGB(14, 7, BRASS);
		img.setRGB(15, 6, BRASS_LIGHT);
		return img;
	}

	// ------------------------------------------------------------------ portale

	static BufferedImage cornice() {
		BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		Random rnd = new Random(5);
		for (int y = 0; y < 16; y++) {
			for (int x = 0; x < 16; x++) {
				int c = COPPER;
				if (x == 0 || y == 0) {
					c = COPPER_LIGHT;
				} else if (x == 15 || y == 15) {
					c = COPPER_DARK;
				} else if ((x + y * 3) % 7 == 0) {
					c = mix(COPPER, rgb(92, 170, 150), 0.35);
				}
				img.setRGB(x, y, jitter(c, rnd, 6));
			}
		}
		for (int[] p : new int[][] {{2, 2}, {13, 2}, {2, 13}, {13, 13}}) {
			img.setRGB(p[0], p[1], BRASS_LIGHT);
			img.setRGB(p[0] + 1, p[1], BRASS);
			img.setRGB(p[0], p[1] + 1, BRASS);
		}
		return img;
	}

	/** 16 fotogrammi di una spirale che gira (viola-azzurro, oppure oro per il portale di ritorno). */
	static BufferedImage[] vortice(boolean ritorno) {
		int scuro = ritorno ? rgb(110, 44, 8) : rgb(52, 18, 104);
		int medio = ritorno ? rgb(232, 140, 30) : rgb(70, 120, 220);
		int chiaro = ritorno ? rgb(255, 222, 110) : rgb(110, 236, 220);
		BufferedImage[] frames = new BufferedImage[16];
		for (int f = 0; f < 16; f++) {
			BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
			double t = f / 16.0 * Math.PI * 2;
			for (int y = 0; y < 16; y++) {
				for (int x = 0; x < 16; x++) {
					double dx = x - 7.5;
					double dy = y - 7.5;
					double r = Math.sqrt(dx * dx + dy * dy);
					double a = Math.atan2(dy, dx);
					double v = Math.sin(3 * a + r * 0.85 - t) * 0.5 + 0.5;
					double centro = Math.max(0, 1 - r / 9.0);
					int c = v < 0.5 ? mix(scuro, medio, v * 2) : mix(medio, chiaro, (v - 0.5) * 2);
					c = mix(c, rgb(255, 255, 255), centro * centro * 0.6);
					if (v > 0.96 && ((x * 7 + y * 3 + f) % 5 == 0)) {
						c = rgb(255, 255, 255);
					}
					img.setRGB(x, y, c);
				}
			}
			frames[f] = img;
		}
		return frames;
	}

	static BufferedImage iconaPortale() {
		BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		BufferedImage vortice = vortice(false)[3];
		for (int y = 1; y <= 15; y++) {
			for (int x = 2; x <= 13; x++) {
				boolean arco = y <= 2 && (x <= 3 || x >= 12) || y == 1 && (x == 4 || x == 11);
				if (arco) {
					continue;
				}
				boolean bordo = x <= 3 || x >= 12 || y <= 2 || y == 15;
				if (bordo) {
					img.setRGB(x, y, x <= 3 || y <= 2 ? COPPER_LIGHT : COPPER_DARK);
				} else {
					img.setRGB(x, y, vortice.getRGB(x, y));
				}
			}
		}
		img.setRGB(5, 1, COPPER_LIGHT);
		img.setRGB(10, 1, COPPER_LIGHT);
		for (int x = 6; x <= 9; x++) {
			img.setRGB(x, 0, COPPER_LIGHT);
		}
		img.setRGB(3, 15, BRASS);
		img.setRGB(12, 15, BRASS);
		return img;
	}

	// ------------------------------------------------------------------ cappello

	static BufferedImage spicchi() {
		BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		for (int y = 0; y < 16; y++) {
			for (int x = 0; x < 16; x++) {
				int c = SPICCHI[x / 4];
				if (x % 4 == 3) {
					c = mix(c, rgb(0, 0, 0), 0.18);
				}
				if (y >= 14) {
					c = mix(c, rgb(0, 0, 0), 0.25);
				} else if (y <= 1) {
					c = mix(c, rgb(255, 255, 255), 0.18);
				}
				img.setRGB(x, y, c);
			}
		}
		return img;
	}

	static BufferedImage cima() {
		BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		for (int y = 0; y < 16; y++) {
			for (int x = 0; x < 16; x++) {
				double a = Math.atan2(y - 7.5, x - 7.5) + Math.PI;
				int c = SPICCHI[(int) (a / (Math.PI / 2)) % 4];
				double r = Math.hypot(x - 7.5, y - 7.5);
				img.setRGB(x, y, mix(c, rgb(255, 255, 255), Math.max(0, 0.25 - r * 0.03)));
			}
		}
		return img;
	}

	static BufferedImage perno() {
		BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		for (int y = 0; y < 16; y++) {
			for (int x = 0; x < 16; x++) {
				img.setRGB(x, y, x < 6 ? BRASS_LIGHT : x < 12 ? BRASS : rgb(176, 136, 40));
			}
		}
		return img;
	}

	/** 16 fotogrammi dell'elica vista dall'alto che fa un giro intero: pala rossa, pala gialla, perno blu. */
	static BufferedImage[] elica() {
		BufferedImage[] frames = new BufferedImage[16];
		for (int f = 0; f < 16; f++) {
			BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
			double angolo = f / 16.0 * Math.PI * 2;
			double cx = Math.cos(angolo);
			double cy = Math.sin(angolo);
			for (int y = 0; y < 16; y++) {
				for (int x = 0; x < 16; x++) {
					double px = x - 7.5;
					double py = y - 7.5;
					double lungo = px * cx + py * cy;
					double largo = Math.abs(-px * cy + py * cx);
					double r = Math.hypot(px, py);
					if (r <= 1.6) {
						img.setRGB(x, y, r < 0.8 ? rgb(120, 170, 255) : rgb(48, 110, 222));
					} else if (r <= 7.6 && largo <= 1.9 - Math.abs(lungo) * 0.09) {
						int c = lungo > 0 ? rgb(230, 50, 50) : rgb(250, 205, 40);
						if (largo > 1.0) {
							c = mix(c, rgb(0, 0, 0), 0.2);
						}
						img.setRGB(x, y, c);
					}
				}
			}
			frames[f] = img;
		}
		return frames;
	}

	// ------------------------------------------------------------------ utilita'

	static void animated(BufferedImage[] frames, File file, int frametime) throws Exception {
		BufferedImage strip = new BufferedImage(16, 16 * frames.length, BufferedImage.TYPE_INT_ARGB);
		for (int f = 0; f < frames.length; f++) {
			for (int y = 0; y < 16; y++) {
				for (int x = 0; x < 16; x++) {
					strip.setRGB(x, f * 16 + y, frames[f].getRGB(x, y));
				}
			}
		}
		write(strip, file);
		Files.writeString(new File(file.getPath() + ".mcmeta").toPath(), "{\n  \"animation\": {\n    \"frametime\": " + frametime + "\n  }\n}\n");
	}

	static int rgb(int r, int g, int b) {
		return 0xFF000000 | (clamp(r) << 16) | (clamp(g) << 8) | clamp(b);
	}

	static int clamp(int v) {
		return Math.max(0, Math.min(255, v));
	}

	static int mix(int a, int b, double t) {
		t = Math.max(0, Math.min(1, t));
		int r = (int) Math.round(((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
		int g = (int) Math.round(((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
		int bl = (int) Math.round((a & 255) * (1 - t) + (b & 255) * t);
		return rgb(r, g, bl);
	}

	static int jitter(int c, Random rnd, int amount) {
		int d = rnd.nextInt(amount * 2 + 1) - amount;
		return rgb(((c >> 16) & 255) + d, ((c >> 8) & 255) + d, (c & 255) + d);
	}

	static void write(BufferedImage img, File file) throws Exception {
		ImageIO.write(img, "png", file);
		System.out.println("scritto " + file);
	}
}
