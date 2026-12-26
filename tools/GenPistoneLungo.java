import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;

/**
 * Genera texture (32x32), modelli e blockstate del pistone appiccicoso 1-2-3-4, partendo dalle texture vanilla del pistone.
 *
 * Uso, dalla cartella del progetto: java tools/GenPistoneLungo.java <cartella texture vanilla block>
 * (la cartella vanilla si ottiene estraendo assets/minecraft/textures/block dal jar di Minecraft)
 *
 * I modelli non usano la rotazione del blockstate: cosi' il numero sui lati resta dritto da qualsiasi parte guardi il pistone.
 */
public class GenPistoneLungo {
	static final Path ASSETS = Path.of("src/main/resources/assets/superpistoni");
	static final String[] DIRS = {"north", "south", "west", "east", "up", "down"};
	static final String[] EDGES = {"su", "destra", "giu", "sinistra"};
	static final String[][] DIGITS = {
		{"..#..", ".##..", "..#..", "..#..", "..#..", "..#..", ".###."},
		{".###.", "#...#", "....#", "...#.", "..#..", ".#...", "#####"},
		{".###.", "#...#", "....#", "..##.", "....#", "#...#", ".###."},
		{"...#.", "..##.", ".#.#.", "#..#.", "#####", "...#.", "...#."},
	};

	public static void main(String[] args) throws Exception {
		BufferedImage side = twice(ImageIO.read(new File(args[0], "piston_side.png")));
		BufferedImage bottom = twice(ImageIO.read(new File(args[0], "piston_bottom.png")));
		for (int n = 1; n <= 4; n++) {
			for (int turn = 0; turn < 4; turn++) {
				// la fascia di legno (4 pixel su 16) sta dalla parte della testa: il numero va al centro della pietra che resta
				BufferedImage img = turned(side, turn);
				int[] center = {turn == 1 ? 12 : turn == 3 ? 20 : 16, turn == 0 ? 20 : turn == 2 ? 12 : 16};
				digit(img, n, center[0], center[1]);
				write(img, "pistone_lungo_lato_" + n + "_" + EDGES[turn]);
			}
			BufferedImage back = turned(bottom, 0);
			digit(back, n, 16, 16);
			write(back, "pistone_lungo_dietro_" + n);
		}

		StringBuilder variants = new StringBuilder();
		for (String front : DIRS) {
			for (int n = 1; n <= 4; n++) {
				for (boolean open : new boolean[] {false, true}) {
					String name = "pistone_lungo_" + front + "_" + n + (open ? "_aperto" : "");
					json("models/block/" + name, base(front, n, open));
					variants.append(variants.isEmpty() ? "" : ",\n")
						.append("    \"extended=%s,facing=%s,lunghezza=%d\": { \"model\": \"superpistoni:block/%s\" }".formatted(open, front, n, name));
				}
			}
		}
		json("blockstates/pistone_lungo", "{\n  \"variants\": {\n" + variants + "\n  }\n}\n");
		json("items/pistone_lungo", "{\n  \"model\": {\n    \"type\": \"minecraft:model\",\n    \"model\": \"superpistoni:block/pistone_lungo_inventory\"\n  }\n}\n");
		json("models/block/pistone_lungo_inventory", """
			{
			  "parent": "minecraft:block/cube",
			  "textures": {
			    "particle": "minecraft:block/piston_side",
			    "up": "minecraft:block/piston_top_sticky",
			    "down": "minecraft:block/piston_bottom",
			    "north": "superpistoni:block/pistone_lungo_lato_4_su",
			    "south": "superpistoni:block/pistone_lungo_lato_4_su",
			    "west": "superpistoni:block/pistone_lungo_lato_4_su",
			    "east": "superpistoni:block/pistone_lungo_lato_4_su"
			  }
			}
			""");

		arm();
	}

	/** Base: cubo intero da chiusa, senza i 4 pixel della testa da aperta. */
	static String base(String front, int n, boolean open) {
		int[] from = {0, 0, 0};
		int[] to = {16, 16, 16};
		if (open) {
			switch (front) {
				case "north" -> from[2] = 4;
				case "south" -> to[2] = 12;
				case "west" -> from[0] = 4;
				case "east" -> to[0] = 12;
				case "up" -> to[1] = 12;
				default -> from[1] = 4;
			}
		}
		StringBuilder textures = new StringBuilder("    \"particle\": \"minecraft:block/piston_side\"");
		StringBuilder faces = new StringBuilder();
		boolean vertical = front.equals("up") || front.equals("down");
		for (String face : DIRS) {
			String texture;
			String uv = "[0, 0, 16, 16]";
			int rotation = 0;
			boolean cull = true;
			if (face.equals(front)) {
				texture = open ? "minecraft:block/piston_inner" : "minecraft:block/piston_top_sticky";
				cull = !open;
			} else if (face.equals(opposite(front))) {
				texture = "superpistoni:block/pistone_lungo_dietro_" + n;
				rotation = face.equals("down") ? 180 : 0;
			} else {
				String edge = "su";
				if (vertical) {
					edge = front.equals("up") ? "su" : "giu";
				} else if (face.equals("up")) {
					rotation = switch (front) { case "east" -> 90; case "south" -> 180; case "west" -> 270; default -> 0; };
				} else if (face.equals("down")) {
					rotation = switch (front) { case "east" -> 90; case "north" -> 180; case "west" -> 270; default -> 0; };
				} else {
					// a destra di chi guarda la faccia nord c'e' l'ovest, e cosi' via
					String right = switch (face) { case "north" -> "west"; case "west" -> "south"; case "south" -> "east"; default -> "north"; };
					edge = right.equals(front) ? "destra" : "sinistra";
				}
				texture = "superpistoni:block/pistone_lungo_lato_" + n + "_" + edge;
				if (open) {
					uv = switch (edge) { case "su" -> "[0, 4, 16, 16]"; case "giu" -> "[0, 0, 16, 12]"; case "sinistra" -> "[4, 0, 16, 16]"; default -> "[0, 0, 12, 16]"; };
				}
			}
			textures.append(",\n    \"").append(face).append("\": \"").append(texture).append('"');
			faces.append(faces.isEmpty() ? "" : ",\n").append("        \"").append(face).append("\": { \"uv\": ").append(uv).append(", \"texture\": \"#").append(face).append('"')
				.append(cull ? ", \"cullface\": \"" + face + "\"" : "").append(rotation == 0 ? "" : ", \"rotation\": " + rotation).append(" }");
		}
		return "{\n  \"parent\": \"minecraft:block/block\",\n  \"textures\": {\n" + textures + "\n  },\n  \"elements\": [\n    {\n"
			+ "      \"from\": [%d, %d, %d],\n      \"to\": [%d, %d, %d],\n".formatted(from[0], from[1], from[2], to[0], to[1], to[2])
			+ "      \"faces\": {\n" + faces + "\n      }\n    }\n  ]\n}\n";
	}

	static void arm() throws Exception {
		String[] parts = {"asta", "testa", "testa_esce", "testa_rientra"};
		String[] models = {"superpistoni:block/pistone_lungo_asta", "superpistoni:block/pistone_lungo_testa", "superpistoni:block/pistone_lungo_testa_esce", "superpistoni:block/pistone_lungo_testa_rientra"};
		StringBuilder variants = new StringBuilder();
		for (int i = 0; i < parts.length; i++) {
			for (String front : DIRS) {
				String turn = switch (front) { case "down" -> ", \"x\": 90"; case "up" -> ", \"x\": 270"; case "east" -> ", \"y\": 90"; case "south" -> ", \"y\": 180"; case "west" -> ", \"y\": 270"; default -> ""; };
				variants.append(variants.isEmpty() ? "" : ",\n").append("    \"facing=%s,pezzo=%s\": { \"model\": \"%s\"%s }".formatted(front, parts[i], models[i], turn));
			}
		}
		json("blockstates/braccio_pistone_lungo", "{\n  \"variants\": {\n" + variants + "\n  }\n}\n");
		// ogni pezzo entra di 4 pixel in quello dietro (serve nella base aperta, che e' piu' corta), un filo piu' sottile
		String joint = ",\n" + rod(6.05, 9.95, 16, 20);
		json("models/block/pistone_lungo_asta", model("", rod(6, 10, 0, 16) + joint));
		json("models/block/pistone_lungo_testa", model(PLATE + ",\n", rod(6, 10, 4, 16) + joint));
		// mentre esce l'asta della testa scorre dentro il pezzo gia' fermo: un filo piu' sottile, cosi' non sfarfalla
		json("models/block/pistone_lungo_testa_esce", model(PLATE + ",\n", rod(6.05, 9.95, 4, 16)));
		json("models/block/pistone_lungo_testa_rientra", model(PLATE + ",\n", rod(6, 10, 4, 16) + ",\n" + rod(6, 10, 16, 32)));
	}

	/** La piastra della testa, come in template_piston_head. */
	static final String PLATE = """
		    { "from": [0, 0, 0], "to": [16, 16, 4], "faces": {
		      "down": { "uv": [0, 0, 16, 4], "texture": "#side", "rotation": 180 },
		      "up": { "uv": [0, 0, 16, 4], "texture": "#side" },
		      "north": { "uv": [0, 0, 16, 16], "texture": "#platform" },
		      "south": { "uv": [0, 0, 16, 16], "texture": "#unsticky" },
		      "west": { "uv": [0, 0, 16, 4], "texture": "#side", "rotation": 270 },
		      "east": { "uv": [0, 0, 16, 4], "texture": "#side", "rotation": 90 }
		    } }""";

	static String rod(double a, double b, int z0, int z1) {
		int u = z1 - z0;
		return """
			    { "from": [%s, %s, %d], "to": [%s, %s, %d], "faces": {
			      "down": { "uv": [0, 0, %d, 4], "texture": "#side", "rotation": 90 },
			      "up": { "uv": [0, 0, %d, 4], "texture": "#side", "rotation": 270 },
			      "west": { "uv": [%d, 4, 0, 0], "texture": "#side" },
			      "east": { "uv": [0, 0, %d, 4], "texture": "#side" }
			    } }""".formatted(a, a, z0, b, b, z1, u, u, u, u);
	}

	static String model(String plate, String rods) {
		return "{\n  \"textures\": {\n    \"particle\": \"minecraft:block/piston_top_sticky\",\n    \"platform\": \"minecraft:block/piston_top_sticky\",\n"
			+ "    \"side\": \"minecraft:block/piston_side\",\n    \"unsticky\": \"minecraft:block/piston_top\"\n  },\n  \"elements\": [\n" + plate + rods + "\n  ]\n}\n";
	}

	static String opposite(String d) {
		return switch (d) { case "north" -> "south"; case "south" -> "north"; case "west" -> "east"; case "east" -> "west"; case "up" -> "down"; default -> "up"; };
	}

	/** Targhetta chiara col numero scuro (cifre 5x7 a grandezza doppia). */
	static void digit(BufferedImage img, int n, int cx, int cy) {
		for (int y = -9; y < 9; y++) {
			for (int x = -7; x < 7; x++) {
				boolean border = x == -7 || x == 6 || y == -9 || y == 8;
				img.setRGB(cx + x, cy + y, border ? 0xFF3C6E37 : 0xFFE9F2D8);
			}
		}
		for (int y = 0; y < 14; y++) {
			for (int x = 0; x < 10; x++) {
				if (DIGITS[n - 1][y / 2].charAt(x / 2) == '#') {
					img.setRGB(cx - 5 + x, cy - 7 + y, 0xFF1E3A1C);
				}
			}
		}
	}

	static BufferedImage twice(BufferedImage in) {
		BufferedImage out = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
		for (int y = 0; y < 32; y++) {
			for (int x = 0; x < 32; x++) {
				out.setRGB(x, y, in.getRGB(x * in.getWidth() / 32, y * in.getHeight() / 32));
			}
		}
		return out;
	}

	/** Copia girata in senso orario di {@code turns} quarti di giro. */
	static BufferedImage turned(BufferedImage in, int turns) {
		BufferedImage out = in;
		for (int t = 0; t < Math.max(1, turns); t++) {
			BufferedImage next = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
			for (int y = 0; y < 32; y++) {
				for (int x = 0; x < 32; x++) {
					if (turns == 0) {
						next.setRGB(x, y, out.getRGB(x, y));
					} else {
						next.setRGB(31 - y, x, out.getRGB(x, y));
					}
				}
			}
			out = next;
		}
		return out;
	}

	static void write(BufferedImage img, String name) throws Exception {
		ImageIO.write(img, "png", new File(ASSETS + "/textures/block/" + name + ".png"));
	}

	static void json(String name, String text) throws Exception {
		Files.writeString(ASSETS.resolve(name + ".json"), text);
	}
}
