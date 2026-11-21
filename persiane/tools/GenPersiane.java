import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javax.imageio.ImageIO;

/**
 * Genera tutto quello che serve alle persiane: texture, modelli 3D (telaio, stecche inclinate, cardini),
 * blockstate, modelli degli oggetti, ricette e loot table. E' deterministico: rilanciandolo i file restano uguali.
 *
 * <pre>java tools/GenPersiane.java src/main/resources</pre>
 */
public class GenPersiane {
	record Colore(String nome, int r, int g, int b, double venature, String tintura) {}

	static final Colore[] COLORI = {
		new Colore("verde", 50, 98, 62, 0.035, "minecraft:green_dye"),
		new Colore("marrone", 118, 77, 44, 0.08, "minecraft:brown_dye"),
		new Colore("bianca", 226, 224, 214, 0.02, "minecraft:white_dye"),
	};

	static Path res;
	static Path assets;

	public static void main(String[] args) throws IOException {
		res = Path.of(args.length > 0 ? args[0] : "src/main/resources");
		assets = res.resolve("assets/persiane");

		textureCardine();
		for (Colore c : COLORI) {
			textureTelaio(c);
			textureStecca(c);
			BufferedImage icona = iconaOggetto(c);
			salva(icona, assets.resolve("textures/item/persiana_" + c.nome + ".png"));
			if (c.nome.equals("verde")) {
				salva(ingrandisci(icona, 4), assets.resolve("icon.png"));
			}
		}

		// modelli "stampo": la geometria, con le texture come variabili
		for (String parte : new String[] {"basso", "alto"}) {
			for (String lato : new String[] {"sx", "dx"}) {
				for (boolean davanti : new boolean[] {false, true}) {
					scrivi(assets.resolve("models/block/" + stampo(parte, lato, davanti) + ".json"), modelloStampo(parte, lato, davanti));
				}
			}
		}

		for (Colore c : COLORI) {
			String nome = "persiana_" + c.nome;
			for (String parte : new String[] {"basso", "alto"}) {
				for (String lato : new String[] {"sx", "dx"}) {
					for (boolean davanti : new boolean[] {false, true}) {
						scrivi(assets.resolve("models/block/" + nome + "_" + parte + "_" + lato + (davanti ? "_davanti" : "") + ".json"), """
							{
							  "parent": "persiane:block/%s",
							  "textures": {
							    "telaio": "persiane:block/%s_telaio",
							    "stecca": "persiane:block/%s_stecca",
							    "cardine": "persiane:block/cardine",
							    "particle": "persiane:block/%s_telaio"
							  }
							}
							""".formatted(stampo(parte, lato, davanti), nome, nome, nome));
					}
				}
			}
			scrivi(assets.resolve("blockstates/" + nome + ".json"), blockstate(nome));
			scrivi(assets.resolve("models/item/" + nome + ".json"), """
				{
				  "parent": "minecraft:item/generated",
				  "textures": {
				    "layer0": "persiane:item/%s"
				  }
				}
				""".formatted(nome));
			scrivi(assets.resolve("items/" + nome + ".json"), """
				{
				  "model": {
				    "type": "minecraft:model",
				    "model": "persiane:item/%s"
				  }
				}
				""".formatted(nome));
			scrivi(res.resolve("data/persiane/loot_table/blocks/" + nome + ".json"), """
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
				          "condition": {
				            "type": "minecraft:match_block",
				            "blocks": "persiane:%s",
				            "state": {
				              "half": "lower"
				            }
				          },
				          "name": "persiane:%s"
				        }
				      ],
				      "rolls": 1
				    }
				  ],
				  "random_sequence": "persiane:blocks/%s"
				}
				""".formatted(nome, nome, nome));
			// due botole di legno qualsiasi + la tintura = due persiane
			scrivi(res.resolve("data/persiane/recipe/" + nome + ".json"), """
				{
				  "type": "minecraft:crafting_shapeless",
				  "category": "building",
				  "group": "persiana",
				  "ingredients": [
				    "#minecraft:wooden_trapdoors",
				    "#minecraft:wooden_trapdoors",
				    "%s"
				  ],
				  "result": {
				    "count": 2,
				    "id": "persiane:%s"
				  }
				}
				""".formatted(c.tintura, nome));
		}

		StringBuilder ascia = new StringBuilder("{\n  \"values\": [\n");
		for (int i = 0; i < COLORI.length; i++) {
			ascia.append("    \"persiane:persiana_").append(COLORI[i].nome).append(i < COLORI.length - 1 ? "\",\n" : "\"\n");
		}
		ascia.append("  ]\n}\n");
		scrivi(res.resolve("data/minecraft/tags/block/mineable/axe.json"), ascia.toString());
		System.out.println("Fatto: " + res.toAbsolutePath());
	}

	static String stampo(String parte, String lato, boolean davanti) {
		return "persiana_" + parte + "_" + lato + (davanti ? "_davanti" : "");
	}

	// ------------------------------------------------------------------ blockstate

	static String blockstate(String nome) {
		String[] direzioni = {"north", "east", "south", "west"};
		List<String> varianti = new ArrayList<>();
		for (int d = 0; d < 4; d++) {
			for (String half : new String[] {"lower", "upper"}) {
				for (String hinge : new String[] {"left", "right"}) {
					for (boolean open : new boolean[] {false, true}) {
						for (boolean incassata : new boolean[] {false, true}) {
							// da aperta la persiana e' ribaltata: i cardini passano dall'altra parte
							String lato = hinge.equals("left") != open ? "sx" : "dx";
							boolean davanti = incassata && !open;
							String modello = "persiane:block/" + nome + "_" + (half.equals("lower") ? "basso" : "alto") + "_" + lato + (davanti ? "_davanti" : "");
							String chiave = "facing=" + direzioni[d] + ",half=" + half + ",hinge=" + hinge + ",incassata=" + incassata + ",open=" + open;
							varianti.add("    \"" + chiave + "\": { \"model\": \"" + modello + "\"" + (d > 0 ? ", \"y\": " + d * 90 : "") + " }");
						}
					}
				}
			}
		}
		return "{\n  \"variants\": {\n" + String.join(",\n", varianti) + "\n  }\n}\n";
	}

	// ------------------------------------------------------------------ modelli

	/**
	 * Geometria per FACING = nord (il davanti guarda verso z negativo). Il pannello sta dietro (z 13..16, contro il
	 * muro) oppure davanti (z 0..3, persiana incassata nel buco). "sx" = cardini a sinistra per chi la guarda da
	 * davanti, cioe' verso est (x alto); "dx" e' lo specchio.
	 */
	static String modelloStampo(String parte, String lato, boolean davanti) {
		boolean basso = parte.equals("basso");
		double dz = davanti ? -13 : 0;
		List<String> el = new ArrayList<>();

		// telaio: due montanti e i traversi (in mezzo, tra le due meta', il traverso centrale e' diviso in due)
		el.add(cubo(0, 0, 13, 2, 16, 16, dz, "telaio", false));
		el.add(cubo(14, 0, 13, 16, 16, 16, dz, "telaio", false));
		if (basso) {
			el.add(cubo(2, 0, 13, 14, 2, 16, dz, "telaio", false));
			el.add(cubo(2, 15, 13, 14, 16, 16, dz, "telaio", false));
		} else {
			el.add(cubo(2, 0, 13, 14, 1, 16, dz, "telaio", false));
			el.add(cubo(2, 14, 13, 14, 16, 16, dz, "telaio", false));
		}

		// stecche inclinate a 45 gradi: il bordo di fuori piu' basso, come le persiane vere (la pioggia scivola fuori)
		double inizio = basso ? 2 : 1;
		for (int k = 0; k < 5; k++) {
			double c = inizio + 1.3 + 2.6 * k;
			el.add(stecca(c, dz));
		}

		// cardini: una bandella sul davanti e il perno sul bordo
		boolean sx = lato.equals("sx");
		double[] bandella = basso ? new double[] {3, 4.2} : new double[] {11.8, 13};
		double[] perno = basso ? new double[] {2.4, 4.8} : new double[] {11.2, 13.6};
		el.add(cuboX(sx, 9, bandella[0], 12.6, 16, bandella[1], 13, dz, "cardine"));
		el.add(cuboX(sx, 15, perno[0], 12.2, 16, perno[1], 13.2, dz, "cardine"));

		return "{\n  \"ambientocclusion\": false,\n  \"textures\": {\n    \"particle\": \"#telaio\"\n  },\n  \"elements\": [\n"
			+ String.join(",\n", el) + "\n  ]\n}\n";
	}

	/** Un cubo con le facce sui bordi del blocco nascoste se toccano un blocco pieno. */
	static String cubo(double x1, double y1, double z1, double x2, double y2, double z2, double dz, String tex, boolean tutteFacce) {
		z1 += dz;
		z2 += dz;
		StringBuilder f = new StringBuilder();
		faccia(f, "north", tex, z1 == 0 ? "north" : null);
		faccia(f, "south", tex, z2 == 16 ? "south" : null);
		faccia(f, "west", tex, x1 == 0 ? "west" : null);
		faccia(f, "east", tex, x2 == 16 ? "east" : null);
		faccia(f, "up", tex, y2 == 16 ? "up" : null);
		faccia(f, "down", tex, y1 == 0 ? "down" : null);
		return "    { \"from\": [" + n(x1) + ", " + n(y1) + ", " + n(z1) + "], \"to\": [" + n(x2) + ", " + n(y2) + ", " + n(z2) + "],\n"
			+ "      \"faces\": {\n" + f + "\n      } }";
	}

	/** Come {@link #cubo}, ma per "dx" viene specchiato da sinistra a destra. */
	static String cuboX(boolean sx, double x1, double y1, double z1, double x2, double y2, double z2, double dz, String tex) {
		return sx ? cubo(x1, y1, z1, x2, y2, z2, dz, tex, true) : cubo(16 - x2, y1, z1, 16 - x1, y2, z2, dz, tex, true);
	}

	static void faccia(StringBuilder f, String dir, String tex, String cull) {
		if (!f.isEmpty()) {
			f.append(",\n");
		}
		f.append("        \"").append(dir).append("\": { \"texture\": \"#").append(tex).append("\"");
		if (cull != null) {
			f.append(", \"cullface\": \"").append(cull).append("\"");
		}
		f.append(" }");
	}

	static String stecca(double c, double dz) {
		double z = 14.5 + dz;
		return "    { \"from\": [2, " + n(c - 1.4) + ", " + n(z - 0.25) + "], \"to\": [14, " + n(c + 1.4) + ", " + n(z + 0.25) + "],\n"
			+ "      \"rotation\": { \"angle\": 45, \"axis\": \"x\", \"origin\": [8, " + n(c) + ", " + n(z) + "] },\n"
			+ "      \"faces\": {\n"
			+ "        \"north\": { \"uv\": [2, 0, 14, 3], \"texture\": \"#stecca\" },\n"
			+ "        \"south\": { \"uv\": [2, 0, 14, 3], \"texture\": \"#stecca\" },\n"
			+ "        \"up\": { \"uv\": [2, 4, 14, 5], \"texture\": \"#stecca\" },\n"
			+ "        \"down\": { \"uv\": [2, 5, 14, 6], \"texture\": \"#stecca\" }\n"
			+ "      } }";
	}

	static String n(double v) {
		double r = Math.round(v * 1000) / 1000.0;
		return r == Math.rint(r) ? String.valueOf((long) r) : String.format(Locale.ROOT, "%s", r);
	}

	// ------------------------------------------------------------------ texture

	/** Rumore deterministico in [-1, 1]. */
	static double rumore(int x, int y, int seme) {
		long h = x * 374761393L + y * 668265263L + seme * 2147483647L;
		h = (h ^ (h >>> 13)) * 1274126177L;
		h ^= h >>> 16;
		return ((h & 0xFFFF) / 65535.0) * 2 - 1;
	}

	static int rgb(double r, double g, double b) {
		return 0xFF000000 | (clamp(r) << 16) | (clamp(g) << 8) | clamp(b);
	}

	static int clamp(double v) {
		return (int) Math.max(0, Math.min(255, Math.round(v)));
	}

	static int tinta(Colore c, double f) {
		return rgb(c.r * f, c.g * f, c.b * f);
	}

	/** Legno verniciato: venature verticali leggere. */
	static void textureTelaio(Colore c) throws IOException {
		BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		int seme = c.nome.hashCode();
		for (int x = 0; x < 16; x++) {
			double colonna = rumore(x, 0, seme) * c.venature;
			for (int y = 0; y < 16; y++) {
				double f = 1 + colonna + rumore(x, y, seme + 1) * c.venature * 0.5;
				img.setRGB(x, y, tinta(c, f));
			}
		}
		salva(img, assets.resolve("textures/block/persiana_" + c.nome + "_telaio.png"));
	}

	/**
	 * Le stecche usano solo alcune righe: 0-2 la faccia grande (piu' chiara in alto), 4 il bordo di sopra,
	 * 5 il bordo di sotto (in ombra, fa la riga scura tra una stecca e l'altra).
	 */
	static void textureStecca(Colore c) throws IOException {
		BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		int seme = c.nome.hashCode() + 7;
		double[] righe = {1.12, 1.02, 0.92, 1.0, 1.2, 0.62};
		for (int y = 0; y < 16; y++) {
			double base = y < righe.length ? righe[y] : 1.0;
			for (int x = 0; x < 16; x++) {
				double f = base + rumore(x, y, seme) * c.venature * 0.6;
				img.setRGB(x, y, tinta(c, f));
			}
		}
		salva(img, assets.resolve("textures/block/persiana_" + c.nome + "_stecca.png"));
	}

	/** Ferro scuro, un po' lucido sul bordo di sopra. */
	static void textureCardine() throws IOException {
		BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		for (int x = 0; x < 16; x++) {
			for (int y = 0; y < 16; y++) {
				double v = 50 + rumore(x, y, 99) * 6 + (y % 4 == 0 ? 22 : 0);
				img.setRGB(x, y, rgb(v, v, v + 4));
			}
		}
		salva(img, assets.resolve("textures/block/cardine.png"));
	}

	/** L'icona nell'inventario: una persiana di fronte, con le stecche e i due cardini a sinistra. */
	static BufferedImage iconaOggetto(Colore c) {
		BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		boolean chiara = c.nome.equals("bianca");
		int bordo = chiara ? rgb(150, 148, 140) : tinta(c, 0.55);
		for (int x = 3; x <= 12; x++) {
			for (int y = 0; y <= 15; y++) {
				int colore;
				if (x == 3 || x == 12 || y == 0 || y == 15) {
					colore = bordo;
				} else if (x == 4 || x == 11 || y == 1 || y == 14 || y == 7 || y == 8) {
					colore = tinta(c, y == 8 ? 0.9 : 1.0);
				} else {
					colore = y % 2 == 0 ? tinta(c, 1.15) : tinta(c, chiara ? 0.82 : 0.72);
				}
				img.setRGB(x, y, colore);
			}
		}
		int ferro = rgb(58, 58, 62);
		for (int y : new int[] {2, 3, 12, 13}) {
			img.setRGB(2, y, ferro);
			img.setRGB(3, y, ferro);
		}
		return img;
	}

	static BufferedImage ingrandisci(BufferedImage src, int k) {
		BufferedImage img = new BufferedImage(src.getWidth() * k, src.getHeight() * k, BufferedImage.TYPE_INT_ARGB);
		for (int x = 0; x < img.getWidth(); x++) {
			for (int y = 0; y < img.getHeight(); y++) {
				img.setRGB(x, y, src.getRGB(x / k, y / k));
			}
		}
		return img;
	}

	static void salva(BufferedImage img, Path p) throws IOException {
		Files.createDirectories(p.getParent());
		ImageIO.write(img, "png", p.toFile());
	}

	static void scrivi(Path p, String testo) throws IOException {
		Files.createDirectories(p.getParent());
		Files.writeString(p, testo, StandardCharsets.UTF_8);
	}
}
