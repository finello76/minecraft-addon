import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Random;
import javax.imageio.ImageIO;

/**
 * Genera texture e file JSON dei 3 cubi di asfalto (stati, modelli, oggetti, bottini, ricette, tag).
 *
 * Uso (dalla cartella asfalto):
 *   java tools/GenAsfalto.java
 *
 * La riga bianca sta sulla faccia di sopra e corre da nord a sud (asse z). Lo stato axis=x usa lo stesso modello
 * ruotato di 90 gradi, cosi' la riga va da est a ovest.
 */
public class GenAsfalto {
	static final String NS = "asfalto";
	static final Path RES = Path.of("src/main/resources");

	static final String ASFALTO = "asfalto";
	static final String TRATTEGGIATA = "asfalto_riga_tratteggiata";
	static final String CONTINUA = "asfalto_riga_continua";

	public static void main(String[] args) throws IOException {
		// --- texture ---
		BufferedImage base = asfalto();
		png("asfalto", base);
		png("asfalto_riga_tratteggiata", riga(base, true));
		png("asfalto_riga_continua", riga(base, false));

		// --- asfalto semplice: un cubo normale ---
		scrivi("assets/" + NS + "/blockstates/" + ASFALTO + ".json", """
			{
			  "variants": {
			    "": { "model": "%s:block/%s" }
			  }
			}
			""".formatted(NS, ASFALTO));
		scrivi("assets/" + NS + "/models/block/" + ASFALTO + ".json", """
			{
			  "parent": "minecraft:block/cube_all",
			  "textures": { "all": "%s:block/asfalto" }
			}
			""".formatted(NS));

		// --- i due con la riga: orientati ---
		for (String nome : new String[] { TRATTEGGIATA, CONTINUA }) {
			scrivi("assets/" + NS + "/blockstates/" + nome + ".json", """
				{
				  "variants": {
				    "axis=z": { "model": "%1$s:block/%2$s" },
				    "axis=x": { "model": "%1$s:block/%2$s", "y": 90 }
				  }
				}
				""".formatted(NS, nome));
			scrivi("assets/" + NS + "/models/block/" + nome + ".json", """
				{
				  "parent": "minecraft:block/cube",
				  "textures": {
				    "particle": "%1$s:block/asfalto",
				    "up": "%1$s:block/%2$s",
				    "down": "%1$s:block/asfalto",
				    "north": "%1$s:block/asfalto",
				    "south": "%1$s:block/asfalto",
				    "east": "%1$s:block/asfalto",
				    "west": "%1$s:block/asfalto"
				  }
				}
				""".formatted(NS, nome));
		}

		for (String nome : new String[] { ASFALTO, TRATTEGGIATA, CONTINUA }) {
			scrivi("assets/" + NS + "/items/" + nome + ".json", """
				{
				  "model": {
				    "type": "minecraft:model",
				    "model": "%s:block/%s"
				  }
				}
				""".formatted(NS, nome));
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
				              "type": "minecraft:explosion_decay"
				            }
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

		// --- ricette ---
		// ghiaia + carbone a scacchi -> 4 asfalto
		scrivi("data/" + NS + "/recipe/" + ASFALTO + ".json", shaped(new String[] { "GC", "CG" },
			"\"G\": \"minecraft:gravel\", \"C\": \"minecraft:coal\"", ASFALTO, 4));
		// la tinta bianca "disegna" la riga: piena = continua, con un buco = tratteggiata
		scrivi("data/" + NS + "/recipe/" + CONTINUA + ".json", shaped(new String[] { "WWW", "AAA" },
			"\"W\": \"minecraft:white_dye\", \"A\": \"" + NS + ":" + ASFALTO + "\"", CONTINUA, 3));
		scrivi("data/" + NS + "/recipe/" + TRATTEGGIATA + ".json", shaped(new String[] { "W W", "AAA" },
			"\"W\": \"minecraft:white_dye\", \"A\": \"" + NS + ":" + ASFALTO + "\"", TRATTEGGIATA, 3));

		// --- piccone ---
		scrivi("data/minecraft/tags/block/mineable/pickaxe.json", """
			{
			  "replace": false,
			  "values": [
			    "%1$s:%2$s",
			    "%1$s:%3$s",
			    "%1$s:%4$s"
			  ]
			}
			""".formatted(NS, ASFALTO, TRATTEGGIATA, CONTINUA));

		System.out.println("Fatto.");
	}

	static String shaped(String[] pattern, String key, String risultato, int quanti) {
		StringBuilder p = new StringBuilder();
		for (int i = 0; i < pattern.length; i++) {
			p.append("    \"").append(pattern[i]).append('"').append(i + 1 < pattern.length ? ",\n" : "\n");
		}
		return """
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
			""".formatted(key, p, quanti, NS, risultato);
	}

	/** Grigio scuro granuloso: sassolini piu' chiari e piu' scuri sparsi. Sempre uguale (seme fisso). */
	static BufferedImage asfalto() {
		Random r = new Random(4242);
		BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		for (int y = 0; y < 16; y++) {
			for (int x = 0; x < 16; x++) {
				int g = 52 + r.nextInt(12);
				int v = r.nextInt(100);
				if (v < 8) {
					g = 80 + r.nextInt(14); // sassolino chiaro
				} else if (v < 16) {
					g = 38 + r.nextInt(6); // buchino scuro
				}
				img.setRGB(x, y, rgb(g, g, g + 3));
			}
		}
		return img;
	}

	/** La riga bianca larga 2 pixel nel mezzo (colonne 7-8), da nord (y=0) a sud (y=15). */
	static BufferedImage riga(BufferedImage base, boolean tratteggiata) {
		Random r = new Random(77);
		BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		for (int y = 0; y < 16; y++) {
			for (int x = 0; x < 16; x++) {
				img.setRGB(x, y, base.getRGB(x, y));
			}
		}
		for (int y = 0; y < 16; y++) {
			// tratteggiata: pezzo di riga di 8 pixel centrato (4..11), buco ai due bordi: tra due blocchi il buco e' di 8
			if (tratteggiata && (y < 4 || y > 11)) {
				continue;
			}
			for (int x = 7; x <= 8; x++) {
				int w = 226 + r.nextInt(20); // vernice un po' consumata
				img.setRGB(x, y, rgb(w, w, w - 6));
			}
		}
		return img;
	}

	static int rgb(int r, int g, int b) {
		return 0xFF000000 | (r << 16) | (g << 8) | b;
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
