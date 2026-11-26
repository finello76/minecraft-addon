import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;

/**
 * La maglietta di Gattodoro e del Coniglio Magichino: una texture 64x64 bianca (la colora il gioco) con la stessa
 * disposizione dei loro modelli, disegnata solo sul busto e sulla parte alta delle braccia (maniche corte).
 *
 * Uso (dalla cartella del progetto):
 *   java tools/GenMaglietta.java
 */
public class GenMaglietta {
	static final int CHIARO = 0xFFFFFFFF, MEDIO = 0xFFE4E4E4, SCURO = 0xFFB4B4B4;

	public static void main(String[] args) throws IOException {
		BufferedImage img = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
		// busto: due scatole incrociate, a (40,0) larga 8 e profonda 4 e a (40,11) larga 6 e profonda 6, alte 7
		riempi(img, 40, 0, 63, 10, CHIARO);
		riempi(img, 40, 11, 63, 23, CHIARO);
		// pieghe leggere e orlo in fondo
		for (int x = 40; x < 64; x += 3) {
			riempi(img, x, 6, x, 9, MEDIO);
			riempi(img, x + 1, 19, x + 1, 22, MEDIO);
		}
		riempi(img, 40, 10, 63, 10, SCURO);
		riempi(img, 40, 23, 63, 23, SCURO);
		// scollo davanti (il davanti e' la seconda faccia dei lati)
		riempi(img, 46, 4, 49, 4, SCURO);
		riempi(img, 47, 5, 48, 5, SCURO);
		riempi(img, 47, 17, 50, 17, SCURO);
		riempi(img, 48, 18, 49, 18, SCURO);
		// maniche corte: braccio a (40,24), 2x5x2
		riempi(img, 42, 24, 43, 25, CHIARO);
		riempi(img, 40, 26, 47, 27, CHIARO);
		riempi(img, 40, 28, 47, 28, SCURO);

		Path p = Path.of("src/main/resources/assets/superpistoni/textures/entity/maglietta_amici.png");
		Files.createDirectories(p.getParent());
		ImageIO.write(img, "png", p.toFile());
		System.out.println("Fatto: " + p);
	}

	static void riempi(BufferedImage img, int x1, int y1, int x2, int y2, int c) {
		for (int y = y1; y <= y2; y++) {
			for (int x = x1; x <= x2; x++) {
				img.setRGB(x, y, c);
			}
		}
	}
}
