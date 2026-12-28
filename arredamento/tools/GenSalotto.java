import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Pezzo di tools/GenArredamento.java (lo chiama lui, stessa cartella): i divani che si uniscono, il trono del re e la
 * corona. Usa gli aiuti di GenArredamento (el, modello, stati...). Le forme in DivanoBlock e TronoBlock devono restare
 * simili alle scatole di qui. Davanti a nord, schienale a sud; la sinistra di chi e' seduto e' a ovest (x piccola).
 */
class GenSalotto {
	static final String NS = GenArredamento.NS;

	/** nome, colore di Minecraft, italiano, inglese. Gli stessi colori di Arredamento.COLORI_DIVANO. */
	static final String[][] DIVANI = {
		{ "rosso", "red", "Divano rosso", "Red Sofa" },
		{ "blu", "blue", "Divano blu", "Blue Sofa" },
		{ "verde", "green", "Divano verde", "Green Sofa" },
		{ "grigio", "gray", "Divano grigio", "Gray Sofa" },
		{ "marrone", "brown", "Divano marrone", "Brown Sofa" } };

	static final String ORO = GenArredamento.ORO;
	static final String VELLUTO = "minecraft:block/red_wool";
	static final String DIAMANTE = "minecraft:block/diamond_block";
	static final String SMERALDO = "minecraft:block/emerald_block";
	static final String RUBINO = "minecraft:block/redstone_block";

	static void genera() throws IOException {
		divani();
		trono();
		corona();
	}

	static GenArredamento.El el(double x1, double y1, double z1, double x2, double y2, double z2, String t) {
		return GenArredamento.el(x1, y1, z1, x2, y2, z2, t);
	}

	// ================================================================ divani

	static void divani() throws IOException {
		for (String[] d : DIVANI) {
			String nome = "divano_" + d[0];
			String stoffa = "minecraft:block/" + d[1] + "_wool"; // i cuscini
			String fodera = "minecraft:block/" + d[1] + "_concrete"; // la struttura, liscia
			String piedi = GenArredamento.QUERCIA_SCURA;
			List<GenArredamento.El> base = List.of(
				// piedini
				el(1, 0, 2, 3, 2, 4, piedi), el(13, 0, 2, 15, 2, 4, piedi), el(1, 0, 13, 3, 2, 15, piedi), el(13, 0, 13, 15, 2, 15, piedi),
				// sotto la seduta e lo schienale
				el(0, 2, 1, 16, 5, 16, fodera),
				el(0, 5, 12.5, 16, 16, 16, fodera),
				// i cuscini del posto in mezzo: seduta e schiena
				el(3, 5, 1, 13, 8, 12.5, stoffa),
				el(3, 8, 11, 13, 15, 12.5, stoffa));
			List<GenArredamento.El> braccioloSx = List.of(el(0, 5, 1, 3, 11, 12.5, fodera), el(0, 11, 1, 3, 12, 12.5, stoffa));
			List<GenArredamento.El> braccioloDx = List.of(el(13, 5, 1, 16, 11, 12.5, fodera), el(13, 11, 1, 16, 12, 12.5, stoffa));
			// unito al vicino: al posto del bracciolo i cuscini continuano fino al bordo
			List<GenArredamento.El> cuscinoSx = List.of(el(0, 5, 1, 3, 8, 12.5, stoffa), el(0, 8, 11, 3, 15, 12.5, stoffa));
			List<GenArredamento.El> cuscinoDx = List.of(el(13, 5, 1, 16, 8, 12.5, stoffa), el(13, 8, 11, 16, 15, 12.5, stoffa));
			GenArredamento.modello(nome + "_base", base);
			GenArredamento.modello(nome + "_bracciolo_sx", braccioloSx);
			GenArredamento.modello(nome + "_bracciolo_dx", braccioloDx);
			GenArredamento.modello(nome + "_cuscino_sx", cuscinoSx);
			GenArredamento.modello(nome + "_cuscino_dx", cuscinoDx);
			GenArredamento.modello(nome, GenArredamento.concat(base, braccioloSx, braccioloDx));

			List<String> parti = new ArrayList<>();
			for (int f = 0; f < 4; f++) {
				String verso = GenArredamento.VERSI[f];
				int y = f * 90;
				parti.add(parte("\"facing\": \"" + verso + "\"", nome + "_base", y));
				for (String lato : new String[] { "sx", "dx" }) {
					parti.add(parte("\"facing\": \"" + verso + "\", \"unito_" + lato + "\": \"false\"", nome + "_bracciolo_" + lato, y));
					parti.add(parte("\"facing\": \"" + verso + "\", \"unito_" + lato + "\": \"true\"", nome + "_cuscino_" + lato, y));
				}
			}
			GenArredamento.scrivi("assets/" + NS + "/blockstates/" + nome + ".json",
				"{\n  \"multipart\": [\n" + String.join(",\n", parti) + "\n  ]\n}\n");
			GenArredamento.oggetto(nome, nome, d[2], d[3]);
			GenArredamento.bottino(nome);
			GenArredamento.ricetta(nome, new String[] { "W W", "WWW", "PPP" },
				"\"W\": \"minecraft:" + d[1] + "_wool\", \"P\": \"#minecraft:planks\"", 2);
		}
	}

	static String parte(String quando, String modello, int y) {
		return "    { \"when\": { " + quando + " }, \"apply\": { \"model\": \"" + NS + ":block/" + modello + "\"" + (y != 0 ? ", \"y\": " + y : "") + " } }";
	}

	// ================================================================ trono del re

	static void trono() throws IOException {
		List<GenArredamento.El> t = new ArrayList<>(List.of(
			// gradino d'oro, cassone della seduta con un rubino davanti e il cuscino di velluto
			el(0, 0, 0, 16, 2, 16, ORO),
			el(2, 2, 1, 14, 7, 14, ORO),
			el(7, 3.5, 0.5, 9, 5.5, 1, RUBINO),
			el(2, 7, 1.5, 14, 9, 13.5, VELLUTO),
			// braccioli: fianchi chiusi d'oro, imbottitura sopra, smeraldo sulla punta
			el(0, 2, 1, 2, 12, 13, ORO), el(14, 2, 1, 16, 12, 13, ORO),
			el(0, 12, 1.5, 2, 13, 13, VELLUTO), el(14, 12, 1.5, 16, 13, 13, VELLUTO),
			el(0.25, 12, 0.75, 1.75, 14, 2.75, SMERALDO), el(14.25, 12, 0.75, 15.75, 14, 2.75, SMERALDO),
			// due colonne ai lati dello schienale con il pomello in cima
			el(0, 2, 13, 2, 30, 16, ORO), el(14, 2, 13, 16, 30, 16, ORO),
			el(0.25, 30, 13.75, 1.75, 31.5, 15.25, ORO), el(14.25, 30, 13.75, 15.75, 31.5, 15.25, ORO),
			// lo schienale alto: oro dietro, velluto davanti, con un diamante incorniciato d'oro
			el(2, 9, 14, 14, 29, 16, ORO),
			el(3, 10, 13.5, 13, 27, 14, VELLUTO),
			el(6.5, 22, 13.25, 9.5, 25, 13.5, ORO),
			el(7, 22.5, 13, 9, 24.5, 13.25, DIAMANTE),
			// la cresta a forma di corona, con un rubino per punta e il diamante in cima
			el(3, 29, 14, 13, 30, 15.5, ORO),
			el(3, 30, 14, 5, 31.5, 15.5, ORO), el(7, 30, 14, 9, 32, 15.5, ORO), el(11, 30, 14, 13, 31.5, 15.5, ORO),
			el(3.5, 29.25, 13.75, 4.5, 30.25, 14, RUBINO), el(11.5, 29.25, 13.75, 12.5, 30.25, 14, RUBINO),
			el(7.5, 30.5, 13.75, 8.5, 31.5, 14, DIAMANTE)));
		GenArredamento.modello("trono_basso", GenRegali.taglia(t, 0));
		GenArredamento.modello("trono_alto", GenRegali.taglia(t, 1));
		List<String> vv = new ArrayList<>();
		for (int f = 0; f < 4; f++) {
			for (String half : new String[] { "lower", "upper" }) {
				for (int s = 0; s <= 4; s++) {
					vv.add(GenArredamento.v("facing=" + GenArredamento.VERSI[f] + ",half=" + half + ",squillo=" + s,
						half.equals("lower") ? "trono_basso" : "trono_alto", f * 90));
				}
			}
		}
		GenArredamento.stati("trono", vv);
		GenArredamento.modelloOggettoAlto("trono", "trono_basso", "trono_alto");
		GenArredamento.oggetto("trono", "trono_oggetto", "Trono del re", "King's Throne");
		GenArredamento.bottinoDoppio("trono");
		GenArredamento.PICCONE.add("trono");
		GenArredamento.ricetta("trono", new String[] { "GDG", "GRG", "G G" },
			"\"G\": \"minecraft:gold_ingot\", \"D\": \"minecraft:diamond\", \"R\": \"minecraft:red_wool\"", 1);
	}

	// ================================================================ corona

	static final int ORO_C = GenArredamento.rgb(250, 200, 40);
	static final int ORO_SCURO = GenArredamento.rgb(190, 130, 20);
	static final int ROSSO = GenArredamento.rgb(220, 30, 50);
	static final int BLU = GenArredamento.rgb(40, 110, 230);
	static final int VERDE = GenArredamento.rgb(40, 190, 90);
	static final int PERLA = GenArredamento.rgb(250, 250, 245);

	static void corona() throws IOException {
		String[] sagoma = {
			"................", "................", ".......##.......", ".......##.......", "..#....##....#..", "..##..####..##..",
			"..###.####.###..", "..############..", "..############..", "..############..", "..############..", "..############..",
			"..############..", "................", "................", "................" };
		BufferedImage icona = GenArredamento.icona(sagoma, ORO_C, ORO_C, 12);
		// la perla in cima e le pietre sulla fascia
		GenRegali.p(icona, 7, 2, PERLA);
		GenRegali.p(icona, 8, 2, PERLA);
		GenRegali.p(icona, 7, 3, PERLA);
		for (int[] g : new int[][] { { 4, ROSSO }, { 7, BLU }, { 8, BLU }, { 11, VERDE } }) {
			GenRegali.p(icona, g[0], 9, g[1]);
			GenRegali.p(icona, g[0], 10, g[1]);
		}
		GenArredamento.vestito("corona", "Corona del re", "King's Crown", icona, "humanoid", coronaAddosso());
		GenArredamento.ricetta("corona", new String[] { "GDG", "GGG" }, "\"G\": \"minecraft:gold_ingot\", \"D\": \"minecraft:diamond\"", 1);
	}

	/**
	 * La corona in testa (disposizione delle armature, 64x32): la testa ha i 4 lati nelle righe 8..15 (8 = in alto),
	 * da x 0 a 31: destra, davanti (8..15), sinistra, dietro. La fascia d'oro sta nelle righe 8..11 con le punte in
	 * alto e una pietra al centro di ogni lato; sopra la testa resta vuoto, cosi' si vedono i capelli.
	 */
	static BufferedImage coronaAddosso() {
		BufferedImage img = new BufferedImage(64, 32, BufferedImage.TYPE_INT_ARGB);
		int[] pietre = { VERDE, ROSSO, VERDE, BLU }; // destra, davanti, sinistra, dietro
		for (int x = 0; x < 32; x++) {
			int lx = x % 8;
			if (lx == 0 || lx == 3 || lx == 4 || lx == 7) {
				GenRegali.p(img, x, 8, ORO_C); // le punte: agli angoli e in mezzo
			}
			GenRegali.p(img, x, 9, ORO_C);
			GenRegali.p(img, x, 10, (lx == 3 || lx == 4) ? pietre[x / 8] : ORO_C);
			GenRegali.p(img, x, 11, ORO_SCURO);
		}
		return img;
	}
}
