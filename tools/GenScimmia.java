import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Random;
import javax.imageio.ImageIO;

/**
 * Texture della scimmietta (64x32, le scatole come in ScimmiaModel.java) e del suo uovo.
 *
 * Uso (dalla cartella principale del progetto):
 *   java tools/GenScimmia.java
 */
public class GenScimmia {
	static final int[] PELO = { 122, 78, 44 };
	static final int[] CHIARO = { 228, 192, 150 };
	static final Random R = new Random(1859);

	public static void main(String[] args) throws Exception {
		BufferedImage img = new BufferedImage(64, 32, BufferedImage.TYPE_INT_ARGB);
		// testa 7x6x7 in (0,0); musetto 4x3x1 in (48,0); orecchie 2x2x1 in (48,5)
		box(img, 0, 0, 7, 6, 7, PELO);
		box(img, 48, 0, 4, 3, 1, CHIARO);
		box(img, 48, 5, 2, 2, 1, PELO);
		// la faccia (davanti della testa: x 7..13, y 7..12): mascherina chiara a cuore, occhi, sopracciglia
		int fx = 7;
		int fy = 7;
		String[] faccia = {
			".CC.CC.",
			"CCCCCCC",
			"CNWCWNC",
			"CNNCNNC",
			".CCCCC.",
			"..CCC..",
		};
		for (int y = 0; y < 6; y++) {
			for (int x = 0; x < 7; x++) {
				char c = faccia[y].charAt(x);
				if (c == 'C') {
					set(img, fx + x, fy + y, CHIARO, 4);
				} else if (c == 'N') {
					img.setRGB(fx + x, fy + y, rgb(30, 22, 18));
				} else if (c == 'W') {
					img.setRGB(fx + x, fy + y, rgb(250, 250, 245));
				}
			}
		}
		// davanti del musetto (x 49..52, y 1..3): narici e sorriso
		img.setRGB(50, 1, rgb(90, 60, 45));
		img.setRGB(51, 1, rgb(90, 60, 45));
		img.setRGB(49, 3, rgb(120, 50, 45));
		img.setRGB(50, 3, rgb(150, 60, 55));
		img.setRGB(51, 3, rgb(150, 60, 55));
		img.setRGB(52, 3, rgb(120, 50, 45));
		// interno delle orecchie (davanti: x 49..50, y 6..7)
		set(img, 49, 6, new int[] { 214, 150, 130 }, 3);
		set(img, 50, 7, new int[] { 214, 150, 130 }, 3);
		// corpo 6x7x4 in (28,0), con la pancia chiara davanti (x 32..37, y 4..10)
		box(img, 28, 0, 6, 7, 4, PELO);
		for (int y = 5; y <= 10; y++) {
			for (int x = 33; x <= 36; x++) {
				set(img, x, y, CHIARO, 4);
			}
		}
		// braccia 2x9x2 in (0,14) con le mani chiare in fondo; gambe 2x6x2 in (8,14) con i piedi chiari
		box(img, 0, 14, 2, 9, 2, PELO);
		box(img, 8, 14, 2, 6, 2, PELO);
		for (int x = 0; x < 8; x++) {
			set(img, x, 14 + 2 + 8, CHIARO, 4);
			set(img, 8 + x, 14 + 2 + 5, CHIARO, 4);
		}
		set(img, 4, 14, CHIARO, 4); // palmo (sotto)
		set(img, 5, 15, CHIARO, 4);
		// coda 1x1x6 in (16,14) e punta 1x5x1 in (30,14)
		box(img, 16, 14, 1, 1, 6, PELO);
		box(img, 30, 14, 1, 5, 1, PELO);

		File dir = new File("src/main/resources/assets/superpistoni/textures/entity");
		dir.mkdirs();
		ImageIO.write(img, "png", new File(dir, "scimmia.png"));

		// l'uovo: marrone con le macchie chiare
		BufferedImage uovo = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		for (int y = 0; y < 16; y++) {
			for (int x = 0; x < 16; x++) {
				double dx = (x - 7.5) / 5.2;
				double dy = (y - 8.8) / (y < 9 ? 7.0 : 6.0);
				double d = dx * dx + dy * dy;
				if (d <= 1.0) {
					boolean macchia = ((x * 5 + y * 3) % 11 < 2) || (x == 6 && y == 5) || (x == 9 && y == 10) || (x == 5 && y == 11);
					int[] c = macchia ? CHIARO : PELO;
					int luce = (int) ((1 - Math.hypot(x - 5.5, y - 5.0) / 10) * 40);
					uovo.setRGB(x, y, d > 0.8 ? rgb(c[0] - 45, c[1] - 40, c[2] - 30) : rgb(c[0] + luce, c[1] + luce, c[2] + luce));
				}
			}
		}
		File items = new File("src/main/resources/assets/superpistoni/textures/item");
		ImageIO.write(uovo, "png", new File(items, "uovo_scimmia.png"));
		System.out.println("Fatto.");
	}

	/** Colora tutte le facce di una scatola (u, v, larghezza, altezza, profondita') con il pelo un po' mosso. */
	static void box(BufferedImage img, int u, int v, int w, int h, int d, int[] c) {
		for (int y = v; y < v + d + h; y++) {
			for (int x = u; x < u + 2 * (d + w); x++) {
				boolean dentro = y < v + d ? (x >= u + d && x < u + d + 2 * w) : true;
				if (dentro && x < 64 && y < 32) {
					set(img, x, y, c, 10);
				}
			}
		}
	}

	static void set(BufferedImage img, int x, int y, int[] c, int rumore) {
		int d = R.nextInt(rumore * 2 + 1) - rumore;
		img.setRGB(x, y, rgb(c[0] + d, c[1] + d, c[2] + d));
	}

	static int rgb(int r, int g, int b) {
		return 0xFF000000 | (Math.max(0, Math.min(255, r)) << 16) | (Math.max(0, Math.min(255, g)) << 8) | Math.max(0, Math.min(255, b));
	}
}
