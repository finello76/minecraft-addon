import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Random;

/**
 * Genera le texture di Gattodoro, il gatto amico che cammina in piedi:
 * il modello 64x64 (3 espressioni + strato del pelo da colorare + strato luminoso degli occhi) e l'uovo generatore 16x16.
 *
 * Uso: java tools/GenRotellino.java src/main/resources/assets/superpistoni/textures
 *
 * Le coordinate dei cubi (Box) devono restare uguali a quelle di RotellinoModel.createBodyLayer().
 */
public class GenRotellino {
	// ------------------------------------------------------------------ colori
	/** Pelo arancione da gatto rosso tigrato (si colora con le tinture). */
	static final int SHELL = rgb(240, 156, 52);
	static final int SHELL_LIGHT = rgb(255, 192, 104);
	static final int SHELL_DARK = rgb(204, 122, 30);
	static final int STRIPE = rgb(184, 92, 20);
	static final int IRIS = rgb(126, 214, 72);
	static final int IRIS_DARK = rgb(78, 160, 44);
	static final int PUPIL = rgb(24, 22, 20);
	static final int EYE_SHINE = rgb(240, 255, 230);
	static final int NOSE = rgb(240, 122, 146);
	static final int MOUTH = rgb(92, 46, 30);
	static final int TONGUE = rgb(255, 120, 130);
	/** Baffi neri, cosi' si vedono bene anche sul muso bianco. */
	static final int WHISKER = rgb(34, 28, 26);
	static final int WHITE = rgb(252, 248, 240);
	static final int WHITE_SHADE = rgb(232, 224, 212);
	static final int PAD = rgb(232, 140, 150);
	static final int GRAPHITE = rgb(62, 68, 82);
	static final int GRAPHITE_DARK = rgb(40, 44, 56);
	static final int LEATHER = rgb(140, 92, 54);
	static final int LEATHER_LIGHT = rgb(170, 116, 72);
	static final int LEATHER_DARK = rgb(104, 66, 37);
	static final int BRASS = rgb(228, 186, 76);
	static final int BRASS_LIGHT = rgb(255, 232, 150);
	static final int BRASS_DARK = rgb(176, 136, 40);

	enum Mat { NONE, SHELL, OTHER, GLOW, GLOW_DIM }

	enum Face { TOP, BOTTOM, RIGHT, FRONT, LEFT, BACK }

	enum Expr {
		NORMAL("rotellino", "rotellino_glow"),
		BLINK("rotellino_blink", "rotellino_glow_blink"),
		TALK("rotellino_talk", "rotellino_glow_talk");

		final String base;
		final String glow;

		Expr(String base, String glow) {
			this.base = base;
			this.glow = glow;
		}
	}

	/** Un cubo del modello con la sua posizione nella texture (layout standard di Minecraft). */
	record Box(int u, int v, int w, int h, int d) {
		/** x, y, larghezza, altezza della faccia nella texture. */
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

	// Testa "arrotondata": tre cubi incrociati che smussano gli spigoli di 1 pixel.
	static final Box HEAD_WIDE = new Box(0, 0, 12, 8, 8);
	static final Box HEAD_TALL = new Box(0, 16, 10, 10, 8);
	static final Box HEAD_DEEP = new Box(0, 34, 10, 8, 10);
	// Corpo con gli spigoli verticali smussati.
	static final Box BODY_WIDE = new Box(40, 0, 8, 7, 4);
	static final Box BODY_DEEP = new Box(40, 11, 6, 7, 6);
	static final Box ARM = new Box(40, 24, 2, 5, 2);
	static final Box LEG = new Box(48, 24, 3, 3, 3);
	// Coda in due pezzi e baffi (piani sottili davanti alle guance).
	static final Box TAIL_BASE = new Box(40, 31, 2, 2, 5);
	static final Box TAIL_TIP = new Box(52, 56, 2, 2, 4);
	static final Box WHISKER_BOX = new Box(54, 31, 5, 1, 0);
	static final Box PACK = new Box(40, 39, 6, 6, 3);
	static final Box POCKET = new Box(40, 48, 4, 3, 1);
	// Orecchie da gatto sopra la testa: base 4x2 + punta 2x1 (quella sinistra usa la stessa texture specchiata).
	static final Box CAT_EAR = new Box(0, 52, 4, 2, 1);
	static final Box CAT_TIP = new Box(10, 52, 2, 1, 1);
	static final int INNER_EAR = rgb(255, 150, 172);
	static final int INNER_EAR_DARK = rgb(226, 112, 140);
	// Cappello a elica (compare solo quando anche il suo amico lo indossa): berretto, perno ed elica piatta.
	static final Box HAT_CAP = new Box(16, 52, 10, 2, 8);
	static final Box HAT_STEM = new Box(52, 52, 1, 3, 1);
	static final Box HAT_BLADE = new Box(0, 62, 12, 0, 2);
	static final int[] SPICCHI = {rgb(222, 52, 52), rgb(250, 200, 40), rgb(48, 110, 222), rgb(58, 172, 72)};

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

		void set(int x, int y, int c, Mat m) {
			color[y * size + x] = c;
			mat[y * size + x] = m;
		}

		void face(Box b, Face f, int fx, int fy, int c, Mat m) {
			int[] r = b.rect(f);
			if (fx < 0 || fy < 0 || fx >= r[2] || fy >= r[3]) {
				throw new IllegalArgumentException(f + " " + fx + "," + fy + " fuori da " + r[2] + "x" + r[3]);
			}
			set(r[0] + fx, r[1] + fy, c, m);
		}

		/** Una striscia del mantello tigrato (fa parte del pelo, quindi si colora anche lei). */
		void stripe(Box b, Face f, int fx, int fy) {
			face(b, f, fx, fy, STRIPE, Mat.SHELL);
		}
	}

	public static void main(String[] args) throws Exception {
		File out = new File(args[0]);
		File entityDir = new File(out, "entity/rotellino");
		File itemDir = new File(out, "item");
		entityDir.mkdirs();
		itemDir.mkdirs();

		for (Expr e : Expr.values()) {
			Canvas cv = paint(e);
			write(toBase(cv), new File(entityDir, e.base + ".png"));
			write(toGlow(cv), new File(entityDir, e.glow + ".png"));
			if (e == Expr.NORMAL) {
				write(toShell(cv), new File(entityDir, "rotellino_shell.png"));
			}
		}
		write(egg(), new File(itemDir, "uovo_rotellino.png"));
	}

	// ------------------------------------------------------------------ modello

	static Canvas paint(Expr expr) {
		Canvas cv = new Canvas(64);
		Random rnd = new Random(42);

		for (Box b : new Box[] {HEAD_WIDE, HEAD_TALL, HEAD_DEEP, BODY_WIDE, BODY_DEEP}) {
			shaded(cv, b, SHELL, SHELL_LIGHT, SHELL_DARK, Mat.SHELL, rnd);
		}

		face(cv, expr);
		catEars(cv, rnd);
		headStripes(cv);
		body(cv);
		limbs(cv, rnd);
		tail(cv, rnd);
		whiskers(cv);
		backpack(cv, rnd);
		hat(cv);
		return cv;
	}

	/** Riempie tutte le facce di un cubo con un colore "a cuscino": spigolo alto chiaro, basso scuro, lati un po' scuri. */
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
					cv.face(b, f, x, y, jitter(c, rnd, 4), m);
				}
			}
		}
	}

	/** Il musetto da gatto sul davanti della testa (10x8 pixel): occhi verdi a fessura, nasino rosa, bocca a "ω". */
	static void face(Canvas cv, Expr expr) {
		Box b = HEAD_DEEP;
		// la "M" del gatto tigrato sulla fronte
		for (int[] p : new int[][] {{2, 0}, {4, 0}, {5, 0}, {7, 0}, {3, 1}, {6, 1}}) {
			cv.stripe(b, Face.FRONT, p[0], p[1]);
		}
		// muso, guance e mento bianchi (gatto tigrato e bianco): restano bianchi anche con le tinture
		for (int y = 4; y <= 7; y++) {
			for (int x = 0; x < 10; x++) {
				boolean muso = y == 4 ? x == 4 || x == 5 : y == 7 ? x >= 1 && x <= 8 : x >= 1 && x <= 8;
				if (muso) {
					cv.face(b, Face.FRONT, x, y, y == 7 ? WHITE_SHADE : WHITE, Mat.OTHER);
				}
			}
		}
		for (int x = 2; x <= 7; x++) {
			cv.face(HEAD_TALL, Face.FRONT, x, 9, WHITE_SHADE, Mat.OTHER);
		}
		// guance tigrate ai lati del muso
		cv.stripe(b, Face.FRONT, 0, 5);
		cv.stripe(b, Face.FRONT, 9, 5);

		for (int ox : new int[] {1, 6}) {
			if (expr == Expr.BLINK) {
				// occhi chiusi e felici: ^ ^
				cv.face(b, Face.FRONT, ox, 4, MOUTH, Mat.OTHER);
				cv.face(b, Face.FRONT, ox + 1, 3, MOUTH, Mat.OTHER);
				cv.face(b, Face.FRONT, ox + 2, 4, MOUTH, Mat.OTHER);
			} else {
				cv.face(b, Face.FRONT, ox, 2, EYE_SHINE, Mat.GLOW);
				cv.face(b, Face.FRONT, ox + 1, 2, IRIS, Mat.GLOW_DIM);
				cv.face(b, Face.FRONT, ox + 2, 2, IRIS, Mat.GLOW_DIM);
				cv.face(b, Face.FRONT, ox, 3, IRIS, Mat.GLOW_DIM);
				cv.face(b, Face.FRONT, ox + 1, 3, PUPIL, Mat.OTHER);
				cv.face(b, Face.FRONT, ox + 2, 3, IRIS, Mat.GLOW_DIM);
				cv.face(b, Face.FRONT, ox, 4, IRIS_DARK, Mat.GLOW_DIM);
				cv.face(b, Face.FRONT, ox + 1, 4, PUPIL, Mat.OTHER);
				cv.face(b, Face.FRONT, ox + 2, 4, IRIS_DARK, Mat.GLOW_DIM);
			}
		}

		// nasino
		cv.face(b, Face.FRONT, 4, 5, NOSE, Mat.OTHER);
		cv.face(b, Face.FRONT, 5, 5, NOSE, Mat.OTHER);
		// bocca: "ω" chiusa, oppure aperta quando parla
		cv.face(b, Face.FRONT, 3, 6, MOUTH, Mat.OTHER);
		cv.face(b, Face.FRONT, 6, 6, MOUTH, Mat.OTHER);
		if (expr == Expr.TALK) {
			cv.face(b, Face.FRONT, 4, 6, MOUTH, Mat.OTHER);
			cv.face(b, Face.FRONT, 5, 6, MOUTH, Mat.OTHER);
			cv.face(b, Face.FRONT, 4, 7, TONGUE, Mat.OTHER);
			cv.face(b, Face.FRONT, 5, 7, TONGUE, Mat.OTHER);
		} else {
			cv.face(b, Face.FRONT, 4, 7, MOUTH, Mat.OTHER);
			cv.face(b, Face.FRONT, 5, 7, MOUTH, Mat.OTHER);
		}
	}

	/** Strisce del mantello tigrato su testa e nuca. */
	static void headStripes(Canvas cv) {
		// sopra la testa (riga 0 = dietro, riga 7 = davanti)
		for (int y = 1; y <= 6; y++) {
			cv.stripe(HEAD_TALL, Face.TOP, 2, y);
			cv.stripe(HEAD_TALL, Face.TOP, 7, y);
		}
		for (int y = 0; y <= 3; y++) {
			cv.stripe(HEAD_TALL, Face.TOP, 4, y);
			cv.stripe(HEAD_TALL, Face.TOP, 5, y);
		}
		// lati della testa: strisce orizzontali sulla meta' di dietro
		for (int y : new int[] {2, 4, 6}) {
			for (int x = 0; x <= 3; x++) {
				cv.stripe(HEAD_WIDE, Face.RIGHT, x, y);
				cv.stripe(HEAD_WIDE, Face.LEFT, 7 - x, y);
			}
		}
		// nuca: strisce verticali
		for (int y = 1; y <= 6; y++) {
			cv.stripe(HEAD_DEEP, Face.BACK, 2, y);
			cv.stripe(HEAD_DEEP, Face.BACK, 5, y);
			cv.stripe(HEAD_DEEP, Face.BACK, 7, y);
		}
	}

	static void body(Canvas cv) {
		// fianchi tigrati
		for (int y : new int[] {1, 3, 5}) {
			for (int x = 0; x < 4; x++) {
				cv.stripe(BODY_WIDE, Face.RIGHT, x, y);
				cv.stripe(BODY_WIDE, Face.LEFT, x, y);
			}
		}
		for (int y : new int[] {2, 4}) {
			cv.stripe(BODY_DEEP, Face.FRONT, 0, y);
			cv.stripe(BODY_DEEP, Face.FRONT, 5, y);
		}
		// bretelle dello zainetto, davanti e sopra le spalle
		for (int y = 0; y <= 6; y++) {
			cv.face(BODY_DEEP, Face.FRONT, 1, y, y == 0 ? LEATHER_LIGHT : LEATHER, Mat.OTHER);
			cv.face(BODY_DEEP, Face.FRONT, 4, y, y == 0 ? LEATHER_LIGHT : LEATHER, Mat.OTHER);
		}
		for (int x : new int[] {1, 4}) {
			for (int y = 0; y < 6; y++) {
				cv.face(BODY_DEEP, Face.TOP, x, y, LEATHER, Mat.OTHER);
			}
		}
	}

	/** Zampe da gatto: pelo tigrato e zampette piu' chiare con le dita (tutto pelo, quindi si colora). */
	static void limbs(Canvas cv, Random rnd) {
		for (Face f : Face.values()) {
			int[] r = ARM.rect(f);
			for (int y = 0; y < r[3]; y++) {
				for (int x = 0; x < r[2]; x++) {
					int c;
					if (f == Face.TOP) {
						c = SHELL_LIGHT;
					} else if (f == Face.BOTTOM || y == 4) {
						c = SHELL_LIGHT;
					} else if (y == 1 || y == 3) {
						c = STRIPE;
					} else {
						c = y == 0 ? SHELL_LIGHT : SHELL;
					}
					cv.face(ARM, f, x, y, jitter(c, rnd, 3), Mat.SHELL);
				}
			}
		}
		for (Face f : Face.values()) {
			int[] r = LEG.rect(f);
			for (int y = 0; y < r[3]; y++) {
				for (int x = 0; x < r[2]; x++) {
					int c;
					Mat m = Mat.SHELL;
					if (f == Face.BOTTOM) {
						boolean cuscinetto = x == 1 && y == 1;
						c = cuscinetto ? PAD : SHELL_DARK;
						m = cuscinetto ? Mat.OTHER : Mat.SHELL;
					} else if (f == Face.TOP) {
						c = SHELL;
					} else if (y == 2) {
						c = f == Face.FRONT && x == 1 ? SHELL_DARK : SHELL_LIGHT;
					} else {
						c = y == 0 ? STRIPE : SHELL;
					}
					cv.face(LEG, f, x, y, jitter(c, rnd, 3), m);
				}
			}
		}
	}

	/** La coda tigrata: anelli scuri e la punta scura. */
	static void tail(Canvas cv, Random rnd) {
		shaded(cv, TAIL_BASE, SHELL, SHELL_LIGHT, SHELL_DARK, Mat.SHELL, rnd);
		shaded(cv, TAIL_TIP, SHELL, SHELL_LIGHT, SHELL_DARK, Mat.SHELL, rnd);
		for (Box b : new Box[] {TAIL_BASE, TAIL_TIP}) {
			int lunghezza = b.d();
			for (int i = 1; i < lunghezza; i += 2) {
				for (int k = 0; k < 2; k++) {
					// sui lati la lunghezza va in orizzontale (RIGHT: da dietro a davanti), sopra/sotto in verticale
					cv.stripe(b, Face.RIGHT, i, k);
					cv.stripe(b, Face.LEFT, lunghezza - 1 - i, k);
					cv.stripe(b, Face.TOP, k, i);
					cv.stripe(b, Face.BOTTOM, k, i);
				}
			}
		}
		for (int y = 0; y < 2; y++) {
			for (int x = 0; x < 2; x++) {
				cv.stripe(TAIL_TIP, Face.BACK, x, y);
			}
		}
	}

	static void whiskers(Canvas cv) {
		for (Face f : new Face[] {Face.FRONT, Face.BACK}) {
			for (int x = 0; x < 5; x++) {
				cv.face(WHISKER_BOX, f, x, 0, WHISKER, Mat.OTHER);
			}
		}
	}

	/** Il berretto a spicchi con l'elica, uguale a quello del giocatore (non si colora con le tinture). */
	static void hat(Canvas cv) {
		for (Face f : Face.values()) {
			int[] r = HAT_CAP.rect(f);
			for (int y = 0; y < r[3]; y++) {
				for (int x = 0; x < r[2]; x++) {
					int c;
					if (f == Face.TOP) {
						double a = Math.atan2(y - (r[3] - 1) / 2.0, x - (r[2] - 1) / 2.0) + Math.PI;
						c = SPICCHI[(int) (a / (Math.PI / 2)) % 4];
					} else if (f == Face.BOTTOM) {
						c = GRAPHITE_DARK;
					} else {
						c = SPICCHI[x * 4 / r[2]];
						if (y == r[3] - 1) {
							c = mix(c, rgb(0, 0, 0), 0.25);
						}
					}
					cv.face(HAT_CAP, f, x, y, c, Mat.OTHER);
				}
			}
		}
		for (Face f : Face.values()) {
			int[] r = HAT_STEM.rect(f);
			for (int y = 0; y < r[3]; y++) {
				for (int x = 0; x < r[2]; x++) {
					cv.face(HAT_STEM, f, x, y, BRASS, Mat.OTHER);
				}
			}
		}
		for (Face f : new Face[] {Face.TOP, Face.BOTTOM}) {
			for (int y = 0; y < 2; y++) {
				for (int x = 0; x < 12; x++) {
					int c = x < 5 ? SPICCHI[0] : x > 6 ? SPICCHI[1] : SPICCHI[2];
					cv.face(HAT_BLADE, f, x, y, y == 1 ? mix(c, rgb(0, 0, 0), 0.15) : c, Mat.OTHER);
				}
			}
		}
	}

	/** Orecchie da gatto: pelo (si colora con le tinture) e interno rosa sul davanti. */
	static void catEars(Canvas cv, Random rnd) {
		shaded(cv, CAT_EAR, SHELL, SHELL_LIGHT, SHELL_DARK, Mat.SHELL, rnd);
		shaded(cv, CAT_TIP, SHELL_LIGHT, SHELL_LIGHT, SHELL, Mat.SHELL, rnd);
		for (int x = 1; x <= 2; x++) {
			cv.face(CAT_EAR, Face.FRONT, x, 0, INNER_EAR, Mat.OTHER);
			cv.face(CAT_EAR, Face.FRONT, x, 1, INNER_EAR_DARK, Mat.OTHER);
		}
	}

	static void backpack(Canvas cv, Random rnd) {
		shaded(cv, PACK, LEATHER, LEATHER_LIGHT, LEATHER_DARK, Mat.OTHER, rnd);
		// lato esterno (BACK): patta scura con fibbia d'ottone
		for (int y = 0; y <= 2; y++) {
			for (int x = 0; x < 6; x++) {
				cv.face(PACK, Face.BACK, x, y, jitter(y == 0 ? LEATHER : LEATHER_DARK, rnd, 3), Mat.OTHER);
			}
		}
		cv.face(PACK, Face.BACK, 2, 2, BRASS_LIGHT, Mat.OTHER);
		cv.face(PACK, Face.BACK, 3, 2, BRASS, Mat.OTHER);
		// taschino
		shaded(cv, POCKET, LEATHER_LIGHT, LEATHER_LIGHT, LEATHER, Mat.OTHER, rnd);
		for (int x = 0; x < 4; x++) {
			cv.face(POCKET, Face.BACK, x, 0, LEATHER_DARK, Mat.OTHER);
		}
		cv.face(POCKET, Face.BACK, 1, 1, BRASS, Mat.OTHER);
		cv.face(POCKET, Face.BACK, 2, 1, BRASS_DARK, Mat.OTHER);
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

	/** Solo il pelo, in scala di grigi: il gioco lo colora con la tintura scelta (le strisce restano piu' scure). */
	static BufferedImage toShell(Canvas cv) {
		BufferedImage img = new BufferedImage(cv.size, cv.size, BufferedImage.TYPE_INT_ARGB);
		double ref = luma(SHELL);
		for (int i = 0; i < cv.color.length; i++) {
			if (cv.mat[i] == Mat.SHELL) {
				int g = (int) Math.min(255, Math.round(232 * luma(cv.color[i]) / ref));
				img.setRGB(i % cv.size, i / cv.size, rgb(g, g, g));
			}
		}
		return img;
	}

	/** Solo gli occhi, che di notte brillano come quelli dei gatti. */
	static BufferedImage toGlow(Canvas cv) {
		BufferedImage img = new BufferedImage(cv.size, cv.size, BufferedImage.TYPE_INT_ARGB);
		for (int i = 0; i < cv.color.length; i++) {
			double k = cv.mat[i] == Mat.GLOW ? 0.8 : cv.mat[i] == Mat.GLOW_DIM ? 0.45 : 0;
			if (k > 0) {
				img.setRGB(i % cv.size, i / cv.size, scale(cv.color[i], k));
			}
		}
		return img;
	}

	// ------------------------------------------------------------------ uovo 16x16

	/** Uovo arancione tigrato con le orecchie da gatto e il musetto. */
	static BufferedImage egg() {
		BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		// larghezza dell'uovo riga per riga (righe 4..15), centrato tra le colonne 7 e 8
		int[] halfWidth = {2, 3, 4, 4, 5, 5, 5, 5, 5, 5, 4, 3};
		boolean[][] in = new boolean[16][16];
		for (int i = 0; i < halfWidth.length; i++) {
			int y = 4 + i;
			for (int x = 8 - halfWidth[i]; x < 8 + halfWidth[i]; x++) {
				in[y][x] = true;
			}
		}
		// orecchie a punta
		for (int[] p : new int[][] {{4, 3}, {5, 3}, {4, 2}, {10, 3}, {11, 3}, {11, 2}, {5, 4}, {10, 4}}) {
			in[p[1]][p[0]] = true;
		}
		int outline = rgb(120, 62, 12);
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
					double t = ((x - 4) + (y - 5)) / 16.0;
					c = t < 0.15 ? SHELL_LIGHT : t < 0.62 ? SHELL : SHELL_DARK;
				}
				img.setRGB(x, y, c);
			}
		}
		// interno rosa delle orecchie
		img.setRGB(5, 4, INNER_EAR);
		img.setRGB(10, 4, INNER_EAR);
		// strisce sulla fronte e sui fianchi
		for (int[] p : new int[][] {{6, 6}, {7, 5}, {8, 5}, {9, 6}, {4, 11}, {11, 11}, {4, 13}, {11, 13}, {6, 14}, {9, 14}}) {
			img.setRGB(p[0], p[1], STRIPE);
		}
		// occhi verdi a fessura
		for (int ox : new int[] {5, 9}) {
			img.setRGB(ox, 8, IRIS);
			img.setRGB(ox + 1, 8, IRIS);
			img.setRGB(ox, 9, IRIS_DARK);
			img.setRGB(ox + 1, 9, PUPIL);
		}
		img.setRGB(5, 8, EYE_SHINE);
		img.setRGB(9, 8, EYE_SHINE);
		// muso bianco
		for (int y = 10; y <= 12; y++) {
			for (int x = 5; x <= 10; x++) {
				img.setRGB(x, y, y == 12 ? WHITE_SHADE : WHITE);
			}
		}
		// nasino e bocca
		img.setRGB(7, 10, NOSE);
		img.setRGB(8, 10, NOSE);
		img.setRGB(6, 11, MOUTH);
		img.setRGB(9, 11, MOUTH);
		img.setRGB(7, 12, MOUTH);
		img.setRGB(8, 12, MOUTH);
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

	static int scale(int c, double k) {
		return rgb((int) (((c >> 16) & 255) * k), (int) (((c >> 8) & 255) * k), (int) ((c & 255) * k));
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
