import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Pezzo di tools/GenArredamento.java (lo chiama lui, stessa cartella): pacco regalo col fiocco, mattoncini, orsacchiotto,
 * bambola, adesivi, pacco di Natale con l'etichetta della posta e albero di Natale addobbato. Usa gli aiuti di
 * GenArredamento (el, modello, png...).
 */
class GenRegali {
	static final String NS = GenArredamento.NS;

	static void genera() throws IOException {
		pacchiRegalo();
		giocattoli();
		altriGiochi();
		adesivi();
		paccoDiNatale();
		albero();
	}

	static GenArredamento.El el(double x1, double y1, double z1, double x2, double y2, double z2, String t) {
		return GenArredamento.el(x1, y1, z1, x2, y2, z2, t);
	}

	static void p(BufferedImage img, int x, int y, int c) {
		if (x >= 0 && y >= 0 && x < img.getWidth() && y < img.getHeight()) {
			img.setRGB(x, y, c);
		}
	}

	static String t(String nome) {
		return NS + ":block/" + nome;
	}

	// ================================================================ pacco regalo

	// carta (sfondo, disegno) e nastro di ogni pacco
	static final int[][] CARTE = {
		{ GenArredamento.rgb(200, 30, 40), GenArredamento.rgb(250, 250, 250), GenArredamento.rgb(240, 200, 60) },  // rossa a pois, nastro d'oro
		{ GenArredamento.rgb(40, 80, 190), GenArredamento.rgb(250, 215, 70), GenArredamento.rgb(235, 235, 240) },  // blu a stelline, nastro argento
		{ GenArredamento.rgb(40, 150, 70), GenArredamento.rgb(235, 245, 235), GenArredamento.rgb(210, 30, 40) },   // verde a righe, nastro rosso
		{ GenArredamento.rgb(245, 205, 50), GenArredamento.rgb(220, 50, 90), GenArredamento.rgb(60, 110, 220) },   // gialla a cuoricini, nastro blu
	};

	static void pacchiRegalo() throws IOException {
		List<String> vv = new ArrayList<>();
		for (int c = 0; c < CARTE.length; c++) {
			GenArredamento.png("carta_" + c, cartaImg(c));
			GenArredamento.png("nastro_" + c, nastroImg(CARTE[c][2]));
			String carta = t("carta_" + c), nastro = t("nastro_" + c);
			List<GenArredamento.El> e = new ArrayList<>(List.of(
				el(2, 0, 2, 14, 12, 14, carta),
				// il nastro fa la croce sui lati e sopra
				el(7, -0.0, 1.9, 9, 12.1, 14.1, nastro),
				el(1.9, -0.0, 7, 14.1, 12.1, 9, nastro),
				// il nodo e le due ali del fiocco, inclinate
				el(7, 12, 7, 9, 13.6, 9, nastro),
				el(2.5, 12.6, 7.2, 7.4, 15.4, 8.8, nastro).ruota("z", -27, 7.4, 12.6, 8),
				el(8.6, 12.6, 7.2, 13.5, 15.4, 8.8, nastro).ruota("z", 27, 8.6, 12.6, 8),
				// il buco delle ali (dove si vede la carta sotto) fatto con un pezzetto piu' scuro dentro
				// le codine che scendono sul coperchio
				el(5.2, 12, 8.6, 7, 12.4, 12, nastro).ruota("y", -25, 7, 12, 8.6),
				el(9, 12, 8.6, 10.8, 12.4, 12, nastro).ruota("y", 25, 9, 12, 8.6)));
			GenArredamento.modello("pacco_regalo_" + c, e);
			for (int f = 0; f < 4; f++) {
				vv.add(GenArredamento.v("facing=" + GenArredamento.VERSI[f] + ",carta=" + c, "pacco_regalo_" + c, f * 90));
			}
		}
		GenArredamento.stati("pacco_regalo", vv);
		GenArredamento.oggetto("pacco_regalo", "pacco_regalo_0", "Pacco regalo", "Gift Box");
		GenArredamento.bottino("pacco_regalo");
		GenArredamento.ricetta("pacco_regalo", new String[] { "PSP", "PCP", "PPP" },
			"\"P\": \"minecraft:paper\", \"S\": \"minecraft:string\", \"C\": \"minecraft:chest\"", 1);
		GenArredamento.NOMI.put(NS + ".regalo.0", new String[] { "Che bello! Mattoncini da costruzione!", "Yay! Building bricks!" });
		GenArredamento.NOMI.put(NS + ".regalo.1", new String[] { "Un orsacchiotto morbidoso!", "A cuddly teddy bear!" });
		GenArredamento.NOMI.put(NS + ".regalo.2", new String[] { "Una bambola!", "A doll!" });
		GenArredamento.NOMI.put(NS + ".regalo.3", new String[] { "Adesivi! Attaccali dove vuoi", "Stickers! Stick them anywhere" });
	}

	static BufferedImage cartaImg(int c) {
		int fondo = CARTE[c][0], dis = CARTE[c][1];
		BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		Random r = new Random(10 + c);
		for (int y = 0; y < 16; y++) {
			for (int x = 0; x < 16; x++) {
				img.setRGB(x, y, GenArredamento.mix(fondo, 0xFF000000, r.nextDouble() * 0.06));
			}
		}
		switch (c) {
			case 0 -> { // pois
				for (int[] p : new int[][] { { 2, 2 }, { 10, 2 }, { 6, 7 }, { 14, 7 }, { 2, 12 }, { 10, 12 } }) {
					GenArredamento.riempi(img, p[0], p[1], p[0] + 1, p[1] + 1, dis);
				}
			}
			case 1 -> { // stelline a croce
				for (int[] p : new int[][] { { 3, 3 }, { 11, 4 }, { 7, 10 }, { 14, 12 }, { 1, 13 } }) {
					p(img, p[0], p[1], dis);
					p(img, p[0] - 1, p[1], dis);
					p(img, p[0] + 1, p[1], dis);
					p(img, p[0], p[1] - 1, dis);
					p(img, p[0], p[1] + 1, dis);
				}
			}
			case 2 -> { // righe diagonali
				for (int y = 0; y < 16; y++) {
					for (int x = 0; x < 16; x++) {
						if ((x + y) % 6 < 2) {
							img.setRGB(x, y, dis);
						}
					}
				}
			}
			default -> { // cuoricini
				for (int[] p : new int[][] { { 2, 2 }, { 10, 3 }, { 6, 9 }, { 13, 11 }, { 1, 12 } }) {
					int x = p[0], y = p[1];
					p(img, x, y, dis);
					p(img, x + 2, y, dis);
					GenArredamento.riempi(img, x, y + 1, x + 2, y + 1, dis);
					p(img, x + 1, y + 2, dis);
				}
			}
		}
		return img;
	}

	static BufferedImage nastroImg(int c) {
		BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		for (int y = 0; y < 16; y++) {
			for (int x = 0; x < 16; x++) {
				// un po' lucido al centro, piu' scuro sui bordi (sia in x che in y, il nastro e' stretto)
				double d = Math.min(Math.abs(x - 7.5), Math.abs(y - 7.5)) / 7.5;
				int col = GenArredamento.mix(c, 0xFFFFFFFF, 0.25 * (1 - d));
				if ((x + y) % 4 == 0) {
					col = GenArredamento.mix(col, 0xFF000000, 0.06);
				}
				img.setRGB(x, y, col);
			}
		}
		return img;
	}

	// ================================================================ giocattoli

	static void giocattoli() throws IOException {
		// mattoncini da costruzione grandi come un blocco, coi bottoncini sopra
		String[][] colori = { { "rosso", "red", "Rosso", "Red" }, { "blu", "blue", "Blu", "Blue" },
			{ "giallo", "yellow", "Giallo", "Yellow" }, { "verde", "lime", "Verde", "Green" } };
		for (String[] c : colori) {
			String n = "mattoncino_" + c[0];
			String tex = "minecraft:block/" + c[1] + "_concrete";
			List<GenArredamento.El> e = new ArrayList<>(List.of(el(0, 0, 0, 16, 16, 16, tex)));
			// un mattoncino grande come un blocco, con 2x2 bottoncini: si impilano senza buchi
			for (double x : new double[] { 2.5, 9.5 }) {
				for (double z : new double[] { 2.5, 9.5 }) {
					e.add(el(x, 16, z, x + 4, 17.5, z + 4, tex));
				}
			}
			GenArredamento.modello(n, e);
			GenArredamento.girato(n, n);
			GenArredamento.oggetto(n, n, "Mattoncino " + c[2], c[3] + " Building Brick");
			GenArredamento.bottino(n);
			GenArredamento.ricetta(n, new String[] { "CC" }, "\"C\": \"minecraft:" + c[1] + "_concrete\"", 4);
		}

		// orsacchiotto seduto (davanti a nord)
		GenArredamento.png("peluche_marrone", pelo(GenArredamento.rgb(140, 90, 50), 1));
		GenArredamento.png("peluche_chiaro", pelo(GenArredamento.rgb(215, 175, 125), 2));
		String m = t("peluche_marrone"), k = t("peluche_chiaro"), nero = GenArredamento.NERO, rosso = "minecraft:block/red_wool";
		GenArredamento.modello("orsacchiotto", List.of(
			el(4, 0, 6, 12, 8, 12, m),                       // pancia e schiena
			el(5.5, 1, 5.6, 10.5, 6.5, 6, k),                // pancino chiaro
			el(4.5, 8, 5, 11.5, 14, 11, m),                  // testa
			el(6.25, 8.75, 4, 9.75, 11, 5, k),               // muso
			el(7.25, 10.25, 3.6, 8.75, 11.25, 4, nero),      // nasino
			el(5.5, 11.75, 4.8, 6.75, 13, 5, nero),          // occhi
			el(9.25, 11.75, 4.8, 10.5, 13, 5, nero),
			el(4, 13, 7, 6.5, 15.5, 9, m),                   // orecchie
			el(9.5, 13, 7, 12, 15.5, 9, m),
			el(4.6, 13.6, 6.8, 5.9, 14.9, 7, k),
			el(10.1, 13.6, 6.8, 11.4, 14.9, 7, k),
			el(2.5, 3, 7, 4, 8, 10, m),                      // braccia
			el(12, 3, 7, 13.5, 8, 10, m),
			el(4.5, 0, 2, 7.5, 3, 6.5, m),                   // gambe in avanti
			el(8.5, 0, 2, 11.5, 3, 6.5, m),
			el(5, 0.5, 1.8, 7, 2.5, 2, k),                   // piante dei piedi
			el(9, 0.5, 1.8, 11, 2.5, 2, k),
			el(5.5, 7.2, 5.4, 10.5, 8.6, 6.2, rosso),        // fiocchetto al collo
			el(7.25, 7.4, 5, 8.75, 8.4, 5.4, rosso)));
		GenArredamento.girato("orsacchiotto", "orsacchiotto");
		GenArredamento.oggetto("orsacchiotto", "orsacchiotto", "Orsacchiotto", "Teddy Bear");
		GenArredamento.bottino("orsacchiotto");
		GenArredamento.ricetta("orsacchiotto", new String[] { "W W", "WWW", "W W" }, "\"W\": \"minecraft:brown_wool\"", 1);

		// bambola in piedi col vestito rosa e i capelli biondi
		GenArredamento.png("pelle_bambola", pelo(GenArredamento.rgb(250, 210, 180), 0));
		String pelle = t("pelle_bambola"), vestito = "minecraft:block/pink_wool", capelli = "minecraft:block/yellow_wool";
		GenArredamento.modello("bambola", List.of(
			el(6, 0, 7, 7.5, 1, 9, nero),                    // scarpette
			el(8.5, 0, 7, 10, 1, 9, nero),
			el(6.25, 1, 7.25, 7.25, 5, 8.75, pelle),         // gambe
			el(8.75, 1, 7.25, 9.75, 5, 8.75, pelle),
			el(4.5, 4, 5.5, 11.5, 8, 10.5, vestito),         // gonna
			el(4.25, 4, 5.25, 11.75, 4.5, 10.75, "minecraft:block/white_wool"), // orlo di pizzo
			el(5.5, 8, 6.5, 10.5, 10.5, 9.5, vestito),       // corpetto
			el(4.5, 6.5, 7.25, 5.5, 10.5, 8.75, pelle),      // braccia
			el(10.5, 6.5, 7.25, 11.5, 10.5, 8.75, pelle),
			el(5.5, 10.5, 5.5, 10.5, 15.5, 10.5, pelle),     // testa
			el(5, 9.5, 9.5, 11, 15.5, 11, capelli),          // capelli dietro (lunghi)
			el(5, 15.5, 5, 11, 16.5, 11, capelli),           // sopra
			el(5, 12, 5.25, 5.5, 16, 10.5, capelli),         // ai lati
			el(10.5, 12, 5.25, 11, 16, 10.5, capelli),
			el(5.5, 14.5, 5.25, 10.5, 15.5, 6, capelli),     // frangetta
			el(6.4, 12.8, 5.3, 7.4, 13.8, 5.5, "minecraft:block/blue_concrete"), // occhi azzurri
			el(8.6, 12.8, 5.3, 9.6, 13.8, 5.5, "minecraft:block/blue_concrete"),
			el(7.4, 11.3, 5.3, 8.6, 11.8, 5.5, "minecraft:block/red_concrete"),  // bocca
			el(5.9, 11.8, 5.35, 6.6, 12.4, 5.5, "minecraft:block/pink_concrete"), // guanciotte
			el(9.4, 11.8, 5.35, 10.1, 12.4, 5.5, "minecraft:block/pink_concrete"),
			el(6.5, 16.5, 7.5, 9.5, 17.5, 8.5, rosso),       // fiocco in testa
			el(7.5, 16.3, 7.3, 8.5, 17.7, 8.7, rosso)));
		GenArredamento.girato("bambola", "bambola");
		GenArredamento.oggetto("bambola", "bambola", "Bambola", "Doll");
		GenArredamento.bottino("bambola");
		GenArredamento.ricetta("bambola", new String[] { " Y ", "PWP", " W " },
			"\"Y\": \"minecraft:yellow_wool\", \"P\": \"minecraft:pink_wool\", \"W\": \"minecraft:white_wool\"", 1);
	}

	/** Macchinina rossa, pappagallo di peluche e barattolo di matite colorate (tutti col davanti a nord). */
	static void altriGiochi() throws IOException {
		String nero = GenArredamento.NERO, grigio = GenArredamento.GRIGIO;
		String rossa = "minecraft:block/red_concrete", vetro = "minecraft:block/light_blue_concrete";
		List<GenArredamento.El> m = new ArrayList<>(List.of(
			el(4, 1.5, 2, 12, 4.5, 14, rossa),                       // carrozzeria
			el(5, 4.5, 5.5, 11, 7.5, 11, rossa),                     // abitacolo
			el(5.5, 4.8, 5.4, 10.5, 7.1, 5.5, vetro),                // parabrezza
			el(5.5, 4.8, 11, 10.5, 7.1, 11.1, vetro),                // lunotto
			el(4.9, 5, 6.2, 5, 7, 10.3, vetro),                      // finestrini
			el(11, 5, 6.2, 11.1, 7, 10.3, vetro),
			el(3.8, 1.5, 1.7, 12.2, 2.4, 2, grigio),                 // paraurti
			el(3.8, 1.5, 14, 12.2, 2.4, 14.3, grigio),
			el(4.8, 2.8, 1.9, 6.3, 3.8, 2, "minecraft:block/yellow_concrete"), // fari
			el(9.7, 2.8, 1.9, 11.2, 3.8, 2, "minecraft:block/yellow_concrete"),
			el(4.8, 2.8, 14, 6.3, 3.8, 14.1, "minecraft:block/orange_concrete"), // fanalini
			el(9.7, 2.8, 14, 11.2, 3.8, 14.1, "minecraft:block/orange_concrete"),
			el(7.5, 3.2, 1.9, 8.5, 3.9, 2, "minecraft:block/white_concrete")));    // stemmino
		for (double x : new double[] { 3, 12 }) {
			for (double z : new double[] { 3.5, 10.5 }) {
				m.add(el(x, 0, z, x + 1, 3, z + 3, nero));                         // ruote
				m.add(el(x < 8 ? x - 0.1 : x + 1, 1, z + 1, x < 8 ? x : x + 1.1, 2, z + 2, grigio)); // cerchioni
			}
		}
		GenArredamento.modello("macchinina", m);
		GenArredamento.girato("macchinina", "macchinina");
		GenArredamento.oggetto("macchinina", "macchinina", "Macchinina", "Toy Car");
		GenArredamento.bottino("macchinina");
		GenArredamento.ricetta("macchinina", new String[] { " R ", "RRR", "N N" },
			"\"R\": \"minecraft:red_concrete\", \"N\": \"minecraft:black_concrete\"", 1);

		// pappagallo di peluche: rosso con le ali gialle e blu, il becco chiaro e gli occhioni sul musetto bianco
		String rosso = "minecraft:block/red_wool", blu = "minecraft:block/blue_wool", giallo = "minecraft:block/yellow_wool";
		String bianco = "minecraft:block/white_wool", becco = "minecraft:block/light_gray_wool";
		GenArredamento.modello("pappagallo_di_peluche", List.of(
			el(5, 0.5, 6, 11, 8, 11, rosso),                          // corpo
			el(5.5, 1, 5.6, 10.5, 6, 6, "minecraft:block/orange_wool"), // pancino
			el(5.5, 8, 5.5, 10.5, 13, 10.5, rosso),                   // testa
			el(6, 9.5, 5.3, 10, 12.5, 5.5, bianco),                   // musetto bianco
			el(6.4, 11, 5.2, 7.4, 12, 5.3, nero),                     // occhi
			el(8.6, 11, 5.2, 9.6, 12, 5.3, nero),
			el(7, 9.3, 4.3, 9, 11, 5.3, becco),                       // becco curvo
			el(7.3, 8.6, 4.6, 8.7, 9.4, 5.3, GenArredamento.NERO),
			el(7.5, 13, 6.5, 8.5, 14.2, 9.5, rosso),                  // ciuffetto
			el(4, 2, 6.5, 5, 7.5, 10.5, blu),                         // ali
			el(4, 6, 6.5, 5, 7.6, 10.5, giallo),
			el(11, 2, 6.5, 12, 7.5, 10.5, blu),
			el(11, 6, 6.5, 12, 7.6, 10.5, giallo),
			el(6.5, 0.5, 11, 9.5, 3.5, 13.5, blu),                    // coda
			el(7, 0, 13.5, 9, 1.5, 15, rosso),
			el(6, 0, 5.2, 7.5, 0.6, 7, nero),                         // zampette
			el(8.5, 0, 5.2, 10, 0.6, 7, nero)));
		GenArredamento.girato("pappagallo_di_peluche", "pappagallo_di_peluche");
		GenArredamento.oggetto("pappagallo_di_peluche", "pappagallo_di_peluche", "Pappagallo di peluche", "Parrot Plush");
		GenArredamento.bottino("pappagallo_di_peluche");
		GenArredamento.ricetta("pappagallo_di_peluche", new String[] { " R ", "BRY", " R " },
			"\"R\": \"minecraft:red_wool\", \"B\": \"minecraft:blue_wool\", \"Y\": \"minecraft:yellow_wool\"", 1);

		// barattolo con 6 matite colorate dritte e 2 sdraiate davanti
		String[] colori = { "red", "orange", "yellow", "lime", "blue", "purple" };
		String legno = "minecraft:block/birch_planks";
		List<GenArredamento.El> k = new ArrayList<>(List.of(
			el(5, 0, 5, 11, 6, 6, "minecraft:block/cyan_terracotta"), el(5, 0, 10, 11, 6, 11, "minecraft:block/cyan_terracotta"),
			el(5, 0, 6, 6, 6, 10, "minecraft:block/cyan_terracotta"), el(10, 0, 6, 11, 6, 10, "minecraft:block/cyan_terracotta"),
			el(6, 0, 6, 10, 1, 10, "minecraft:block/cyan_terracotta"),
			el(4.8, 5.5, 4.8, 11.2, 6.2, 11.2, "minecraft:block/yellow_concrete").faccia("up", "minecraft:block/cyan_terracotta", null)));
		double[][] posti = { { 6, 6.3 }, { 7.6, 6.3 }, { 9, 6.3 }, { 6, 8.6 }, { 7.6, 8.6 }, { 9, 8.6 } };
		double[] alte = { 11, 12.5, 10, 12, 10.5, 11.5 };
		for (int i = 0; i < 6; i++) {
			double x = posti[i][0], z = posti[i][1], h = alte[i];
			String c = "minecraft:block/" + colori[i] + "_concrete";
			k.add(el(x, 1, z, x + 1, h, z + 1, c));
			k.add(el(x + 0.2, h, z + 0.2, x + 0.8, h + 0.8, z + 0.8, legno)); // la punta di legno
			k.add(el(x + 0.35, h + 0.8, z + 0.35, x + 0.65, h + 1.3, z + 0.65, c)); // la mina colorata
		}
		// due matite per terra
		String[][] sdraiate = { { "red", "3" }, { "blue", "5" } };
		for (String[] s : sdraiate) {
			double z = Double.parseDouble(s[1]) - 1.5;
			String c = "minecraft:block/" + s[0] + "_concrete";
			k.add(el(3.5, 0, z, 10.5, 1, z + 1, c));
			k.add(el(10.5, 0.2, z + 0.2, 11.3, 0.8, z + 0.8, legno));
			k.add(el(11.3, 0.35, z + 0.35, 11.8, 0.65, z + 0.65, c));
		}
		GenArredamento.modello("matite_colorate", k);
		GenArredamento.girato("matite_colorate", "matite_colorate");
		GenArredamento.oggetto("matite_colorate", "matite_colorate", "Matite colorate", "Colored Pencils");
		GenArredamento.bottino("matite_colorate");
		GenArredamento.ricetta("matite_colorate", new String[] { "RYB", "SSS", " F " },
			"\"R\": \"minecraft:red_dye\", \"Y\": \"minecraft:yellow_dye\", \"B\": \"minecraft:blue_dye\", \"S\": \"minecraft:stick\", \"F\": \"minecraft:flower_pot\"", 1);

		GenArredamento.NOMI.put(NS + ".regalo.4", new String[] { "Una macchinina! Cliccala e parte", "A toy car! Click it to drive" });
		GenArredamento.NOMI.put(NS + ".regalo.5", new String[] { "Un pappagallo di peluche!", "A parrot plush!" });
		GenArredamento.NOMI.put(NS + ".regalo.6", new String[] { "Matite colorate per disegnare!", "Colored pencils for drawing!" });
	}

	/** Stoffa pelosa: colore con un po' di rumore (seme diverso per ogni stoffa). */
	static BufferedImage pelo(int c, int seme) {
		BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		Random r = new Random(seme);
		for (int y = 0; y < 16; y++) {
			for (int x = 0; x < 16; x++) {
				double v = r.nextDouble();
				img.setRGB(x, y, v < 0.5 ? GenArredamento.mix(c, 0xFF000000, v * 0.12) : GenArredamento.mix(c, 0xFFFFFFFF, (v - 0.5) * 0.12));
			}
		}
		return img;
	}

	// ================================================================ adesivi

	static final String[][] ADESIVI = {
		{ "stella", "Adesivo a stella", "Star Sticker", "yellow_dye" },
		{ "cuore", "Adesivo a cuore", "Heart Sticker", "red_dye" },
		{ "arcobaleno", "Adesivo arcobaleno", "Rainbow Sticker", "light_blue_dye" },
		{ "fiore", "Adesivo a fiore", "Flower Sticker", "pink_dye" },
		{ "gattino", "Adesivo gattino", "Kitten Sticker", "orange_dye" },
		{ "faccina", "Adesivo faccina", "Smiley Sticker", "lime_dye" },
	};

	static void adesivi() throws IOException {
		// rotazioni del modello (disegno che guarda a nord, attaccato a sud): come l'osservatore
		String[][] rot = { { "north", "" }, { "east", ", \"y\": 90" }, { "south", ", \"y\": 180" }, { "west", ", \"y\": 270" },
			{ "up", ", \"x\": 270" }, { "down", ", \"x\": 90" } };
		for (String[] a : ADESIVI) {
			String n = "adesivo_" + a[0];
			GenArredamento.png(n, adesivoImg(a[0]));
			GenArredamento.El e = new GenArredamento.El(new double[] { 0, 0, 15.9 }, new double[] { 16, 16, 16 });
			e.faccia("north", t(n), new double[] { 0, 0, 16, 16 });
			GenArredamento.modello(n, List.of(e));
			List<String> vv = new ArrayList<>();
			for (String[] r : rot) {
				vv.add("    \"facing=" + r[0] + "\": { \"model\": \"" + NS + ":block/" + n + "\"" + r[1] + " }");
			}
			GenArredamento.stati(n, vv);
			// in mano e nell'inventario: il disegno piatto
			GenArredamento.scrivi("assets/" + NS + "/models/item/" + n + ".json", """
				{
				  "parent": "minecraft:item/generated",
				  "textures": { "layer0": "%s" }
				}
				""".formatted(t(n)));
			GenArredamento.scrivi("assets/" + NS + "/items/" + n + ".json", """
				{
				  "model": {
				    "type": "minecraft:model",
				    "model": "%s:item/%s"
				  }
				}
				""".formatted(NS, n));
			GenArredamento.NOMI.put("block." + NS + "." + n, new String[] { a[1], a[2] });
			GenArredamento.bottino(n);
			GenArredamento.ricetta(n, new String[] { "PD" }, "\"P\": \"minecraft:paper\", \"D\": \"minecraft:" + a[3] + "\"", 4);
		}
	}

	/** 32x32 trasparente: il disegno col bordino bianco intorno, come un adesivo fustellato. */
	static BufferedImage adesivoImg(String nome) {
		int S = 32;
		int[][] c = new int[S][S]; // 0 = vuoto
		for (int y = 0; y < S; y++) {
			for (int x = 0; x < S; x++) {
				double u = (x + 0.5) / S * 2 - 1, v = 1 - (y + 0.5) / S * 2; // -1..1, v in su
				c[y][x] = disegno(nome, u, v);
			}
		}
		BufferedImage img = new BufferedImage(S, S, BufferedImage.TYPE_INT_ARGB);
		for (int y = 0; y < S; y++) {
			for (int x = 0; x < S; x++) {
				if (c[y][x] != 0) {
					img.setRGB(x, y, c[y][x]);
					continue;
				}
				// bordino bianco largo 2 pixel
				boolean vicino = false;
				for (int dy = -2; dy <= 2 && !vicino; dy++) {
					for (int dx = -2; dx <= 2; dx++) {
						int xx = x + dx, yy = y + dy;
						if (dx * dx + dy * dy <= 5 && xx >= 0 && yy >= 0 && xx < S && yy < S && c[yy][xx] != 0) {
							vicino = true;
							break;
						}
					}
				}
				if (vicino) {
					img.setRGB(x, y, GenArredamento.rgb(250, 250, 248));
				}
			}
		}
		return img;
	}

	static int disegno(String nome, double u, double v) {
		int nero = GenArredamento.rgb(30, 25, 25);
		switch (nome) {
			case "stella": {
				double a = Math.atan2(v + 0.05, u), r = Math.hypot(u, v + 0.05);
				// stella a 5 punte: raggio che va da 0.38 a 0.85
				double k = Math.cos(5 * (a - Math.PI / 2)) * 0.5 + 0.5;
				double lim = 0.36 + 0.46 * Math.pow(k, 2.2);
				if (r > lim) {
					return 0;
				}
				return r > lim - 0.1 ? GenArredamento.rgb(235, 150, 20) : GenArredamento.rgb(255, 215, 40);
			}
			case "cuore": {
				double x = u * 1.15, y = v * 1.15 + 0.1;
				double f = Math.pow(x * x + y * y - 0.6, 3) - x * x * y * y * y * 1.6;
				if (f > 0) {
					return 0;
				}
				return (u < -0.25 && v > 0.15 && v < 0.45 && u > -0.5) ? GenArredamento.rgb(255, 140, 150) : GenArredamento.rgb(225, 30, 55);
			}
			case "arcobaleno": {
				double r = Math.hypot(u, v + 0.45);
				if (v < -0.45) {
					// nuvolette ai piedi
					double n1 = Math.hypot(u + 0.62, v + 0.5), n2 = Math.hypot(u - 0.62, v + 0.5);
					return (n1 < 0.25 || n2 < 0.25) && v > -0.8 ? GenArredamento.rgb(245, 245, 250) : 0;
				}
				int[] bande = { GenArredamento.rgb(225, 40, 40), GenArredamento.rgb(245, 140, 30), GenArredamento.rgb(250, 220, 40),
					GenArredamento.rgb(60, 180, 70), GenArredamento.rgb(50, 110, 220), GenArredamento.rgb(140, 70, 190) };
				int i = (int) ((0.95 - r) / 0.09);
				if (r > 0.95 || i < 0 || i >= bande.length) {
					double n1 = Math.hypot(u + 0.62, v + 0.5), n2 = Math.hypot(u - 0.62, v + 0.5);
					return (n1 < 0.25 || n2 < 0.25) ? GenArredamento.rgb(245, 245, 250) : 0;
				}
				return bande[i];
			}
			case "fiore": {
				double r = Math.hypot(u, v);
				if (r < 0.28) {
					return r < 0.12 && u < 0 ? GenArredamento.rgb(255, 235, 120) : GenArredamento.rgb(250, 200, 30);
				}
				for (int i = 0; i < 5; i++) {
					double a = Math.PI / 2 + i * 2 * Math.PI / 5;
					double cx = Math.cos(a) * 0.48, cy = Math.sin(a) * 0.48;
					if (Math.hypot(u - cx, v - cy) < 0.33) {
						return Math.hypot(u - cx, v - cy) > 0.25 ? GenArredamento.rgb(220, 70, 150) : GenArredamento.rgb(250, 120, 190);
					}
				}
				return 0;
			}
			case "gattino": {
				int arancio = GenArredamento.rgb(240, 140, 40), scuro = GenArredamento.rgb(190, 90, 20), rosa = GenArredamento.rgb(250, 150, 170);
				double y = v + 0.1;
				boolean testa = (u * u) / 0.72 + (y * y) / 0.5 < 1;
				// orecchie a triangolo
				boolean orecchio = false;
				for (int s = -1; s <= 1; s += 2) {
					double ox = u * s; // lato destro
					if (y > 0.3 && y < 0.92 && ox > 0.25 && ox < 0.85 && (y - 0.3) < (0.62 * (1 - Math.abs(ox - 0.55) / 0.3))) {
						orecchio = true;
					}
				}
				if (!testa && !orecchio) {
					return 0;
				}
				if (orecchio && !testa) {
					return Math.abs(Math.abs(u) - 0.55) < 0.1 && y < 0.7 ? rosa : arancio;
				}
				// occhi
				if (Math.hypot(Math.abs(u) - 0.33, y - 0.05) < 0.11) {
					return Math.hypot(Math.abs(u) - 0.30, y - 0.09) < 0.04 ? 0xFFFFFFFF : nero;
				}
				// nasino e bocca
				if (Math.abs(u) < 0.08 && y < -0.12 && y > -0.2) {
					return rosa;
				}
				if (y < -0.22 && y > -0.3 && Math.abs(u) < 0.2 && Math.abs(Math.abs(u) - 0.1) < 0.06) {
					return nero;
				}
				// righe sulla fronte
				if (y > 0.3 && y < 0.6 && (Math.abs(u) < 0.05 || Math.abs(Math.abs(u) - 0.18) < 0.04)) {
					return scuro;
				}
				return arancio;
			}
			default: { // faccina
				double r = Math.hypot(u, v);
				if (r > 0.9) {
					return 0;
				}
				if (r > 0.82) {
					return GenArredamento.rgb(230, 170, 20);
				}
				if (Math.abs(Math.abs(u) - 0.3) < 0.09 && v > 0.12 && v < 0.45) {
					return nero;
				}
				double rb = Math.hypot(u, v - 0.05);
				if (v < -0.1 && rb > 0.47 && rb < 0.6) {
					return nero;
				}
				if (Math.hypot(Math.abs(u) - 0.55, v + 0.1) < 0.12) {
					return GenArredamento.rgb(250, 150, 120);
				}
				return GenArredamento.rgb(255, 220, 50);
			}
		}
	}

	// ================================================================ pacco di Natale (pacco postale alto 3)

	static final int CARTONE = GenArredamento.rgb(185, 138, 85);
	static final int SCOTCH = GenArredamento.rgb(215, 180, 125);

	static void paccoDiNatale() throws IOException {
		GenArredamento.png("cartone", cartoneImg(16, false));
		GenArredamento.png("cartone_nastro", cartoneImg(16, true));
		GenArredamento.png("cartone_sopra", cartoneSopra());
		GenArredamento.png("cartone_frecce", frecce());
		GenArredamento.png("cartone_fragile", fragile());
		GenArredamento.png("etichetta_posta", etichetta());
		String c = t("cartone"), n = t("cartone_nastro");
		String[][] facce = {
			// north (davanti), south, east, west, up
			{ n, n, t("cartone_fragile"), t("cartone_fragile"), c },
			{ t("etichetta_posta"), n, c, c, c },
			{ n, n, t("cartone_frecce"), t("cartone_frecce"), t("cartone_sopra") },
		};
		List<String> vv = new ArrayList<>();
		for (int p = 0; p < 3; p++) {
			GenArredamento.El e = el(0, 0, 0, 16, 16, 16, c);
			String[] f = facce[p];
			e.faccia("north", f[0], null).faccia("south", f[1], null).faccia("east", f[2], null).faccia("west", f[3], null).faccia("up", f[4], null);
			GenArredamento.modello("pacco_di_natale_" + p, List.of(e));
			for (int d = 0; d < 4; d++) {
				vv.add(GenArredamento.v("facing=" + GenArredamento.VERSI[d] + ",parte=" + p, "pacco_di_natale_" + p, d * 90));
			}
		}
		GenArredamento.stati("pacco_di_natale", vv);
		oggettoTriplo("pacco_di_natale");
		GenArredamento.oggetto("pacco_di_natale", "pacco_di_natale_oggetto", "Pacco di Natale", "Christmas Parcel");
		// niente bottino: rompendolo esce l'albero
		GenArredamento.scrivi("data/" + NS + "/loot_table/blocks/pacco_di_natale.json", "{\n  \"type\": \"minecraft:block\",\n  \"pools\": []\n}\n");
		GenArredamento.ricetta("pacco_di_natale", new String[] { "PPP", "PSP", "PPP" },
			"\"P\": \"minecraft:paper\", \"S\": \"minecraft:spruce_sapling\"", 1);
	}

	static BufferedImage cartoneImg(int s, boolean nastro) {
		BufferedImage img = new BufferedImage(s, s, BufferedImage.TYPE_INT_ARGB);
		Random r = new Random(s * 7 + 3);
		double k = s / 16.0;
		for (int y = 0; y < s; y++) {
			for (int x = 0; x < s; x++) {
				double v = r.nextDouble();
				int col = GenArredamento.mix(CARTONE, v < 0.5 ? 0xFF000000 : 0xFFFFFFFF, Math.abs(v - 0.5) * 0.1);
				// le fibre orizzontali del cartone
				if ((y * 5 / s + x / (s / 4 + 1)) % 7 == 0 && r.nextInt(3) == 0) {
					col = GenArredamento.mix(col, 0xFF000000, 0.08);
				}
				if (nastro && x >= 6 * k && x < 10 * k) {
					col = GenArredamento.mix(SCOTCH, 0xFFFFFFFF, (x == (int) (7 * k) ? 0.25 : 0) + v * 0.05);
					if (x == (int) (6 * k) || x == (int) (10 * k) - 1) {
						col = GenArredamento.mix(SCOTCH, 0xFF000000, 0.12);
					}
				}
				img.setRGB(x, y, col);
			}
		}
		return img;
	}

	/** Sopra: lo scotch che corre da davanti a dietro e la fessura tra i due lembi. */
	static BufferedImage cartoneSopra() {
		BufferedImage img = cartoneImg(16, true);
		for (int x = 0; x < 16; x++) {
			if (x < 6 || x >= 10) {
				p(img, x, 8, GenArredamento.mix(CARTONE, 0xFF000000, 0.35));
			}
		}
		return img;
	}

	/** "Questo lato in alto": due frecce nere. */
	static BufferedImage frecce() {
		BufferedImage img = cartoneImg(16, false);
		int nero = GenArredamento.rgb(35, 30, 28);
		for (int cx : new int[] { 4, 11 }) {
			GenArredamento.riempi(img, cx, 6, cx + 1, 12, nero);
			for (int i = 0; i < 3; i++) {
				GenArredamento.riempi(img, cx - i, 3 + i, cx + 1 + i, 3 + i, nero);
			}
		}
		GenArredamento.riempi(img, 2, 13, 13, 13, nero);
		return img;
	}

	/** Il timbro rosso FRAGILE con il bicchiere. 32x32. */
	static BufferedImage fragile() {
		BufferedImage img = cartoneImg(32, false);
		int rosso = GenArredamento.rgb(190, 30, 30);
		// cornice
		for (int i = 1; i < 31; i++) {
			p(img, i, 6, rosso);
			p(img, i, 25, rosso);
		}
		for (int j = 6; j <= 25; j++) {
			p(img, 1, j, rosso);
			p(img, 30, j, rosso);
		}
		scrivi(img, "FRAGILE", 3, 18, rosso, 1);
		// bicchiere: coppa, gambo, base
		GenArredamento.riempi(img, 13, 8, 18, 9, rosso);
		GenArredamento.riempi(img, 14, 10, 17, 11, rosso);
		GenArredamento.riempi(img, 15, 12, 16, 13, rosso);
		GenArredamento.riempi(img, 13, 14, 18, 14, rosso);
		return img;
	}

	/** L'etichetta della posta sul davanti del pezzo di mezzo. 64x64. */
	static BufferedImage etichetta() {
		BufferedImage img = cartoneImg(64, true);
		int bianco = GenArredamento.rgb(246, 243, 232), grigio = GenArredamento.rgb(150, 145, 140), nero = GenArredamento.rgb(30, 30, 35);
		int rosso = GenArredamento.rgb(200, 20, 40), giallo = GenArredamento.rgb(250, 205, 40);
		// ombra e foglio
		GenArredamento.riempi(img, 7, 11, 58, 55, GenArredamento.mix(CARTONE, 0xFF000000, 0.3));
		GenArredamento.riempi(img, 6, 10, 57, 54, bianco);
		// fascia rossa in alto con la scritta POSTA e la busta gialla
		GenArredamento.riempi(img, 6, 10, 57, 18, rosso);
		scrivi(img, "POSTA", 9, 12, bianco, 1);
		GenArredamento.riempi(img, 46, 12, 54, 16, giallo);
		for (int i = 0; i < 4; i++) {
			p(img, 46 + i, 12 + i / 2 + (i > 1 ? 0 : 0), rosso);
			p(img, 54 - i, 12 + i / 2, rosso);
		}
		p(img, 50, 14, rosso);
		// mittente
		scrivi(img, "DA:", 8, 21, grigio, 1);
		scrivi(img, "BABBO", 21, 21, nero, 1);
		scrivi(img, "NATALE", 21, 27, nero, 1);
		// francobollo con l'alberello, dentellato
		GenArredamento.riempi(img, 45, 20, 55, 31, GenArredamento.rgb(255, 255, 255));
		for (int i = 45; i <= 55; i += 2) {
			p(img, i, 20, bianco == 0 ? 0 : GenArredamento.rgb(220, 215, 205));
			p(img, i, 31, GenArredamento.rgb(220, 215, 205));
		}
		GenArredamento.riempi(img, 46, 21, 54, 30, GenArredamento.rgb(170, 215, 240));
		int verde = GenArredamento.rgb(30, 130, 60);
		for (int r = 0; r < 6; r++) {
			GenArredamento.riempi(img, 50 - r / 2 - 1 + (r == 0 ? 1 : 0), 22 + r, 50 + r / 2 + 1 - (r == 0 ? 1 : 0), 22 + r, verde);
		}
		GenArredamento.riempi(img, 50, 28, 50, 29, GenArredamento.rgb(110, 70, 40));
		p(img, 50, 21, giallo);
		p(img, 48, 25, rosso);
		p(img, 51, 26, giallo);
		// timbro del postino: righe ondulate sopra il francobollo
		for (int riga = 0; riga < 3; riga++) {
			for (int x = 42; x <= 56; x++) {
				int y = 22 + riga * 3 + (int) Math.round(Math.sin(x * 0.8) * 0.8);
				if (x < 45 || x > 55 || x % 2 == 0) {
					p(img, x, y, GenArredamento.mix(grigio, 0xFF000000, 0.2));
				}
			}
		}
		// riga tratteggiata
		for (int x = 8; x <= 55; x += 2) {
			p(img, x, 34, grigio);
		}
		// destinatario, grande
		scrivi(img, "PER TE", 9, 38, rosso, 2);
		// codice a barre
		Random r = new Random(25);
		for (int x = 8; x <= 55; x++) {
			if (r.nextInt(3) > 0 || x == 8 || x == 55) {
				GenArredamento.riempi(img, x, 49, x, 52, nero);
			}
		}
		// bordino grigio del foglio
		for (int x = 6; x <= 57; x++) {
			p(img, x, 54, grigio);
		}
		for (int y = 18; y <= 54; y++) {
			p(img, 6, y, GenArredamento.mix(bianco, grigio, 0.5));
			p(img, 57, y, grigio);
		}
		return img;
	}

	static final Map<Character, String[]> FONT = Map.ofEntries(
		Map.entry('A', new String[] { ".#.", "#.#", "###", "#.#", "#.#" }),
		Map.entry('B', new String[] { "##.", "#.#", "##.", "#.#", "##." }),
		Map.entry('C', new String[] { ".##", "#..", "#..", "#..", ".##" }),
		Map.entry('D', new String[] { "##.", "#.#", "#.#", "#.#", "##." }),
		Map.entry('E', new String[] { "###", "#..", "##.", "#..", "###" }),
		Map.entry('F', new String[] { "###", "#..", "##.", "#..", "#.." }),
		Map.entry('G', new String[] { ".##", "#..", "#.#", "#.#", ".##" }),
		Map.entry('I', new String[] { "###", ".#.", ".#.", ".#.", "###" }),
		Map.entry('L', new String[] { "#..", "#..", "#..", "#..", "###" }),
		Map.entry('N', new String[] { "#..#", "##.#", "#.##", "#..#", "#..#" }),
		Map.entry('O', new String[] { ".#.", "#.#", "#.#", "#.#", ".#." }),
		Map.entry('P', new String[] { "###", "#.#", "###", "#..", "#.." }),
		Map.entry('R', new String[] { "##.", "#.#", "##.", "#.#", "#.#" }),
		Map.entry('S', new String[] { ".##", "#..", ".#.", "..#", "##." }),
		Map.entry('T', new String[] { "###", ".#.", ".#.", ".#.", ".#." }),
		Map.entry(':', new String[] { "...", ".#.", "...", ".#.", "..." }),
		Map.entry('!', new String[] { ".#.", ".#.", ".#.", "...", ".#." }),
		Map.entry(' ', new String[] { "...", "...", "...", "...", "..." }));

	/** Scrive con il carattere 3x5 (k = ingrandimento). */
	static void scrivi(BufferedImage img, String testo, int x0, int y0, int col, int k) {
		int x = x0;
		for (char ch : testo.toCharArray()) {
			String[] g = FONT.get(ch);
			for (int y = 0; y < 5; y++) {
				for (int i = 0; i < g[y].length(); i++) {
					if (g[y].charAt(i) == '#') {
						GenArredamento.riempi(img, x + i * k, y0 + y * k, x + i * k + k - 1, y0 + y * k + k - 1, col);
					}
				}
			}
			x += (g[0].length() + 1) * k;
		}
	}

	// ================================================================ albero di Natale

	static void albero() throws IOException {
		GenArredamento.png("aghi_di_abete", aghi());
		GenArredamento.png("vaso_rosso", pelo(GenArredamento.rgb(175, 35, 35), 5));
		String[] palle = { "rossa", "dorata", "blu", "argento" };
		int[] colPalle = { GenArredamento.rgb(210, 25, 35), GenArredamento.rgb(235, 185, 40), GenArredamento.rgb(40, 90, 220), GenArredamento.rgb(200, 205, 215) };
		for (int i = 0; i < palle.length; i++) {
			GenArredamento.png("pallina_" + palle[i], pallina(colPalle[i]));
		}
		int[] lucine = { GenArredamento.rgb(255, 60, 60), GenArredamento.rgb(255, 220, 60), GenArredamento.rgb(80, 160, 255), GenArredamento.rgb(90, 230, 90) };
		for (int fase = 0; fase < 3; fase++) {
			BufferedImage[] f = new BufferedImage[4];
			for (int i = 0; i < 4; i++) {
				f[i] = lampadina(lucine[(i + fase) % 4]);
			}
			GenArredamento.animata("lucina_" + fase, f, 12);
		}
		GenArredamento.png("stella_dorata", lampadina(GenArredamento.rgb(255, 215, 50)));

		String aghi = t("aghi_di_abete");
		List<GenArredamento.El> tutto = new ArrayList<>();
		tutto.add(el(4, 0, 4, 12, 5, 12, t("vaso_rosso")));
		tutto.add(el(3.5, 4, 3.5, 12.5, 5.5, 12.5, GenArredamento.ORO));
		tutto.add(el(6.5, 5.5, 6.5, 9.5, 9, 9.5, "minecraft:block/spruce_log"));
		// i rami a gradini: tre piani che si stringono
		double[][] piani = { { 8, 14, 12, 10, 8 }, { 20, 12, 10, 8, 6 }, { 32, 9, 7, 5, 3 } };
		int nPalla = 0, nLuce = 0;
		for (double[] pi : piani) {
			for (int s = 1; s < pi.length; s++) {
				double y = pi[0] + (s - 1) * 3, h = pi[s];
				tutto.add(el(8 - h, y, 8 - h, 8 + h, y + 3, 8 + h, aghi));
				if (h < 4) {
					continue;
				}
				// su ogni lato: una pallina appesa sotto il bordo e una lucina sopra
				for (int lato = 0; lato < 4; lato++) {
					double a = ((nPalla * 5) % 9) / 9.0 * (2 * h - 5) - (h - 2.5); // posizione lungo il lato
					tutto.add(lungoIlLato(lato, a, 8 + h, y - 1.2, 2.2, t("pallina_" + palle[nPalla % palle.length]), 0));
					nPalla++;
					double b = -a * 0.7 + (lato % 2 == 0 ? 1.5 : -1.5);
					tutto.add(lungoIlLato(lato, b, 8 + h - 0.6, y + 3, 1.2, t("lucina_" + (nLuce % 3)), 15));
					nLuce++;
				}
			}
		}
		tutto.add(el(6.5, 44, 6.5, 9.5, 46.5, 9.5, aghi)); // la punta
		// la stella in cima, che fa luce
		String st = t("stella_dorata");
		tutto.add(el(7.25, 46.5, 7.5, 8.75, 48, 8.5, st).luce(15));
		tutto.add(el(6.25, 48, 7.5, 9.75, 50.5, 8.5, st).luce(15));
		tutto.add(el(7.25, 50.5, 7.5, 8.75, 52.5, 8.5, st).luce(15));
		tutto.add(el(4.5, 49, 7.5, 11.5, 50, 8.5, st).luce(15));
		tutto.add(el(6.2, 46.2, 7.5, 7.3, 48.4, 8.5, st).luce(15).ruota("z", 22.5, 6.75, 48, 8));
		tutto.add(el(8.7, 46.2, 7.5, 9.8, 48.4, 8.5, st).luce(15).ruota("z", -22.5, 9.25, 48, 8));

		List<String> vv = new ArrayList<>();
		for (int p = 0; p < 3; p++) {
			GenArredamento.modello("albero_di_natale_" + p, taglia(tutto, p));
			for (int d = 0; d < 4; d++) {
				vv.add(GenArredamento.v("facing=" + GenArredamento.VERSI[d] + ",parte=" + p, "albero_di_natale_" + p, d * 90));
			}
		}
		GenArredamento.stati("albero_di_natale", vv);
		oggettoTriplo("albero_di_natale");
		GenArredamento.oggetto("albero_di_natale", "albero_di_natale_oggetto", "Albero di Natale", "Christmas Tree");
		GenArredamento.scrivi("data/" + NS + "/loot_table/blocks/albero_di_natale.json", """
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
			            "blocks": "%1$s:albero_di_natale",
			            "state": { "parte": "0" }
			          },
			          "name": "%1$s:albero_di_natale"
			        }
			      ],
			      "rolls": 1
			    }
			  ],
			  "random_sequence": "%1$s:blocks/albero_di_natale"
			}
			""".formatted(NS));
		GenArredamento.ASCIA.add("albero_di_natale");
		GenArredamento.ricetta("albero_di_natale", new String[] { " G ", "LLL", " T " },
			"\"G\": \"minecraft:gold_nugget\", \"L\": \"minecraft:spruce_leaves\", \"T\": \"minecraft:spruce_log\"", 1);
	}

	/** Un cubetto di lato {@code d} sul lato {@code lato} (0 nord, 1 est, 2 sud, 3 ovest) del ramo, a distanza {@code r} dal centro. */
	static GenArredamento.El lungoIlLato(int lato, double a, double r, double y, double d, String tex, int luce) {
		double cx, cz;
		switch (lato) {
			case 0 -> { cx = 8 + a; cz = 16 - r; }
			case 1 -> { cx = r; cz = 8 + a; }
			case 2 -> { cx = 8 - a; cz = r; }
			default -> { cx = 16 - r; cz = 8 - a; }
		}
		GenArredamento.El e = el(cx - d / 2, y, cz - d / 2, cx + d / 2, y + d, cz + d / 2, tex);
		// tutta la texture su ogni faccia (sono pallini piccoli)
		for (String f : new String[] { "down", "up", "north", "south", "west", "east" }) {
			e.faccia(f, tex, new double[] { 2, 2, 14, 14 });
		}
		return e.luce(luce);
	}

	/** Il pezzo dell'albero nel blocco {@code p} (0 in basso): taglio i cubi a 16 e 32; l'ultimo tiene anche quello che sporge sopra. */
	static List<GenArredamento.El> taglia(List<GenArredamento.El> tutto, int p) {
		double lo = p * 16, hi = p == 2 ? 1000 : (p + 1) * 16;
		List<GenArredamento.El> r = new ArrayList<>();
		for (GenArredamento.El e : tutto) {
			double y1 = Math.max(e.da[1], lo), y2 = Math.min(e.a[1], hi);
			if (y2 - y1 < 0.01) {
				continue;
			}
			GenArredamento.El c = new GenArredamento.El(new double[] { e.da[0], y1 - lo, e.da[2] }, new double[] { e.a[0], y2 - lo, e.a[2] });
			c.facce.putAll(e.facce);
			c.luce = e.luce;
			if (e.asse != null) {
				c.ruota(e.asse, e.angolo, e.centro[0], e.centro[1] - lo, e.centro[2]);
			}
			// i rami larghi piu' di un blocco: la texture si stira invece di uscire dal suo riquadro
			for (var en : c.facce.entrySet()) {
				if (en.getValue().uv() == null) {
					double[] uv = GenArredamento.uv(en.getKey(), c.da, c.a);
					for (int i = 0; i < 4; i++) {
						uv[i] = Math.max(0, Math.min(16, uv[i]));
					}
					if (uv[0] == uv[2]) {
						uv[0] = 0;
						uv[2] = 16;
					}
					if (uv[1] == uv[3]) {
						uv[1] = 0;
						uv[3] = 16;
					}
					en.setValue(new GenArredamento.Faccia(en.getValue().tex(), uv));
				}
			}
			r.add(c);
		}
		return r;
	}

	/** Modello in mano dei blocchi alti 3: le tre parti una sopra l'altra, rimpicciolite della meta' (i modelli stanno in -16..32). */
	static void oggettoTriplo(String nome) {
		List<GenArredamento.El> tutto = new ArrayList<>();
		for (int p = 0; p < 3; p++) {
			for (GenArredamento.El e : GenArredamento.GENERATI.get(nome + "_" + p)) {
				double su = p * 16;
				GenArredamento.El c = new GenArredamento.El(
					new double[] { 8 + (e.da[0] - 8) / 2, (e.da[1] + su) / 2, 8 + (e.da[2] - 8) / 2 },
					new double[] { 8 + (e.a[0] - 8) / 2, (e.a[1] + su) / 2, 8 + (e.a[2] - 8) / 2 });
				for (var en : e.facce.entrySet()) {
					double[] uv = en.getValue().uv() != null ? en.getValue().uv() : GenArredamento.uv(en.getKey(), e.da, e.a);
					c.facce.put(en.getKey(), new GenArredamento.Faccia(en.getValue().tex(), uv));
				}
				c.luce = e.luce;
				if (e.asse != null) {
					c.ruota(e.asse, e.angolo, 8 + (e.centro[0] - 8) / 2, (e.centro[1] + su) / 2, 8 + (e.centro[2] - 8) / 2);
				}
				tutto.add(c);
			}
		}
		try {
			GenArredamento.modello(nome + "_oggetto", tutto, """
				{
				    "gui": { "rotation": [ 30, 225, 0 ], "translation": [ 0, -4, 0 ], "scale": [ 0.5, 0.5, 0.5 ] },
				    "ground": { "rotation": [ 0, 0, 0 ], "translation": [ 0, 1, 0 ], "scale": [ 0.3, 0.3, 0.3 ] },
				    "fixed": { "rotation": [ 0, 0, 0 ], "translation": [ 0, -4, 0 ], "scale": [ 0.6, 0.6, 0.6 ] },
				    "thirdperson_righthand": { "rotation": [ 75, 45, 0 ], "translation": [ 0, 1.5, 0 ], "scale": [ 0.4, 0.4, 0.4 ] },
				    "firstperson_righthand": { "rotation": [ 0, 45, 0 ], "translation": [ 0, -1, 0 ], "scale": [ 0.45, 0.45, 0.45 ] },
				    "firstperson_lefthand": { "rotation": [ 0, 225, 0 ], "translation": [ 0, -1, 0 ], "scale": [ 0.45, 0.45, 0.45 ] }
				  }""");
		} catch (IOException ex) {
			throw new RuntimeException(ex);
		}
	}

	static BufferedImage aghi() {
		BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		Random r = new Random(77);
		int base = GenArredamento.rgb(30, 105, 50);
		for (int y = 0; y < 16; y++) {
			for (int x = 0; x < 16; x++) {
				double v = r.nextDouble();
				int c = GenArredamento.mix(base, v < 0.5 ? GenArredamento.rgb(10, 50, 25) : GenArredamento.rgb(70, 150, 70), Math.abs(v - 0.5) * 0.9);
				img.setRGB(x, y, c);
			}
		}
		return img;
	}

	/** Pallina lucida: colore con un riflesso bianco in alto a sinistra. */
	static BufferedImage pallina(int c) {
		BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		for (int y = 0; y < 16; y++) {
			for (int x = 0; x < 16; x++) {
				double d = Math.hypot(x - 5, y - 5) / 14;
				int col = GenArredamento.mix(GenArredamento.mix(c, 0xFFFFFFFF, Math.max(0, 0.6 - d * 2)), 0xFF000000, Math.max(0, d - 0.5) * 0.6);
				img.setRGB(x, y, col);
			}
		}
		return img;
	}

	/** Lampadina accesa: colore pieno, chiaro al centro. */
	static BufferedImage lampadina(int c) {
		BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		for (int y = 0; y < 16; y++) {
			for (int x = 0; x < 16; x++) {
				double d = Math.hypot(x - 7.5, y - 7.5) / 10;
				img.setRGB(x, y, GenArredamento.mix(c, 0xFFFFFFFF, Math.max(0, 0.55 - d)));
			}
		}
		return img;
	}
}
