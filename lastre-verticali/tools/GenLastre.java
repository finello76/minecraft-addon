import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipFile;

/**
 * Genera tutti i file JSON delle lastre verticali (stati, modelli, oggetti, bottini, ricette, tag, nomi) e la classe
 * Materiali.java. Le texture sono quelle di Minecraft: niente immagini nuove.
 *
 * Uso (dalla cartella lastre-verticali):
 *   java tools/GenLastre.java <jar client di Minecraft> <en_us.json> <it_it.json>
 * Il jar serve a controllare che texture e modelli esistano; i due file di lingua danno i nomi giusti dei blocchi.
 */
public class GenLastre {
	static final String NS = "lastreverticali";

	enum Tipo { LEGNO, PIETRA, LANA }

	/** side/top/bottom = texture, doppia = modello vanilla del blocco intero, lastra = lastra orizzontale vanilla (o null). */
	record M(String id, String base, String lastra, String side, String top, String bottom, String doppia, Tipo tipo) {
	}

	static final List<M> TUTTI = new ArrayList<>();

	static void m(String base, String lastra, Tipo tipo) {
		String id = base.replace("_planks", "").replace("_block", "");
		TUTTI.add(new M(id, base, lastra, base, base, base, base, tipo));
	}

	static void m(String id, String base, String lastra, String side, String top, String bottom, Tipo tipo) {
		TUTTI.add(new M(id, base, lastra, side, top, bottom, base, tipo));
	}

	static {
		for (String legno : List.of("oak", "spruce", "birch", "jungle", "acacia", "dark_oak", "mangrove", "cherry", "pale_oak", "bamboo", "crimson", "warped")) {
			m(legno + "_planks", legno + "_slab", Tipo.LEGNO);
		}
		Tipo P = Tipo.PIETRA;
		m("stone", "stone_slab", P);
		m("cobblestone", "cobblestone_slab", P);
		m("mossy_cobblestone", "mossy_cobblestone_slab", P);
		m("smooth_stone", "smooth_stone_slab", P);
		m("stone_bricks", "stone_brick_slab", P);
		m("mossy_stone_bricks", "mossy_stone_brick_slab", P);
		m("granite", "granite_slab", P);
		m("polished_granite", "polished_granite_slab", P);
		m("diorite", "diorite_slab", P);
		m("polished_diorite", "polished_diorite_slab", P);
		m("andesite", "andesite_slab", P);
		m("polished_andesite", "polished_andesite_slab", P);
		m("cobbled_deepslate", "cobbled_deepslate_slab", P);
		m("polished_deepslate", "polished_deepslate_slab", P);
		m("deepslate_bricks", "deepslate_brick_slab", P);
		m("deepslate_tiles", "deepslate_tile_slab", P);
		m("tuff", "tuff_slab", P);
		m("polished_tuff", "polished_tuff_slab", P);
		m("tuff_bricks", "tuff_brick_slab", P);
		m("bricks", "brick_slab", P);
		m("mud_bricks", "mud_brick_slab", P);
		m("resin_bricks", "resin_brick_slab", P);
		m("sandstone", "sandstone", "sandstone_slab", "sandstone", "sandstone_top", "sandstone_bottom", P);
		m("cut_sandstone", "cut_sandstone", "cut_sandstone_slab", "cut_sandstone", "sandstone_top", "sandstone_top", P);
		m("smooth_sandstone", "smooth_sandstone", "smooth_sandstone_slab", "sandstone_top", "sandstone_top", "sandstone_top", P);
		m("red_sandstone", "red_sandstone", "red_sandstone_slab", "red_sandstone", "red_sandstone_top", "red_sandstone_bottom", P);
		m("cut_red_sandstone", "cut_red_sandstone", "cut_red_sandstone_slab", "cut_red_sandstone", "red_sandstone_top", "red_sandstone_top", P);
		m("smooth_red_sandstone", "smooth_red_sandstone", "smooth_red_sandstone_slab", "red_sandstone_top", "red_sandstone_top", "red_sandstone_top", P);
		m("prismarine", "prismarine_slab", P);
		m("prismarine_bricks", "prismarine_brick_slab", P);
		m("dark_prismarine", "dark_prismarine_slab", P);
		m("nether_bricks", "nether_brick_slab", P);
		m("red_nether_bricks", "red_nether_brick_slab", P);
		m("blackstone", "blackstone", "blackstone_slab", "blackstone", "blackstone_top", "blackstone_top", P);
		m("polished_blackstone", "polished_blackstone_slab", P);
		m("polished_blackstone_bricks", "polished_blackstone_brick_slab", P);
		m("end_stone_bricks", "end_stone_brick_slab", P);
		m("purpur_block", "purpur_slab", P);
		m("quartz", "quartz_block", "quartz_slab", "quartz_block_side", "quartz_block_top", "quartz_block_bottom", P);
		m("smooth_quartz", "smooth_quartz", "smooth_quartz_slab", "quartz_block_bottom", "quartz_block_bottom", "quartz_block_bottom", P);

		String[] colori = { "white", "light_gray", "gray", "black", "brown", "red", "orange", "yellow", "lime", "green", "cyan", "light_blue", "blue", "purple", "magenta", "pink" };
		for (String c : colori) {
			m(c + "_concrete", null, P);
		}
		for (String c : colori) {
			m(c + "_wool", null, Tipo.LANA);
		}
		m("terracotta", null, P);
		for (String c : colori) {
			m(c + "_terracotta", null, P);
		}
	}

	static final Path RES = Path.of("src/main/resources");
	static int scritti;

	public static void main(String[] args) throws IOException {
		if (args.length != 3) {
			throw new IllegalArgumentException("Uso: java tools/GenLastre.java <jar client> <en_us.json> <it_it.json>");
		}
		Map<String, String> en = leggiLingua(Path.of(args[1]));
		Map<String, String> it = leggiLingua(Path.of(args[2]));
		controllaVanilla(Path.of(args[0]), en);

		Map<String, String> langEn = new LinkedHashMap<>();
		Map<String, String> langIt = new LinkedHashMap<>();
		langEn.put("itemGroup." + NS, "Vertical Slabs");
		langIt.put("itemGroup." + NS, "Lastre verticali");
		List<String> piccone = new ArrayList<>();
		List<String> ascia = new ArrayList<>();
		List<String> materiali = new ArrayList<>();

		scrivi("assets/" + NS + "/models/block/lastra_verticale.json", MODELLO_BASE);

		for (M m : TUTTI) {
			String nome = "lastra_verticale_" + m.id;
			String full = NS + ":" + nome;
			String modello = NS + ":block/" + nome;
			materiali.add("\t\tnew Materiale(\"" + m.id + "\", \"" + m.base + "\", Tipo." + m.tipo + ")");

			// stati: 4 lati (modello ruotato) + doppia (il blocco intero vanilla)
			StringBuilder bs = new StringBuilder("{\n  \"variants\": {\n");
			String[][] lati = { { "north", "0" }, { "east", "90" }, { "south", "180" }, { "west", "270" } };
			for (String[] l : lati) {
				bs.append("    \"double=false,facing=").append(l[0]).append("\": { \"model\": \"").append(modello).append("\"");
				if (!l[1].equals("0")) {
					bs.append(", \"y\": ").append(l[1]);
				}
				bs.append(", \"uvlock\": true },\n");
			}
			for (int i = 0; i < lati.length; i++) {
				bs.append("    \"double=true,facing=").append(lati[i][0]).append("\": { \"model\": \"minecraft:block/").append(m.doppia).append("\" }");
				bs.append(i < lati.length - 1 ? ",\n" : "\n");
			}
			bs.append("  }\n}\n");
			scrivi("assets/" + NS + "/blockstates/" + nome + ".json", bs.toString());

			scrivi("assets/" + NS + "/models/block/" + nome + ".json", """
				{
				  "parent": "%s:block/lastra_verticale",
				  "textures": {
				    "side": "minecraft:block/%s",
				    "top": "minecraft:block/%s",
				    "bottom": "minecraft:block/%s"
				  }
				}
				""".formatted(NS, m.side, m.top, m.bottom));

			scrivi("assets/" + NS + "/items/" + nome + ".json", """
				{
				  "model": {
				    "type": "minecraft:model",
				    "model": "%s"
				  }
				}
				""".formatted(modello));

			// come le lastre vanilla: la lastra doppia lascia 2 lastre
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
				                "blocks": "%1$s",
				                "state": {
				                  "double": "true"
				                }
				              },
				              "count": 2
				            },
				            {
				              "type": "minecraft:explosion_decay"
				            }
				          ],
				          "name": "%1$s"
				        }
				      ],
				      "rolls": 1
				    }
				  ],
				  "random_sequence": "%2$s:blocks/%3$s"
				}
				""".formatted(full, NS, nome));

			// ricette: 3 blocchi in colonna = 6 lastre verticali
			scrivi("data/" + NS + "/recipe/" + nome + ".json", """
				{
				  "type": "minecraft:crafting_shaped",
				  "category": "building",
				  "key": {
				    "#": "minecraft:%s"
				  },
				  "pattern": [
				    "#",
				    "#",
				    "#"
				  ],
				  "result": {
				    "count": 6,
				    "id": "%s"
				  }
				}
				""".formatted(m.base, full));
			if (m.lastra != null) {
				// lastra normale <-> lastra verticale, una per una
				scrivi("data/" + NS + "/recipe/" + nome + "_da_lastra.json", shapeless("minecraft:" + m.lastra, full));
				scrivi("data/" + NS + "/recipe/" + m.lastra + "_da_" + nome + ".json", shapeless(full, "minecraft:" + m.lastra));
			}
			if (m.tipo == Tipo.PIETRA) {
				scrivi("data/" + NS + "/recipe/" + nome + "_tagliapietre.json", """
					{
					  "type": "minecraft:stonecutting",
					  "ingredient": "minecraft:%s",
					  "result": {
					    "count": 2,
					    "id": "%s"
					  }
					}
					""".formatted(m.base, full));
				piccone.add(full);
			} else if (m.tipo == Tipo.LEGNO) {
				ascia.add(full);
			}

			// nomi presi dalla lingua di Minecraft: "Lastra di quercia" -> "Lastra verticale di quercia"
			String chiave = "block." + NS + "." + nome;
			if (m.lastra != null) {
				String itLastra = nome(it, m.lastra);
				langIt.put(chiave, itLastra.startsWith("Lastra ") ? "Lastra verticale " + itLastra.substring(7) : itLastra + " verticale");
				langEn.put(chiave, "Vertical " + nome(en, m.lastra));
			} else {
				String itBase = nome(it, m.base);
				langIt.put(chiave, "Lastra verticale di " + Character.toLowerCase(itBase.charAt(0)) + itBase.substring(1));
				langEn.put(chiave, "Vertical " + nome(en, m.base) + " Slab");
			}
		}

		scrivi("data/minecraft/tags/block/mineable/pickaxe.json", tag(piccone));
		scrivi("data/minecraft/tags/block/mineable/axe.json", tag(ascia));
		scrivi("assets/" + NS + "/lang/en_us.json", lingua(langEn));
		scrivi("assets/" + NS + "/lang/it_it.json", lingua(langIt));

		Path java = Path.of("src/main/java/com/lastreverticali/Materiali.java");
		Files.writeString(java, """
			package com.lastreverticali;

			import java.util.List;

			/** GENERATO da tools/GenLastre.java: non modificare a mano, cambia la tabella nel generatore e rilancialo. */
			public final class Materiali {
				public enum Tipo { LEGNO, PIETRA, LANA }

				/** id = nome della lastra, base = blocco di Minecraft da cui prende durezza, suono e attrezzo. */
				public record Materiale(String id, String base, Tipo tipo) {
				}

				public static final List<Materiale> TUTTI = List.of(
			%s
				);

				private Materiali() {
				}
			}
			""".formatted(String.join(",\n", materiali)), StandardCharsets.UTF_8);

		System.out.println("Lastre verticali: " + TUTTI.size() + ", file scritti: " + (scritti + 1));
	}

	/** Mezzo blocco sul lato nord, da z=0 a z=8; gli stati lo ruotano (con uvlock le texture restano dritte). */
	static final String MODELLO_BASE = """
		{
		  "parent": "minecraft:block/block",
		  "textures": {
		    "particle": "#side"
		  },
		  "elements": [
		    {
		      "from": [ 0, 0, 0 ],
		      "to": [ 16, 16, 8 ],
		      "faces": {
		        "down":  { "texture": "#bottom", "cullface": "down" },
		        "up":    { "texture": "#top", "cullface": "up" },
		        "north": { "texture": "#side", "cullface": "north" },
		        "south": { "texture": "#side" },
		        "west":  { "texture": "#side", "cullface": "west" },
		        "east":  { "texture": "#side", "cullface": "east" }
		      }
		    }
		  ]
		}
		""";

	static String shapeless(String da, String a) {
		return """
			{
			  "type": "minecraft:crafting_shapeless",
			  "category": "building",
			  "ingredients": [
			    "%s"
			  ],
			  "result": {
			    "id": "%s"
			  }
			}
			""".formatted(da, a);
	}

	static String tag(List<String> valori) {
		return "{\n  \"replace\": false,\n  \"values\": [\n" + String.join(",\n", valori.stream().map(v -> "    \"" + v + "\"").toList()) + "\n  ]\n}\n";
	}

	static String lingua(Map<String, String> voci) {
		List<String> righe = new ArrayList<>();
		voci.forEach((k, v) -> righe.add("  \"" + k + "\": \"" + v.replace("\\", "\\\\").replace("\"", "\\\"") + "\""));
		return "{\n" + String.join(",\n", righe) + "\n}\n";
	}

	static String nome(Map<String, String> lingua, String blocco) {
		String n = lingua.get("block.minecraft." + blocco);
		if (n == null) {
			throw new IllegalStateException("Nome mancante per minecraft:" + blocco);
		}
		return n;
	}

	static void scrivi(String percorso, String testo) throws IOException {
		Path p = RES.resolve(percorso);
		Files.createDirectories(p.getParent());
		Files.writeString(p, testo, StandardCharsets.UTF_8);
		scritti++;
	}

	/** Controlla che texture, modelli e blocchi usati esistano davvero in questa versione di Minecraft. */
	static void controllaVanilla(Path jar, Map<String, String> en) throws IOException {
		List<String> mancanti = new ArrayList<>();
		try (ZipFile zip = new ZipFile(jar.toFile())) {
			for (M m : TUTTI) {
				for (String t : List.of(m.side, m.top, m.bottom)) {
					if (zip.getEntry("assets/minecraft/textures/block/" + t + ".png") == null) {
						mancanti.add("texture " + t);
					}
				}
				if (zip.getEntry("assets/minecraft/models/block/" + m.doppia + ".json") == null) {
					mancanti.add("modello " + m.doppia);
				}
				for (String b : m.lastra == null ? List.of(m.base) : List.of(m.base, m.lastra)) {
					if (!en.containsKey("block.minecraft." + b)) {
						mancanti.add("blocco " + b);
					}
				}
			}
		}
		if (!mancanti.isEmpty()) {
			throw new IllegalStateException("Non esistono in Minecraft: " + mancanti);
		}
	}

	/** Lettore minimo per i file di lingua (un oggetto JSON piatto di stringhe). */
	static Map<String, String> leggiLingua(Path file) throws IOException {
		String testo = Files.readString(file, StandardCharsets.UTF_8);
		Map<String, String> voci = new HashMap<>();
		Matcher mt = Pattern.compile("\"((?:[^\"\\\\]|\\\\.)*)\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"").matcher(testo);
		while (mt.find()) {
			voci.put(unescape(mt.group(1)), unescape(mt.group(2)));
		}
		return voci;
	}

	static String unescape(String s) {
		StringBuilder sb = new StringBuilder();
		for (int i = 0; i < s.length(); i++) {
			char c = s.charAt(i);
			if (c != '\\') {
				sb.append(c);
				continue;
			}
			char n = s.charAt(++i);
			switch (n) {
				case 'u' -> {
					sb.append((char) Integer.parseInt(s.substring(i + 1, i + 5), 16));
					i += 4;
				}
				case 'n' -> sb.append('\n');
				case 't' -> sb.append('\t');
				default -> sb.append(n);
			}
		}
		return sb.toString();
	}
}
