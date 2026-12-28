import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/**
 * Genera texture, modelli e blockstate del pistone appiccicoso girevole: come il pistone 1-2-3-4 (di cui usa i pezzi,
 * GenPistoneLungo), ma con la targhetta azzurra, due freccine intorno al numero e una freccia in tondo sulla testa.
 *
 * Uso, dalla cartella del progetto: java tools/GenPistoneGirevole.java <cartella texture vanilla block>
 */
public class GenPistoneGirevole {
	/** Freccia curva a sinistra del numero (sale); a destra c'e' la stessa girata sottosopra (scende). */
	static final String[] FRECCIA = {".#..", "###.", ".#..", "#...", "#...", "#...", "#...", ".#..", "..#."};

	public static void main(String[] args) throws Exception {
		BufferedImage side = GenPistoneLungo.twice(ImageIO.read(new File(args[0], "piston_side.png")));
		BufferedImage bottom = GenPistoneLungo.twice(ImageIO.read(new File(args[0], "piston_bottom.png")));
		for (int n = 1; n <= 4; n++) {
			for (int turn = 0; turn < 4; turn++) {
				BufferedImage img = GenPistoneLungo.turned(side, turn);
				targhetta(img, n, turn == 1 ? 12 : turn == 3 ? 20 : 16, turn == 0 ? 20 : turn == 2 ? 12 : 16);
				GenPistoneLungo.write(img, "pistone_girevole_lato_" + n + "_" + GenPistoneLungo.EDGES[turn]);
			}
			BufferedImage back = GenPistoneLungo.turned(bottom, 0);
			targhetta(back, n, 16, 16);
			GenPistoneLungo.write(back, "pistone_girevole_dietro_" + n);
		}
		BufferedImage top = GenPistoneLungo.twice(ImageIO.read(new File(args[0], "piston_top_sticky.png")));
		frecciaTonda(top);
		GenPistoneLungo.write(top, "pistone_girevole_sopra");

		StringBuilder variants = new StringBuilder();
		for (String front : GenPistoneLungo.DIRS) {
			for (int n = 1; n <= 4; n++) {
				for (boolean open : new boolean[] {false, true}) {
					String name = "pistone_girevole_" + front + "_" + n + (open ? "_aperto" : "");
					GenPistoneLungo.json("models/block/" + name, nostro(GenPistoneLungo.base(front, n, open)));
					variants.append("    \"facing=%s,parte=%s,velocita=%d\": { \"model\": \"superpistoni:block/%s\" },\n".formatted(front, open ? "base" : "intero", n, name));
				}
			}
			String turn = switch (front) { case "down" -> ", \"x\": 90"; case "up" -> ", \"x\": 270"; case "east" -> ", \"y\": 90"; case "south" -> ", \"y\": 180"; case "west" -> ", \"y\": 270"; default -> ""; };
			variants.append("    \"facing=%s,parte=testa\": { \"model\": \"superpistoni:block/pistone_girevole_testa\"%s }%s\n".formatted(front, turn, front.equals("down") ? "" : ","));
		}
		GenPistoneLungo.json("blockstates/pistone_girevole", "{\n  \"variants\": {\n" + variants + "  }\n}\n");
		// la testa: la piastra piu' un perno corto che entra nella base
		GenPistoneLungo.json("models/block/pistone_girevole_testa", nostro(GenPistoneLungo.model(GenPistoneLungo.PLATE + ",\n", GenPistoneLungo.rod(6, 10, 4, 8))));
		GenPistoneLungo.json("items/pistone_girevole", "{\n  \"model\": {\n    \"type\": \"minecraft:model\",\n    \"model\": \"superpistoni:block/pistone_girevole_inventory\"\n  }\n}\n");
		StringBuilder lati = new StringBuilder();
		for (String lato : new String[] {"north", "south", "west", "east"}) {
			lati.append(",\n    \"").append(lato).append("\": \"superpistoni:block/pistone_girevole_lato_4_su\"");
		}
		GenPistoneLungo.json("models/block/pistone_girevole_inventory", "{\n  \"parent\": \"minecraft:block/cube\",\n  \"textures\": {\n    \"particle\": \"minecraft:block/piston_side\",\n"
			+ "    \"up\": \"superpistoni:block/pistone_girevole_sopra\",\n    \"down\": \"minecraft:block/piston_bottom\"" + lati + "\n  }\n}\n");
	}

	static String nostro(String modello) {
		return modello.replace("pistone_lungo_", "pistone_girevole_").replace("minecraft:block/piston_top_sticky", "superpistoni:block/pistone_girevole_sopra");
	}

	static void targhetta(BufferedImage img, int n, int cx, int cy) {
		GenPistoneLungo.digit(img, n, cx, cy);
		for (int y = -9; y < 9; y++) {
			for (int x = -7; x < 7; x++) {
				img.setRGB(cx + x, cy + y, switch (img.getRGB(cx + x, cy + y)) { case 0xFF3C6E37 -> 0xFF2C5F9E; case 0xFFE9F2D8 -> 0xFFD9EAF8; default -> 0xFF14305A; });
			}
		}
		for (int y = 0; y < 9; y++) {
			for (int x = 0; x < 4; x++) {
				if (FRECCIA[y].charAt(x) == '#') {
					img.setRGB(cx - 12 + x, cy - 5 + y, 0xFF8FD0FF);
					img.setRGB(cx + 11 - x, cy + 4 - y, 0xFF8FD0FF);
				}
			}
		}
	}

	/** Tre quarti di cerchio con la punta, in verde scuro: si vede bene quando la testa gira. */
	static void frecciaTonda(BufferedImage img) {
		int colore = 0xFF2C5A26;
		for (int y = 0; y < 32; y++) {
			for (int x = 0; x < 32; x++) {
				double dx = x - 15.5;
				double dy = y - 15.5;
				double r = Math.hypot(dx, dy);
				double a = Math.toDegrees(Math.atan2(dy, dx)); // 0 = destra, 90 = in basso
				if (r >= 7.0 && r <= 9.6 && !(a > -80 && a < 5)) {
					img.setRGB(x, y, colore);
				}
			}
		}
		// la punta, in cima, verso destra (senso orario)
		for (int x = 0; x < 6; x++) {
			for (int y = -5 + x; y <= 5 - x; y++) {
				img.setRGB(17 + x, 7 + y, colore);
			}
		}
	}
}
