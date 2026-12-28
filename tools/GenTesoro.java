import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import javax.imageio.ImageIO;

/**
 * Il baule del tesoro (coperchio bombato, ferro con le borchie, serratura e anelli d'oro ai lati) e la moneta d'oro:
 * texture, modelli, stati del blocco, ricette e bottino.
 *
 * Uso (dalla cartella principale del progetto):
 *   java tools/GenTesoro.java
 */
public class GenTesoro {
	static final Random R = new Random(1720);
	static final Path ASSETS = Path.of("src/main/resources/assets/superpistoni");
	static final Path DATA = Path.of("src/main/resources/data/superpistoni");
	static final String B = "baule_del_tesoro";

	public static void main(String[] args) throws Exception {
		texture();
		modelli();
		blocchi();
		dati();
		System.out.println("Baule del tesoro scritto.");
	}

	// ---- texture ----

	static void texture() throws Exception {
		// assi di legno rossiccio, orizzontali, con le venature e le fessure scure
		BufferedImage legno = nuova();
		int[][] assi = { { 158, 92, 56 }, { 146, 82, 50 }, { 168, 100, 62 }, { 150, 86, 52 } };
		for (int y = 0; y < 16; y++) {
			int[] c = assi[y / 4];
			for (int x = 0; x < 16; x++) {
				int d = y % 4 == 3 ? -58 : y % 4 == 0 ? 14 : 0;
				if (y % 4 != 3 && (x * 5 + y * 7) % 13 < 3) {
					d -= 18;
				}
				legno.setRGB(x, y, tinta(c, d, 4));
			}
		}
		salva(legno, "block/" + B + "_legno.png");

		BufferedImage dentro = nuova();
		pieno(dentro, new int[] { 74, 42, 28 }, 4);
		salva(dentro, "block/" + B + "_dentro.png");

		// ferro: grigio con un riflesso in diagonale
		BufferedImage ferro = nuova();
		for (int y = 0; y < 16; y++) {
			for (int x = 0; x < 16; x++) {
				int r = (x + y) % 16;
				ferro.setRGB(x, y, tinta(new int[] { 152, 156, 154 }, r == 5 || r == 6 ? 34 : r == 8 ? 18 : 0, 3));
			}
		}
		salva(ferro, "block/" + B + "_ferro.png");

		BufferedImage borchia = nuova();
		for (int y = 0; y < 16; y++) {
			for (int x = 0; x < 16; x++) {
				borchia.setRGB(x, y, tinta(new int[] { 205, 210, 208 }, y > 7 || x > 11 ? -70 : 0, 2));
			}
		}
		salva(borchia, "block/" + B + "_borchia.png");

		// serratura (8x10 pixel in alto a sinistra) col buco della chiave
		BufferedImage serratura = nuova();
		pieno(serratura, new int[] { 172, 176, 174 }, 3);
		String[] buco = { "hhhhhhhh", "hccccccs", "hccNNccs", "hcNNNNcs", "hcNNNNcs", "hccNNccs", "hccNNccs", "hccNNccs", "hccccccs", "ssssssss" };
		for (int y = 0; y < 10; y++) {
			for (int x = 0; x < 8; x++) {
				char k = buco[y].charAt(x);
				serratura.setRGB(x, y, k == 'N' ? 0xFF17130F : tinta(new int[] { 172, 176, 174 }, k == 'h' ? 40 : k == 's' ? -34 : 0, 2));
			}
		}
		salva(serratura, "block/" + B + "_serratura.png");

		BufferedImage oro = nuova();
		for (int y = 0; y < 16; y++) {
			for (int x = 0; x < 16; x++) {
				oro.setRGB(x, y, tinta(new int[] { 238, 178, 44 }, (x + y) % 5 == 0 ? 26 : (x + y) % 5 == 3 ? -34 : 0, 3));
			}
		}
		salva(oro, "block/" + B + "_oro.png");

		// il mucchio di monete viste dall'alto: dischetti d'oro uno sull'altro
		BufferedImage monete = nuova();
		pieno(monete, new int[] { 176, 116, 22 }, 5);
		for (int i = 0; i < 34; i++) {
			int cx = R.nextInt(16);
			int cy = R.nextInt(16);
			int[][] disco = { { 0, 0, 30 }, { 1, 0, 10 }, { 0, 1, 6 }, { 1, 1, -26 }, { -1, 0, 52 }, { 0, -1, 44 }, { 1, -1, 14 }, { -1, 1, 0 }, { 2, 0, -70 }, { 0, 2, -78 }, { 1, 2, -84 } };
			for (int[] p : disco) {
				monete.setRGB(Math.floorMod(cx + p[0], 16), Math.floorMod(cy + p[1], 16), tinta(new int[] { 226, 168, 40 }, p[2], 3));
			}
		}
		salva(monete, "block/" + B + "_monete.png");

		// la moneta: un doblone col teschio
		String[] doblone = {
			"................",
			".....oooooo.....",
			"...oolllllloo...",
			"..olllggggggdo..",
			"..olggwwwwggdo..",
			".olggwwwwwwggdo.",
			".olggwNwwNwggdo.",
			".olggwwwwwwggdo.",
			".olgggwNNwgggdo.",
			".olgggwwwwgggdo.",
			".olggbggggbggdo.",
			"..olggbbbbggdo..",
			"..olgbggggbgdo..",
			"...ooddddddoo...",
			".....oooooo.....",
			"................" };
		BufferedImage moneta = nuova();
		for (int y = 0; y < 16; y++) {
			for (int x = 0; x < 16; x++) {
				int c = switch (doblone[y].charAt(x)) {
					case 'o' -> 0xFF7A4A0C;
					case 'l' -> 0xFFFFE67A;
					case 'g' -> 0xFFF0B62E;
					case 'd' -> 0xFFC07E18;
					case 'w' -> 0xFFFFF0A8;
					case 'b' -> 0xFFFFE994;
					case 'N' -> 0xFF8A540E;
					default -> 0;
				};
				moneta.setRGB(x, y, c);
			}
		}
		salva(moneta, "item/moneta_d_oro.png");
		// le altre due: stesso conio, altro metallo
		altraMoneta(doblone, "moneta_di_bronzo", new int[] { 0xFF4A2A14, 0xFFE0AA72, 0xFFB87A42, 0xFF85522A, 0xFFEBC79A, 0xFFD8A46C, 0xFF5E361A });
		altraMoneta(doblone, "moneta_di_rame", new int[] { 0xFF6E2A1C, 0xFFFFB08C, 0xFFE0774F, 0xFFA84A30, 0xFFFFD0B4, 0xFFF29A74, 0xFF7E3422 });
	}

	/** Colori: bordo, luce, metallo, ombra, teschio, ossa, buchi degli occhi. */
	static void altraMoneta(String[] conio, String nome, int[] colori) throws Exception {
		BufferedImage img = nuova();
		for (int y = 0; y < 16; y++) {
			for (int x = 0; x < 16; x++) {
				int quale = "olgdwbN".indexOf(conio[y].charAt(x));
				img.setRGB(x, y, quale < 0 ? 0 : colori[quale]);
			}
		}
		salva(img, "item/" + nome + ".png");
		testo(ASSETS.resolve("items/" + nome + ".json"), Files.readString(ASSETS.resolve("items/moneta_d_oro.json")).replace("moneta_d_oro", nome));
		testo(ASSETS.resolve("models/item/" + nome + ".json"), Files.readString(ASSETS.resolve("models/item/moneta_d_oro.json")).replace("moneta_d_oro", nome));
	}

	// ---- modelli (il davanti guarda a nord) ----

	static List<String> pezzi = new ArrayList<>();

	static void modelli() throws Exception {
		corpo(false);
		coperchio();
		scrivi("", true);
		corpo(true);
		scrivi("_aperto", false);
		corpo(true);
		pezzo("monete", 2, 4, 3, 14, 7, 13);
		pezzo("monete", 4, 7, 4.5, 12, 8.2, 11);
		pezzo("monete", 6, 8.2, 6, 10.5, 9.2, 9.5);
		scrivi("_aperto_pieno", false);
		coperchio();
		scrivi("_coperchio", false);

		StringBuilder stati = new StringBuilder("{\n  \"variants\": {\n");
		String[] parti = { "chiuso", "aperto", "chiude", "coperchio" };
		String[] versi = { "north", "east", "south", "west" };
		for (String parte : parti) {
			for (boolean pieno : new boolean[] { false, true }) {
				for (int v = 0; v < 4; v++) {
					String m = switch (parte) {
						case "chiuso" -> "";
						case "coperchio" -> "_coperchio";
						default -> pieno ? "_aperto_pieno" : "_aperto";
					};
					stati.append("    \"facing=").append(versi[v]).append(",parte=").append(parte).append(",pieno=").append(pieno).append("\": { \"model\": \"superpistoni:block/")
						.append(B).append(m).append('"').append(v == 0 ? "" : ", \"y\": " + v * 90).append(" },\n");
				}
			}
		}
		stati.setLength(stati.length() - 2);
		testo(ASSETS.resolve("blockstates/" + B + ".json"), stati + "\n  }\n}\n");
		testo(ASSETS.resolve("items/" + B + ".json"), "{\n  \"model\": {\n    \"type\": \"minecraft:model\",\n    \"model\": \"superpistoni:block/" + B + "\"\n  }\n}\n");
		testo(ASSETS.resolve("items/moneta_d_oro.json"), "{\n  \"model\": {\n    \"type\": \"minecraft:model\",\n    \"model\": \"superpistoni:item/moneta_d_oro\"\n  }\n}\n");
		testo(ASSETS.resolve("models/item/moneta_d_oro.json"), "{\n  \"parent\": \"minecraft:item/generated\",\n  \"textures\": {\n    \"layer0\": \"superpistoni:item/moneta_d_oro\"\n  }\n}\n");
	}

	static void corpo(boolean aperto) {
		if (aperto) {
			pezzo("legno", 1, 0, 2, 15, 1, 14);
			pezzo("legno", 1, 1, 2, 15, 9, 3);
			pezzo("legno", 1, 1, 13, 15, 9, 14);
			pezzo("legno", 1, 1, 3, 2, 9, 13);
			pezzo("legno", 14, 1, 3, 15, 9, 13);
			pezzo("dentro", 2, 1, 3, 14, 1.1, 13);
		} else {
			pezzo("legno", 1, 0, 2, 15, 9, 14);
		}
		// spigoli e bordi di ferro
		for (double x : new double[] { 0.5, 13.5 }) {
			for (double z : new double[] { 1.5, 12.5 }) {
				boolean sinistra = x < 8;
				boolean davanti = z < 8;
				// due lamine a L (dentro il baule resta vuoto)
				pezzo("ferro", x, 0, davanti ? 1.5 : 13.6, x + 2, 9, davanti ? 2.4 : 14.5);
				pezzo("ferro", sinistra ? 0.5 : 14.6, 0, davanti ? 2.4 : 12.5, sinistra ? 1.4 : 15.5, 9, davanti ? 3.5 : 13.6);
				for (double y : new double[] { 0.6, 3, 5.4, 7.6 }) {
					borchiaZ(x + 0.5, y, davanti ? 1.5 : 14.5, davanti);
				}
			}
			boolean sinistra = x < 8;
			double fuori = sinistra ? 0.6 : 14.5;
			pezzo("ferro", fuori, 0, 3.5, fuori + 0.9, 1.6, 12.5);
			pezzo("ferro", fuori, 7.4, 3.5, fuori + 0.9, 9, 12.5);
			for (double z : new double[] { 2, 5, 10, 13 }) {
				borchiaX(sinistra ? 0.5 : 15.5, 7.7, z, sinistra);
				borchiaX(sinistra ? 0.5 : 15.5, 0.3, z, sinistra);
			}
			// piastra e anello d'oro
			pezzo("ferro", sinistra ? 0.4 : 14.8, 4, 6.5, sinistra ? 1.2 : 15.6, 7, 9.5);
			double a = sinistra ? -0.7 : 15.6;
			pezzo("oro", a, 5, 6.2, a + 1.1, 6.1, 9.8);
			pezzo("oro", a, 2.6, 5.2, a + 1.1, 5.4, 6.3);
			pezzo("oro", a, 2.6, 9.7, a + 1.1, 5.4, 10.8);
			pezzo("oro", a, 1.8, 6.2, a + 1.1, 2.9, 9.8);
		}
		for (boolean davanti : new boolean[] { true, false }) {
			double z = davanti ? 1.6 : 13.5;
			pezzo("ferro", 2.5, 0, z, 13.5, 1.6, z + 0.9);
			pezzo("ferro", 2.5, 7.4, z, 13.5, 9, z + 0.9);
			for (double x : new double[] { 4, 7.5, 11 }) {
				borchiaZ(x, 0.3, davanti ? 1.6 : 14.4, davanti);
				if (x != 7.5 || !davanti) {
					borchiaZ(x, 7.7, davanti ? 1.6 : 14.4, davanti);
				}
			}
		}
		// la serratura
		pezzi.add(elemento(new double[] { 6, 4.4, 1.0 }, new double[] { 10, 9, 1.8 }, "ferro", "\"north\": {\"uv\": [0, 0, 8, 10], \"texture\": \"#serratura\"}"));
	}

	/** Il coperchio bombato: gli strati si stringono salendo. */
	static void coperchio() {
		double[][] strati = { { 9, 11, 6 }, { 11, 12.4, 5.4 }, { 12.4, 13.4, 4.3 }, { 13.4, 14.1, 2.7 } };
		for (double[] s : strati) {
			pezzo("legno", 1, s[0], 8 - s[2], 15, s[1], 8 + s[2]);
		}
		double[][] arco = { { 9, 11.4, 6.5 }, { 11.4, 12.9, 5.9 }, { 12.9, 13.9, 4.8 }, { 13.9, 14.6, 3.2 } };
		for (double x : new double[] { 0.5, 13.5 }) {
			for (double[] s : arco) {
				pezzo("ferro", x, s[0], 8 - s[2], x + 2, s[1], 8 + s[2]);
			}
			boolean sinistra = x < 8;
			// il fianco di legno dentro l'arco
			double f = sinistra ? 0.4 : 14.8;
			pezzo("legno", f, 10.4, 3.4, f + 0.8, 12, 12.6);
			for (double z : new double[] { 2, 5, 10, 13 }) {
				borchiaX(sinistra ? 0.5 : 15.5, 9.3, z, sinistra);
			}
			borchiaX(sinistra ? 0.5 : 15.5, 12.9, 7.5, sinistra);
			for (boolean davanti : new boolean[] { true, false }) {
				borchiaZ(x + 0.5, 9.8, davanti ? 1.5 : 14.5, davanti);
				pezzo("borchia", x + 0.5, 12.9, davanti ? 2.6 : 12.4, x + 1.5, 13.2, davanti ? 3.6 : 13.4);
			}
			pezzo("borchia", x + 0.5, 14.6, 7.5, x + 1.5, 14.9, 8.5);
		}
		for (boolean davanti : new boolean[] { true, false }) {
			double z = davanti ? 1.6 : 13.5;
			pezzo("ferro", 2.5, 9, z, 13.5, 10.4, z + 0.9);
			for (double x : new double[] { 4, 7.5, 11 }) {
				borchiaZ(x, 9.2, davanti ? 1.6 : 14.4, davanti);
			}
		}
	}

	static void borchiaZ(double x, double y, double z, boolean davanti) {
		pezzo("borchia", x, y, davanti ? z - 0.3 : z, x + 1, y + 1, davanti ? z : z + 0.3);
	}

	static void borchiaX(double x, double y, double z, boolean sinistra) {
		pezzo("borchia", sinistra ? x - 0.3 : x, y, z, sinistra ? x : x + 0.3, y + 1, z + 1);
	}

	static void pezzo(String t, double x0, double y0, double z0, double x1, double y1, double z1) {
		pezzi.add(elemento(new double[] { x0, y0, z0 }, new double[] { x1, y1, z1 }, t, null));
	}

	static String elemento(double[] a, double[] b, String t, String nord) {
		boolean borchia = t.equals("borchia");
		String xy = borchia ? "0, 0, 16, 16" : uv(a[0], 16 - b[1], b[0], 16 - a[1]);
		String zy = borchia ? "0, 0, 16, 16" : uv(a[2], 16 - b[1], b[2], 16 - a[1]);
		String xz = borchia ? "0, 0, 16, 16" : uv(a[0], a[2], b[0], b[2]);
		return "    {\n      \"from\": [" + n(a[0]) + ", " + n(a[1]) + ", " + n(a[2]) + "],\n      \"to\": [" + n(b[0]) + ", " + n(b[1]) + ", " + n(b[2]) + "],\n      \"faces\": {\n        "
			+ (nord != null ? nord : faccia("north", xy, t)) + ",\n        " + faccia("south", xy, t) + ",\n        " + faccia("east", zy, t) + ",\n        " + faccia("west", zy, t)
			+ ",\n        " + faccia("up", xz, t) + ",\n        " + faccia("down", xz, t) + "\n      }\n    }";
	}

	static String faccia(String lato, String uv, String t) {
		return "\"" + lato + "\": {\"uv\": [" + uv + "], \"texture\": \"#" + t + "\"}";
	}

	static String uv(double... v) {
		StringBuilder s = new StringBuilder();
		for (double d : v) {
			s.append(s.isEmpty() ? "" : ", ").append(n(Math.max(0, Math.min(16, d))));
		}
		return s.toString();
	}

	static String n(double d) {
		return String.format(Locale.ROOT, "%.2f", d).replaceAll("\\.?0+$", "");
	}

	static void scrivi(String suffisso, boolean mostra) throws Exception {
		StringBuilder s = new StringBuilder("{\n  \"parent\": \"minecraft:block/block\",\n  \"textures\": {\n    \"particle\": \"superpistoni:block/" + B + "_legno\"");
		for (String t : new String[] { "legno", "dentro", "ferro", "borchia", "serratura", "oro", "monete" }) {
			s.append(",\n    \"").append(t).append("\": \"superpistoni:block/").append(B).append('_').append(t).append('"');
		}
		s.append("\n  },\n  \"elements\": [\n").append(String.join(",\n", pezzi)).append("\n  ]\n}\n");
		testo(ASSETS.resolve("models/block/" + B + suffisso + ".json"), s.toString());
		pezzi = new ArrayList<>();
	}

	// ---- i blocchi di monete ----

	/** Il metallo dei blocchi che si stanno disegnando: "" oro, "bronzo_", "rame_". */
	static String metallo = "";

	static void blocchi() throws Exception {
		for (String m : new String[] { "", "bronzo_", "rame_" }) {
			metallo = m;
			mucchi();
		}
		metallo = "";
		// quello d'oro da 100 non si fabbrica piu', ma chi ce l'ha lo tiene (e si divide in due da 50)
		pila(0, 0, 0, 16, 16);
		mucchio(100);
	}

	/** L'oro ricolorato nel metallo di adesso. */
	static BufferedImage ricolora(BufferedImage oro) {
		double[] k = metallo.equals("bronzo_") ? new double[] { 0.78, 0.70, 1.55 } : new double[] { 0.96, 0.60, 1.3 };
		BufferedImage img = nuova();
		for (int y = 0; y < 16; y++) {
			for (int x = 0; x < 16; x++) {
				int c = oro.getRGB(x, y);
				img.setRGB(x, y, c >>> 24 == 0 ? 0 : 0xFF000000 | lim((int) ((c >> 16 & 255) * k[0])) << 16 | lim((int) ((c >> 8 & 255) * k[1])) << 8 | lim((int) ((c & 255) * k[2])));
			}
		}
		return img;
	}

	static void mucchi() throws Exception {
		if (!metallo.isEmpty()) {
			salva(ricolora(ImageIO.read(ASSETS.resolve("textures/block/" + B + "_monete.png").toFile())), "block/monete_" + metallo + "sopra.png");
			salva(ricolora(ImageIO.read(ASSETS.resolve("textures/block/monete_lato.png").toFile())), "block/monete_" + metallo + "lato.png");
			pile();
			return;
		}
		// il fianco delle pile: monete una sull'altra, in colonne sfalsate
		BufferedImage lato = nuova();
		for (int y = 0; y < 16; y++) {
			for (int x = 0; x < 16; x++) {
				int colonna = x / 4;
				boolean bordo = (y + colonna) % 2 == 1;
				int d = (x % 4 == 0 ? 26 : x % 4 == 3 ? -46 : 0) + (bordo ? -40 : 14);
				lato.setRGB(x, y, tinta(new int[] { 232, 172, 42 }, d, 3));
			}
		}
		salva(lato, "block/monete_lato.png");
		pile();
	}

	static void pile() throws Exception {
		// 10: qualche pila
		pila(3, 0, 3, 4, 5);
		pila(8.5, 0, 2.5, 4, 3);
		pila(5.5, 0, 7.5, 4, 4);
		pila(10, 0, 8, 4, 6);
		pila(2.5, 0, 10.5, 3.5, 2);
		pila(8, 0, 11.7, 3.5, 1);
		mucchio(10);
		// 20: un mucchietto
		pila(1.5, 0, 1.5, 13, 3);
		pila(3, 3, 4, 4, 4);
		pila(8, 3, 3, 4.5, 3);
		pila(6.5, 3, 8.5, 4.5, 5);
		pila(11.3, 3, 8.5, 3, 2);
		pila(2.5, 3, 9.5, 3.5, 2);
		mucchio(20);
		// 50: un bel mucchio
		pila(1, 0, 1, 14, 5);
		pila(2.2, 5, 2.4, 11, 4);
		pila(4, 9, 4, 4, 4);
		pila(8.4, 9, 6, 4, 3);
		pila(5, 9, 8.6, 3.6, 2);
		pila(12.6, 5, 11, 2.2, 2);
		mucchio(50);
	}

	static void pila(double x, double y, double z, double largo, double alto) {
		String l = "\"#lato\"";
		double x1 = x + largo;
		double z1 = z + largo;
		double y1 = y + alto;
		String xy = uv(x, 16 - y1, x1, 16 - y);
		String zy = uv(z, 16 - y1, z1, 16 - y);
		String chiudi = largo == 16 ? ", \"cullface\": \"%s\"}" : "}";
		StringBuilder s = new StringBuilder("    {\n      \"from\": [" + n(x) + ", " + n(y) + ", " + n(z) + "],\n      \"to\": [" + n(x1) + ", " + n(y1) + ", " + n(z1) + "],\n      \"faces\": {");
		for (String f : new String[] { "north", "south", "east", "west", "up", "down" }) {
			boolean piatta = f.equals("up") || f.equals("down");
			s.append(f.equals("north") ? "\n" : ",\n").append("        \"").append(f).append("\": {\"uv\": [").append(piatta ? uv(x, z, x1, z1) : f.equals("east") || f.equals("west") ? zy : xy)
				.append("], \"texture\": ").append(piatta ? "\"#monete\"" : l).append(chiudi.formatted(f));
		}
		pezzi.add(s.append("\n      }\n    }").toString());
	}

	static void mucchio(int monete) throws Exception {
		String nome = "blocco_monete_" + metallo + monete;
		String sopra = "superpistoni:block/" + (metallo.isEmpty() ? B + "_monete" : "monete_" + metallo + "sopra");
		String fianco = "superpistoni:block/monete_" + metallo + "lato";
		testo(ASSETS.resolve("models/block/" + nome + ".json"), "{\n  \"parent\": \"minecraft:block/block\",\n  \"textures\": {\n    \"particle\": \"" + sopra + "\",\n    \"monete\": \"" + sopra
			+ "\",\n    \"lato\": \"" + fianco + "\"\n  },\n  \"elements\": [\n" + String.join(",\n", pezzi) + "\n  ]\n}\n");
		pezzi = new ArrayList<>();
		testo(ASSETS.resolve("blockstates/" + nome + ".json"), "{\n  \"variants\": {\n    \"\": { \"model\": \"superpistoni:block/" + nome + "\" }\n  }\n}\n");
		testo(ASSETS.resolve("items/" + nome + ".json"), "{\n  \"model\": {\n    \"type\": \"minecraft:model\",\n    \"model\": \"superpistoni:block/" + nome + "\"\n  }\n}\n");
		testo(DATA.resolve("loot_table/blocks/" + nome + ".json"), Files.readString(DATA.resolve("loot_table/blocks/ancora.json")).replace("ancora", nome));
		// si fanno sommando quelli piu' piccoli (il primo: un lingotto e una pepita, cioe' 10 pepite d'oro) e si ricambiano in monete
		if (monete == 100) {
			ricetta(nome + "_in_monete", "\"superpistoni:" + nome + "\"", "blocco_monete_50", 2);
			return;
		}
		String dieci = "superpistoni:blocco_monete_" + metallo + "10";
		String da = switch (monete) {
			// quanto 10 pepite: oro; oppure rame (e per il bronzo un po' d'oro, come nelle monete)
			case 10 -> metallo.isEmpty() ? "\"minecraft:gold_ingot\", \"minecraft:gold_nugget\"" : metallo.equals("rame_") ? "\"minecraft:copper_ingot\", \"minecraft:copper_nugget\""
				: "\"minecraft:copper_ingot\", " + ripeti("minecraft:gold_nugget", 2);
			case 20 -> ripeti(dieci, 2);
			default -> ripeti(dieci, 5);
		};
		ricetta(nome, da, nome, 1);
		ricetta(nome + "_in_monete", "\"superpistoni:" + nome + "\"", metallo.isEmpty() ? "moneta_d_oro" : metallo.equals("rame_") ? "moneta_di_rame" : "moneta_di_bronzo", monete);
	}

	static String ripeti(String id, int volte) {
		return String.join(", ", java.util.Collections.nCopies(volte, "\"" + id + "\""));
	}

	static void ricetta(String nome, String ingredienti, String risultato, int quanti) throws Exception {
		testo(DATA.resolve("recipe/" + nome + ".json"), "{\n  \"type\": \"minecraft:crafting_shapeless\",\n  \"category\": \"misc\",\n  \"ingredients\": [" + ingredienti
			+ "],\n  \"result\": {\n    \"count\": " + quanti + ",\n    \"id\": \"superpistoni:" + risultato + "\"\n  }\n}\n");
	}

	// ---- ricette e bottino ----

	static void dati() throws Exception {
		testo(DATA.resolve("recipe/" + B + ".json"), """
			{
			  "type": "minecraft:crafting_shaped",
			  "category": "building",
			  "key": { "I": "minecraft:iron_ingot", "P": "#minecraft:planks", "G": "minecraft:gold_ingot" },
			  "pattern": [
			    "IPI",
			    "PGP",
			    "IPI"
			  ],
			  "result": {
			    "count": 1,
			    "id": "superpistoni:baule_del_tesoro"
			  }
			}
			""");
		testo(DATA.resolve("recipe/moneta_d_oro.json"), """
			{
			  "type": "minecraft:crafting_shaped",
			  "category": "misc",
			  "key": { "G": "minecraft:gold_nugget" },
			  "pattern": [
			    "GG",
			    "GG"
			  ],
			  "result": {
			    "count": 4,
			    "id": "superpistoni:moneta_d_oro"
			  }
			}
			""");
		// il rame: 4 pepite di rame; il bronzo: rame con un po' d'oro
		testo(DATA.resolve("recipe/moneta_di_rame.json"), Files.readString(DATA.resolve("recipe/moneta_d_oro.json")).replace("gold_nugget", "copper_nugget").replace("moneta_d_oro", "moneta_di_rame"));
		ricetta("moneta_di_bronzo", ripeti("minecraft:copper_nugget", 3) + ", \"minecraft:gold_nugget\"", "moneta_di_bronzo", 4);
		// i blocchi segreti sembrano quelli veri, e rompendoli si ottengono quelli veri
		String[][] segreti = { { "pietra_segreta", "stone", "cobblestone" }, { "asse_segreta_quercia", "oak_planks", "oak_planks" }, { "asse_segreta_abete", "spruce_planks", "spruce_planks" } };
		for (String[] b : segreti) {
			testo(ASSETS.resolve("blockstates/" + b[0] + ".json"), "{\n  \"variants\": {\n    \"\": { \"model\": \"minecraft:block/" + b[1] + "\" }\n  }\n}\n");
			testo(DATA.resolve("loot_table/blocks/" + b[0] + ".json"),
				Files.readString(DATA.resolve("loot_table/blocks/ancora.json")).replace("\"name\": \"superpistoni:ancora\"", "\"name\": \"minecraft:" + b[2] + "\"").replace("ancora", b[0]));
		}
		testo(DATA.resolve("loot_table/blocks/" + B + ".json"), Files.readString(DATA.resolve("loot_table/blocks/ancora.json")).replace("ancora", B));
	}

	// ---- aiuti ----

	static BufferedImage nuova() {
		return new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
	}

	static void pieno(BufferedImage img, int[] c, int rumore) {
		for (int y = 0; y < 16; y++) {
			for (int x = 0; x < 16; x++) {
				img.setRGB(x, y, tinta(c, 0, rumore));
			}
		}
	}

	static int tinta(int[] c, int d, int rumore) {
		int r = d + R.nextInt(2 * rumore + 1) - rumore;
		return 0xFF000000 | lim(c[0] + r) << 16 | lim(c[1] + r) << 8 | lim(c[2] + r);
	}

	static int lim(int v) {
		return Math.max(0, Math.min(255, v));
	}

	static void salva(BufferedImage img, String nome) throws Exception {
		File f = ASSETS.resolve("textures/" + nome).toFile();
		f.getParentFile().mkdirs();
		ImageIO.write(img, "png", f);
	}

	static void testo(Path p, String s) throws Exception {
		Files.createDirectories(p.getParent());
		Files.write(p, s.getBytes(StandardCharsets.UTF_8));
	}
}
