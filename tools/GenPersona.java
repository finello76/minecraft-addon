import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/**
 * Le uova della persona e del bambino (16x16): un uovo color pelle con capelli, occhi e maglietta.
 * Si lancia dalla cartella del progetto: java tools/GenPersona.java
 * (la pelle delle persone invece si dipinge da sola nel gioco: vedi persona/Aspetto.java)
 */
public class GenPersona {
	public static void main(String[] args) throws Exception {
		File dir = new File("src/main/resources/assets/superpistoni/textures/item");
		ImageIO.write(uovo(false), "png", new File(dir, "uovo_persona.png"));
		ImageIO.write(uovo(true), "png", new File(dir, "uovo_bambino.png"));
		System.out.println("Fatto: uova della persona e del bambino.");
	}

	static BufferedImage uovo(boolean bambino) {
		BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		// il bambino e' un uovo piu' piccolo
		int[] mezza = bambino ? new int[] { 2, 3, 4, 4, 4, 4, 4, 4, 3 } : new int[] { 2, 3, 4, 4, 5, 5, 5, 5, 5, 5, 4, 3 };
		int y0 = 16 - mezza.length - 1 - (bambino ? 0 : 1);
		boolean[][] in = new boolean[16][16];
		for (int i = 0; i < mezza.length; i++) {
			for (int x = 8 - mezza[i]; x < 8 + mezza[i]; x++) {
				in[y0 + i][x] = true;
			}
		}
		int pelle = rgb(240, 196, 160), pelleScura = rgb(215, 165, 125);
		int capelli = bambino ? rgb(230, 190, 90) : rgb(110, 70, 40);
		int maglia = bambino ? rgb(240, 120, 170) : rgb(50, 100, 210);
		int bordo = rgb(90, 70, 60);
		int occhi = rgb(40, 30, 30);
		for (int y = 0; y < 16; y++) {
			for (int x = 0; x < 16; x++) {
				if (!in[y][x]) {
					continue;
				}
				boolean bordoQui = !in[y - 1][x] || y == 15 || !in[y + 1][x] || !in[y][x - 1] || !in[y][x + 1];
				int r = y - y0;
				int c;
				if (r < 3) {
					c = capelli; // capelli in cima
				} else if (r >= mezza.length - 3) {
					c = maglia; // maglietta in fondo
				} else {
					c = x > 9 ? pelleScura : pelle;
				}
				img.setRGB(x, y, bordoQui ? mix(c, bordo, 0.55) : c);
			}
		}
		// frangia sui lati, occhi e sorriso
		int r0 = y0 + 3;
		img.setRGB(8 - mezza[3] + 1, r0, capelli);
		img.setRGB(8 + mezza[3] - 2, r0, capelli);
		img.setRGB(6, r0 + 1, occhi);
		img.setRGB(9, r0 + 1, occhi);
		img.setRGB(6, r0 + 3, rgb(180, 70, 70));
		img.setRGB(7, r0 + 4, rgb(180, 70, 70));
		img.setRGB(8, r0 + 4, rgb(180, 70, 70));
		img.setRGB(9, r0 + 3, rgb(180, 70, 70));
		// riflesso
		img.setRGB(6, y0 + 1, mix(capelli, 0xFFFFFFFF, 0.4));
		return img;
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
