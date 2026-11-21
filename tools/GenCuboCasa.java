import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;

/**
 * Genera la texture del Cubo Casa (una per tutte le facce del cubo): cornice dorata, cielo, prato e una casetta
 * con il tetto rosso, la porta e due finestre.
 *
 * Uso: java tools/GenCuboCasa.java src/main/resources/assets/superpistoni/textures
 */
public class GenCuboCasa {
	public static void main(String[] args) throws Exception {
		File block = new File(new File(args[0]), "block");
		block.mkdirs();
		ImageIO.write(cubo(), "png", new File(block, "cubo_casa.png"));
	}

	static BufferedImage cubo() {
		BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		int oro = rgb(228, 186, 76);
		int oroChiaro = rgb(255, 228, 140);
		int oroScuro = rgb(168, 120, 36);
		// cielo con una sfumatura
		for (int y = 1; y <= 14; y++) {
			int c = rgb(130 + y * 4, 196 + y * 3, 248);
			for (int x = 1; x <= 14; x++) {
				img.setRGB(x, y, c);
			}
		}
		// prato
		for (int x = 1; x <= 14; x++) {
			img.setRGB(x, 12, rgb(112, 190, 72));
			img.setRGB(x, 13, rgb(84, 156, 54));
			img.setRGB(x, 14, rgb(84, 156, 54));
		}
		// muri della casetta
		for (int y = 7; y <= 12; y++) {
			for (int x = 4; x <= 11; x++) {
				img.setRGB(x, y, rgb(246, 232, 200));
			}
			img.setRGB(11, y, rgb(214, 196, 160));
		}
		// tetto rosso a triangolo
		int[][] righe = {{7, 8}, {6, 9}, {5, 10}, {4, 11}, {3, 12}};
		for (int i = 0; i < righe.length; i++) {
			int y = 3 + i;
			for (int x = righe[i][0]; x <= righe[i][1]; x++) {
				boolean bordo = x == righe[i][0] || x == righe[i][1];
				img.setRGB(x, y, bordo ? rgb(150, 34, 30) : rgb(204, 58, 48));
			}
		}
		// comignolo
		img.setRGB(10, 3, rgb(150, 34, 30));
		img.setRGB(10, 4, rgb(150, 34, 30));
		img.setRGB(10, 2, rgb(220, 220, 220));
		// porta e finestre
		for (int y = 9; y <= 12; y++) {
			img.setRGB(7, y, rgb(132, 82, 42));
			img.setRGB(8, y, rgb(110, 66, 32));
		}
		img.setRGB(8, 11, rgb(240, 200, 80));
		for (int y = 8; y <= 9; y++) {
			img.setRGB(5, y, rgb(110, 196, 240));
			img.setRGB(10, y, rgb(110, 196, 240));
		}
		// cornice dorata
		for (int i = 0; i < 16; i++) {
			img.setRGB(i, 0, oroChiaro);
			img.setRGB(0, i, oroChiaro);
			img.setRGB(i, 15, oroScuro);
			img.setRGB(15, i, oroScuro);
		}
		img.setRGB(0, 15, oro);
		img.setRGB(15, 0, oro);
		return img;
	}

	static int rgb(int r, int g, int b) {
		return 0xFF000000 | (Math.min(255, r) << 16) | (Math.min(255, g) << 8) | Math.min(255, b);
	}
}
