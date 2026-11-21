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
		ImageIO.write(castello(), "png", new File(block, "cubo_castello.png"));
	}

	/** Il Cubo Castello: cornice d'argento, cielo, prato e un castello grigio con due torri, merli, portone e bandierina. */
	static BufferedImage castello() {
		BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		for (int y = 1; y <= 14; y++) {
			int c = rgb(130 + y * 4, 196 + y * 3, 248);
			for (int x = 1; x <= 14; x++) {
				img.setRGB(x, y, c);
			}
		}
		for (int x = 1; x <= 14; x++) {
			img.setRGB(x, 13, rgb(112, 190, 72));
			img.setRGB(x, 14, rgb(84, 156, 54));
		}
		int pietra = rgb(168, 168, 172);
		int pietraScura = rgb(120, 120, 126);
		// mura in mezzo, con i merli
		for (int y = 8; y <= 12; y++) {
			for (int x = 4; x <= 11; x++) {
				img.setRGB(x, y, pietra);
			}
		}
		for (int x = 4; x <= 11; x += 2) {
			img.setRGB(x, 7, pietra);
		}
		// due torri ai lati, piu' alte, con i merli
		for (int[] t : new int[][] {{2, 3}, {12, 13}}) {
			for (int y = 5; y <= 12; y++) {
				for (int x = t[0]; x <= t[1]; x++) {
					img.setRGB(x, y, x == t[1] ? pietraScura : pietra);
				}
			}
			img.setRGB(t[0], 4, pietra);
			img.setRGB(t[1], 4, pietraScura);
			img.setRGB(t[0], 7, rgb(40, 40, 48));
		}
		// portone ad arco e finestrella
		for (int y = 10; y <= 12; y++) {
			img.setRGB(7, y, rgb(132, 82, 42));
			img.setRGB(8, y, rgb(110, 66, 32));
		}
		img.setRGB(7, 9, rgb(132, 82, 42));
		img.setRGB(8, 9, rgb(110, 66, 32));
		img.setRGB(10, 9, rgb(40, 40, 48));
		// bandierina rossa sulla torre di sinistra
		img.setRGB(2, 2, rgb(90, 70, 50));
		img.setRGB(2, 3, rgb(90, 70, 50));
		img.setRGB(3, 2, rgb(220, 50, 40));
		img.setRGB(4, 2, rgb(220, 50, 40));
		// cornice d'argento
		int argento = rgb(200, 204, 214);
		int argentoChiaro = rgb(240, 244, 250);
		int argentoScuro = rgb(132, 138, 152);
		for (int i = 0; i < 16; i++) {
			img.setRGB(i, 0, argentoChiaro);
			img.setRGB(0, i, argentoChiaro);
			img.setRGB(i, 15, argentoScuro);
			img.setRGB(15, i, argentoScuro);
		}
		img.setRGB(0, 15, argento);
		img.setRGB(15, 0, argento);
		return img;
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
