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
 * Genera texture e file JSON dei pezzi delle navi (package it.finello76.minecraft.addon.nave): stati, modelli, oggetti,
 * bottini e ricette. Le traduzioni le scrive in build/navi-lingua-*.txt (da incollare nei file di lingua).
 *
 * Uso (dalla cartella principale del progetto):
 *   java tools/GenNavi.java
 *
 * Tutto e' deterministico (semi fissi). Le forme dei modelli devono restare uguali a quelle in ModNave / *Block.java.
 */
public class GenNavi {
	static final String NS = "superpistoni";
	static final Path RES = Path.of("src/main/resources");
	static final String[] FACING = { "north", "east", "south", "west" };
	static final Map<String, String[]> NOMI = new LinkedHashMap<>(); // chiave -> { italiano, inglese }

	/** Colori dello scafo: suffisso cubo, lastra, scalini; nome italiano m, f, pl; inglese; colore RGB. */
	static final Object[][] COLORI = {
		{ "", "", "", "", "", "", "", new int[] { 128, 88, 52 }, "legno" },
		{ "_rosso", "_rossa", "_rossi", " rosso", " rossa", " rossi", "Red ", new int[] { 168, 42, 36 }, "rosso" },
		{ "_blu", "_blu", "_blu", " blu", " blu", " blu", "Blue ", new int[] { 42, 72, 150 }, "blu" },
		{ "_bianco", "_bianca", "_bianchi", " bianco", " bianca", " bianchi", "White ", new int[] { 226, 222, 210 }, "bianco" },
		{ "_nero", "_nera", "_neri", " nero", " nera", " neri", "Black ", new int[] { 44, 40, 38 }, "nero" },
	};

	public static void main(String[] args) throws IOException {
		// ---------------------------------------------------------------- scafo
		for (Object[] c : COLORI) {
			String tex = "nave_scafo_" + c[8];
			png(tex, scafoImg((int[]) c[7], c[8].equals("legno")));
			String cubo = "cubo_galleggiante" + c[0];
			String lastra = "lastra_galleggiante" + c[1];
			String scalini = "scalini_galleggianti" + c[2];
			semplice(cubo, "minecraft:block/cube_all", "\"all\": \"" + NS + ":block/" + tex + "\"");
			oggetto(cubo, cubo, "Cubo galleggiante" + c[3], c[6] + "Floating Cube");
			bottino(cubo);
			lastra(lastra, tex, cubo);
			oggetto(lastra, lastra, "Lastra galleggiante" + c[4], c[6] + "Floating Slab");
			scalini(scalini, tex);
			oggetto(scalini, scalini, "Scalini galleggianti" + c[5], c[6] + "Floating Stairs");
			bottino(scalini);
		}
		png("nave_oblo", obloImg());
		semplice("oblo", "minecraft:block/cube_column",
			"\"end\": \"" + NS + ":block/nave_scafo_legno\", \"side\": \"" + NS + ":block/nave_oblo\"");
		oggetto("oblo", "oblo", "Oblò", "Porthole");
		bottino("oblo");

		// ---------------------------------------------------------------- timone
		png("nave_timone", timoneImg());
		modello("timone", Map.of("legno", NS + ":block/nave_scafo_legno", "ruota", NS + ":block/nave_timone", "base", "minecraft:block/dark_oak_planks"),
			"legno",
			el(4, 0, 5, 12, 2, 13, "all:#base", "down:#base:cull"),
			el(6, 2, 7, 10, 9, 11, "all:#legno"),
			el(7.5, 9.5, 5.5, 8.5, 10.5, 7, "all:#legno"),
			el(0, 2, 4.5, 16, 18, 5.5, "north:#ruota:16,0,0,16", "south:#ruota:0,0,16,16"));
		girevole("timone", "timone");
		oggetto("timone", "timone", "Timone", "Ship's Wheel");
		bottino("timone");

		// ---------------------------------------------------------------- albero (palo)
		modello("albero", Map.of("side", "minecraft:block/stripped_spruce_log", "end", "minecraft:block/stripped_spruce_log_top"), "side",
			el(5, 0, 5, 11, 16, 11, "north:#side:5,0,11,16", "south:#side:5,0,11,16", "east:#side:5,0,11,16", "west:#side:5,0,11,16",
				"up:#end:5,5,11,11:cull", "down:#end:5,5,11,11:cull"));
		// il braccio verso un albero vicino (fatto per nord, all'altezza dei pennoni)
		modello("albero_braccio", Map.of("side", "minecraft:block/stripped_spruce_log"), "side",
			el(5, 5, 0, 11, 11, 5, "east:#side:0,5,5,11", "west:#side:11,5,16,11", "up:#side:5,0,11,5", "down:#side:5,11,11,16", "north:#side:5,5,11,11:cull"));
		scrivi("assets/" + NS + "/blockstates/albero.json", """
			{
			  "multipart": [
			    { "when": { "axis": "x" }, "apply": { "model": "%1$s:block/albero", "x": 90, "y": 90 } },
			    { "when": { "axis": "y" }, "apply": { "model": "%1$s:block/albero" } },
			    { "when": { "axis": "z" }, "apply": { "model": "%1$s:block/albero", "x": 90 } },
			    { "when": { "north": "true", "axis": "x|y" }, "apply": { "model": "%1$s:block/albero_braccio" } },
			    { "when": { "east": "true", "axis": "y|z" }, "apply": { "model": "%1$s:block/albero_braccio", "y": 90 } },
			    { "when": { "south": "true", "axis": "x|y" }, "apply": { "model": "%1$s:block/albero_braccio", "y": 180 } },
			    { "when": { "west": "true", "axis": "y|z" }, "apply": { "model": "%1$s:block/albero_braccio", "y": 270 } }
			  ]
			}
			""".formatted(NS));
		oggetto("albero", "albero", "Albero della nave", "Ship Mast");
		bottino("albero");

		// ---------------------------------------------------------------- parapetto (staccionata di bordo)
		for (String[] m : new String[][] { { "parapetto_post", "fence_post" }, { "parapetto_side", "fence_side" }, { "parapetto_inventory", "fence_inventory" } }) {
			scrivi("assets/" + NS + "/models/block/" + m[0] + ".json", """
				{
				  "parent": "minecraft:block/%s",
				  "textures": { "texture": "%s:block/nave_scafo_legno" }
				}
				""".formatted(m[1], NS));
		}
		scrivi("assets/" + NS + "/blockstates/parapetto.json", """
			{
			  "multipart": [
			    { "apply": { "model": "%1$s:block/parapetto_post" } },
			    { "when": { "north": "true" }, "apply": { "model": "%1$s:block/parapetto_side", "uvlock": true } },
			    { "when": { "east": "true" }, "apply": { "model": "%1$s:block/parapetto_side", "y": 90, "uvlock": true } },
			    { "when": { "south": "true" }, "apply": { "model": "%1$s:block/parapetto_side", "y": 180, "uvlock": true } },
			    { "when": { "west": "true" }, "apply": { "model": "%1$s:block/parapetto_side", "y": 270, "uvlock": true } }
			  ]
			}
			""".formatted(NS));
		oggetto("parapetto", "parapetto_inventory", "Parapetto", "Ship Railing");
		bottino("parapetto");

		// ---------------------------------------------------------------- vele e sartiame
		String[][] vele = {
			{ "vela_bianca", "Vela bianca", "White Sail" },
			{ "vela_rossa", "Vela rossa", "Red Sail" },
			{ "vela_a_strisce", "Vela a strisce", "Striped Sail" },
			{ "vela_nera", "Vela nera", "Black Sail" },
		};
		png("nave_vela_bianca", velaImg(new int[] { 238, 232, 212 }, null));
		png("nave_vela_rossa", velaImg(new int[] { 178, 46, 40 }, null));
		png("nave_vela_a_strisce", velaImg(new int[] { 238, 232, 212 }, new int[] { 178, 46, 40 }));
		png("nave_vela_nera", velaImg(new int[] { 42, 42, 46 }, null));
		for (String[] v : vele) {
			pannello(v[0], "nave_" + v[0]);
			oggetto(v[0], v[0], v[1], v[2]);
			bottino(v[0]);
		}
		png("nave_sartiame", sartiameImg());
		pannello("sartiame", "nave_sartiame");
		oggetto("sartiame", "sartiame", "Sartiame", "Rigging");
		bottino("sartiame");

		// ---------------------------------------------------------------- bandiere
		png("nave_bandiera_pirata", bandieraPirataImg());
		png("nave_bandiera_italiana", bandieraItalianaImg());
		for (String[] b : new String[][] { { "bandiera_pirata", "Bandiera dei pirati", "Pirate Flag" }, { "bandiera_italiana", "Bandiera italiana", "Italian Flag" } }) {
			modello(b[0], Map.of("palo", "minecraft:block/stripped_spruce_log", "pomo", "minecraft:block/gold_block", "stoffa", NS + ":block/nave_" + b[0]), "palo",
				el(7, 0, 7, 9, 16, 9, "north:#palo:7,0,9,16", "south:#palo:7,0,9,16", "east:#palo:7,0,9,16", "west:#palo:7,0,9,16", "down:#palo:7,7,9,9:cull"),
				el(6.5, 16, 6.5, 9.5, 17, 9.5, "all:#pomo"),
				el(9, 6, 7.75, 25, 16, 8.25, "north:#stoffa:16,0,0,10", "south:#stoffa:0,0,16,10",
					"up:#stoffa:0,0,16,1", "down:#stoffa:0,9,16,10", "east:#stoffa:15,0,16,10"));
			girevole(b[0], b[0]);
			oggetto(b[0], b[0], b[1], b[2]);
			bottino(b[0]);
		}

		// ---------------------------------------------------------------- ancora
		png("nave_ancora", ancoraImg());
		modello("ancora", Map.of("ancora", NS + ":block/nave_ancora"), "ancora",
			el(0, 0, 14.5, 16, 16, 15.5, "north:#ancora:0,0,16,16", "south:#ancora:16,0,0,16"));
		girevole("ancora", "ancora");
		oggetto("ancora", "ancora", "Ancora", "Anchor");
		bottino("ancora");

		// ---------------------------------------------------------------- cannone
		png("nave_cannone", ferroImg());
		modello("cannone", Map.of("affusto", "minecraft:block/dark_oak_planks", "ruote", "minecraft:block/dark_oak_log", "ferro", NS + ":block/nave_cannone"),
			"ferro",
			el(3, 0, 3, 13, 4, 14, "all:#affusto", "down:#affusto:cull"),
			el(2, 0, 3.5, 3, 4, 7.5, "all:#ruote"),
			el(13, 0, 3.5, 14, 4, 7.5, "all:#ruote"),
			el(2, 0, 9.5, 3, 4, 13.5, "all:#ruote"),
			el(13, 0, 9.5, 14, 4, 13.5, "all:#ruote"),
			el(5, 4, 1, 11, 10, 13, "all:#ferro"),
			el(4.5, 3.5, 0, 11.5, 10.5, 1.5, "all:#ferro"),
			el(6.5, 5.5, 13, 9.5, 8.5, 15.5, "all:#ferro"));
		girevole("cannone", "cannone");
		oggetto("cannone", "cannone", "Cannone", "Cannon");
		bottino("cannone");

		// ---------------------------------------------------------------- palla di cannone (oggetto)
		Path p = RES.resolve("assets/" + NS + "/textures/item/palla_di_cannone.png");
		Files.createDirectories(p.getParent());
		ImageIO.write(pallaImg(), "png", p.toFile());
		scrivi("assets/" + NS + "/models/item/palla_di_cannone.json", """
			{
			  "parent": "minecraft:item/generated",
			  "textures": { "layer0": "%s:item/palla_di_cannone" }
			}
			""".formatted(NS));
		scrivi("assets/" + NS + "/items/palla_di_cannone.json", """
			{
			  "model": {
			    "type": "minecraft:model",
			    "model": "%s:item/palla_di_cannone"
			  }
			}
			""".formatted(NS));

		// ---------------------------------------------------------------- ricette
		ricetta("cubo_galleggiante", new String[] { "PPP", "PKP", "PPP" }, "\"P\": \"#minecraft:planks\", \"K\": \"minecraft:dried_kelp\"", 8);
		for (Object[] c : COLORI) {
			String cubo = "cubo_galleggiante" + c[0];
			if (!c[8].equals("legno")) {
				String tinta = switch ((String) c[8]) {
					case "rosso" -> "red_dye";
					case "blu" -> "blue_dye";
					case "bianco" -> "white_dye";
					default -> "black_dye";
				};
				ricetta(cubo, new String[] { "CCC", "CTC", "CCC" }, "\"C\": \"" + NS + ":cubo_galleggiante\", \"T\": \"minecraft:" + tinta + "\"", 8);
			}
			String chiave = "\"C\": \"" + NS + ":" + cubo + "\"";
			ricetta("lastra_galleggiante" + c[1], new String[] { "CCC" }, chiave, 6);
			ricetta("scalini_galleggianti" + c[2], new String[] { "C  ", "CC ", "CCC" }, chiave, 4);
		}
		senzaForma("oblo", 1, NS + ":cubo_galleggiante", "minecraft:glass_pane");
		ricetta("timone", new String[] { " S ", "SCS", " S " }, "\"S\": \"minecraft:stick\", \"C\": \"" + NS + ":cubo_galleggiante\"", 1);
		ricetta("albero", new String[] { "L", "L", "L" }, "\"L\": \"minecraft:stripped_spruce_log\"", 6);
		ricetta("parapetto", new String[] { "CSC", "CSC" }, "\"S\": \"minecraft:stick\", \"C\": \"" + NS + ":cubo_galleggiante\"", 3);
		ricetta("vela_bianca", new String[] { "WWW", "WWW" }, "\"W\": \"minecraft:white_wool\"", 6);
		ricetta("vela_rossa", new String[] { "WWW", "WWW" }, "\"W\": \"minecraft:red_wool\"", 6);
		ricetta("vela_nera", new String[] { "WWW", "WWW" }, "\"W\": \"minecraft:black_wool\"", 6);
		ricetta("vela_a_strisce", new String[] { "RWR", "RWR" }, "\"W\": \"minecraft:white_wool\", \"R\": \"minecraft:red_wool\"", 6);
		ricetta("sartiame", new String[] { "S S", " S ", "S S" }, "\"S\": \"minecraft:string\"", 4);
		senzaForma("bandiera_pirata", 1, "minecraft:stick", "minecraft:black_wool", "minecraft:bone");
		senzaForma("bandiera_italiana", 1, "minecraft:stick", "minecraft:green_wool", "minecraft:white_wool", "minecraft:red_wool");
		ricetta("ancora", new String[] { " I ", "III", "I I" }, "\"I\": \"minecraft:iron_ingot\"", 1);
		ricetta("cannone", new String[] { "III", "LGL" }, "\"I\": \"minecraft:iron_ingot\", \"G\": \"minecraft:gunpowder\", \"L\": \"#minecraft:logs\"", 1);
		senzaForma("palla_di_cannone", 4, "minecraft:iron_ingot", "minecraft:gunpowder");

		// ---------------------------------------------------------------- traduzioni da incollare
		NOMI.put("item.palla_di_cannone", new String[] { "Palla di cannone", "Cannonball" });
		NOMI.put("entity.nave", new String[] { "Nave", "Ship" });
		NOMI.put("nave.manca_timone", new String[] { "Clicca sul timone per salpare!", "Click the ship's wheel to set sail!" });
		NOMI.put("nave.manca_scafo", new String[] { "La nave non ha lo scafo! Costruiscila con i cubi galleggianti.", "This ship has no hull! Build it with Floating Cubes." });
		NOMI.put("nave.non_in_acqua", new String[] { "La nave deve toccare l'acqua per salpare!", "The ship must touch the water to set sail!" });
		NOMI.put("nave.troppo_grande", new String[] { "Nave troppo grande, oppure è attaccata al molo o a una casa: staccala!", "Ship too big, or it is touching a pier or a house: move it away!" });
		NOMI.put("nave.comandi", new String[] { "W avanti · S indietro · A e D timone · Spazio cannoni · Shift per scendere", "W forward · S back · A and D steer · Space cannons · Shift to get off" });
		NOMI.put("nave.niente_parcheggio", new String[] { "Qui non c'è posto per ormeggiare! Cliccala per risalire e spostala un po'.", "No room to moor here! Click the ship to get back on and move it a bit." });
		lingua("it", 0);
		lingua("en", 1);
		System.out.println("Fatto: " + NOMI.size() + " traduzioni.");
	}

	// ================================================================ modelli

	/** Un elemento del modello: facce "lato:#texture[:u1,v1,u2,v2][:cull]", "all:..." per tutte e 6. */
	static String el(double x1, double y1, double z1, double x2, double y2, double z2, String... facce) {
		Map<String, String> f = new LinkedHashMap<>();
		for (String faccia : facce) {
			String[] parti = faccia.split(":");
			List<String> lati = parti[0].equals("all") ? List.of("north", "south", "east", "west", "up", "down") : List.of(parti[0]);
			String uv = null;
			boolean cull = false;
			for (int i = 2; i < parti.length; i++) {
				if (parti[i].equals("cull")) {
					cull = true;
				} else {
					uv = parti[i];
				}
			}
			for (String lato : lati) {
				StringBuilder s = new StringBuilder("\"texture\": \"" + parti[1] + "\"");
				if (uv != null) {
					s.append(", \"uv\": [ ").append(uv.replace(",", ", ")).append(" ]");
				}
				if (cull) {
					s.append(", \"cullface\": \"").append(lato).append('"');
				}
				f.put(lato, s.toString());
			}
		}
		StringBuilder s = new StringBuilder();
		s.append("    {\n      \"from\": [ ").append(n(x1)).append(", ").append(n(y1)).append(", ").append(n(z1)).append(" ],\n");
		s.append("      \"to\": [ ").append(n(x2)).append(", ").append(n(y2)).append(", ").append(n(z2)).append(" ],\n");
		s.append("      \"faces\": {\n");
		int i = 0;
		for (var e : f.entrySet()) {
			s.append("        \"").append(e.getKey()).append("\": { ").append(e.getValue()).append(" }").append(++i < f.size() ? ",\n" : "\n");
		}
		return s.append("      }\n    }").toString();
	}

	static void modello(String nome, Map<String, String> texture, String particle, String... elementi) throws IOException {
		StringBuilder t = new StringBuilder("    \"particle\": \"" + texture.get(particle) + "\"");
		for (var e : new java.util.TreeMap<>(texture).entrySet()) {
			t.append(",\n    \"").append(e.getKey()).append("\": \"").append(e.getValue()).append('"');
		}
		scrivi("assets/" + NS + "/models/block/" + nome + ".json", "{\n  \"parent\": \"minecraft:block/block\",\n  \"textures\": {\n" + t
			+ "\n  },\n  \"elements\": [\n" + String.join(",\n", elementi) + "\n  ]\n}\n");
	}

	/** Blockstate con FACING orizzontale: il modello e' fatto per nord e girato per le altre direzioni. */
	static void girevole(String nome, String modello) throws IOException {
		List<String> v = new ArrayList<>();
		for (int f = 0; f < 4; f++) {
			v.add("    \"facing=" + FACING[f] + "\": { \"model\": \"" + NS + ":block/" + modello + "\"" + (f == 0 ? "" : ", \"y\": " + f * 90) + " }");
		}
		scrivi("assets/" + NS + "/blockstates/" + nome + ".json", "{\n  \"variants\": {\n" + String.join(",\n", v) + "\n  }\n}\n");
	}

	/** Un pannello sottile di stoffa in mezzo al blocco (vele, sartiame). */
	static void pannello(String nome, String texture) throws IOException {
		modello(nome, Map.of("t", NS + ":block/" + texture), "t",
			el(0, 0, 7.5, 16, 16, 8.5, "north:#t:16,0,0,16", "south:#t:0,0,16,16", "up:#t:0,0,16,1", "down:#t:0,15,16,16",
				"east:#t:15,0,16,16", "west:#t:0,0,1,16"));
		girevole(nome, nome);
	}

	static void semplice(String nome, String parent, String texture) throws IOException {
		scrivi("assets/" + NS + "/blockstates/" + nome + ".json", """
			{
			  "variants": {
			    "": { "model": "%s:block/%s" }
			  }
			}
			""".formatted(NS, nome));
		scrivi("assets/" + NS + "/models/block/" + nome + ".json", """
			{
			  "parent": "%s",
			  "textures": { %s }
			}
			""".formatted(parent, texture));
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
		NOMI.put("block." + nome, new String[] { it, en });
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

	static void senzaForma(String risultato, int quanti, String... ingredienti) throws IOException {
		StringBuilder s = new StringBuilder();
		for (int i = 0; i < ingredienti.length; i++) {
			s.append("    \"").append(ingredienti[i]).append('"').append(i + 1 < ingredienti.length ? ",\n" : "\n");
		}
		scrivi("data/" + NS + "/recipe/" + risultato + ".json", """
			{
			  "type": "minecraft:crafting_shapeless",
			  "category": "building",
			  "ingredients": [
			%s  ],
			  "result": {
			    "count": %d,
			    "id": "%s:%s"
			  }
			}
			""".formatted(s, quanti, NS, risultato));
	}

	static void lingua(String file, int col) throws IOException {
		StringBuilder s = new StringBuilder();
		for (var e : NOMI.entrySet()) {
			String k = e.getKey();
			String chiave = k.startsWith("block.") || k.startsWith("item.") || k.startsWith("entity.") ? k.replaceFirst("\\.", "." + NS + ".") : k;
			s.append("  \"").append(chiave).append("\": \"").append(e.getValue()[col]).append("\",\n");
		}
		Path p = Path.of("build/navi-lingua-" + file + ".txt");
		Files.createDirectories(p.getParent());
		Files.writeString(p, s.toString(), StandardCharsets.UTF_8);
	}

	// ================================================================ texture

	/** Fasciame: 4 tavole orizzontali con le giunture sfalsate e i chiodi; dipinto o di legno. */
	static BufferedImage scafoImg(int[] c, boolean legno) {
		Random r = new Random(1492 + c[0] * 7 + c[1]);
		BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		int[] giunture = { 3, 11, 7, 14 };
		for (int t = 0; t < 4; t++) {
			int tono = r.nextInt(17) - 8;
			for (int y = t * 4; y < t * 4 + 4; y++) {
				for (int x = 0; x < 16; x++) {
					int venatura = legno ? (int) Math.round(Math.sin((x + t * 5) * 0.9 + y * 2.1) * 6) : 0;
					int d = r.nextInt(legno ? 9 : 5) - (legno ? 4 : 2) + tono + venatura;
					int ombra = y == t * 4 + 3 ? -42 : y == t * 4 ? 10 : 0; // fessura scura sotto ogni tavola
					img.setRGB(x, y, rgb(c[0] + d + ombra, c[1] + d + ombra, c[2] + d + ombra));
				}
				int g = giunture[t];
				img.setRGB(g, y, rgb(c[0] - 45, c[1] - 45, c[2] - 45));
			}
		}
		return img;
	}

	/** Oblo': il fasciame di legno con una finestrella rotonda di ottone e vetro. */
	static BufferedImage obloImg() {
		BufferedImage img = scafoImg(new int[] { 128, 88, 52 }, true);
		for (int y = 0; y < 16; y++) {
			for (int x = 0; x < 16; x++) {
				double d = Math.hypot(x - 7.5, y - 7.5);
				if (d <= 4.2) {
					boolean luce = (x - y == -2 || x - y == -1) && d < 3.4 && x < 8;
					img.setRGB(x, y, luce ? rgb(200, 230, 245) : rgb(70 + y * 4, 120 + y * 4, 165 + y * 3));
				} else if (d <= 5.6) {
					int b = y < 7 ? 25 : y > 9 ? -25 : 0;
					img.setRGB(x, y, rgb(205 + b, 160 + b, 64 + b / 2));
				} else if (d <= 6.3) {
					img.setRGB(x, y, rgb(60, 42, 26));
				}
			}
		}
		return img;
	}

	/** Ruota del timone: cerchio con 8 raggi e 8 maniglie, mozzo d'ottone; il resto trasparente. */
	static BufferedImage timoneImg() {
		BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		int legno = rgb(118, 74, 38);
		int scuro = rgb(84, 50, 24);
		for (int y = 0; y < 16; y++) {
			for (int x = 0; x < 16; x++) {
				double dx = x - 7.5;
				double dy = y - 7.5;
				double d = Math.hypot(dx, dy);
				double a = Math.toDegrees(Math.atan2(dy, dx));
				double dalRaggio = Math.abs(((a % 45) + 45 + 22.5) % 45 - 22.5); // gradi dal raggio piu' vicino
				double distanzaRaggio = Math.sin(Math.toRadians(dalRaggio)) * d;
				if (d <= 1.3) {
					img.setRGB(x, y, rgb(214, 170, 70));
				} else if (d >= 5.0 && d <= 6.3) {
					img.setRGB(x, y, d > 5.8 ? scuro : legno);
				} else if (distanzaRaggio < 0.55 && d < 5.0) {
					img.setRGB(x, y, legno);
				} else if (distanzaRaggio < 0.7 && d > 6.3 && d < 8.0) {
					img.setRGB(x, y, d > 7.0 ? scuro : legno); // maniglia
				}
			}
		}
		return img;
	}

	/** Tela della vela: cuciture orizzontali ogni 4 pixel; con il secondo colore fa le strisce verticali. */
	static BufferedImage velaImg(int[] c, int[] strisce) {
		Random r = new Random(1571 + c[0]);
		BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		for (int y = 0; y < 16; y++) {
			for (int x = 0; x < 16; x++) {
				int[] base = strisce != null && (x / 4) % 2 == 1 ? strisce : c;
				int d = r.nextInt(7) - 3;
				int cucitura = y % 4 == 3 ? -18 : 0;
				img.setRGB(x, y, rgb(base[0] + d + cucitura, base[1] + d + cucitura, base[2] + d + cucitura));
			}
		}
		return img;
	}

	/** Sartiame: corde verticali e orizzontali (ogni 8 pixel) con i nodi; il resto trasparente. */
	static BufferedImage sartiameImg() {
		BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		for (int y = 0; y < 16; y++) {
			for (int x = 0; x < 16; x++) {
				boolean v = x % 8 == 3;
				boolean o = y % 8 == 3;
				if (v && o) {
					img.setRGB(x, y, rgb(88, 62, 34));
				} else if (v || o) {
					int t = ((v ? y : x) % 2 == 0) ? 10 : -6; // la treccia della corda
					img.setRGB(x, y, rgb(150 + t, 116 + t, 70 + t));
				}
			}
		}
		return img;
	}

	static BufferedImage bandieraPirataImg() {
		String[] disegno = {
			"................",
			"......XXXX......",
			".....XXXXXX.....",
			".....X.XX.X.....",
			".....XXXXXX.....",
			"......X..X......",
			"..X...XXXX...X..",
			"...XX......XX...",
			".....XX..XX.....",
			"...XX......XX...",
		};
		BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		for (int y = 0; y < 10; y++) {
			if (disegno[y].length() != 16) {
				throw new IllegalStateException("riga " + y);
			}
			for (int x = 0; x < 16; x++) {
				img.setRGB(x, y, disegno[y].charAt(x) == 'X' ? rgb(236, 232, 220) : rgb(24 + (x + y) % 3 * 3, 24, 28));
			}
		}
		return img;
	}

	static BufferedImage bandieraItalianaImg() {
		BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		for (int y = 0; y < 10; y++) {
			for (int x = 0; x < 16; x++) {
				int d = (x * 7 + y * 3) % 5 - 2;
				img.setRGB(x, y, x < 5 ? rgb(0 + d, 140 + d, 69 + d) : x < 11 ? rgb(244 + d, 245 + d, 240 + d) : rgb(205 + d, 42 + d, 52 + d));
			}
		}
		return img;
	}

	static BufferedImage ancoraImg() {
		String[] disegno = {
			".......XX.......",
			"......X..X......",
			".......XX.......",
			"....XXXXXXXX....",
			".......XX.......",
			".......XX.......",
			".......XX.......",
			".......XX.......",
			".......XX.......",
			".......XX.......",
			".X.....XX.....X.",
			"XXX....XX....XXX",
			".XX....XX....XX.",
			"..XX...XX...XX..",
			"...XXXXXXXXXX...",
			".....XXXXXX.....",
		};
		BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		for (int y = 0; y < 16; y++) {
			if (disegno[y].length() != 16) {
				throw new IllegalStateException("riga " + y);
			}
			for (int x = 0; x < 16; x++) {
				if (disegno[y].charAt(x) == 'X') {
					boolean luce = x > 0 && disegno[y].charAt(x - 1) == '.';
					img.setRGB(x, y, luce ? rgb(120, 122, 130) : rgb(62, 63, 70));
				}
			}
		}
		return img;
	}

	/** Ferro scuro del cannone, con qualche riflesso. */
	static BufferedImage ferroImg() {
		Random r = new Random(1805);
		BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		for (int y = 0; y < 16; y++) {
			for (int x = 0; x < 16; x++) {
				int d = r.nextInt(9) - 4;
				int riflesso = y % 8 == 2 ? 22 : y % 8 == 6 ? -10 : 0;
				img.setRGB(x, y, rgb(58 + d + riflesso, 58 + d + riflesso, 64 + d + riflesso));
			}
		}
		return img;
	}

	static BufferedImage pallaImg() {
		BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		for (int y = 0; y < 16; y++) {
			for (int x = 0; x < 16; x++) {
				double d = Math.hypot(x - 7.5, y - 8.5);
				if (d <= 5.6) {
					double luce = Math.max(0, 1 - Math.hypot(x - 5.5, y - 6.5) / 4.5);
					int v = (int) (40 + 90 * luce * luce);
					img.setRGB(x, y, d > 4.9 ? rgb(18, 18, 22) : rgb(v, v, v + 6));
				}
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
