import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

/**
 * Genera le texture animate del Cubo del Tempo: per ogni tempo una striscia di fotogrammi 16x16 uno sotto l'altro
 * piu' il file .mcmeta che dice a Minecraft quanto dura ogni fotogramma. Genera anche l'icona del mod.
 *
 * Uso: java tools/GenTextureMeteo.java src/main/resources/assets/cubodeltempo [cartella anteprime]
 * (con la cartella anteprime salva anche delle immagini ingrandite per controllare il disegno)
 */
public class GenTextureMeteo {
	static final int N = 16;

	public static void main(String[] args) throws Exception {
		File assets = new File(args[0]);
		File blockDir = new File(assets, "textures/block");
		blockDir.mkdirs();

		List<int[][]> sole = sole();
		List<int[][]> luna = luna();
		List<int[][]> pioggia = pioggia();
		List<int[][]> temporale = temporale();
		List<int[][]> neve = neve();

		write(blockDir, "sole", sole, 16, true);
		write(blockDir, "luna", luna, 12, true);
		write(blockDir, "pioggia", pioggia, 1, false);
		write(blockDir, "temporale", temporale, 2, false);
		write(blockDir, "neve", neve, 3, false);

		// Cubo del Giorno: cornice dorata con dentro un paesaggio, di giorno o di notte
		List<int[][]> giorno = giorno();
		List<int[][]> notte = notte();
		write(blockDir, "giorno", giorno, 16, true);
		write(blockDir, "notte", notte, 12, true);

		// icona del mod: sole, pioggia, temporale e neve in un quadrato 2x2
		BufferedImage icon = new BufferedImage(128, 128, BufferedImage.TYPE_INT_ARGB);
		blit(icon, sole.get(0), 0, 0, 4);
		blit(icon, pioggia.get(0), 64, 0, 4);
		blit(icon, temporale.get(1), 0, 64, 4);
		blit(icon, neve.get(0), 64, 64, 4);
		ImageIO.write(icon, "png", new File(assets, "icon.png"));

		if (args.length > 1) {
			File preview = new File(args[1]);
			preview.mkdirs();
			List<List<int[][]>> all = List.of(sole, luna, pioggia, temporale, neve, giorno, notte);
			int maxFrames = all.stream().mapToInt(List::size).max().orElse(1);
			int scale = 8;
			BufferedImage sheet = new BufferedImage(maxFrames * (N * scale + 4), all.size() * (N * scale + 4), BufferedImage.TYPE_INT_ARGB);
			for (int row = 0; row < all.size(); row++) {
				for (int f = 0; f < all.get(row).size(); f++) {
					blit(sheet, all.get(row).get(f), f * (N * scale + 4), row * (N * scale + 4), scale);
				}
			}
			ImageIO.write(sheet, "png", new File(preview, "anteprima_fotogrammi.png"));
		}
	}

	// ------------------------------------------------------------------ sole

	static List<int[][]> sole() {
		List<int[][]> frames = new ArrayList<>();
		for (int f = 0; f < 2; f++) {
			int[][] p = sky(rgb(64, 146, 232), rgb(140, 202, 248));
			int ray = rgb(255, 196, 36);
			boolean orthLong = f == 0;
			// raggi dritti (su, giu', sinistra, destra): 2x2 o 2x1
			for (int i = 7; i <= 8; i++) {
				set(p, i, 2, ray);
				set(p, i, 13, ray);
				set(p, 2, i, ray);
				set(p, 13, i, ray);
				if (orthLong) {
					set(p, i, 1, ray);
					set(p, i, 14, ray);
					set(p, 1, i, ray);
					set(p, 14, i, ray);
				}
			}
			// raggi in diagonale
			set(p, 3, 3, ray);
			set(p, 12, 3, ray);
			set(p, 3, 12, ray);
			set(p, 12, 12, ray);
			if (!orthLong) {
				set(p, 2, 2, ray);
				set(p, 13, 2, ray);
				set(p, 2, 13, ray);
				set(p, 13, 13, ray);
			}
			// disco del sole 8x8 con riflesso in alto a sinistra e ombra in basso a destra
			String[] disc = {
				"..####..",
				".######.",
				"########",
				"########",
				"########",
				"########",
				".######.",
				"..####..",
			};
			for (int y = 0; y < 8; y++) {
				for (int x = 0; x < 8; x++) {
					if (disc[y].charAt(x) != '#') {
						continue;
					}
					int c = rgb(255, 216, 52);
					if (x + y <= 4) {
						c = rgb(255, 242, 150);
					} else if (x + y >= 11) {
						c = rgb(246, 168, 28);
					}
					set(p, 4 + x, 4 + y, c);
				}
			}
			frame(p);
			frames.add(p);
		}
		return frames;
	}

	// ------------------------------------------------------------------ luna

	static List<int[][]> luna() {
		int[][] stars = {{3, 3}, {12, 2}, {13, 10}, {2, 11}, {10, 13}, {6, 1}, {5, 14}};
		List<int[][]> frames = new ArrayList<>();
		for (int f = 0; f < 4; f++) {
			int[][] p = sky(rgb(12, 18, 50), rgb(36, 48, 102));
			for (int i = 0; i < stars.length; i++) {
				boolean bright = (f + i) % 4 == 0 || (f + i) % 4 == 2 && i % 2 == 0;
				set(p, stars[i][0], stars[i][1], bright ? rgb(255, 255, 228) : rgb(128, 140, 190));
			}
			// la stella grande brilla a croce
			if (f % 2 == 0) {
				int glow = rgb(196, 200, 150);
				set(p, 11, 2, glow);
				set(p, 13, 2, glow);
				set(p, 12, 1, glow);
				set(p, 12, 3, glow);
			}
			// falce di luna: cerchio grande meno cerchio spostato in alto a destra
			for (int y = 1; y <= 14; y++) {
				for (int x = 1; x <= 14; x++) {
					double ax = x + 0.5 - 7.4, ay = y + 0.5 - 8.0;
					double bx = x + 0.5 - 10.0, by = y + 0.5 - 6.0;
					boolean inA = ax * ax + ay * ay <= 4.7 * 4.7;
					boolean inB = bx * bx + by * by <= 4.1 * 4.1;
					if (inA && !inB) {
						boolean edge = bx * bx + by * by <= 5.2 * 5.2;
						set(p, x, y, edge ? rgb(222, 210, 150) : rgb(250, 244, 204));
					}
				}
			}
			// crateri
			set(p, 5, 9, rgb(226, 216, 166));
			set(p, 6, 11, rgb(226, 216, 166));
			frame(p);
			frames.add(p);
		}
		return frames;
	}

	// ------------------------------------------------------------------ pioggia

	static final String[] CLOUD = {
		"......####......",
		"..###.######....",
		".############...",
		"##############..",
		".############...",
	};

	static void cloud(int[][] p, int light, int mid, int dark, int top, int shift) {
		for (int r = 0; r < CLOUD.length; r++) {
			for (int x = 0; x < N; x++) {
				if (CLOUD[r].charAt(x) != '#') {
					continue;
				}
				int px = x + shift;
				int py = top + r;
				boolean below = r == CLOUD.length - 1 || CLOUD[r + 1].charAt(x) != '#';
				boolean above = r == 0 || CLOUD[r - 1].charAt(x) != '#';
				set(p, px, py, below ? dark : above ? light : mid);
			}
		}
	}

	static void drops(int[][] p, int frame, int[] xs, int[] phases, int top, int bottom, int light, int dark) {
		int range = bottom - top + 1;
		for (int i = 0; i < xs.length; i++) {
			int y = top + Math.floorMod(frame + phases[i], range);
			set(p, xs[i], y, light);
			if (y + 1 <= bottom) {
				set(p, xs[i], y + 1, dark);
			}
		}
	}

	static List<int[][]> pioggia() {
		List<int[][]> frames = new ArrayList<>();
		for (int f = 0; f < 8; f++) {
			int[][] p = sky(rgb(92, 108, 128), rgb(150, 162, 178));
			drops(p, f, new int[] {3, 6, 9, 12}, new int[] {0, 5, 2, 7}, 7, 14, rgb(160, 208, 255), rgb(60, 130, 230));
			cloud(p, rgb(250, 251, 253), rgb(226, 231, 237), rgb(182, 191, 204), 2, 1);
			frame(p);
			frames.add(p);
		}
		return frames;
	}

	// ------------------------------------------------------------------ temporale

	static List<int[][]> temporale() {
		String[] bolt = {
			"...##",
			"..##.",
			".##..",
			"#####",
			"..##.",
			".##..",
			".#...",
		};
		List<int[][]> frames = new ArrayList<>();
		for (int f = 0; f < 16; f++) {
			boolean flash = f == 0;
			boolean showBolt = f == 0 || f == 1 || f == 3;
			int[][] p = flash ? sky(rgb(130, 130, 165), rgb(170, 170, 200)) : sky(rgb(36, 38, 56), rgb(68, 72, 96));
			drops(p, f, new int[] {2, 4, 11, 13}, new int[] {0, 4, 6, 2}, 7, 14, rgb(120, 170, 230), rgb(50, 100, 190));
			cloud(p, rgb(130, 132, 150), rgb(100, 102, 120), rgb(66, 68, 84), 2, 1);
			if (showBolt) {
				for (int y = 0; y < bolt.length; y++) {
					for (int x = 0; x < bolt[y].length(); x++) {
						if (bolt[y].charAt(x) == '#') {
							set(p, 6 + x, 7 + y, x + y <= 3 ? rgb(255, 250, 196) : rgb(255, 222, 46));
						}
					}
				}
			}
			frame(p);
			frames.add(p);
		}
		return frames;
	}

	// ------------------------------------------------------------------ neve

	static List<int[][]> neve() {
		int[] bigX = {3, 8, 12};
		int[] bigPhase = {0, 3, 6};
		int[] smallX = {6, 10, 14};
		int[] smallPhase = {5, 1, 3};
		int white = rgb(255, 255, 255);
		int soft = rgb(226, 236, 250);
		List<int[][]> frames = new ArrayList<>();
		for (int f = 0; f < 8; f++) {
			int[][] p = sky(rgb(112, 140, 176), rgb(166, 188, 216));
			// fiocchi piccoli (un puntino che ondeggia)
			for (int i = 0; i < smallX.length; i++) {
				int y = 7 + Math.floorMod(f + smallPhase[i], 7);
				int x = smallX[i] - ((f + i) / 2 % 2);
				set(p, x, y, soft);
			}
			// fiocchi grandi a forma di croce
			for (int i = 0; i < bigX.length; i++) {
				int cy = 7 + Math.floorMod(f + bigPhase[i], 8);
				int cx = bigX[i];
				set(p, cx, cy, white);
				set(p, cx - 1, cy, soft);
				set(p, cx + 1, cy, soft);
				set(p, cx, cy - 1, soft);
				set(p, cx, cy + 1, soft);
			}
			cloud(p, white, rgb(240, 244, 250), rgb(204, 214, 230), 2, 1);
			// neve per terra
			for (int x = 1; x <= 14; x++) {
				set(p, x, 14, x % 3 == 0 ? rgb(222, 232, 246) : white);
			}
			for (int x : new int[] {1, 2, 3, 7, 8, 12, 13, 14}) {
				set(p, x, 13, rgb(240, 245, 252));
			}
			frame(p);
			frames.add(p);
		}
		return frames;
	}

	// ------------------------------------------------------------------ Cubo del Giorno

	/** Altezza delle colline (riga piu' alta dell'erba) per le colonne 1..14: due colline con una valle in mezzo. */
	static final int[] COLLINE = {11, 10, 10, 10, 11, 12, 12, 12, 12, 11, 10, 10, 10, 11};

	static void colline(int[][] p, int cima, int erba, int scura) {
		for (int x = 1; x <= 14; x++) {
			int top = COLLINE[x - 1];
			for (int y = top; y <= 14; y++) {
				int c = y == top ? cima : (x * 3 + y * 2) % 7 == 0 ? scura : erba;
				set(p, x, y, c);
			}
		}
	}

	/** Cornice d'oro: chiara in alto e a sinistra, scura in basso e a destra (diversa dal vetro del Cubo del Tempo). */
	static void corniceOro(int[][] p) {
		int light = rgb(255, 226, 110);
		int dark = rgb(178, 118, 26);
		int mid = rgb(228, 172, 56);
		for (int i = 0; i < N; i++) {
			p[0][i] = light;
			p[i][0] = light;
			p[N - 1][i] = dark;
			p[i][N - 1] = dark;
		}
		p[N - 1][0] = mid;
		p[0][N - 1] = mid;
	}

	static List<int[][]> giorno() {
		String[] disc = {
			".####.",
			"######",
			"######",
			"######",
			"######",
			".####.",
		};
		int ray = rgb(255, 196, 36);
		List<int[][]> frames = new ArrayList<>();
		for (int f = 0; f < 2; f++) {
			int[][] p = sky(rgb(70, 156, 236), rgb(168, 220, 252));
			// raggi: dritti in un fotogramma, in diagonale nell'altro (con l'interpolazione "brillano")
			if (f == 0) {
				for (int i = 7; i <= 8; i++) {
					set(p, i, 1, ray);
					set(p, i, 10, ray);
				}
				for (int i = 5; i <= 6; i++) {
					set(p, 3, i, ray);
					set(p, 12, i, ray);
				}
			} else {
				set(p, 4, 2, ray);
				set(p, 11, 2, ray);
				set(p, 4, 9, ray);
				set(p, 11, 9, ray);
			}
			for (int y = 0; y < disc.length; y++) {
				for (int x = 0; x < disc[y].length(); x++) {
					if (disc[y].charAt(x) != '#') {
						continue;
					}
					int c = rgb(255, 216, 52);
					if (x + y <= 2) {
						c = rgb(255, 244, 160);
					} else if (x + y >= 8) {
						c = rgb(246, 166, 28);
					}
					set(p, 5 + x, 3 + y, c);
				}
			}
			colline(p, rgb(140, 216, 84), rgb(92, 170, 54), rgb(72, 144, 44));
			// due fiorellini sulle colline
			set(p, 2, 9, rgb(255, 92, 92));
			set(p, 13, 9, rgb(255, 232, 80));
			corniceOro(p);
			frames.add(p);
		}
		return frames;
	}

	static List<int[][]> notte() {
		int[][] stars = {{2, 2}, {13, 2}, {3, 8}, {13, 7}, {6, 1}, {11, 1}};
		List<int[][]> frames = new ArrayList<>();
		for (int f = 0; f < 4; f++) {
			int[][] p = sky(rgb(10, 16, 48), rgb(38, 52, 108));
			for (int i = 0; i < stars.length; i++) {
				boolean bright = (f + i) % 4 == 0 || (f + i) % 4 == 2 && i % 2 == 0;
				set(p, stars[i][0], stars[i][1], bright ? rgb(255, 255, 228) : rgb(128, 140, 190));
			}
			// falce di luna in mezzo al cielo
			for (int y = 1; y <= 10; y++) {
				for (int x = 1; x <= 14; x++) {
					double ax = x + 0.5 - 7.6, ay = y + 0.5 - 6.0;
					double bx = x + 0.5 - 9.4, by = y + 0.5 - 4.6;
					boolean inA = ax * ax + ay * ay <= 3.6 * 3.6;
					boolean inB = bx * bx + by * by <= 3.1 * 3.1;
					if (inA && !inB) {
						boolean edge = bx * bx + by * by <= 4.1 * 4.1;
						set(p, x, y, edge ? rgb(222, 210, 150) : rgb(250, 244, 204));
					}
				}
			}
			colline(p, rgb(48, 88, 70), rgb(28, 58, 50), rgb(22, 46, 42));
			// una lucciola sulla collina che si accende e si spegne
			if (f % 2 == 0) {
				set(p, 11, 9, rgb(220, 255, 120));
			}
			corniceOro(p);
			frames.add(p);
		}
		return frames;
	}

	// ------------------------------------------------------------------ utilita'

	/** Cielo con sfumatura dall'alto verso il basso. */
	static int[][] sky(int top, int bottom) {
		int[][] p = new int[N][N];
		for (int y = 0; y < N; y++) {
			double t = Math.max(0, Math.min(1, (y - 1) / 13.0));
			int c = lerp(top, bottom, t);
			for (int x = 0; x < N; x++) {
				p[y][x] = c;
			}
		}
		return p;
	}

	/** Cornice di vetro: chiara in alto e a sinistra, scura in basso e a destra. */
	static void frame(int[][] p) {
		int light = rgb(232, 238, 245);
		int dark = rgb(98, 112, 130);
		int mid = rgb(168, 178, 192);
		for (int i = 0; i < N; i++) {
			p[0][i] = light;
			p[i][0] = light;
			p[N - 1][i] = dark;
			p[i][N - 1] = dark;
		}
		p[N - 1][0] = mid;
		p[0][N - 1] = mid;
	}

	static void set(int[][] p, int x, int y, int c) {
		if (x >= 1 && x <= N - 2 && y >= 1 && y <= N - 2) {
			p[y][x] = c;
		}
	}

	static void write(File dir, String name, List<int[][]> frames, int frametime, boolean interpolate) throws Exception {
		BufferedImage img = new BufferedImage(N, N * frames.size(), BufferedImage.TYPE_INT_ARGB);
		for (int f = 0; f < frames.size(); f++) {
			blit(img, frames.get(f), 0, f * N, 1);
		}
		ImageIO.write(img, "png", new File(dir, name + ".png"));
		String meta = "{\n  \"animation\": {\n    \"frametime\": " + frametime + ",\n    \"interpolate\": " + interpolate + "\n  }\n}\n";
		Files.writeString(new File(dir, name + ".png.mcmeta").toPath(), meta, StandardCharsets.UTF_8);
	}

	static void blit(BufferedImage dst, int[][] p, int ox, int oy, int scale) {
		for (int y = 0; y < N * scale; y++) {
			for (int x = 0; x < N * scale; x++) {
				dst.setRGB(ox + x, oy + y, p[y / scale][x / scale]);
			}
		}
	}

	static int lerp(int a, int b, double t) {
		int r = (int) Math.round(((a >> 16) & 0xFF) * (1 - t) + ((b >> 16) & 0xFF) * t);
		int g = (int) Math.round(((a >> 8) & 0xFF) * (1 - t) + ((b >> 8) & 0xFF) * t);
		int bl = (int) Math.round((a & 0xFF) * (1 - t) + (b & 0xFF) * t);
		return rgb(r, g, bl);
	}

	static int rgb(int r, int g, int b) {
		return 0xFF000000 | (r << 16) | (g << 8) | b;
	}
}
