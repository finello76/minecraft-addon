import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Random;
import javax.imageio.ImageIO;

/**
 * Genera texture (32x32), modelli e blockstate del cubo appiccicoso.
 * Uso, dalla cartella del progetto: java tools/GenCuboAppiccicoso.java
 *
 * Le facce coi numeri restano sempre dritte; la fascia di gelatina sul bordo indica dov'e' la faccia verde ("avanti").
 * La posizione dei numeri deve corrispondere a StickyCubeBlock.numberAt.
 */
public class GenCuboAppiccicoso {
	static final Path ASSETS = Path.of("src/main/resources/assets/superpistoni");
	static final int N = 32;
	static final String[] DIRS = {"north", "south", "west", "east", "up", "down"};
	static final String[][] DIGITS = {
		{".#.", "##.", ".#.", ".#.", "###"},
		{"##.", "..#", ".#.", "#..", "###"},
		{"##.", "..#", ".#.", "..#", "##."},
		{"#.#", "#.#", "###", "..#", "..#"},
	};

	public static void main(String[] args) throws Exception {
		write(front(), "cubo_appiccicoso_davanti");
		for (int lit = 1; lit <= 4; lit++) {
			for (String edge : new String[] {"dietro", "su", "giu", "sinistra", "destra"}) {
				write(numbers(lit, edge), "cubo_appiccicoso_" + lit + "_" + edge);
			}
		}

		StringBuilder variants = new StringBuilder();
		for (String front : DIRS) {
			for (int lit = 1; lit <= 4; lit++) {
				String name = "cubo_appiccicoso_" + front + "_" + lit;
				json("models/block/" + name, model(front, lit));
				variants.append(variants.isEmpty() ? "" : ",\n")
					.append("    \"facing=%s,passi=%d\": { \"model\": \"superpistoni:block/%s\" }".formatted(front, lit, name));
			}
		}
		json("blockstates/cubo_appiccicoso", "{\n  \"variants\": {\n" + variants + "\n  }\n}\n");
		json("items/cubo_appiccicoso", """
			{
			  "model": {
			    "type": "minecraft:model",
			    "model": "superpistoni:block/cubo_appiccicoso_%s_1"
			  }
			}
			""".formatted("east"));
	}

	static String model(String front, int lit) {
		StringBuilder textures = new StringBuilder("    \"particle\": \"superpistoni:block/cubo_appiccicoso_davanti\"");
		StringBuilder faces = new StringBuilder();
		boolean vertical = front.equals("up") || front.equals("down");
		for (String face : DIRS) {
			String texture;
			int rotation = 0;
			if (face.equals(front)) {
				texture = "davanti";
			} else if (face.equals(opposite(front))) {
				texture = lit + "_dietro";
				// visto da sotto il disegno ha il sud in alto: lo gira per avere il nord in alto come sopra
				rotation = face.equals("down") ? 180 : 0;
			} else if (vertical) {
				texture = lit + (front.equals("up") ? "_su" : "_giu");
			} else if (face.equals("up")) {
				texture = lit + "_su";
				rotation = switch (front) { case "east" -> 90; case "south" -> 180; case "west" -> 270; default -> 0; };
			} else if (face.equals("down")) {
				texture = lit + "_su";
				rotation = switch (front) { case "east" -> 90; case "north" -> 180; case "west" -> 270; default -> 0; };
			} else {
				// facce laterali: a destra di chi guarda la faccia nord c'e' l'ovest, e cosi' via
				String right = switch (face) { case "north" -> "west"; case "west" -> "south"; case "south" -> "east"; default -> "north"; };
				texture = lit + (right.equals(front) ? "_destra" : "_sinistra");
			}
			textures.append(",\n    \"").append(face).append("\": \"superpistoni:block/cubo_appiccicoso_").append(texture).append('"');
			faces.append(faces.isEmpty() ? "" : ",\n")
				.append("        \"%s\": { \"texture\": \"#%s\", \"cullface\": \"%s\"%s }".formatted(face, face, face, rotation == 0 ? "" : ", \"rotation\": " + rotation));
		}
		return "{\n  \"parent\": \"minecraft:block/block\",\n  \"textures\": {\n" + textures + "\n  },\n  \"elements\": [\n    {\n"
			+ "      \"from\": [0, 0, 0],\n      \"to\": [16, 16, 16],\n      \"faces\": {\n" + faces + "\n      }\n    }\n  ]\n}\n";
	}

	static String opposite(String d) {
		return switch (d) { case "north" -> "south"; case "south" -> "north"; case "west" -> "east"; case "east" -> "west"; case "up" -> "down"; default -> "up"; };
	}

	/** Quattro pulsanti coi numeri (quello scelto e' giallo) e, sul bordo verso "avanti", la gelatina verde che cola. */
	static BufferedImage numbers(int lit, String edge) {
		BufferedImage img = new BufferedImage(N, N, BufferedImage.TYPE_INT_ARGB);
		Random rnd = new Random(11);
		for (int y = 0; y < N; y++) {
			for (int x = 0; x < N; x++) {
				int d = Math.min(Math.min(x, y), Math.min(N - 1 - x, N - 1 - y));
				int v = rnd.nextInt(8);
				img.setRGB(x, y, d == 0 ? rgb(38, 92, 48) : rgb(58 + v, 128 + v, 70 + v));
			}
		}
		for (int n = 1; n <= 4; n++) {
			button(img, (n - 1) % 2 == 0 ? 3 : 17, n <= 2 ? 3 : 17, n, n == lit);
		}
		// gelatina: disegnata sul bordo alto e poi girata verso il bordo giusto
		int[] drip = {4, 4, 3, 3, 2, 2, 3, 5, 6, 5, 3, 2, 2, 3, 4, 4, 3, 2, 2, 3, 3, 2, 2, 4, 5, 5, 3, 2, 2, 3, 4, 4};
		for (int i = 0; i < N && !edge.equals("dietro"); i++) {
			for (int k = 0; k < drip[i]; k++) {
				int color = k == drip[i] - 1 ? rgb(72, 168, 60) : k == 0 ? rgb(170, 240, 140) : rgb(120, 214, 96);
				switch (edge) {
					case "su" -> img.setRGB(i, k, color);
					case "giu" -> img.setRGB(i, N - 1 - k, color);
					case "sinistra" -> img.setRGB(k, i, color);
					default -> img.setRGB(N - 1 - k, i, color);
				}
			}
		}
		return img;
	}

	static void button(BufferedImage img, int x0, int y0, int number, boolean lit) {
		int size = 12;
		for (int y = 0; y < size; y++) {
			for (int x = 0; x < size; x++) {
				boolean light = x == 0 || y == 0;
				boolean dark = x == size - 1 || y == size - 1;
				int color = lit
					? dark ? rgb(196, 138, 20) : light ? rgb(255, 244, 170) : rgb(255, 214, 64)
					: dark ? rgb(150, 160, 150) : light ? rgb(255, 255, 255) : rgb(228, 236, 226);
				img.setRGB(x0 + x, y0 + y, color);
			}
		}
		for (int y = 0; y < 10; y++) {
			for (int x = 0; x < 6; x++) {
				if (DIGITS[number - 1][y / 2].charAt(x / 2) == '#') {
					img.setRGB(x0 + 3 + x, y0 + 1 + y, rgb(28, 60, 36));
				}
			}
		}
	}

	/** Faccia appiccicosa: gelatina verde con le bollicine. */
	static BufferedImage front() {
		BufferedImage img = new BufferedImage(N, N, BufferedImage.TYPE_INT_ARGB);
		Random rnd = new Random(5);
		for (int y = 0; y < N; y++) {
			for (int x = 0; x < N; x++) {
				int d = Math.min(Math.min(x, y), Math.min(N - 1 - x, N - 1 - y));
				int v = rnd.nextInt(8);
				img.setRGB(x, y, d == 0 ? rgb(170, 240, 140) : d < 4 ? rgb(120 + v, 214, 96 + v) : d == 4 ? rgb(72, 168, 60) : rgb(96 + v, 192 + v, 78 + v));
			}
		}
		int[][] bubbles = {{9, 9, 3}, {21, 11, 4}, {12, 21, 4}, {23, 23, 2}, {17, 16, 1}};
		for (int[] b : bubbles) {
			for (int y = -b[2]; y <= b[2]; y++) {
				for (int x = -b[2]; x <= b[2]; x++) {
					double r = Math.sqrt(x * x + y * y);
					if (r <= b[2] + 0.3) {
						img.setRGB(b[0] + x, b[1] + y, r > b[2] - 0.8 ? rgb(66, 156, 56) : x + y < -b[2] * 0.6 ? rgb(225, 255, 210) : rgb(140, 228, 116));
					}
				}
			}
		}
		return img;
	}

	static int rgb(int r, int g, int b) {
		return 0xFF000000 | r << 16 | g << 8 | b;
	}

	static void write(BufferedImage img, String name) throws Exception {
		ImageIO.write(img, "png", new File(ASSETS + "/textures/block/" + name + ".png"));
	}

	static void json(String name, String text) throws Exception {
		Files.writeString(ASSETS.resolve(name + ".json"), text);
	}
}
