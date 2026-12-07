import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Random;
import javax.imageio.ImageIO;

/**
 * Texture del cappello da pirata con la benda sull'occhio.
 *
 * cappello_pirata.png (16x16):
 *   righe 0..7  = la falda davanti alzata: bordo d'oro in cima, teschio con le ossa incrociate
 *   righe 8..15 = feltro nero con il bordo d'oro nella riga 8 (falde dietro e di lato, cupola)
 * cappello_pirata_benda.png (16x16): cuoio nero lucido della benda e del laccio.
 *
 * Uso (dalla cartella principale del progetto):
 *   java tools/GenPirata.java
 */
public class GenPirata {
	static final Random R = new Random(1715);
	static final int[] FELTRO = { 30, 27, 33 };
	static final int[] ORO = { 222, 172, 48 };
	static final int[] OSSO = { 236, 232, 214 };

	public static void main(String[] args) throws Exception {
		File dir = new File("src/main/resources/assets/superpistoni/textures/item");
		dir.mkdirs();

		BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		for (int y = 0; y < 16; y++) {
			for (int x = 0; x < 16; x++) {
				set(img, x, y, FELTRO, 7);
			}
		}
		for (int x = 0; x < 16; x++) {
			set(img, x, 0, ORO, 18);
			set(img, x, 8, ORO, 18);
		}
		String[] teschio = {
			"......WWWW......",
			".....WWWWWW.....",
			".....W.WW.W.....",
			".....WWWWWW.....",
			"...W..W..W..W...",
			"....WWW..WWW....",
			"...W........W...",
		};
		for (int y = 0; y < teschio.length; y++) {
			for (int x = 0; x < 16; x++) {
				if (teschio[y].charAt(x) == 'W') {
					set(img, x, 1 + y, OSSO, 6);
				}
			}
		}
		ImageIO.write(img, "png", new File(dir, "cappello_pirata.png"));

		BufferedImage benda = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		for (int y = 0; y < 16; y++) {
			for (int x = 0; x < 16; x++) {
				int[] c = { 18, 16, 18 };
				// un riflesso lucido in alto a sinistra, come il cuoio
				if (x + y < 9 && x + y > 4) {
					c = new int[] { 58, 54, 60 };
				}
				set(benda, x, y, c, 4);
			}
		}
		ImageIO.write(benda, "png", new File(dir, "cappello_pirata_benda.png"));
		System.out.println("Texture del cappello da pirata scritte in " + dir);
	}

	static void set(BufferedImage img, int x, int y, int[] c, int rumore) {
		int d = rumore == 0 ? 0 : R.nextInt(rumore * 2 + 1) - rumore;
		img.setRGB(x, y, rgb(c[0] + d, c[1] + d, c[2] + d));
	}

	static int rgb(int r, int g, int b) {
		return 0xFF000000 | (clamp(r) << 16) | (clamp(g) << 8) | clamp(b);
	}

	static int clamp(int v) {
		return Math.max(0, Math.min(255, v));
	}
}
