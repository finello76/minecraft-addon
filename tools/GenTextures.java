import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Random;

/**
 * Genera le texture del mod partendo dalle texture vanilla del pistone.
 *
 * Uso: java tools/GenTextures.java <cartella texture vanilla block> <cartella output>
 * (la cartella vanilla si ottiene estraendo assets/minecraft/textures/block dal jar di Minecraft)
 */
public class GenTextures {
	public static void main(String[] args) throws Exception {
		File in = new File(args[0]);
		File out = new File(args[1]);
		out.mkdirs();

		BufferedImage side = ImageIO.read(new File(in, "piston_side.png"));
		BufferedImage bottom = ImageIO.read(new File(in, "piston_bottom.png"));
		BufferedImage topSticky = ImageIO.read(new File(in, "piston_top_sticky.png"));
		BufferedImage top = ImageIO.read(new File(in, "piston_top.png"));

		// Facce dei pistoni multi-lato: pietra con la fascia di legno sui bordi che toccano un lato che spinge.
		write(withBands(bottom, side, true, false, true, true), out, "multi_top_3");   // sopra: avanti + sx + dx
		write(withBands(bottom, side, false, false, true, true), out, "multi_lr");     // bande a sinistra e destra
		write(withBands(bottom, side, true, false, false, true), out, "multi_tr");     // bande in alto e a destra
		write(withBands(bottom, side, false, false, false, true), out, "multi_r");     // banda a destra
		write(withBands(bottom, side, false, false, true, false), out, "multi_l");     // banda a sinistra

		// Pistone delicato: come quello appiccicoso ma con il legno azzurro.
		write(recolorWood(side), out, "delicato_side");
		write(recolorWood(topSticky), out, "delicato_top");
		write(recolorWood(top), out, "delicato_back");

		write(glue(), out, "super_colla");

		// Ascensore
		write(cabinTop(), out, "cabina_top");
		write(cabinSide(), out, "cabina_side");
		write(metal(7), out, "cabina_bottom");
		BufferedImage bricks = ImageIO.read(new File(in, "stone_bricks.png"));
		write(floorPanel(bricks, false), out, "piano_spento");
		write(floorPanel(bricks, true), out, "piano_acceso");
		write(buttonColor(new int[] {70, 190, 60}), out, "pulsante_su");
		write(buttonColor(new int[] {200, 50, 45}), out, "pulsante_giu");
	}

	/** Lamiera metallica grigia con bordo scuro e rivetti negli angoli. */
	private static BufferedImage metal(long seed) {
		BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		Random rnd = new Random(seed);
		for (int y = 0; y < 16; y++) {
			for (int x = 0; x < 16; x++) {
				int v = 178 + rnd.nextInt(14);
				img.setRGB(x, y, rgb(v, v + 2, v + 6));
			}
		}
		for (int i = 0; i < 16; i++) {
			img.setRGB(i, 0, rgb(205, 208, 214));
			img.setRGB(0, i, rgb(205, 208, 214));
			img.setRGB(i, 15, rgb(110, 112, 118));
			img.setRGB(15, i, rgb(110, 112, 118));
		}
		int[][] rivets = {{2, 2}, {13, 2}, {2, 13}, {13, 13}};
		for (int[] r : rivets) {
			img.setRGB(r[0], r[1], rgb(235, 236, 240));
			img.setRGB(r[0] + 1, r[1] + 1, rgb(120, 122, 128));
		}
		return img;
	}

	/** Pavimento della cabina: lamiera con strisce di sicurezza gialle e nere sul bordo. */
	private static BufferedImage cabinTop() {
		BufferedImage img = metal(3);
		int yellow = rgb(240, 196, 40);
		int black = rgb(40, 38, 36);
		for (int y = 0; y < 16; y++) {
			for (int x = 0; x < 16; x++) {
				boolean border = x < 2 || y < 2 || x > 13 || y > 13;
				if (border) {
					img.setRGB(x, y, ((x + y) / 2) % 2 == 0 ? yellow : black);
				}
			}
		}
		// zigrinatura antiscivolo al centro
		for (int y = 3; y <= 12; y += 3) {
			for (int x = 3; x <= 12; x += 3) {
				img.setRGB(x, y, rgb(140, 142, 148));
				img.setRGB(x + 1, y, rgb(215, 217, 222));
			}
		}
		return img;
	}

	/** Lato della cabina: lamiera con una freccia su e una freccia giu'. */
	private static BufferedImage cabinSide() {
		BufferedImage img = metal(5);
		int arrow = rgb(40, 60, 90);
		// freccia su (in alto) e freccia giu' (in basso)
		for (int row = 0; row < 4; row++) {
			for (int x = 7 - row; x <= 8 + row; x++) {
				img.setRGB(x, 2 + row, arrow);
				img.setRGB(x, 13 - row, arrow);
			}
		}
		for (int y = 6; y <= 9; y++) {
			img.setRGB(7, y, arrow);
			img.setRGB(8, y, arrow);
		}
		// strisce gialle e nere in basso
		for (int x = 0; x < 16; x++) {
			img.setRGB(x, 15, (x / 2) % 2 == 0 ? rgb(240, 196, 40) : rgb(40, 38, 36));
		}
		return img;
	}

	/** Piano dell'ascensore: mattoni di pietra con un pannello e due frecce; acceso = pannello giallo. */
	private static BufferedImage floorPanel(BufferedImage bricks, boolean lit) {
		BufferedImage img = copy(bricks);
		int frame = rgb(60, 60, 66);
		int panel = lit ? rgb(255, 214, 80) : rgb(34, 34, 40);
		int arrow = lit ? rgb(255, 250, 220) : rgb(120, 120, 130);
		for (int y = 3; y <= 12; y++) {
			for (int x = 4; x <= 11; x++) {
				boolean edge = y == 3 || y == 12 || x == 4 || x == 11;
				img.setRGB(x, y, edge ? frame : panel);
			}
		}
		for (int row = 0; row < 3; row++) {
			for (int x = 7 - row; x <= 8 + row; x++) {
				img.setRGB(x, 4 + row, arrow);   // su
				img.setRGB(x, 11 - row, arrow);  // giu'
			}
		}
		return img;
	}

	/** Pulsante colorato (il modello del pulsante usa solo un pezzetto della texture). */
	private static BufferedImage buttonColor(int[] c) {
		BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		Random rnd = new Random(c[0] * 31L + c[1]);
		for (int y = 0; y < 16; y++) {
			for (int x = 0; x < 16; x++) {
				double k = 0.85 + rnd.nextDouble() * 0.2 + (y < 6 ? 0.1 : 0.0);
				img.setRGB(x, y, rgb(clamp(c[0] * k), clamp(c[1] * k), clamp(c[2] * k)));
			}
		}
		return img;
	}

	private static void write(BufferedImage img, File dir, String name) throws Exception {
		ImageIO.write(img, "png", new File(dir, name + ".png"));
	}

	private static BufferedImage copy(BufferedImage src) {
		BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		for (int y = 0; y < 16; y++) {
			for (int x = 0; x < 16; x++) {
				img.setRGB(x, y, src.getRGB(x, y));
			}
		}
		return img;
	}

	/** Copia la fascia di legno (righe 0-3 di piston_side) sui bordi richiesti. */
	private static BufferedImage withBands(BufferedImage base, BufferedImage side, boolean topEdge, boolean bottomEdge, boolean leftEdge, boolean rightEdge) {
		BufferedImage img = copy(base);
		for (int y = 0; y < 4; y++) {
			for (int x = 0; x < 16; x++) {
				int c = side.getRGB(x, y);
				if (topEdge) img.setRGB(x, y, c);
				if (bottomEdge) img.setRGB(x, 15 - y, c);
				if (leftEdge) img.setRGB(y, x, c);
				if (rightEdge) img.setRGB(15 - y, x, c);
			}
		}
		return img;
	}

	private static BufferedImage recolorWood(BufferedImage src) {
		BufferedImage img = copy(src);
		for (int y = 0; y < 16; y++) {
			for (int x = 0; x < 16; x++) {
				int argb = img.getRGB(x, y);
				int a = argb >>> 24, r = (argb >> 16) & 0xFF, g = (argb >> 8) & 0xFF, b = argb & 0xFF;
				boolean wood = r > g && g > b && r - b > 25;
				if (wood) {
					double l = 0.3 * r + 0.59 * g + 0.11 * b;
					int nr = clamp(l * 0.62);
					int ng = clamp(l * 0.86);
					int nb = clamp(l * 1.20 + 25);
					img.setRGB(x, y, (a << 24) | (nr << 16) | (ng << 8) | nb);
				}
			}
		}
		return img;
	}

	/** Blocco di super colla: crema/giallo chiaro, lucido, con bordo piu' scuro. */
	private static BufferedImage glue() {
		BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		Random rnd = new Random(42);
		int[][] palette = {{246, 238, 196}, {238, 228, 176}, {250, 245, 214}, {232, 220, 160}};
		for (int y = 0; y < 16; y++) {
			for (int x = 0; x < 16; x++) {
				int[] c = palette[rnd.nextInt(palette.length)];
				img.setRGB(x, y, rgb(c[0], c[1], c[2]));
			}
		}
		// bordo
		for (int i = 0; i < 16; i++) {
			int dark = rgb(206, 186, 112);
			int mid = rgb(222, 205, 138);
			img.setRGB(i, 0, mid);
			img.setRGB(0, i, mid);
			img.setRGB(i, 15, dark);
			img.setRGB(15, i, dark);
		}
		// riflessi lucidi
		int shine = rgb(255, 255, 244);
		int[][] glints = {{3, 2}, {4, 2}, {2, 3}, {2, 4}, {3, 3}, {10, 9}, {11, 9}, {9, 10}, {12, 4}, {5, 11}, {6, 11}};
		for (int[] p : glints) {
			img.setRGB(p[0], p[1], shine);
		}
		// gocce / bollicine piu' scure
		int drop = rgb(214, 196, 124);
		int[][] drops = {{7, 5}, {8, 5}, {7, 6}, {12, 12}, {4, 8}, {13, 7}, {9, 13}};
		for (int[] p : drops) {
			img.setRGB(p[0], p[1], drop);
		}
		return img;
	}

	private static int rgb(int r, int g, int b) {
		return 0xFF000000 | (r << 16) | (g << 8) | b;
	}

	private static int clamp(double v) {
		return (int) Math.max(0, Math.min(255, Math.round(v)));
	}
}
