import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import javax.imageio.ImageIO;

/**
 * Genera texture e file JSON del mod Nuvole (stati, modelli, oggetti, bottini, ricette, tag del piccone, traduzioni).
 *
 * Uso (dalla cartella nuvole):
 *   java tools/GenNuvole.java
 *
 * Tutto e' deterministico (semi fissi): rilanciarlo lascia identiche le texture.
 * Le scatole dei modelli delle colonne devono restare uguali alle forme in ColonnaBlock.java.
 */
public class GenNuvole {
	static final String NS = "nuvole";
	static final Path RES = Path.of("src/main/resources");

	static final List<String> PICCONE = new ArrayList<>();
	/** I pezzi di marmo: si rompono col piccone e si fanno anche col tagliapietre. */
	static final String[] MARMI = { "colonna_base", "colonna_fusto", "colonna_capitello", "trabeazione", "blocco_di_marmo" };
	static final Map<String, String[]> NOMI = new LinkedHashMap<>(); // id -> { italiano, inglese }

	public static void main(String[] args) throws IOException {
		NOMI.put("itemGroup", new String[] { "Nuvole", "Clouds" });

		// ---------------------------------------------------------------- nuvole
		png("nuvola", nuvolaImg());

		scrivi("assets/" + NS + "/blockstates/nuvola.json", """
			{
			  "variants": {
			    "": { "model": "%s:block/nuvola" }
			  }
			}
			""".formatted(NS));
		scrivi("assets/" + NS + "/models/block/nuvola.json", """
			{
			  "parent": "minecraft:block/cube_all",
			  "textures": { "all": "%s:block/nuvola" }
			}
			""".formatted(NS));
		oggetto("nuvola", "nuvola", "Cubo delle nuvole", "Cloud Cube");
		bottino("nuvola");

		lastra("lastra_di_nuvola", "nuvola", "nuvola");
		oggetto("lastra_di_nuvola", "lastra_di_nuvola", "Lastra di nuvola", "Cloud Slab");
		scalini("scalini_di_nuvola", "nuvola");
		oggetto("scalini_di_nuvola", "scalini_di_nuvola", "Scalini di nuvola", "Cloud Stairs");
		bottino("scalini_di_nuvola");

		// ---------------------------------------------------------------- marmo
		png("marmo", marmoImg());
		png("colonna_fusto", fustoImg());
		png("colonna_capitello", capitelloImg());
		png("trabeazione", trabeazioneImg());

		// base: plinto quadrato + toro + inizio del fusto
		colonna("colonna_base", List.of(
			box(0, 0, 0, 16, 4, 16, "marmo", "marmo"),
			tondo(1, 4, 7, "marmo", "marmo"),
			tondo(2, 7, 16, "colonna_fusto", "marmo")));
		oggetto("colonna_base", "colonna_base", "Base di colonna", "Column Base");
		// fusto con le scanalature
		colonna("colonna_fusto", List.of((Object) tondo(2, 0, 16, "colonna_fusto", "marmo")));
		oggetto("colonna_fusto", "colonna_fusto", "Fusto di colonna", "Column Shaft");
		// capitello: collarino, echino, abaco con le volute
		colonna("colonna_capitello", List.of(
			tondo(2, 0, 6, "colonna_fusto", "marmo"),
			tondo(1, 6, 10, "marmo", "marmo"),
			box(0, 10, 0, 16, 16, 16, "colonna_capitello", "marmo")));
		oggetto("colonna_capitello", "colonna_capitello", "Capitello", "Column Capital");

		// trabeazione: cubo con la greca sui lati
		scrivi("assets/" + NS + "/blockstates/trabeazione.json", """
			{
			  "variants": {
			    "": { "model": "%s:block/trabeazione" }
			  }
			}
			""".formatted(NS));
		scrivi("assets/" + NS + "/models/block/trabeazione.json", """
			{
			  "parent": "minecraft:block/cube_column",
			  "textures": {
			    "end": "%1$s:block/marmo",
			    "side": "%1$s:block/trabeazione"
			  }
			}
			""".formatted(NS));
		oggetto("trabeazione", "trabeazione", "Trabeazione", "Entablature");

		// blocco di marmo: stesso marmo della trabeazione ma liscio, per muri e riempimenti
		scrivi("assets/" + NS + "/blockstates/blocco_di_marmo.json", """
			{
			  "variants": {
			    "": { "model": "%s:block/blocco_di_marmo" }
			  }
			}
			""".formatted(NS));
		scrivi("assets/" + NS + "/models/block/blocco_di_marmo.json", """
			{
			  "parent": "minecraft:block/cube_all",
			  "textures": { "all": "%s:block/marmo" }
			}
			""".formatted(NS));
		oggetto("blocco_di_marmo", "blocco_di_marmo", "Blocco di marmo", "Marble Block");

		for (String m : MARMI) {
			bottino(m);
			PICCONE.add(m);
		}

		// ---------------------------------------------------------------- ricette
		String n = "\"N\": \"" + NS + ":nuvola\"";
		ricetta("nuvola", new String[] { "WFW" }, "\"W\": \"minecraft:white_wool\", \"F\": \"minecraft:feather\"", 3);
		ricetta("lastra_di_nuvola", new String[] { "NNN" }, n, 6);
		ricetta("scalini_di_nuvola", new String[] { "N  ", "NN ", "NNN" }, n, 4);
		String quarzo = "\"P\": \"minecraft:quartz_pillar\", \"S\": \"minecraft:quartz_slab\"";
		ricetta("colonna_fusto", new String[] { "P", "P" }, "\"P\": \"minecraft:quartz_pillar\"", 2);
		ricetta("colonna_base", new String[] { " P ", "SSS" }, quarzo, 2);
		ricetta("colonna_capitello", new String[] { "SSS", " P " }, quarzo, 2);
		ricetta("trabeazione", new String[] { "SSS", "QQQ" }, "\"S\": \"minecraft:quartz_slab\", \"Q\": \"minecraft:quartz_block\"", 3);
		// quarzo intorno alla tinta bianca -> 8 blocchi di marmo
		ricetta("blocco_di_marmo", new String[] { "QQQ", "QWQ", "QQQ" }, "\"Q\": \"minecraft:quartz_block\", \"W\": \"minecraft:white_dye\"", 8);
		// con il tagliapietre: un blocco di quarzo -> un pezzo di marmo
		for (String m : MARMI) {
			scrivi("data/" + NS + "/recipe/" + m + "_dal_tagliapietre.json", """
				{
				  "type": "minecraft:stonecutting",
				  "ingredient": "minecraft:quartz_block",
				  "result": {
				    "count": 1,
				    "id": "%s:%s"
				  }
				}
				""".formatted(NS, m));
		}

		// ---------------------------------------------------------------- tag e traduzioni
		StringBuilder v = new StringBuilder();
		for (int i = 0; i < PICCONE.size(); i++) {
			v.append("    \"").append(NS).append(':').append(PICCONE.get(i)).append('"').append(i + 1 < PICCONE.size() ? ",\n" : "\n");
		}
		scrivi("data/minecraft/tags/block/mineable/pickaxe.json", "{\n  \"replace\": false,\n  \"values\": [\n" + v + "  ]\n}\n");
		lingua("it_it", 0);
		lingua("en_us", 1);

		System.out.println("Fatto: " + (NOMI.size() - 1) + " blocchi.");
	}

	// ================================================================ modelli

	/** Una scatola del modello: from/to in pixel, texture dei lati e di sopra/sotto. */
	record Box(double x1, double y1, double z1, double x2, double y2, double z2, String lati, String sopra) {
	}

	static Box box(double x1, double y1, double z1, double x2, double y2, double z2, String lati, String sopra) {
		return new Box(x1, y1, z1, x2, y2, z2, lati, sopra);
	}

	/** Lo stesso "cilindro" a 3 scatole di ColonnaBlock.tondo, ma come scatole del modello. */
	static Box[] tondo(double m, double y1, double y2, String lati, String sopra) {
		return new Box[] {
			box(m + 1, y1, m + 1, 16 - m - 1, y2, 16 - m - 1, lati, sopra),
			box(m, y1, m + 2, 16 - m, y2, 16 - m - 2, lati, sopra),
			box(m + 2, y1, m, 16 - m - 2, y2, 16 - m, lati, sopra) };
	}

	static void colonna(String nome, List<Object> pezzi) throws IOException {
		List<Box> scatole = new ArrayList<>();
		for (Object p : pezzi) {
			if (p instanceof Box b) {
				scatole.add(b);
			} else {
				scatole.addAll(List.of((Box[]) p));
			}
		}
		StringBuilder el = new StringBuilder();
		for (int i = 0; i < scatole.size(); i++) {
			Box b = scatole.get(i);
			el.append("""
				    {
				      "from": [ %s, %s, %s ],
				      "to": [ %s, %s, %s ],
				      "faces": {
				        "down": { "texture": "#%7$s"%9$s },
				        "up": { "texture": "#%7$s"%10$s },
				        "north": { "texture": "#%8$s" },
				        "south": { "texture": "#%8$s" },
				        "west": { "texture": "#%8$s" },
				        "east": { "texture": "#%8$s" }
				      }
				    }""".formatted(n(b.x1), n(b.y1), n(b.z1), n(b.x2), n(b.y2), n(b.z2), b.sopra, b.lati,
				b.y1 == 0 ? ", \"cullface\": \"down\"" : "", b.y2 == 16 ? ", \"cullface\": \"up\"" : ""));
			el.append(i + 1 < scatole.size() ? ",\n" : "\n");
		}
		scrivi("assets/" + NS + "/models/block/" + nome + ".json", """
			{
			  "parent": "minecraft:block/block",
			  "textures": {
			    "particle": "%1$s:block/marmo",
			    "marmo": "%1$s:block/marmo",
			    "colonna_fusto": "%1$s:block/colonna_fusto",
			    "colonna_capitello": "%1$s:block/colonna_capitello"
			  },
			  "elements": [
			%2$s  ]
			}
			""".formatted(NS, el));
		scrivi("assets/" + NS + "/blockstates/" + nome + ".json", """
			{
			  "variants": {
			    "": { "model": "%s:block/%s" }
			  }
			}
			""".formatted(NS, nome));
	}

	static void lastra(String nome, String texture, String doppia) throws IOException {
		for (String[] m : new String[][] { { "", "slab" }, { "_top", "slab_top" } }) {
			scrivi("assets/" + NS + "/models/block/" + nome + m[0] + ".json", """
				{
				  "parent": "minecraft:block/%s",
				  "textures": {
				    "bottom": "%2$s:block/%3$s",
				    "side": "%2$s:block/%3$s",
				    "top": "%2$s:block/%3$s"
				  }
				}
				""".formatted(m[1], NS, texture));
		}
		scrivi("assets/" + NS + "/blockstates/" + nome + ".json", """
			{
			  "variants": {
			    "type=bottom": { "model": "%1$s:block/%2$s" },
			    "type=double": { "model": "%1$s:block/%3$s" },
			    "type=top": { "model": "%1$s:block/%2$s_top" }
			  }
			}
			""".formatted(NS, nome, doppia));
		// la lastra doppia lascia 2 lastre
		scrivi("data/" + NS + "/loot_table/blocks/" + nome + ".json", """
			{
			  "type": "minecraft:block",
			  "pools": [
			    {
			      "entries": [
			        {
			          "type": "minecraft:item",
			          "modifier": [
			            {
			              "type": "minecraft:set_count",
			              "condition": {
			                "type": "minecraft:match_block",
			                "blocks": "%1$s:%2$s",
			                "state": { "type": "double" }
			              },
			              "count": 2
			            },
			            { "type": "minecraft:explosion_decay" }
			          ],
			          "name": "%1$s:%2$s"
			        }
			      ],
			      "rolls": 1
			    }
			  ],
			  "random_sequence": "%1$s:blocks/%2$s"
			}
			""".formatted(NS, nome));
	}

	/** Scalini: stessi stati degli scalini di quercia del gioco, con i nostri modelli. */
	static void scalini(String nome, String texture) throws IOException {
		for (String[] m : new String[][] { { "", "stairs" }, { "_inner", "inner_stairs" }, { "_outer", "outer_stairs" } }) {
			scrivi("assets/" + NS + "/models/block/" + nome + m[0] + ".json", """
				{
				  "parent": "minecraft:block/%s",
				  "textures": {
				    "bottom": "%2$s:block/%3$s",
				    "side": "%2$s:block/%3$s",
				    "top": "%2$s:block/%3$s"
				  }
				}
				""".formatted(m[1], NS, texture));
		}
		String[] facing = { "east", "north", "south", "west" };
		int[] baseY = { 0, 270, 90, 180 };
		String[] shapes = { "inner_left", "inner_right", "outer_left", "outer_right", "straight" };
		List<String> varianti = new ArrayList<>();
		for (int f = 0; f < facing.length; f++) {
			for (String half : new String[] { "bottom", "top" }) {
				for (String shape : shapes) {
					String modello = nome + (shape.startsWith("inner") ? "_inner" : shape.startsWith("outer") ? "_outer" : "");
					boolean top = half.equals("top");
					int y = baseY[f];
					if (!top && shape.endsWith("left")) {
						y -= 90;
					}
					if (top && shape.endsWith("right")) {
						y += 90;
					}
					y = ((y % 360) + 360) % 360;
					StringBuilder s = new StringBuilder("    \"facing=%s,half=%s,shape=%s\": {\n      \"model\": \"%s:block/%s\"".formatted(facing[f], half, shape, NS, modello));
					if (top || y != 0) {
						s.append(",\n      \"uvlock\": true");
					}
					if (top) {
						s.append(",\n      \"x\": 180");
					}
					if (y != 0) {
						s.append(",\n      \"y\": ").append(y);
					}
					s.append("\n    }");
					varianti.add(s.toString());
				}
			}
		}
		scrivi("assets/" + NS + "/blockstates/" + nome + ".json", "{\n  \"variants\": {\n" + String.join(",\n", varianti) + "\n  }\n}\n");
	}

	static void oggetto(String nome, String modello, String it, String en) throws IOException {
		NOMI.put(nome, new String[] { it, en });
		scrivi("assets/" + NS + "/items/" + nome + ".json", """
			{
			  "model": {
			    "type": "minecraft:model",
			    "model": "%s:block/%s"
			  }
			}
			""".formatted(NS, modello));
	}

	static void bottino(String nome) throws IOException {
		scrivi("data/" + NS + "/loot_table/blocks/" + nome + ".json", """
			{
			  "type": "minecraft:block",
			  "pools": [
			    {
			      "condition": {
			        "type": "minecraft:survives_explosion"
			      },
			      "entries": [
			        {
			          "type": "minecraft:item",
			          "name": "%1$s:%2$s"
			        }
			      ],
			      "rolls": 1
			    }
			  ],
			  "random_sequence": "%1$s:blocks/%2$s"
			}
			""".formatted(NS, nome));
	}

	static void ricetta(String risultato, String[] pattern, String key, int quanti) throws IOException {
		StringBuilder p = new StringBuilder();
		for (int i = 0; i < pattern.length; i++) {
			p.append("    \"").append(pattern[i]).append('"').append(i + 1 < pattern.length ? ",\n" : "\n");
		}
		scrivi("data/" + NS + "/recipe/" + risultato + ".json", """
			{
			  "type": "minecraft:crafting_shaped",
			  "category": "building",
			  "key": { %s },
			  "pattern": [
			%s  ],
			  "result": {
			    "count": %d,
			    "id": "%s:%s"
			  }
			}
			""".formatted(key, p, quanti, NS, risultato));
	}

	static void lingua(String file, int col) throws IOException {
		StringBuilder s = new StringBuilder("{\n");
		int i = 0;
		for (var e : NOMI.entrySet()) {
			String chiave = e.getKey().equals("itemGroup") ? "itemGroup." + NS : "block." + NS + "." + e.getKey();
			s.append("  \"").append(chiave).append("\": \"").append(e.getValue()[col]).append('"').append(++i < NOMI.size() ? ",\n" : "\n");
		}
		scrivi("assets/" + NS + "/lang/" + file + ".json", s.append("}\n").toString());
	}

	// ================================================================ texture

	/** Nuvola: quasi tutta bianca, con ombre morbide azzurrine (rumore liscio che si ripete senza giunture). */
	static BufferedImage nuvolaImg() {
		Random r = new Random(2026_11_21L);
		int g = 4; // griglia del rumore
		double[][] a = new double[g][g];
		double[][] b = new double[g * 2][g * 2];
		for (double[] row : a) {
			for (int i = 0; i < g; i++) {
				row[i] = r.nextDouble();
			}
		}
		for (double[] row : b) {
			for (int i = 0; i < g * 2; i++) {
				row[i] = r.nextDouble();
			}
		}
		BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		for (int y = 0; y < 16; y++) {
			for (int x = 0; x < 16; x++) {
				double v = 0.65 * liscio(a, g, x, y) + 0.35 * liscio(b, g * 2, x, y);
				double ombra = Math.max(0, (v - 0.45) / 0.55);
				ombra = ombra * ombra;
				int fine = r.nextInt(5) - 2;
				img.setRGB(x, y, rgb(
					(int) Math.round(252 - 40 * ombra) + fine,
					(int) Math.round(253 - 30 * ombra) + fine,
					(int) Math.round(255 - 14 * ombra) + fine));
			}
		}
		return img;
	}

	/** Interpolazione morbida (cosinusoidale) su una griglia n x n che si ripete. */
	static double liscio(double[][] grid, int n, int x, int y) {
		double cella = 16.0 / n;
		double gx = x / cella;
		double gy = y / cella;
		int x0 = (int) Math.floor(gx);
		int y0 = (int) Math.floor(gy);
		double tx = (1 - Math.cos((gx - x0) * Math.PI)) / 2;
		double ty = (1 - Math.cos((gy - y0) * Math.PI)) / 2;
		double v00 = grid[y0 % n][x0 % n];
		double v10 = grid[y0 % n][(x0 + 1) % n];
		double v01 = grid[(y0 + 1) % n][x0 % n];
		double v11 = grid[(y0 + 1) % n][(x0 + 1) % n];
		return (v00 * (1 - tx) + v10 * tx) * (1 - ty) + (v01 * (1 - tx) + v11 * tx) * ty;
	}

	static final int[] MARMO = { 238, 235, 227 };

	/** Marmo bianco caldo, con qualche venatura grigia leggera. */
	static BufferedImage marmoImg() {
		Random r = new Random(7);
		BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		for (int y = 0; y < 16; y++) {
			for (int x = 0; x < 16; x++) {
				int d = r.nextInt(7) - 3;
				img.setRGB(x, y, rgb(MARMO[0] + d, MARMO[1] + d, MARMO[2] + d));
			}
		}
		// due venature diagonali che rientrano dai bordi (si ripetono senza giunture)
		int[][] vene = { { 2, 0 }, { 9, 5 } };
		for (int[] v : vene) {
			int x = v[0];
			for (int y = 0; y < 16; y++) {
				if (r.nextInt(3) == 0) {
					x += r.nextBoolean() ? 1 : -1;
				}
				int px = Math.floorMod(x + y / 2, 16);
				int py = Math.floorMod(y + v[1], 16);
				img.setRGB(px, py, rgb(214, 211, 204));
			}
		}
		return img;
	}

	/** Fusto: scanalature verticali (righe chiare e scure alternate) sul marmo. */
	static BufferedImage fustoImg() {
		Random r = new Random(11);
		BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		for (int y = 0; y < 16; y++) {
			for (int x = 0; x < 16; x++) {
				int d = r.nextInt(5) - 2;
				int ombra = (x % 2 == 1) ? -30 : 4;
				img.setRGB(x, y, rgb(MARMO[0] + ombra + d, MARMO[1] + ombra + d, MARMO[2] + ombra + d));
			}
		}
		return img;
	}

	/**
	 * Capitello: le righe 0-5 della texture finiscono sui lati dell'abaco (y 10-16 del blocco) e hanno le due volute
	 * arricciate ai lati, unite da un canale; sotto e' marmo semplice.
	 */
	static BufferedImage capitelloImg() {
		BufferedImage img = marmoImg();
		String[] voluta = {
			".XXXX.",
			"X....X",
			"X.XX.X",
			"X.X..X",
			"X.XXX.",
			".X....",
		};
		for (int y = 0; y < 6; y++) {
			for (int x = 0; x < 6; x++) {
				if (voluta[y].charAt(x) == 'X') {
					img.setRGB(x, y, rgb(176, 170, 160));
					img.setRGB(15 - x, y, rgb(176, 170, 160)); // l'altra voluta, a specchio
				}
			}
		}
		for (int x = 6; x < 10; x++) {
			img.setRGB(x, 1, rgb(190, 185, 176));
			img.setRGB(x, 4, rgb(190, 185, 176));
		}
		return img;
	}

	/** Trabeazione: cornice in alto, fascia con la greca in mezzo, dentelli in basso. */
	static BufferedImage trabeazioneImg() {
		BufferedImage img = marmoImg();
		int scuro = rgb(150, 145, 137);
		int medio = rgb(205, 200, 191);
		String[] greca = { // 8 pixel che si ripetono: una linea continua che si arriccia
			"XXXXXXX.",
			"X.....X.",
			"X.XXX.X.",
			"X.X.X.X.",
			"X...X.X.",
			"XXXXX.X.",
			"X.....XX",
		};
		for (int x = 0; x < 16; x++) {
			img.setRGB(x, 2, medio);
			img.setRGB(x, 3, scuro);
			for (int y = 0; y < greca.length; y++) {
				if (greca[y].charAt(x % 8) == 'X') {
					img.setRGB(x, 5 + y, scuro);
				}
			}
			img.setRGB(x, 13, medio);
			if (x % 3 == 2) {
				img.setRGB(x, 14, scuro); // dentelli
			}
		}
		return img;
	}

	// ================================================================ utilita'

	static String n(double d) {
		return d == Math.rint(d) ? Integer.toString((int) d) : Double.toString(d);
	}

	static int rgb(int r, int g, int b) {
		return 0xFF000000 | (clamp(r) << 16) | (clamp(g) << 8) | clamp(b);
	}

	static int clamp(int v) {
		return Math.max(0, Math.min(255, v));
	}

	static void png(String nome, BufferedImage img) throws IOException {
		Path p = RES.resolve("assets/" + NS + "/textures/block/" + nome + ".png");
		Files.createDirectories(p.getParent());
		ImageIO.write(img, "png", p.toFile());
	}

	static void scrivi(String percorso, String testo) throws IOException {
		Path p = RES.resolve(percorso);
		Files.createDirectories(p.getParent());
		Files.writeString(p, testo, StandardCharsets.UTF_8);
	}
}
