import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Random;

/**
 * Genera le texture del Coniglio Magichino (coniglio di peluche bianco con il papillon e la bacchetta),
 * del suo uovo e del cappello a cilindro magico.
 *
 * Uso: java tools/GenConiglio.java src/main/resources/assets/superpistoni/textures
 *
 * Le coordinate dei cubi (Box) devono restare uguali a quelle di ConiglioModel.createBodyLayer().
 */
public class GenConiglio {
	// ------------------------------------------------------------------ colori
	/** Pelo bianco di peluche (si colora con le tinture). */
	static final int FUR = rgb(244, 242, 238);
	static final int FUR_LIGHT = rgb(255, 255, 252);
	static final int FUR_DARK = rgb(214, 210, 204);
	static final int PINK = rgb(246, 112, 156);
	static final int PINK_DARK = rgb(222, 84, 132);
	static final int PINK_LIGHT = rgb(255, 170, 200);
	static final int NOSE = rgb(250, 140, 178);
	static final int NOSE_LIGHT = rgb(255, 196, 216);
	static final int NOSE_DARK = rgb(222, 104, 146);
	static final int SMILE = rgb(28, 24, 28);
	static final int EYE = rgb(18, 18, 22);
	static final int EYE_SHINE = rgb(120, 124, 140);
	static final int MOUTH_IN = rgb(120, 30, 46);
	static final int TONGUE = rgb(255, 120, 140);
	static final int BLACK = rgb(26, 26, 30);
	static final int BLACK_LIGHT = rgb(58, 58, 66);
	static final int BLACK_DARK = rgb(12, 12, 14);
	static final int WAND_TIP = rgb(250, 250, 250);
	static final int RED = rgb(212, 28, 36);
	static final int RED_LIGHT = rgb(246, 74, 70);
	static final int RED_DARK = rgb(160, 16, 24);

	enum Mat { NONE, FUR, OTHER }

	enum Face { TOP, BOTTOM, RIGHT, FRONT, LEFT, BACK }

	enum Expr {
		NORMAL("coniglio_magichino"),
		BLINK("coniglio_magichino_blink");

		final String file;

		Expr(String file) {
			this.file = file;
		}
	}

	/** Un cubo del modello con la sua posizione nella texture (layout standard di Minecraft). */
	record Box(int u, int v, int w, int h, int d) {
		int[] rect(Face f) {
			return switch (f) {
				case TOP -> new int[] {u + d, v, w, d};
				case BOTTOM -> new int[] {u + d + w, v, w, d};
				case RIGHT -> new int[] {u, v + d, d, h};
				case FRONT -> new int[] {u + d, v + d, w, h};
				case LEFT -> new int[] {u + d + w, v + d, d, h};
				case BACK -> new int[] {u + d + w + d, v + d, w, h};
			};
		}
	}

	static final Box HEAD_WIDE = new Box(0, 0, 12, 8, 8);
	static final Box HEAD_TALL = new Box(0, 16, 10, 10, 8);
	static final Box HEAD_DEEP = new Box(0, 34, 10, 8, 10);
	static final Box BODY_WIDE = new Box(40, 0, 8, 7, 4);
	static final Box BODY_DEEP = new Box(40, 11, 6, 7, 6);
	static final Box ARM = new Box(40, 24, 2, 5, 2);
	static final Box LEG = new Box(48, 24, 3, 3, 3);
	static final Box TAIL = new Box(40, 31, 3, 3, 2);
	static final Box WAND = new Box(40, 37, 1, 1, 7);
	static final Box EAR = new Box(0, 52, 4, 9, 1);
	static final Box SNOUT = new Box(10, 52, 5, 3, 2);
	static final Box NOSE_BOX = new Box(24, 52, 1, 1, 1);
	/** Il mento che scende quando parla: sopra nero (la bocca aperta), sotto pelo. */
	static final Box JAW = new Box(30, 52, 3, 2, 1);
	/** Papillon in rilievo: ala larga, strozzatura e nodino (le ali sinistre sono specchiate). */
	static final Box BOW_WING = new Box(40, 45, 2, 3, 1);
	static final Box BOW_NECK = new Box(46, 45, 1, 1, 1);
	static final Box BOW_KNOT = new Box(50, 45, 1, 2, 1);

	static final class Canvas {
		final int size;
		final int[] color;
		final Mat[] mat;

		Canvas(int size) {
			this.size = size;
			this.color = new int[size * size];
			this.mat = new Mat[size * size];
			java.util.Arrays.fill(mat, Mat.NONE);
		}

		void face(Box b, Face f, int fx, int fy, int c, Mat m) {
			int[] r = b.rect(f);
			if (fx < 0 || fy < 0 || fx >= r[2] || fy >= r[3]) {
				throw new IllegalArgumentException(f + " " + fx + "," + fy + " fuori da " + r[2] + "x" + r[3]);
			}
			int i = (r[1] + fy) * size + r[0] + fx;
			color[i] = c;
			mat[i] = m;
		}
	}

	public static void main(String[] args) throws Exception {
		File out = new File(args[0]);
		File entityDir = new File(out, "entity/coniglio_magichino");
		File itemDir = new File(out, "item");
		File blockDir = new File(out, "block");
		entityDir.mkdirs();
		itemDir.mkdirs();
		blockDir.mkdirs();

		for (Expr e : Expr.values()) {
			Canvas cv = paint(e);
			write(toBase(cv), new File(entityDir, e.file + ".png"));
			if (e == Expr.NORMAL) {
				write(toFur(cv), new File(entityDir, "coniglio_magichino_pelo.png"));
			}
		}
		write(egg(), new File(itemDir, "uovo_coniglio_magichino.png"));

		write(hatSide(), new File(blockDir, "cappello_magico_lato.png"));
		write(hatBand(), new File(blockDir, "cappello_magico_nastro.png"));
		write(hatTop(), new File(blockDir, "cappello_magico_cima.png"));
		write(hatInside(), new File(blockDir, "cappello_magico_dentro.png"));
	}

	// ------------------------------------------------------------------ modello

	static Canvas paint(Expr expr) {
		Canvas cv = new Canvas(64);
		Random rnd = new Random(7);

		for (Box b : new Box[] {HEAD_WIDE, HEAD_TALL, HEAD_DEEP, BODY_WIDE, BODY_DEEP, SNOUT}) {
			shaded(cv, b, FUR, FUR_LIGHT, FUR_DARK, Mat.FUR, rnd);
		}
		shaded(cv, TAIL, FUR_LIGHT, FUR_LIGHT, FUR, Mat.FUR, rnd);
		face(cv, expr);
		ears(cv, rnd);
		limbs(cv, rnd);
		bowTie(cv);
		wand(cv);
		return cv;
	}

	static void shaded(Canvas cv, Box b, int base, int light, int dark, Mat m, Random rnd) {
		for (Face f : Face.values()) {
			int[] r = b.rect(f);
			int w = r[2];
			int h = r[3];
			for (int y = 0; y < h; y++) {
				for (int x = 0; x < w; x++) {
					int c;
					boolean border = x == 0 || y == 0 || x == w - 1 || y == h - 1;
					switch (f) {
						case TOP -> c = border ? base : light;
						case BOTTOM -> c = dark;
						default -> {
							if (y == 0 && h > 2) {
								c = light;
							} else if (y == h - 1 && h > 2) {
								c = dark;
							} else if ((x == 0 || x == w - 1) && w > 2) {
								c = mix(base, dark, 0.45);
							} else {
								c = base;
							}
						}
					}
					cv.face(b, f, x, y, jitter(c, rnd, 3), m);
				}
			}
		}
	}

	static void fill(Canvas cv, Box b, int c, Mat m) {
		for (Face f : Face.values()) {
			int[] r = b.rect(f);
			for (int y = 0; y < r[3]; y++) {
				for (int x = 0; x < r[2]; x++) {
					cv.face(b, f, x, y, c, m);
				}
			}
		}
	}

	/**
	 * Il muso: occhi neri tondi e lucidi (2x2), nasino rosa a bottone e la bocca nera a "w"
	 * dei conigli; il mento scende quando parla.
	 */
	static void face(Canvas cv, Expr expr) {
		Box b = HEAD_DEEP;
		for (int ox : new int[] {2, 6}) {
			if (expr == Expr.BLINK) {
				cv.face(b, Face.FRONT, ox, 3, EYE, Mat.OTHER);
				cv.face(b, Face.FRONT, ox + 1, 3, EYE, Mat.OTHER);
			} else {
				cv.face(b, Face.FRONT, ox, 2, EYE, Mat.OTHER);
				cv.face(b, Face.FRONT, ox + 1, 2, EYE_SHINE, Mat.OTHER);
				cv.face(b, Face.FRONT, ox, 3, EYE, Mat.OTHER);
				cv.face(b, Face.FRONT, ox + 1, 3, EYE, Mat.OTHER);
			}
		}
		// musetto (5x3 sul davanti): nasino in cima e sotto la bocca nera a "w" dei conigli
		//   . . N . .
		//   S . S . S
		//   . S . S .
		for (int x = 0; x < 5; x++) {
			cv.face(SNOUT, Face.FRONT, x, x % 2 == 0 ? 1 : 2, SMILE, Mat.OTHER);
		}
		cv.face(SNOUT, Face.FRONT, 2, 0, NOSE, Mat.OTHER);

		// nasino rosa a bottone (nessuna narice: cosi' non sembra un grugno)
		fill(cv, NOSE_BOX, NOSE, Mat.OTHER);
		cv.face(NOSE_BOX, Face.TOP, 0, 0, NOSE_LIGHT, Mat.OTHER);
		cv.face(NOSE_BOX, Face.BOTTOM, 0, 0, NOSE_DARK, Mat.OTHER);

		// mento: la riga sopra e' l'interno della bocca (tutto nero), quella sotto e' pelo
		fill(cv, JAW, FUR, Mat.FUR);
		for (Face f : new Face[] {Face.RIGHT, Face.FRONT, Face.LEFT, Face.BACK}) {
			for (int x = 0; x < JAW.rect(f)[2]; x++) {
				cv.face(JAW, f, x, 0, SMILE, Mat.OTHER);
			}
		}
		for (int x = 0; x < 3; x++) {
			cv.face(JAW, Face.TOP, x, 0, SMILE, Mat.OTHER);
			cv.face(JAW, Face.BOTTOM, x, 0, FUR_DARK, Mat.FUR);
		}
	}

	/** Orecchie lunghe: pelo bianco fuori, rosa acceso dentro (sul davanti). */
	static void ears(Canvas cv, Random rnd) {
		shaded(cv, EAR, FUR, FUR_LIGHT, FUR_DARK, Mat.FUR, rnd);
		for (int y = 1; y <= 7; y++) {
			for (int x = 1; x <= 2; x++) {
				int c = y <= 2 ? PINK_LIGHT : y >= 6 ? PINK_DARK : PINK;
				cv.face(EAR, Face.FRONT, x, y, jitter(c, rnd, 4), Mat.OTHER);
			}
		}
		// un po' di rosa anche sul bordo, in alto
		cv.face(EAR, Face.FRONT, 1, 0, mix(FUR, PINK_LIGHT, 0.5), Mat.OTHER);
		cv.face(EAR, Face.FRONT, 2, 0, mix(FUR, PINK_LIGHT, 0.5), Mat.OTHER);
	}

	/** Braccia e gambe di peluche, con i cuscinetti rosa sotto i piedi. */
	static void limbs(Canvas cv, Random rnd) {
		shaded(cv, ARM, FUR, FUR_LIGHT, FUR_DARK, Mat.FUR, rnd);
		for (Face f : new Face[] {Face.RIGHT, Face.FRONT, Face.LEFT, Face.BACK}) {
			int[] r = ARM.rect(f);
			for (int x = 0; x < r[2]; x++) {
				cv.face(ARM, f, x, r[3] - 1, FUR_LIGHT, Mat.FUR);
			}
		}
		shaded(cv, LEG, FUR, FUR_LIGHT, FUR_DARK, Mat.FUR, rnd);
		cv.face(LEG, Face.BOTTOM, 1, 1, PINK, Mat.OTHER);
		cv.face(LEG, Face.BOTTOM, 1, 2, PINK_DARK, Mat.OTHER);
	}

	/** Papillon nero in rilievo: ali con una piega chiara, strozzatura scura e nodino lucido. */
	static void bowTie(Canvas cv) {
		fill(cv, BOW_WING, BLACK, Mat.OTHER);
		fill(cv, BOW_NECK, BLACK_DARK, Mat.OTHER);
		fill(cv, BOW_KNOT, BLACK_LIGHT, Mat.OTHER);
		// ala (x = 0 e' la punta esterna): bordo alto un po' piu' chiaro, piega scura verso il nodo
		cv.face(BOW_WING, Face.FRONT, 0, 0, BLACK_LIGHT, Mat.OTHER);
		cv.face(BOW_WING, Face.FRONT, 1, 0, rgb(44, 44, 52), Mat.OTHER);
		cv.face(BOW_WING, Face.FRONT, 1, 1, BLACK_DARK, Mat.OTHER);
		cv.face(BOW_WING, Face.FRONT, 0, 2, BLACK_DARK, Mat.OTHER);
		for (int x = 0; x < 2; x++) {
			cv.face(BOW_WING, Face.TOP, x, 0, rgb(44, 44, 52), Mat.OTHER);
			cv.face(BOW_WING, Face.BOTTOM, x, 0, BLACK_DARK, Mat.OTHER);
		}
		cv.face(BOW_KNOT, Face.FRONT, 0, 1, rgb(44, 44, 52), Mat.OTHER);
	}

	/** La bacchetta magica: nera con le punte bianche (come quella dei prestigiatori). */
	static void wand(Canvas cv) {
		fill(cv, WAND, BLACK, Mat.OTHER);
		for (Face f : new Face[] {Face.TOP, Face.BOTTOM}) {
			cv.face(WAND, f, 0, 0, WAND_TIP, Mat.OTHER);
			cv.face(WAND, f, 0, 6, WAND_TIP, Mat.OTHER);
		}
		for (Face f : new Face[] {Face.RIGHT, Face.LEFT}) {
			cv.face(WAND, f, 0, 0, WAND_TIP, Mat.OTHER);
			cv.face(WAND, f, 6, 0, WAND_TIP, Mat.OTHER);
		}
		cv.face(WAND, Face.FRONT, 0, 0, WAND_TIP, Mat.OTHER);
		cv.face(WAND, Face.BACK, 0, 0, WAND_TIP, Mat.OTHER);
	}

	// ------------------------------------------------------------------ uscite

	static BufferedImage toBase(Canvas cv) {
		BufferedImage img = new BufferedImage(cv.size, cv.size, BufferedImage.TYPE_INT_ARGB);
		for (int i = 0; i < cv.color.length; i++) {
			if (cv.mat[i] != Mat.NONE) {
				img.setRGB(i % cv.size, i / cv.size, cv.color[i]);
			}
		}
		return img;
	}

	/** Solo il pelo, in scala di grigi: il gioco lo colora con la tintura scelta. */
	static BufferedImage toFur(Canvas cv) {
		BufferedImage img = new BufferedImage(cv.size, cv.size, BufferedImage.TYPE_INT_ARGB);
		double ref = luma(FUR);
		for (int i = 0; i < cv.color.length; i++) {
			if (cv.mat[i] == Mat.FUR) {
				int g = (int) Math.min(255, Math.round(236 * luma(cv.color[i]) / ref));
				img.setRGB(i % cv.size, i / cv.size, rgb(g, g, g));
			}
		}
		return img;
	}

	// ------------------------------------------------------------------ uovo 16x16

	/** Uovo bianco con le orecchie lunghe rosa dentro, occhi neri, nasino rosa e papillon. */
	static BufferedImage egg() {
		BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		int[] halfWidth = {2, 3, 4, 4, 5, 5, 5, 5, 5, 4, 3};
		boolean[][] in = new boolean[16][16];
		for (int i = 0; i < halfWidth.length; i++) {
			int y = 5 + i;
			for (int x = 8 - halfWidth[i]; x < 8 + halfWidth[i]; x++) {
				in[y][x] = true;
			}
		}
		// orecchie lunghe
		for (int y = 0; y <= 5; y++) {
			in[y][5] = true;
			in[y][6] = true;
			in[y][9] = true;
			in[y][10] = true;
		}
		int outline = rgb(150, 146, 156);
		for (int y = 0; y < 16; y++) {
			for (int x = 0; x < 16; x++) {
				if (!in[y][x]) {
					continue;
				}
				boolean edge = x == 0 || y == 0 || x == 15 || y == 15 || !in[y - 1][x] || !in[y + 1][x] || !in[y][x - 1] || !in[y][x + 1];
				int c;
				if (edge) {
					c = outline;
				} else {
					double t = ((x - 4) + (y - 6)) / 16.0;
					c = t < 0.15 ? FUR_LIGHT : t < 0.62 ? FUR : FUR_DARK;
				}
				img.setRGB(x, y, c);
			}
		}
		// interno rosa delle orecchie (le orecchie sono larghe 2: bordo + rosa)
		for (int y = 1; y <= 4; y++) {
			img.setRGB(6, y, PINK);
			img.setRGB(9, y, PINK);
		}
		// occhi neri
		img.setRGB(6, 8, EYE);
		img.setRGB(6, 9, EYE);
		img.setRGB(9, 8, EYE);
		img.setRGB(9, 9, EYE);
		// nasino e sorriso
		img.setRGB(7, 10, NOSE);
		img.setRGB(8, 10, NOSE);
		img.setRGB(6, 11, SMILE);
		img.setRGB(9, 11, SMILE);
		img.setRGB(7, 12, SMILE);
		img.setRGB(8, 12, SMILE);
		// papillon
		for (int x : new int[] {5, 6, 9, 10}) {
			img.setRGB(x, 14, BLACK);
		}
		img.setRGB(7, 14, BLACK_DARK);
		img.setRGB(8, 14, BLACK_DARK);
		img.setRGB(5, 13, BLACK);
		img.setRGB(10, 13, BLACK);
		return img;
	}

	// ------------------------------------------------------------------ cappello a cilindro 16x16

	/** Feltro nero con le pieghe morbide (come un cappello un po' stropicciato). */
	static BufferedImage hatSide() {
		BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		Random rnd = new Random(3);
		for (int y = 0; y < 16; y++) {
			for (int x = 0; x < 16; x++) {
				double piega = Math.sin(x * 0.9 + y * 0.25) * 0.5 + Math.sin(x * 0.37 - y * 0.6) * 0.5;
				int c = piega > 0.55 ? BLACK_LIGHT : piega < -0.6 ? BLACK_DARK : BLACK;
				img.setRGB(x, y, jitter(c, rnd, 2));
			}
		}
		return img;
	}

	/** Il nastro rosso di raso, con il riflesso chiaro. */
	static BufferedImage hatBand() {
		BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		Random rnd = new Random(4);
		for (int y = 0; y < 16; y++) {
			for (int x = 0; x < 16; x++) {
				int c = y % 8 == 2 || y % 8 == 3 ? RED_LIGHT : y % 8 == 6 || y % 8 == 7 ? RED_DARK : RED;
				img.setRGB(x, y, jitter(c, rnd, 3));
			}
		}
		return img;
	}

	/** Cima e falda: nero con un bordino appena piu' chiaro. */
	static BufferedImage hatTop() {
		BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		Random rnd = new Random(5);
		for (int y = 0; y < 16; y++) {
			for (int x = 0; x < 16; x++) {
				boolean bordo = x == 0 || y == 0 || x == 15 || y == 15;
				img.setRGB(x, y, jitter(bordo ? BLACK_LIGHT : BLACK, rnd, 2));
			}
		}
		return img;
	}

	/** Dentro il cappello: buio buio, con qualche stellina magica. */
	static BufferedImage hatInside() {
		BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		Random rnd = new Random(6);
		int buio = rgb(14, 8, 22);
		for (int y = 0; y < 16; y++) {
			for (int x = 0; x < 16; x++) {
				img.setRGB(x, y, jitter(buio, rnd, 3));
			}
		}
		int[][] stelle = {{3, 4}, {11, 3}, {7, 8}, {12, 11}, {4, 12}, {9, 14}};
		for (int[] s : stelle) {
			img.setRGB(s[0], s[1], rgb(230, 210, 255));
		}
		img.setRGB(8, 8, rgb(150, 110, 210));
		img.setRGB(6, 8, rgb(150, 110, 210));
		img.setRGB(7, 7, rgb(150, 110, 210));
		img.setRGB(7, 9, rgb(150, 110, 210));
		return img;
	}

	// ------------------------------------------------------------------ utilita'

	static int rgb(int r, int g, int b) {
		return 0xFF000000 | (clamp(r) << 16) | (clamp(g) << 8) | clamp(b);
	}

	static int clamp(int v) {
		return Math.max(0, Math.min(255, v));
	}

	static int mix(int a, int b, double t) {
		int r = (int) Math.round(((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
		int g = (int) Math.round(((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
		int bl = (int) Math.round((a & 255) * (1 - t) + (b & 255) * t);
		return rgb(r, g, bl);
	}

	static int jitter(int c, Random rnd, int amount) {
		int d = rnd.nextInt(amount * 2 + 1) - amount;
		return rgb(((c >> 16) & 255) + d, ((c >> 8) & 255) + d, (c & 255) + d);
	}

	static double luma(int c) {
		return 0.299 * ((c >> 16) & 255) + 0.587 * ((c >> 8) & 255) + 0.114 * (c & 255);
	}

	static void write(BufferedImage img, File file) throws Exception {
		ImageIO.write(img, "png", file);
		System.out.println("scritto " + file);
	}
}
