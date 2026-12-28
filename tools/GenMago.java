import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.function.IntBinaryOperator;
import javax.imageio.ImageIO;

/**
 * Tutto quello che si vede del mago: texture del cappello con la barba e del vestito (per i modelli CappelloMagoModel e
 * VestitoMagoModel), icone, e il modello 3D del bastone magico con la sfera azzurra che brilla. Anche le ricette.
 *
 * Uso (dalla cartella principale del progetto):
 *   java tools/GenMago.java
 */
public class GenMago {
	static final Random R = new Random(1892);
	static final int[] GRIGIO = { 146, 138, 137 };
	static final int[] LEGNO = { 122, 82, 44 };
	static final Path ASSETS = Path.of("src/main/resources/assets/superpistoni");
	static final Path DATA = Path.of("src/main/resources/data/superpistoni");

	public static void main(String[] args) throws Exception {
		cappello();
		vestito();
		legnoESfera();
		bastone();
		icone();
		ricette();
		System.out.println("Mago scritto.");
	}

	// ---- texture addosso (128x128, un pixel del modello = un pixel) ----

	static void cappello() throws Exception {
		BufferedImage img = nuova(128, 128);
		riempi(img, 0, 0, 128, 64, (x, y) -> stoffa(GRIGIO, x, y));
		riempi(img, 0, 64, 128, 96, (x, y) -> tinta(new int[] { 66, 62, 74 }, 5));
		riempi(img, 0, 96, 128, 128, GenMago::pelo);
		salva(img, "textures/entity/mago/cappello_mago.png");
	}

	static void vestito() throws Exception {
		BufferedImage img = nuova(128, 128);
		riempi(img, 0, 0, 128, 48, (x, y) -> stoffa(new int[] { 137, 129, 129 }, x, y));
		// la tunica: quasi nera in alto, piu' chiara verso il fondo
		riempi(img, 0, 48, 128, 96, (x, y) -> {
			double t = Math.min(1.0, (y - 48) / 17.0);
			int[] c = { (int) (46 + 34 * t), (int) (45 + 31 * t), (int) (58 + 24 * t) };
			return tinta(c, 3 + (x % 4 == 0 ? 3 : 0));
		});
		riempi(img, 0, 96, 128, 128, (x, y) -> tinta(new int[] { 30, 28, 34 }, 3));
		salva(img, "textures/entity/mago/vestito_mago.png");
	}

	/** Lana pesante: pieghe verticali appena accennate. */
	static int stoffa(int[] c, int x, int y) {
		int piega = x % 5 == 0 ? -9 : x % 5 == 2 ? 6 : 0;
		return tinta(new int[] { c[0] + piega, c[1] + piega, c[2] + piega }, 4);
	}

	/** Peli bianchi: ciocche verticali piu' chiare e piu' grigie. */
	static int pelo(int x, int y) {
		int[] ciocca = { 0, -14, -3, -24, -6, -10, 0, -18 };
		int d = ciocca[(x + (y / 7) * 3) % 8];
		return tinta(new int[] { 246 + d, 246 + d, 248 + d }, 3);
	}

	// ---- bastone ----

	static void legnoESfera() throws Exception {
		BufferedImage legno = nuova(16, 16);
		riempi(legno, 0, 0, 16, 16, (x, y) -> {
			int vena = new int[] { 0, -16, 6, 12, -6, -22, 4, 10 }[(x + (y > 9 ? 1 : 0)) % 8];
			return tinta(new int[] { LEGNO[0] + vena, LEGNO[1] + vena, LEGNO[2] + vena / 2 }, 5);
		});
		salva(legno, "textures/item/bastone_magico_legno.png");

		BufferedImage scuro = nuova(16, 16);
		riempi(scuro, 0, 0, 16, 16, (x, y) -> tinta(new int[] { 84, 53, 27 }, 6));
		salva(scuro, "textures/item/bastone_magico_anello.png");

		// la sfera: azzurro piu' chiaro in alto a sinistra, con il riflesso bianco
		BufferedImage sfera = nuova(16, 16);
		riempi(sfera, 0, 0, 16, 16, (x, y) -> {
			double lontano = Math.hypot(x - 5, y - 4) / 14.0;
			int[] c = { (int) (120 - 96 * lontano), (int) (214 - 96 * lontano), (int) (255 - 40 * lontano) };
			if (Math.hypot(x - 4.5, y - 3.5) < 2.2 || x == 9 && y == 4) {
				c = new int[] { 232, 248, 255 };
			} else if ((x * 5 + y * 3) % 11 == 0) {
				c = new int[] { c[0] + 24, c[1] + 20, c[2] };
			}
			return tinta(c, 4);
		});
		salva(sfera, "textures/item/bastone_magico_sfera.png");
	}

	/** Altezza del centro della sfera nel modello (il raggio e' 3.8). */
	static final double SFERA_Y = 23.8;
	static final List<String> ELEMENTI = new ArrayList<>();

	static void bastone() throws Exception {
		// il manico (il centro e' x = z = 8), un po' piu' grosso in fondo come nel disegno
		pezzo("l", 6.9, -16, 6.9, 9.1, -14, 9.1);
		pezzo("l", 6.6, -14, 6.6, 9.4, -10, 9.4);
		pezzo("l", 6.9, -10, 6.9, 9.1, -4, 9.1);
		pezzo("l", 7.1, -4, 7.1, 8.9, 12, 8.9);
		// i due anelli
		pezzo("a", 6.5, 9.5, 6.5, 9.5, 10.7, 9.5);
		pezzo("a", 6.4, 12, 6.4, 9.6, 13.4, 9.6);
		// il collo che si allarga
		pezzo("l", 6.7, 13.4, 6.7, 9.3, 16, 9.3);
		pezzo("l", 6, 16, 6.2, 10, 18, 9.8);
		pezzo("l", 4.8, 18, 5.6, 11.2, 19.6, 10.4);
		// il ramo sinistro, corto, e il destro, lungo, che abbracciano la sfera
		pezzo("l", 3.2, 19, 6.4, 5.2, 21.6, 9.6);
		pezzo("l", 2.4, 21, 6.6, 4, 24.4, 9.4);
		pezzo("l", 2.8, 24.4, 7, 3.9, 26.2, 9);
		pezzo("l", 3.3, 26.2, 7.5, 4.1, 27.4, 8.5);
		pezzo("l", 10.8, 19, 6.2, 12.8, 21.6, 9.8);
		pezzo("l", 12, 21, 6.4, 13.8, 25, 9.6);
		pezzo("l", 12.2, 25, 6.8, 13.5, 27.6, 9.2);
		pezzo("l", 11.7, 27.6, 7.2, 12.8, 29.4, 8.8);
		pezzo("l", 11.1, 29.4, 7.5, 11.9, 30.6, 8.5);
		// la piega del legno che passa davanti e dietro
		pezzoStorto("l", 4.2, 18.4, 4.6, 11.6, 20.2, 6, -22.5);
		pezzoStorto("l", 4.4, 18.4, 10, 11.8, 20.2, 11.4, 22.5);
		// la sfera, fatta di scatole incrociate
		for (double[] m : new double[][] { { 3.8, 1.9, 1.9 }, { 1.9, 3.8, 1.9 }, { 1.9, 1.9, 3.8 }, { 3.2, 3.2, 1.9 }, { 3.2, 1.9, 3.2 }, { 1.9, 3.2, 3.2 }, { 2.8, 2.8, 2.8 } }) {
			pezzo("s", 8 - m[0], SFERA_Y - m[1], 8 - m[2], 8 + m[0], SFERA_Y + m[1], 8 + m[2]);
		}

		String display = """
			  "display": {
			    "thirdperson_righthand": {"rotation": [72, 0, 0], "translation": [0, 0.5, 2.5], "scale": [0.72, 0.72, 0.72]},
			    "thirdperson_lefthand": {"rotation": [72, 0, 0], "translation": [0, 0.5, 2.5], "scale": [0.72, 0.72, 0.72]},
			    "firstperson_righthand": {"rotation": [0, 8, 6], "translation": [1.5, 1.5, 0], "scale": [0.36, 0.36, 0.36]},
			    "firstperson_lefthand": {"rotation": [0, 8, 6], "translation": [1.5, 1.5, 0], "scale": [0.36, 0.36, 0.36]},
			    "ground": {"rotation": [0, 0, 0], "translation": [0, 4, 0], "scale": [0.4, 0.4, 0.4]},
			    "gui": {"rotation": [0, 0, -45], "translation": [0, 0, 0], "scale": [0.42, 0.42, 0.42]},
			    "fixed": {"rotation": [0, 180, -45], "translation": [0, 0, 0], "scale": [0.55, 0.55, 0.55]}
			  },
			""";
		scrivi(ASSETS.resolve("models/item/bastone_magico.json"), "{\n  \"textures\": {\n"
			+ "    \"l\": \"superpistoni:item/bastone_magico_legno\",\n"
			+ "    \"a\": \"superpistoni:item/bastone_magico_anello\",\n"
			+ "    \"s\": \"superpistoni:item/bastone_magico_sfera\",\n"
			+ "    \"particle\": \"superpistoni:item/bastone_magico_legno\"\n  },\n"
			+ display + "  \"elements\": [\n" + String.join(",\n", ELEMENTI) + "\n  ]\n}\n");
		oggetto("bastone_magico");
	}

	static void pezzo(String texture, double x1, double y1, double z1, double x2, double y2, double z2) {
		elemento(texture, x1, y1, z1, x2, y2, z2, "");
	}

	static void pezzoStorto(String texture, double x1, double y1, double z1, double x2, double y2, double z2, double angolo) {
		elemento(texture, x1, y1, z1, x2, y2, z2, String.format(Locale.ROOT,
			"\"rotation\": {\"angle\": %s, \"axis\": \"z\", \"origin\": [%s, %s, %s]}, ", angolo, n((x1 + x2) / 2), n((y1 + y2) / 2), n((z1 + z2) / 2)));
	}

	static void elemento(String texture, double x1, double y1, double z1, double x2, double y2, double z2, String rotazione) {
		boolean sfera = texture.equals("s");
		StringBuilder s = new StringBuilder(String.format(Locale.ROOT, "    {\"from\": [%s, %s, %s], \"to\": [%s, %s, %s], %s%s\"faces\": {",
			n(x1), n(y1), n(z1), n(x2), n(y2), n(z2), rotazione, sfera ? "\"light_emission\": 15, \"shade\": false, " : ""));
		String[] facce = { "north", "south", "east", "west", "up", "down" };
		for (int i = 0; i < 6; i++) {
			double w = i == 2 || i == 3 ? z2 - z1 : x2 - x1;
			double h = i < 4 ? y2 - y1 : z2 - z1;
			// sulla sfera il disegno e' uno solo per tutte le scatole (cosi' il riflesso resta intero); il legno un ritaglio grande come la faccia (con le vene dritte)
			String uv = sfera ? sullaSfera(i, x1, y1, z1, x2, y2, z2) : String.format(Locale.ROOT, "[%s, %s, %s, %s]", n(i % 4), n(0), n(i % 4 + Math.min(12, w)), n(Math.min(16, h)));
			s.append(i == 0 ? "" : ", ").append("\"").append(facce[i]).append("\": {\"uv\": ").append(uv).append(", \"texture\": \"#").append(texture).append("\"}");
		}
		ELEMENTI.add(s.append("}}").toString());
	}

	/** Il ritaglio della texture davanti a cui sta la faccia, come se il disegno fosse proiettato su tutta la sfera. */
	static String sullaSfera(int faccia, double x1, double y1, double z1, double x2, double y2, double z2) {
		double mezzaLarga = (faccia == 2 || faccia == 3 ? z2 - z1 : x2 - x1) / 2;
		double mezzaAlta = (faccia < 4 ? y2 - y1 : z2 - z1) / 2;
		double k = 8 / 3.8;
		return String.format(Locale.ROOT, "[%s, %s, %s, %s]", n(8 - mezzaLarga * k), n(8 - mezzaAlta * k), n(8 + mezzaLarga * k), n(8 + mezzaAlta * k));
	}

static String n(double v) {
		double r = Math.round(v * 1000.0) / 1000.0;
		return r == Math.rint(r) ? Integer.toString((int) r) : Double.toString(r);
	}

	// ---- icone 32x32 del cappello e del vestito ----

	static void icone() throws Exception {
		BufferedImage c = nuova(32, 32);
		riempi(c, 0, 0, 32, 32, (x, y) -> {
			double cx = x + 0.5 - 16;
			// punta (chiara a sinistra, scura a destra come nel disegno) e falda
			if (y < 13 && Math.abs(cx) <= 0.6 + y * 0.48) {
				return tinta(cx < 0 ? new int[] { 164, 157, 155 } : new int[] { 128, 119, 120 }, 3);
			}
			if (y >= 12 && y < 16 && Math.abs(cx) <= new double[] { 9, 12.5, 14.5, 13.5 }[y - 12]) {
				return tinta(y == 15 ? new int[] { 74, 69, 80 } : new int[] { 150, 142, 141 }, 3);
			}
			// barba a punta, con il bordo a ciocche
			double largo = y < 21 ? 7.5 : 7.5 - (y - 20) * 0.66;
			if (y >= 16 && Math.abs(cx) <= largo - (x % 3 == 0 && y > 21 ? 1.2 : 0)) {
				boolean viso = y < 19 && Math.abs(cx) < 4;
				return viso ? 0 : pelo(x, y);
			}
			return 0;
		});
		salva(c, "textures/item/cappello_mago.png");

		BufferedImage v = nuova(32, 32);
		riempi(v, 0, 0, 32, 32, (x, y) -> {
			double cx = Math.abs(x + 0.5 - 16);
			double corpo = 5.5 + y * 0.24;
			boolean manica = y >= 5 && y < 20 && cx > 5 && cx <= 7.5 + (y - 4) * 0.5 && cx > 1.5 + (y - 4) * 0.42;
			if (y < 2 || y > 30 || cx > corpo && !manica || y < 5 && cx < 2.5) {
				return 0;
			}
			if (cx < 1.6 + y * 0.09) {
				return tinta(new int[] { 46 + y, 45 + y, 58 + y }, 3);
			}
			if (manica && cx > corpo - 0.5 && y >= 17) {
				return tinta(new int[] { 104, 97, 98 }, 3);
			}
			int[] g = x < 16 ? new int[] { 152, 144, 143 } : new int[] { 126, 118, 119 };
			return Math.abs(cx - corpo) < 0.8 && y > 10 ? tinta(new int[] { 98, 91, 94 }, 3) : stoffa(g, x, y);
		});
		salva(v, "textures/item/vestito_mago.png");
		for (String nome : new String[] { "cappello_mago", "vestito_mago" }) {
			scrivi(ASSETS.resolve("models/item/" + nome + ".json"),
				"{\n  \"parent\": \"minecraft:item/generated\",\n  \"textures\": {\n    \"layer0\": \"superpistoni:item/" + nome + "\"\n  }\n}\n");
			oggetto(nome);
		}
		// il posto lasciato vuoto da un cubo in volo: non si vede niente
		scrivi(ASSETS.resolve("blockstates/cubo_fluttuante.json"), "{\n  \"variants\": {\n    \"\": {\"model\": \"superpistoni:block/cubo_fluttuante\"}\n  }\n}\n");
		scrivi(ASSETS.resolve("models/block/cubo_fluttuante.json"), "{\n  \"textures\": {\n    \"particle\": \"minecraft:block/amethyst_block\"\n  }\n}\n");
	}

	static void ricette() throws Exception {
		ricetta("bastone_magico", new String[] { " A ", "BSB", " S " }, "A", "minecraft:amethyst_shard", "B", "minecraft:lapis_lazuli", "S", "minecraft:stick");
		ricetta("cappello_mago", new String[] { " G ", "GGG", "BBB" }, "G", "minecraft:gray_wool", "B", "minecraft:white_wool");
		ricetta("vestito_mago", new String[] { "G G", "GNG", "GNG" }, "G", "minecraft:gray_wool", "N", "minecraft:black_wool");
	}

	static void ricetta(String nome, String[] righe, String... chiavi) throws Exception {
		StringBuilder s = new StringBuilder("{\n  \"type\": \"minecraft:crafting_shaped\",\n  \"category\": \"equipment\",\n  \"key\": {\n");
		for (int i = 0; i < chiavi.length; i += 2) {
			s.append("    \"").append(chiavi[i]).append("\": \"").append(chiavi[i + 1]).append(i + 2 < chiavi.length ? "\",\n" : "\"\n");
		}
		s.append("  },\n  \"pattern\": [\n");
		for (int i = 0; i < righe.length; i++) {
			s.append("    \"").append(righe[i]).append(i + 1 < righe.length ? "\",\n" : "\"\n");
		}
		s.append("  ],\n  \"result\": {\n    \"count\": 1,\n    \"id\": \"superpistoni:").append(nome).append("\"\n  }\n}\n");
		scrivi(DATA.resolve("recipe/" + nome + ".json"), s.toString());
	}

	static void oggetto(String nome) throws Exception {
		scrivi(ASSETS.resolve("items/" + nome + ".json"), "{\n  \"model\": {\n    \"type\": \"minecraft:model\",\n    \"model\": \"superpistoni:item/" + nome + "\"\n  }\n}\n");
	}

	// ---- attrezzi ----

	static BufferedImage nuova(int w, int h) {
		return new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
	}

	static void riempi(BufferedImage img, int x1, int y1, int x2, int y2, IntBinaryOperator colore) {
		for (int y = y1; y < y2; y++) {
			for (int x = x1; x < x2; x++) {
				img.setRGB(x, y, colore.applyAsInt(x, y));
			}
		}
	}

	static int tinta(int[] c, int rumore) {
		int d = R.nextInt(rumore * 2 + 1) - rumore;
		return 0xFF000000 | clamp(c[0] + d) << 16 | clamp(c[1] + d) << 8 | clamp(c[2] + d);
	}

	static int clamp(int v) {
		return Math.max(0, Math.min(255, v));
	}

	static void salva(BufferedImage img, String nome) throws Exception {
		File file = ASSETS.resolve(nome).toFile();
		file.getParentFile().mkdirs();
		ImageIO.write(img, "png", file);
	}

	static void scrivi(Path file, String testo) throws Exception {
		Files.createDirectories(file.getParent());
		Files.write(file, testo.getBytes(StandardCharsets.UTF_8));
	}
}
