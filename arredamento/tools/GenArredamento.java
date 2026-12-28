import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import javax.imageio.ImageIO;

/**
 * Genera tutto il mod Arredamento: modelli 3D (a scatole), stati, oggetti, bottini, ricette, tag degli attrezzi,
 * traduzioni e le texture (acqua e i canali animati del televisore).
 *
 * Uso (dalla cartella arredamento):
 *   java tools/GenArredamento.java
 *
 * I modelli sono disegnati con il davanti a NORD (z piccola); gli stati li girano con "y". Le forme nei file .java dei
 * blocchi devono restare simili alle scatole di qui.
 */
public class GenArredamento {
	static final String NS = "arredamento";
	static final Path RES = Path.of("src/main/resources");

	static final List<String> ASCIA = new ArrayList<>();
	static final List<String> PICCONE = new ArrayList<>();
	static final Map<String, String[]> NOMI = new LinkedHashMap<>(); // chiave di traduzione -> { italiano, inglese }

	static final String[][] LEGNI = {
		{ "quercia", "oak", "quercia", "Oak" },
		{ "abete", "spruce", "abete", "Spruce" },
		{ "betulla", "birch", "betulla", "Birch" },
		{ "quercia_scura", "dark_oak", "quercia scura", "Dark Oak" } };

	// texture di Minecraft
	static final String FERRO = "minecraft:block/iron_block";
	static final String ORO = "minecraft:block/gold_block";
	static final String LANA = "minecraft:block/white_wool";
	static final String LANA_ACCESA = "minecraft:block/ochre_froglight_side";
	static final String LUCE = "minecraft:block/glowstone";
	static final String BIANCO = "minecraft:block/white_concrete";
	static final String GRIGIO = "minecraft:block/light_gray_concrete";
	static final String NERO = "minecraft:block/black_concrete";
	static final String CERAMICA = "minecraft:block/quartz_block_bottom";
	static final String PIETRA = "minecraft:block/smooth_stone";
	static final String QUERCIA = "minecraft:block/oak_planks";
	static final String QUERCIA_SCURA = "minecraft:block/dark_oak_planks";
	// texture nostre
	static final String ACQUA = NS + ":block/acqua";

	static final String[] VERSI = { "north", "east", "south", "west" };

	public static void main(String[] args) throws IOException {
		NOMI.put("itemGroup." + NS, new String[] { "Casa", "Home" });
		NOMI.put("entity." + NS + ".seduta", new String[] { "Seduta", "Seat" });

		texture();

		// ---------------------------------------------------------------- sedie e tavoli
		for (String[] l : LEGNI) {
			String nome = "sedia_" + l[0];
			String t = "minecraft:block/" + l[1] + "_planks";
			modello(nome, List.of(
				el(2, 0, 2, 4, 8, 4, t), el(12, 0, 2, 14, 8, 4, t), el(2, 0, 12, 4, 8, 14, t), el(12, 0, 12, 14, 8, 14, t),
				el(2, 8, 2, 14, 10, 14, t),
				el(2, 10, 12, 4, 21, 14, t), el(12, 10, 12, 14, 21, 14, t),
				el(4, 14, 12.5, 12, 16, 13.5, t),
				el(1.5, 21, 11.5, 14.5, 23, 14.5, t)));
			girato(nome, nome);
			oggetto(nome, nome, "Sedia di " + l[2], l[3] + " Chair");
			bottino(nome);
			ASCIA.add(nome);
			ricetta(nome, new String[] { "P  ", "PPP", "S S" }, "\"P\": \"minecraft:" + l[1] + "_planks\", \"S\": \"minecraft:stick\"", 2);
		}
		for (String[] l : LEGNI) {
			tavolo("tavolo_" + l[0], "minecraft:block/" + l[1] + "_planks");
			oggetto("tavolo_" + l[0], "tavolo_" + l[0], "Tavolo di " + l[2], l[3] + " Table");
			bottino("tavolo_" + l[0]);
			ASCIA.add("tavolo_" + l[0]);
			ricetta("tavolo_" + l[0], new String[] { "PPP", "S S", "S S" }, "\"P\": \"minecraft:" + l[1] + "_planks\", \"S\": \"minecraft:stick\"", 2);
		}

		// ---------------------------------------------------------------- lampade
		for (boolean on : new boolean[] { false, true }) {
			String s = on ? "_accesa" : "";
			modello("abat_jour" + s, concat(List.of(
				el(5, 0, 5, 11, 1, 11, ORO), el(7.5, 1, 7.5, 8.5, 7, 8.5, ORO),
				el(7, 7, 7, 9, 9, 9, on ? LUCE : BIANCO).luce(on ? 15 : 0)),
				paralume(4, 7, 12, 13, on)));
			modello("lampadario" + s, concat(List.of(
				el(6, 15, 6, 10, 16, 10, ORO), el(7.5, 10, 7.5, 8.5, 15, 8.5, ORO),
				el(4.5, 9, 4.5, 11.5, 10, 11.5, on ? LANA_ACCESA : LANA).luce(on ? 15 : 0),
				el(6.5, 5.5, 6.5, 9.5, 8, 9.5, on ? LUCE : BIANCO).luce(on ? 15 : 0)),
				paralume(3, 5, 13, 9, on)));
			modello("lampada_da_terra_bassa", List.of(el(4, 0, 4, 12, 1, 12, ORO), el(7.5, 1, 7.5, 8.5, 16, 8.5, ORO)));
			modello("lampada_da_terra_alta" + s, concat(List.of(
				el(7.5, 0, 7.5, 8.5, 7, 8.5, ORO),
				el(7, 6, 7, 9, 8.5, 9, on ? LUCE : BIANCO).luce(on ? 15 : 0)),
				paralume(3, 6, 13, 14, on)));
			modello("interruttore" + s, List.of(
				el(5, 4, 15, 11, 12, 16, BIANCO),
				on ? el(7, 8, 14, 9, 10.5, 15, GRIGIO) : el(7, 5.5, 14, 9, 8, 15, GRIGIO)));
		}
		stati("abat_jour", List.of(v("accesa=false", "abat_jour", 0), v("accesa=true", "abat_jour_accesa", 0)));
		stati("lampadario", List.of(v("accesa=false", "lampadario", 0), v("accesa=true", "lampadario_accesa", 0)));
		{
			List<String> vv = new ArrayList<>();
			for (boolean on : new boolean[] { false, true }) {
				vv.add(v("half=lower,accesa=" + on, "lampada_da_terra_bassa", 0));
				vv.add(v("half=upper,accesa=" + on, "lampada_da_terra_alta" + (on ? "_accesa" : ""), 0));
			}
			stati("lampada_da_terra", vv);
			vv = new ArrayList<>();
			for (int f = 0; f < 4; f++) {
				for (boolean on : new boolean[] { false, true }) {
					vv.add(v("facing=" + VERSI[f] + ",accesa=" + on, "interruttore" + (on ? "_accesa" : ""), f * 90));
				}
			}
			stati("interruttore", vv);
		}
		modelloOggettoAlto("lampada_da_terra", "lampada_da_terra_bassa", "lampada_da_terra_alta");
		oggetto("abat_jour", "abat_jour", "Abat-jour", "Table Lamp");
		oggetto("lampada_da_terra", "lampada_da_terra_oggetto", "Lampada da terra", "Floor Lamp");
		oggetto("lampadario", "lampadario", "Lampadario", "Ceiling Lamp");
		// la lucina invisibile delle lampade accese (stato e blocco scritti a mano in LuceDiffusa): qui solo il nome
		NOMI.put("block." + NS + ".luce_diffusa", new String[] { "Luce della lampada", "Lamp Light" });
		oggetto("interruttore", "interruttore", "Interruttore della luce", "Light Switch");
		bottino("abat_jour");
		bottinoDoppio("lampada_da_terra");
		bottino("lampadario");
		bottino("interruttore");
		ricetta("abat_jour", new String[] { "W", "T", "G" }, "\"W\": \"minecraft:white_wool\", \"T\": \"minecraft:torch\", \"G\": \"minecraft:gold_ingot\"", 1);
		ricetta("lampada_da_terra", new String[] { "W", "T", "S", }, "\"W\": \"minecraft:white_wool\", \"T\": \"minecraft:torch\", \"S\": \"minecraft:stick\"", 1);
		ricetta("lampadario", new String[] { " N ", "WTW" }, "\"N\": \"minecraft:iron_nugget\", \"W\": \"minecraft:white_wool\", \"T\": \"minecraft:torch\"", 1);
		ricetta("interruttore", new String[] { "B", "R" }, "\"B\": \"minecraft:stone_button\", \"R\": \"minecraft:redstone\"", 2);

		// ---------------------------------------------------------------- cassetti
		for (boolean ap : new boolean[] { false, true }) {
			String s = ap ? "_aperto" : "";
			List<El> c = new ArrayList<>(List.of(
				el(1, 0, 2, 15, 13, 15, QUERCIA), el(0.5, 13, 1.5, 15.5, 14, 15.5, QUERCIA),
				el(2, 1, 1, 14, 6, 2, QUERCIA), el(7, 3, 0.5, 9, 4, 1, ORO)));
			c.addAll(cassetto(2, 14, 7, 12, 2, ap ? 6 : 0, new double[] { 8 }));
			modello("comodino" + s, c);

			List<El> k = new ArrayList<>(List.of(
				el(0, 0, 1, 16, 15, 16, QUERCIA), el(0, 15, 0.5, 16, 16, 16, QUERCIA),
				el(1, 1, 0, 15, 5, 1, QUERCIA), el(4, 2.5, -0.5, 6, 3.5, 0, ORO), el(10, 2.5, -0.5, 12, 3.5, 0, ORO),
				el(1, 6, 0, 15, 10, 1, QUERCIA), el(4, 7.5, -0.5, 6, 8.5, 0, ORO), el(10, 7.5, -0.5, 12, 8.5, 0, ORO)));
			k.addAll(cassetto(1, 15, 11, 14.5, 1, ap ? 7 : 0, new double[] { 5, 11 }));
			modello("cassettiera" + s, k);
		}
		for (String n : new String[] { "comodino", "cassettiera" }) {
			List<String> vv = new ArrayList<>();
			for (int f = 0; f < 4; f++) {
				vv.add(v("facing=" + VERSI[f] + ",open=false", n, f * 90));
				vv.add(v("facing=" + VERSI[f] + ",open=true", n + "_aperto", f * 90));
			}
			stati(n, vv);
			bottino(n);
			ASCIA.add(n);
		}
		oggetto("comodino", "comodino", "Comodino", "Nightstand");
		oggetto("cassettiera", "cassettiera", "Cassettiera", "Chest of Drawers");
		ricetta("comodino", new String[] { "SSS", "SCS" }, "\"S\": \"minecraft:oak_slab\", \"C\": \"minecraft:chest\"", 1);
		ricetta("cassettiera", new String[] { "PCP", "PCP" }, "\"P\": \"minecraft:oak_planks\", \"C\": \"minecraft:chest\"", 1);

		// ---------------------------------------------------------------- armadio e frigorifero
		armadio();
		frigorifero();
		for (String n : new String[] { "armadio", "frigorifero" }) {
			List<String> vv = new ArrayList<>();
			for (int f = 0; f < 4; f++) {
				for (String h : new String[] { "lower", "upper" }) {
					String m = n + (h.equals("lower") ? "_basso" : "_alto");
					vv.add(v("facing=" + VERSI[f] + ",half=" + h + ",open=false", m, f * 90));
					vv.add(v("facing=" + VERSI[f] + ",half=" + h + ",open=true", m + "_aperto", f * 90));
				}
			}
			stati(n, vv);
			modelloOggettoAlto(n, n + "_basso", n + "_alto");
			bottinoDoppio(n);
		}
		ASCIA.add("armadio");
		PICCONE.add("frigorifero");
		oggetto("armadio", "armadio_oggetto", "Armadio", "Wardrobe");
		oggetto("frigorifero", "frigorifero_oggetto", "Frigorifero", "Fridge");
		ricetta("armadio", new String[] { "PPP", "PCP", "PCP" }, "\"P\": \"minecraft:dark_oak_planks\", \"C\": \"minecraft:chest\"", 1);
		ricetta("frigorifero", new String[] { "QIQ", "QCQ", "QXQ" },
			"\"Q\": \"minecraft:quartz_block\", \"I\": \"minecraft:iron_ingot\", \"C\": \"minecraft:chest\", \"X\": \"minecraft:ice\"", 1);

		// ---------------------------------------------------------------- lavandini e water
		lavandini();
		fornello();
		specchio();
		modello("water", List.of(
			el(5, 0, 4, 11, 4, 11, CERAMICA), el(5, 0, 11, 11, 8, 13, CERAMICA),
			el(3, 4, 1, 13, 8, 3, CERAMICA), el(3, 4, 10, 13, 8, 12, CERAMICA), el(3, 4, 3, 5, 8, 10, CERAMICA), el(11, 4, 3, 13, 8, 10, CERAMICA),
			el(5, 4, 3, 11, 5, 10, CERAMICA), el(5, 5, 3, 11, 6, 10, ACQUA),
			el(3, 8, 1, 13, 9, 3, BIANCO), el(3, 8, 3, 5, 9, 10, BIANCO), el(11, 8, 3, 13, 9, 10, BIANCO),
			el(3, 9, 10.5, 13, 19, 11.5, BIANCO),
			el(2, 8, 12, 14, 16, 16, CERAMICA), el(7, 16, 13.5, 9, 16.5, 14.5, FERRO)));
		girato("water", "water");
		oggetto("water", "water", "Water", "Toilet");
		bottino("water");
		PICCONE.add("water");
		ricetta("water", new String[] { "K", "Q" }, "\"K\": \"minecraft:cauldron\", \"Q\": \"minecraft:quartz_slab\"", 1);

		// ---------------------------------------------------------------- televisore
		for (int c = 0; c <= 4; c++) {
			String schermo = c == 0 ? NS + ":block/schermo_spento" : NS + ":block/canale_" + c;
			El sch = el(1, 4, 6.9, 15, 13, 7, NERO).faccia("north", schermo, new double[] { 1, 3.5, 15, 12.5 }).luce(c == 0 ? 0 : 15);
			modello(c == 0 ? "televisore" : "televisore_" + c, List.of(
				el(4, 0, 6, 12, 1, 11, NERO), el(7, 1, 8, 9, 3, 10, NERO),
				el(0, 3, 7, 16, 14, 10, NERO), sch));
		}
		{
			List<String> vv = new ArrayList<>();
			for (int f = 0; f < 4; f++) {
				for (int c = 0; c <= 4; c++) {
					vv.add(v("facing=" + VERSI[f] + ",canale=" + c, c == 0 ? "televisore" : "televisore_" + c, f * 90));
				}
			}
			stati("televisore", vv);
		}
		oggetto("televisore", "televisore_1", "Televisore", "Television");
		bottino("televisore");
		PICCONE.add("televisore");
		ricetta("televisore", new String[] { "CGC", "CRC" },
			"\"C\": \"minecraft:black_concrete\", \"G\": \"minecraft:glass_pane\", \"R\": \"minecraft:redstone\"", 1);

		// ---------------------------------------------------------------- lavatrice e vestiti
		lavatrice();
		vestiti();

		// ---------------------------------------------------------------- regali (tools/GenRegali.java)
		GenRegali.genera();

		// ---------------------------------------------------------------- divani, trono e corona (tools/GenSalotto.java)
		GenSalotto.genera();

		// ---------------------------------------------------------------- tag e traduzioni
		tag("axe", ASCIA);
		tag("pickaxe", PICCONE);
		lingua("it_it", 0);
		lingua("en_us", 1);

		System.out.println("Fatto: " + NOMI.keySet().stream().filter(k -> k.startsWith("block.")).count() + " mobili.");
	}

	// ================================================================ mobili complicati

	/** Paralume: 4 pareti sottili di lana (accesa: lana che fa luce). */
	static List<El> paralume(double a, double y1, double b, double y2, boolean on) {
		String t = on ? LANA_ACCESA : LANA;
		int l = on ? 15 : 0;
		return List.of(
			el(a, y1, a, b, y2, a + 0.5, t).luce(l), el(a, y1, b - 0.5, b, y2, b, t).luce(l),
			el(a, y1, a + 0.5, a + 0.5, y2, b - 0.5, t).luce(l), el(b - 0.5, y1, a + 0.5, b, y2, b - 0.5, t).luce(l));
	}

	/** Il cassetto in alto: chiuso e' solo il frontale, aperto esce di {@code fuori} pixel e si vede dentro. */
	static List<El> cassetto(double x1, double x2, double y1, double y2, double z, double fuori, double[] pomelli) {
		List<El> c = new ArrayList<>();
		double f = z - 1 - fuori; // faccia davanti del frontale
		c.add(el(x1, y1, f, x2, y2, f + 1, QUERCIA));
		for (double p : pomelli) {
			c.add(el(p - 1, (y1 + y2) / 2 - 0.5, f - 0.5, p + 1, (y1 + y2) / 2 + 0.5, f, ORO));
		}
		if (fuori > 0) {
			c.add(el(x1, y1, f + 1, x1 + 1, y2 - 0.5, z, QUERCIA));
			c.add(el(x2 - 1, y1, f + 1, x2, y2 - 0.5, z, QUERCIA));
			c.add(el(x1 + 1, y1, f + 1, x2 - 1, y1 + 1, z, QUERCIA));
		}
		return c;
	}

	static void armadio() throws IOException {
		String t = QUERCIA_SCURA;
		for (boolean ap : new boolean[] { false, true }) {
			String s = ap ? "_aperto" : "";
			for (boolean alto : new boolean[] { false, true }) {
				List<El> e = new ArrayList<>(List.of(
					el(0, 0, 15, 16, 16, 16, t), el(0, 0, 1, 1, 16, 15, t), el(15, 0, 1, 16, 16, 15, t),
					alto ? el(1, 15, 1, 15, 16, 15, t) : el(1, 0, 1, 15, 1, 15, t)));
				double m1 = alto ? 0 : 13, m2 = alto ? 3 : 16; // maniglie vicino al centro dell'armadio
				if (!ap) {
					e.add(el(8, 0, 0, 16, 16, 1, t));
					e.add(el(0, 0, 0, 8, 16, 1, t));
					e.add(el(6.5, m1, -0.5, 7.5, m2, 0, ORO));
					e.add(el(8.5, m1, -0.5, 9.5, m2, 0, ORO));
				} else {
					// le ante girate di 90 gradi sui cardini (ai lati)
					e.add(el(15, 0, -8, 16, 16, 0, t));
					e.add(el(0, 0, -8, 1, 16, 0, t));
					e.add(el(16, m1, -7.5, 16.5, m2, -6.5, ORO));
					e.add(el(-0.5, m1, -7.5, 0, m2, -6.5, ORO));
					if (alto) {
						// asta con i vestiti appesi
						e.add(el(1, 12, 7.5, 15, 13, 8.5, FERRO));
						e.add(el(2, 3, 6, 4.5, 12, 10, "minecraft:block/red_wool"));
						e.add(el(5, 5, 6, 7.5, 12, 10, "minecraft:block/blue_wool"));
						e.add(el(8, 2, 6, 10.5, 12, 10, "minecraft:block/yellow_wool"));
						e.add(el(11, 4, 6, 13.5, 12, 10, "minecraft:block/lime_wool"));
					} else {
						// ripiano con le maglie piegate
						e.add(el(1, 7, 1, 15, 8, 15, t));
						e.add(el(2, 8, 4, 7, 10, 12, "minecraft:block/white_wool"));
						e.add(el(9, 8, 4, 14, 11, 12, "minecraft:block/purple_wool"));
						e.add(el(3, 1, 5, 13, 3, 12, "minecraft:block/brown_wool"));
					}
				}
				modello("armadio_" + (alto ? "alto" : "basso") + s, e);
			}
		}
	}

	static void frigorifero() throws IOException {
		String t = BIANCO;
		for (boolean ap : new boolean[] { false, true }) {
			String s = ap ? "_aperto" : "";
			int l = ap ? 12 : 0; // dentro c'e' la lucina
			for (boolean alto : new boolean[] { false, true }) {
				List<El> e = new ArrayList<>(List.of(
					el(0, 0, 15, 16, 16, 16, t).luce(l), el(0, 0, 1, 1, 16, 15, t), el(15, 0, 1, 16, 16, 15, t),
					alto ? el(1, 15, 1, 15, 16, 15, t) : el(1, 0, 1, 15, 1, 15, t)));
				double y1 = alto ? 0.25 : 0, y2 = alto ? 16 : 15.75; // la riga fra freezer e frigo
				double m1 = alto ? 1 : 10, m2 = alto ? 5 : 15;
				if (!ap) {
					e.add(el(0, y1, 0, 16, y2, 1, t));
					e.add(el(1.5, m1, -1, 2.5, m2, 0, GRIGIO));
				} else {
					// anta girata sul cardine di sinistra (x grande, a sinistra di chi guarda)
					e.add(el(15, y1, -16, 16, y2, 0, t));
					e.add(el(16, m1, -14.5, 17, m2, -13.5, GRIGIO));
					if (alto) {
						e.add(el(1, 8, 1, 15, 8.5, 15, GRIGIO).luce(l));
						e.add(el(3, 1, 3, 8, 5, 9, "minecraft:block/packed_ice"));
						e.add(el(9, 8.5, 4, 13, 11, 10, "minecraft:block/blue_ice"));
					} else {
						e.add(el(1, 6, 1, 15, 6.5, 15, GRIGIO).luce(l));
						e.add(el(1, 11, 1, 15, 11.5, 15, GRIGIO).luce(l));
						e.add(el(3, 1, 4, 7, 5, 8, "minecraft:block/melon_side"));
						e.add(el(9, 1, 5, 13, 4, 9, "minecraft:block/pumpkin_side"));
						e.add(el(4, 6.5, 6, 8, 9, 10, "minecraft:block/cake_side"));
						e.add(el(10, 11.5, 5, 12, 15, 7, BIANCO));
					}
				}
				modello("frigorifero_" + (alto ? "alto" : "basso") + s, e);
			}
		}
	}

	static void lavandini() throws IOException {
		for (boolean acqua : new boolean[] { false, true }) {
			String s = acqua ? "_acqua" : "";
			List<El> c = new ArrayList<>(List.of(
				// mobile sotto, con le ante
				el(0, 0, 0.5, 16, 10, 16, QUERCIA),
				el(1, 1, 0, 7.75, 9.5, 0.5, QUERCIA), el(8.25, 1, 0, 15, 9.5, 0.5, QUERCIA),
				el(6.5, 7, -0.5, 7.25, 9, 0, FERRO), el(8.75, 7, -0.5, 9.5, 9, 0, FERRO),
				// bordo del mobile intorno alla vasca
				el(0, 10, 0.5, 16, 14, 3, QUERCIA), el(0, 10, 12, 16, 14, 16, QUERCIA),
				el(0, 10, 3, 3, 14, 12, QUERCIA), el(13, 10, 3, 16, 14, 12, QUERCIA),
				// piano di lavoro
				el(0, 14, 0, 16, 16, 3, PIETRA), el(0, 14, 12, 16, 16, 16, PIETRA),
				el(0, 14, 3, 3, 16, 12, PIETRA), el(13, 14, 3, 16, 16, 12, PIETRA),
				// vasca d'acciaio
				el(3, 10, 3, 13, 10.5, 12, FERRO),
				el(3, 10.5, 3, 13, 15.9, 3.5, FERRO), el(3, 10.5, 11.5, 13, 15.9, 12, FERRO),
				el(3, 10.5, 3.5, 3.5, 15.9, 11.5, FERRO), el(12.5, 10.5, 3.5, 13, 15.9, 11.5, FERRO),
				el(7.5, 10.5, 7, 8.5, 10.6, 8, NERO),
				// rubinetto
				el(7, 16, 12.5, 9, 17, 14.5, FERRO), el(7.5, 17, 13, 8.5, 20, 14), el(7.5, 19, 9.5, 8.5, 20, 13, FERRO),
				el(5, 16, 13, 6, 17, 14, FERRO), el(10, 16, 13, 11, 17, 14, FERRO)));
			if (acqua) {
				c.add(el(7.6, 10.5, 9.6, 8.4, 19, 10.4, ACQUA));
				c.add(el(3.5, 10.5, 3.5, 12.5, 11.5, 11.5, ACQUA));
			}
			modello("lavandino" + s, c);

			List<El> b = new ArrayList<>(List.of(
				el(6, 0, 8, 10, 10, 12, CERAMICA),
				el(3, 10, 3, 13, 11, 15, CERAMICA),
				el(3, 11, 3, 13, 15, 4, CERAMICA), el(3, 11, 14, 13, 15, 15, CERAMICA),
				el(3, 11, 4, 4, 15, 14, CERAMICA), el(12, 11, 4, 13, 15, 14, CERAMICA),
				el(7.5, 11, 8.5, 8.5, 11.1, 9.5, NERO),
				el(7, 15, 12.5, 9, 16, 14, FERRO), el(7.5, 16, 13, 8.5, 18, 14, FERRO), el(7.5, 17, 9.5, 8.5, 18, 13, FERRO),
				el(5, 15, 13, 6, 16, 14, FERRO), el(10, 15, 13, 11, 16, 14, FERRO)));
			if (acqua) {
				b.add(el(7.6, 11, 9.6, 8.4, 17, 10.4, ACQUA));
				b.add(el(4, 11, 4, 12, 12, 14, ACQUA));
			}
			modello("lavandino_bagno" + s, b);
		}
		for (String n : new String[] { "lavandino", "lavandino_bagno" }) {
			List<String> vv = new ArrayList<>();
			for (int f = 0; f < 4; f++) {
				vv.add(v("facing=" + VERSI[f] + ",acqua=false", n, f * 90));
				vv.add(v("facing=" + VERSI[f] + ",acqua=true", n + "_acqua", f * 90));
			}
			stati(n, vv);
			bottino(n);
		}
		ASCIA.add("lavandino");
		PICCONE.add("lavandino_bagno");
		oggetto("lavandino", "lavandino", "Lavandino della cucina", "Kitchen Sink");
		oggetto("lavandino_bagno", "lavandino_bagno", "Lavandino del bagno", "Bathroom Sink");
		ricetta("lavandino", new String[] { "I", "K", "P" }, "\"I\": \"minecraft:iron_ingot\", \"K\": \"minecraft:cauldron\", \"P\": \"minecraft:oak_planks\"", 1);
		ricetta("lavandino_bagno", new String[] { "I", "K", "Q" }, "\"I\": \"minecraft:iron_ingot\", \"K\": \"minecraft:cauldron\", \"Q\": \"minecraft:quartz_block\"", 1);
	}

	/** Fornello: mobile bianco con lo sportello del forno e 4 manopole, piano d'acciaio con 4 fuochi e le griglie. */
	static void fornello() throws IOException {
		String fiamma = NS + ":block/fiamma";
		for (boolean on : new boolean[] { false, true }) {
			List<El> e = new ArrayList<>(List.of(
				el(0, 0, 0.5, 16, 14, 16, BIANCO),
				el(1.5, 1.5, 0, 14.5, 10.5, 0.5, BIANCO), el(3.5, 4, -0.1, 12.5, 9, 0, NERO),
				el(3, 11, -1, 13, 11.75, -0.25, FERRO), el(3, 11, -0.25, 3.75, 11.75, 0, FERRO), el(12.25, 11, -0.25, 13, 11.75, 0, FERRO),
				el(0, 14, 0, 16, 16, 16, FERRO)));
			for (double c : new double[] { 3, 6.33, 9.67, 13 }) {
				e.add(el(c - 0.75, 12.25, -0.5, c + 0.75, 13.75, 0.5, NERO));
			}
			// i centri devono restare quelli di FornelloBlock.FUOCHI
			for (double[] f : new double[][] { { 4.5, 4.5 }, { 11.5, 4.5 }, { 4.5, 11.5 }, { 11.5, 11.5 } }) {
				double x = f[0], z = f[1];
				e.add(el(x - 2, 16, z - 2, x + 2, 16.4, z + 2, NERO));
				e.add(el(x - 1, 16.4, z - 1, x + 1, 16.9, z + 1, GRIGIO));
				e.add(el(x - 3, 16.9, z - 0.4, x + 3, 17.5, z + 0.4, NERO));
				e.add(el(x - 0.4, 16.9, z - 3, x + 0.4, 17.5, z + 3, NERO));
				if (on) {
					e.add(el(x - 1.6, 16.4, z - 1.6, x + 1.6, 17.1, z - 1.2, fiamma).luce(15));
					e.add(el(x - 1.6, 16.4, z + 1.2, x + 1.6, 17.1, z + 1.6, fiamma).luce(15));
					e.add(el(x - 1.6, 16.4, z - 1.2, x - 1.2, 17.1, z + 1.2, fiamma).luce(15));
					e.add(el(x + 1.2, 16.4, z - 1.2, x + 1.6, 17.1, z + 1.2, fiamma).luce(15));
				}
			}
			modello("fornello" + (on ? "_acceso" : ""), e);
		}
		// una padella per ogni fuoco, appoggiata sulla griglia (17.5), col manico verso il lato piu' vicino
		double[][] fuochi = { { 4.5, 4.5 }, { 11.5, 4.5 }, { 4.5, 11.5 }, { 11.5, 11.5 } };
		for (int i = 0; i < 4; i++) {
			modello("fornello_padella_" + i, padella(fuochi[i][0], 17.5, fuochi[i][1], 1, fuochi[i][0] < 8 ? -1 : 1));
		}
		// stato a pezzi: il fornello (spento o acceso) e sopra le padelle che ci sono
		List<String> parti = new ArrayList<>();
		for (int f = 0; f < 4; f++) {
			String y = f == 0 ? "" : ", \"y\": " + f * 90;
			for (boolean on : new boolean[] { false, true }) {
				parti.add("    { \"when\": { \"facing\": \"%s\", \"acceso\": \"%s\" }, \"apply\": { \"model\": \"%s:block/fornello%s\"%s } }"
					.formatted(VERSI[f], on, NS, on ? "_acceso" : "", y));
			}
			for (int i = 0; i < 4; i++) {
				parti.add("    { \"when\": { \"facing\": \"%s\", \"padella_%d\": \"true\" }, \"apply\": { \"model\": \"%s:block/fornello_padella_%d\"%s } }"
					.formatted(VERSI[f], i, NS, i, y));
			}
		}
		scrivi("assets/" + NS + "/blockstates/fornello.json", "{\n  \"multipart\": [\n" + String.join(",\n", parti) + "\n  ]\n}\n");
		oggetto("fornello", "fornello", "Fornello", "Stove");
		bottino("fornello");
		PICCONE.add("fornello");
		ricetta("fornello", new String[] { "III", "QFQ" }, "\"I\": \"minecraft:iron_ingot\", \"Q\": \"minecraft:quartz_block\", \"F\": \"minecraft:furnace\"", 1);

		// l'oggetto padella: la stessa padella, piu' grande e al centro
		modello("padella", padella(4.8, 4, 8, 1.6, 1));
		oggettoSemplice("padella", "padella", "Padella", "Frying Pan");
		// nell'inventario (e per terra, nelle cornici) un disegno piatto, in mano la padella 3D
		pngOggetto("padella", padellaImg());
		scrivi("assets/" + NS + "/models/item/padella.json", """
			{
			  "parent": "minecraft:item/generated",
			  "textures": { "layer0": "%s:item/padella" }
			}
			""".formatted(NS));
		scrivi("assets/" + NS + "/items/padella.json", """
			{
			  "model": {
			    "type": "minecraft:select",
			    "property": "minecraft:display_context",
			    "cases": [
			      {
			        "when": [ "gui", "ground", "fixed" ],
			        "model": { "type": "minecraft:model", "model": "%1$s:item/padella" }
			      }
			    ],
			    "fallback": { "type": "minecraft:model", "model": "%1$s:block/padella" }
			  }
			}
			""".formatted(NS));
		ricetta("padella", new String[] { "IIS" }, "\"I\": \"minecraft:iron_ingot\", \"S\": \"minecraft:stick\"", 1);
		NOMI.put(NS + ".fornello.serve_padella", new String[] { "Metti prima una padella sul fuoco!", "Put a pan on the burner first!" });
		NOMI.put(NS + ".fornello.padelle_piene", new String[] { "Tutte le padelle sono gia' occupate", "All the pans are already busy" });
	}

	/**
	 * Padella nera col fondo grigio e il manico di legno. (cx, cz) centro, y0 dove poggia, k grandezza (1 = sui fuochi:
	 * larga 6 pixel), lato del manico: -1 verso x piccola, +1 verso x grande.
	 */
	static List<El> padella(double cx, double y0, double cz, double k, int lato) {
		String fondo = "minecraft:block/gray_concrete";
		double r = 3 * k, ri = 2.5 * k, h = 1.5 * k;
		List<El> e = new ArrayList<>(List.of(
			el(cx - ri, y0, cz - ri, cx + ri, y0 + 0.5 * k, cz + ri, NERO).faccia("up", fondo, null),
			el(cx - ri, y0, cz - r, cx + ri, y0 + h, cz - ri, NERO),
			el(cx - ri, y0, cz + ri, cx + ri, y0 + h, cz + r, NERO),
			el(cx - r, y0, cz - ri, cx - ri, y0 + h, cz + ri, NERO),
			el(cx + ri, y0, cz - ri, cx + r, y0 + h, cz + ri, NERO)));
		double m1 = lato > 0 ? cx + r : cx - r - 4 * k, m2 = lato > 0 ? cx + r + 4 * k : cx - r;
		e.add(el(m1, y0 + 0.75 * k, cz - 0.5 * k, m2, y0 + h, cz + 0.5 * k, QUERCIA_SCURA));
		return e;
	}

	/** Specchio da muro: pannello di 1 pixel dietro, cornice di ferro sui lati che non toccano un altro specchio. */
	static void specchio() throws IOException {
		String sp = NS + ":block/specchio";
		El vetro = el(0, 0, 15, 16, 16, 16, FERRO).faccia("north", sp, null);
		modello("specchio", List.of(vetro));
		El su = el(0, 15, 14.5, 16, 16, 15, FERRO), giu = el(0, 0, 14.5, 16, 1, 15, FERRO);
		El sx = el(0, 0, 14.5, 1, 16, 15, FERRO), dx = el(15, 0, 14.5, 16, 16, 15, FERRO);
		modello("specchio_bordo_su", List.of(su));
		modello("specchio_bordo_giu", List.of(giu));
		modello("specchio_bordo_sx", List.of(sx));
		modello("specchio_bordo_dx", List.of(dx));
		modello("specchio_oggetto", List.of(vetro, su, giu, sx, dx));
		List<String> parti = new ArrayList<>();
		String[][] bordi = { { "up", "su" }, { "down", "giu" }, { "sx", "sx" }, { "dx", "dx" } };
		for (int f = 0; f < 4; f++) {
			String y = f == 0 ? "" : ", \"y\": " + f * 90;
			parti.add("    { \"when\": { \"facing\": \"%s\" }, \"apply\": { \"model\": \"%s:block/specchio\"%s } }".formatted(VERSI[f], NS, y));
			for (String[] b : bordi) {
				parti.add("    { \"when\": { \"facing\": \"%s\", \"%s\": \"false\" }, \"apply\": { \"model\": \"%s:block/specchio_bordo_%s\"%s } }"
					.formatted(VERSI[f], b[0], NS, b[1], y));
			}
		}
		scrivi("assets/" + NS + "/blockstates/specchio.json", "{\n  \"multipart\": [\n" + String.join(",\n", parti) + "\n  ]\n}\n");
		oggetto("specchio", "specchio_oggetto", "Specchio", "Mirror");
		bottino("specchio");
		ricetta("specchio", new String[] { "P", "I" }, "\"P\": \"minecraft:glass_pane\", \"I\": \"minecraft:iron_ingot\"", 2);
	}

	/** Tavolo a pezzi: il piano sempre, ogni gamba solo se i due lati del suo angolo sono liberi. */
	static void tavolo(String nome, String t) throws IOException {
		modello(nome + "_piano", List.of(el(0, 14, 0, 16, 16, 16, t)));
		modello(nome + "_gamba", List.of(el(1, 0, 1, 3, 14, 3, t))); // angolo nord-ovest
		modello(nome, List.of(el(0, 14, 0, 16, 16, 16, t),
			el(1, 0, 1, 3, 14, 3, t), el(13, 0, 1, 15, 14, 3, t), el(1, 0, 13, 3, 14, 15, t), el(13, 0, 13, 15, 14, 15, t)));
		// angolo -> i due lati che lo toccano e la rotazione della gamba
		String[][] angoli = { { "north", "west", "0" }, { "north", "east", "90" }, { "south", "east", "180" }, { "south", "west", "270" } };
		StringBuilder p = new StringBuilder();
		p.append("    { \"apply\": { \"model\": \"%s:block/%s_piano\" } }".formatted(NS, nome));
		for (String[] a : angoli) {
			p.append(",\n    { \"when\": { \"%s\": \"false\", \"%s\": \"false\" }, \"apply\": { \"model\": \"%s:block/%s_gamba\", \"y\": %s } }"
				.formatted(a[0], a[1], NS, nome, a[2]));
		}
		scrivi("assets/" + NS + "/blockstates/" + nome + ".json", "{\n  \"multipart\": [\n" + p + "\n  ]\n}\n");
	}

	// ================================================================ lavatrice e vestiti

	/**
	 * Lavatrice: scocca bianca col cestello vero (un buco profondo dietro l'oblo'), sportello che da chiuso sporge di un
	 * pixel e da aperto e' girato sul cardine. Il davanti e' tutto disegnato (pannello dei comandi, oblo', panni).
	 */
	static void lavatrice() throws IOException {
		String buio = "minecraft:block/gray_concrete";
		for (boolean aperta : new boolean[] { false, true }) {
			for (boolean panni : new boolean[] { false, true }) {
				for (boolean accesa : new boolean[] { false, true }) {
					if (aperta && accesa) {
						continue;
					}
					String davanti = NS + ":block/" + (aperta ? "lavatrice_aperta" : (accesa ? "lavatrice_gira" : "lavatrice_davanti") + (panni ? "_panni" : ""));
					int l = accesa ? 6 : 0;
					List<El> e = new ArrayList<>(List.of(
						el(0, 9.5, 1, 16, 16, 6, BIANCO).faccia("north", davanti, null).faccia("down", FERRO, null).luce(l),
						el(0, 0, 1, 16, 3.5, 6, BIANCO).faccia("north", davanti, null).faccia("up", FERRO, null),
						el(0, 3.5, 1, 5, 9.5, 6, BIANCO).faccia("north", davanti, null).faccia("east", FERRO, null),
						el(11, 3.5, 1, 16, 9.5, 6, BIANCO).faccia("north", davanti, null).faccia("west", FERRO, null),
						el(0, 0, 6, 16, 16, 16, BIANCO).faccia("north", buio, null)));
					if (!aperta) {
						e.add(el(3, 1.5, 0, 13, 11.5, 1, BIANCO).faccia("north", davanti, null).luce(l));
					} else {
						// sportello girato sul cardine (x grande, a sinistra di chi guarda): l'oblo' si vede dai due lati
						String vetro = NS + ":block/lavatrice_davanti";
						double[] oblo = { 3, 4.5, 13, 14.5 };
						e.add(el(13, 1.5, -10, 14, 11.5, 0, BIANCO).faccia("east", vetro, oblo).faccia("west", vetro, oblo));
						if (panni) {
							e.add(el(5, 3.5, 2, 9, 5.5, 6, "minecraft:block/red_wool"));
							e.add(el(8, 3.5, 2.5, 11, 5, 6, "minecraft:block/blue_wool"));
							e.add(el(6, 5, 3, 10, 6.5, 6, "minecraft:block/yellow_wool"));
						}
					}
					modello("lavatrice" + (aperta ? "_aperta" : "") + (panni ? "_panni" : "") + (accesa ? "_accesa" : ""), e);
				}
			}
		}
		List<String> vv = new ArrayList<>();
		for (int f = 0; f < 4; f++) {
			for (boolean aperta : new boolean[] { false, true }) {
				for (boolean panni : new boolean[] { false, true }) {
					for (boolean accesa : new boolean[] { false, true }) {
						vv.add(v("facing=" + VERSI[f] + ",open=" + aperta + ",panni=" + panni + ",accesa=" + accesa,
							"lavatrice" + (aperta ? "_aperta" : "") + (panni ? "_panni" : "") + (accesa && !aperta ? "_accesa" : ""), f * 90));
					}
				}
			}
		}
		stati("lavatrice", vv);
		oggetto("lavatrice", "lavatrice_panni", "Lavatrice", "Washing Machine");
		bottino("lavatrice");
		PICCONE.add("lavatrice");
		ricetta("lavatrice", new String[] { "III", "IGI", "IKI" }, "\"I\": \"minecraft:iron_ingot\", \"G\": \"minecraft:glass_pane\", \"K\": \"minecraft:cauldron\"", 1);
		NOMI.put(NS + ".lavatrice.sta_lavando", new String[] { "Sta lavando! Spegnila dal pannello in alto", "It's washing! Turn it off on the panel at the top" });
		NOMI.put(NS + ".lavatrice.chiudi_sportello", new String[] { "Chiudi prima lo sportello!", "Close the door first!" });
		NOMI.put(NS + ".lavatrice.piena", new String[] { "La lavatrice e' piena", "The washing machine is full" });

		png("lavatrice_davanti", lavatriceImg(false, false, false, 0, 1));
		png("lavatrice_davanti_panni", lavatriceImg(false, true, false, 0, 1));
		png("lavatrice_aperta", lavatriceImg(true, false, false, 0, 1));
		for (boolean panni : new boolean[] { false, true }) {
			BufferedImage[] f = new BufferedImage[8];
			for (int i = 0; i < f.length; i++) {
				f[i] = lavatriceImg(false, panni, true, i, f.length);
			}
			animata("lavatrice_gira" + (panni ? "_panni" : ""), f, 2);
		}
	}

	static final int[] PANNI = { rgb(215, 50, 50), rgb(50, 90, 210), rgb(240, 205, 50), rgb(70, 180, 70), rgb(240, 240, 240) };

	/** Il davanti della lavatrice, 32x32: pannello dei comandi in alto e l'oblo' (centro 16,19) con quello che c'e' dentro. */
	static BufferedImage lavatriceImg(boolean aperta, boolean panni, boolean accesa, int f, int n) {
		BufferedImage img = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
		double giro = 2 * Math.PI * f / n;
		for (int y = 0; y < 32; y++) {
			for (int x = 0; x < 32; x++) {
				int c = rgb(244, 244, 246);
				if (x == 0 || x == 31) {
					c = rgb(216, 216, 222);
				}
				if (y == 28) {
					c = rgb(172, 174, 180);
				} else if (y > 28) {
					c = rgb(202, 204, 210);
				}
				// pannello dei comandi: cassetto del detersivo, display, lucina, manopola
				if (y < 8) {
					c = rgb(224, 227, 233);
					if (x >= 2 && x <= 10 && y >= 2 && y <= 5) {
						c = x == 2 || x == 10 || y == 2 || y == 5 ? rgb(168, 171, 180) : rgb(238, 240, 244);
					}
					if (x >= 13 && x <= 19 && y >= 2 && y <= 5) {
						c = rgb(24, 32, 40);
						if (accesa && (y == 3 || y == 4) && (x == 14 || x == 15 || x == 17 || x == 18) && !(f % 4 >= 2 && x == 15)) {
							c = rgb(70, 235, 120);
						}
					}
					if ((x == 22 || x == 23) && (y == 3 || y == 4)) {
						c = accesa ? rgb(70, 235, 100) : rgb(120, 72, 72);
					}
					double dm = Math.hypot(x + 0.5 - 27.5, y + 0.5 - 4);
					if (dm < 2.7) {
						c = dm > 1.9 ? rgb(120, 123, 132) : rgb(168, 171, 180);
						// la tacca della manopola gira mentre lava
						double a = accesa ? giro : 0;
						if (Math.hypot(x + 0.5 - (27.5 + Math.sin(a) * 1.2), y + 0.5 - (4 - Math.cos(a) * 1.2)) < 0.75) {
							c = rgb(40, 42, 48);
						}
					}
				} else if (y == 8) {
					c = rgb(182, 185, 192);
				}
				double dx = x + 0.5 - 16, dy = y + 0.5 - 19, d = Math.hypot(dx, dy);
				if (d < 10) {
					if (d >= 9) {
						c = rgb(138, 143, 154);
					} else if (d >= 8) {
						c = rgb(206, 210, 218);
					} else if (aperta) {
						c = d >= 6.5 ? rgb(84, 84, 92) : rgb(56, 56, 62); // la guarnizione di gomma
					} else {
						c = vetro(x, y, dx, dy, d, panni, accesa, f, giro);
					}
				}
				img.setRGB(x, y, c);
			}
		}
		return img;
	}

	/** Dentro all'oblo': cestello buio, panni fermi in basso oppure acqua, schiuma e panni che girano. */
	static int vetro(int x, int y, double dx, double dy, double d, boolean panni, boolean accesa, int f, double giro) {
		int c = mix(rgb(58, 72, 96), rgb(22, 28, 40), Math.max(0, Math.min(1, (dy + 8) / 16)));
		if ((x + y) % 4 == 0 && d < 6.5) {
			c = mix(c, rgb(150, 160, 175), 0.25); // i forellini del cestello
		}
		if (accesa) {
			double livello = 0.5 + Math.sin((x + f * 2) * 0.8) * 1.3;
			if (dy > livello) {
				c = mix(rgb(70, 145, 225), rgb(35, 85, 180), Math.min(1, (dy - livello) / 7));
				if (dy - livello < 1.4) {
					c = rgb(235, 245, 255); // schiuma
				}
			}
			// la scia dell'acqua che gira
			double a = Math.atan2(dy, dx) - giro;
			a -= Math.floor(a / (Math.PI / 2)) * (Math.PI / 2);
			if (a < 0.35 && d > 2 && d < 7) {
				c = mix(c, rgb(255, 255, 255), 0.35);
			}
			if (panni) {
				for (int k = 0; k < 4; k++) {
					double ak = giro + k * Math.PI / 2;
					double px = Math.cos(ak) * 4, py = Math.sin(ak) * 4;
					double dp = Math.hypot(dx - px, dy - py);
					if (dp < 2.3) {
						c = dp > 1.5 ? mix(PANNI[k], rgb(0, 0, 0), 0.25) : PANNI[k];
					}
				}
			}
			if (((x * 7 + y * 13 + f * 5) % 23) == 0) {
				c = rgb(245, 250, 255); // bollicine
			}
		} else if (panni) {
			double mucchio = 1.5 + Math.sin(x * 0.9) * 1.2;
			if (dy > mucchio) {
				int k = Math.floorMod((x + (y / 2) * 2) / 3, PANNI.length);
				c = (x + y) % 3 == 0 ? mix(PANNI[k], rgb(0, 0, 0), 0.2) : PANNI[k];
			}
		}
		// riflesso del vetro in alto a sinistra
		if (d > 5.3 && d < 6.5 && dx < -1.5 && dy < -1.5) {
			c = mix(c, rgb(255, 255, 255), 0.55);
		}
		return c;
	}

	// nome, italiano, inglese, colore, lana della ricetta
	static final Object[][] MAGLIETTE = {
		{ "rossa", "Maglietta rossa", "Red T-Shirt", rgb(214, 48, 48), "red" },
		{ "blu", "Maglietta blu", "Blue T-Shirt", rgb(52, 92, 214), "blue" },
		{ "gialla", "Maglietta gialla", "Yellow T-Shirt", rgb(244, 208, 52), "yellow" },
		{ "verde", "Maglietta verde", "Green T-Shirt", rgb(70, 180, 70), "lime" } };
	static final Object[][] PANTALONI = {
		{ "blu", "Pantaloni blu", "Blue Trousers", rgb(58, 86, 150), "blue" },
		{ "neri", "Pantaloni neri", "Black Trousers", rgb(48, 48, 56), "black" },
		{ "verdi", "Pantaloni verdi", "Green Trousers", rgb(84, 122, 62), "green" } };
	static final Object[][] CALZINI = {
		{ "bianchi", "Calzini bianchi", "White Socks", rgb(240, 240, 240), "white" },
		{ "rossi", "Calzini rossi", "Red Socks", rgb(214, 48, 48), "red" },
		{ "a_righe", "Calzini a righe", "Striped Socks", rgb(240, 240, 240), "white" } };

	/** Magliette, pantaloni e calzini: icona, disegno addosso (come le armature) e ricetta con la lana. */
	static void vestiti() throws IOException {
		String[] maglia = {
			"................", "................", "....###..###....", "..############..", ".##############.", ".##############.", ".###.######.###.",
			"..#..######..#..", ".....######.....", ".....######.....", ".....######.....", ".....######.....", ".....######.....", ".....######.....",
			"................", "................" };
		String[] braghe = {
			"................", "....########....", "....########....", "....########....", "....########....", "....###..###....", "....###..###....",
			"....###..###....", "....###..###....", "....###..###....", "....###..###....", "....###..###....", "....###..###....", "....###..###....",
			"....###..###....", "................" };
		String[] calze = {
			"................", "................", "..###.....###...", "..###.....###...", "..###.....###...", "..###.....###...", "..###.....###...",
			"..###.....###...", "..###.....###...", "..####....####..", "..######..######", "..######..######", "...#####...#####", "................",
			"................", "................" };
		int rosso = rgb(214, 48, 48);
		for (Object[] m : MAGLIETTE) {
			String nome = "maglietta_" + m[0];
			int c = (int) m[3];
			vestito(nome, (String) m[1], (String) m[2], icona(maglia, c, c, -1), "humanoid", magliettaAddosso(c));
			ricetta(nome, new String[] { "W W", "WWW", "WWW" }, "\"W\": \"minecraft:" + m[4] + "_wool\"", 1);
		}
		for (Object[] m : PANTALONI) {
			String nome = "pantaloni_" + m[0];
			int c = (int) m[3];
			vestito(nome, (String) m[1], (String) m[2], icona(braghe, c, c, 1), "humanoid_leggings", pantaloniAddosso(c));
			ricetta(nome, new String[] { "WWW", "W W", "W W" }, "\"W\": \"minecraft:" + m[4] + "_wool\"", 1);
		}
		for (Object[] m : CALZINI) {
			String nome = "calzini_" + m[0];
			int c = (int) m[3];
			boolean righe = m[0].equals("a_righe");
			vestito(nome, (String) m[1], (String) m[2], icona(calze, c, righe ? rosso : c, righe ? -1 : 2), "humanoid", calziniAddosso(c, righe ? rosso : c));
			if (righe) {
				ricetta(nome, new String[] { "R R", "W W" }, "\"W\": \"minecraft:white_wool\", \"R\": \"minecraft:red_wool\"", 1);
			} else {
				ricetta(nome, new String[] { "W W", "W W" }, "\"W\": \"minecraft:" + m[4] + "_wool\"", 1);
			}
		}
	}

	static void vestito(String nome, String it, String en, BufferedImage icona, String strato, BufferedImage addosso) throws IOException {
		NOMI.put("item." + NS + "." + nome, new String[] { it, en });
		pngOggetto(nome, icona);
		scrivi("assets/" + NS + "/models/item/" + nome + ".json", """
			{
			  "parent": "minecraft:item/generated",
			  "textures": { "layer0": "%s:item/%s" }
			}
			""".formatted(NS, nome));
		scrivi("assets/" + NS + "/items/" + nome + ".json", """
			{
			  "model": {
			    "type": "minecraft:model",
			    "model": "%s:item/%s"
			  }
			}
			""".formatted(NS, nome));
		scrivi("assets/" + NS + "/equipment/" + nome + ".json", """
			{
			  "layers": {
			    "%s": [
			      {
			        "texture": "%s:%s"
			      }
			    ]
			  }
			}
			""".formatted(strato, NS, nome));
		Path p = RES.resolve("assets/" + NS + "/textures/entity/equipment/" + strato + "/" + nome + ".png");
		Files.createDirectories(p.getParent());
		ImageIO.write(addosso, "png", p.toFile());
	}

	/** Icona da una sagoma: bordo piu' scuro, righe alternate col secondo colore, una riga in evidenza (bordo/cintura). */
	static BufferedImage icona(String[] sagoma, int c, int c2, int rigaScura) {
		BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		for (int y = 0; y < 16; y++) {
			for (int x = 0; x < 16; x++) {
				if (!pieno(sagoma, x, y)) {
					continue;
				}
				int k = y % 2 == 0 ? c : c2;
				boolean bordo = !pieno(sagoma, x - 1, y) || !pieno(sagoma, x + 1, y) || !pieno(sagoma, x, y - 1) || !pieno(sagoma, x, y + 1);
				if (bordo) {
					k = mix(k, rgb(0, 0, 0), 0.35);
				} else if (y == rigaScura) {
					k = mix(k, rgb(0, 0, 0), 0.2);
				} else if (!pieno(sagoma, x - 2, y) || !pieno(sagoma, x, y - 2)) {
					k = mix(k, rgb(255, 255, 255), 0.25);
				}
				img.setRGB(x, y, k);
			}
		}
		return img;
	}

	static boolean pieno(String[] sagoma, int x, int y) {
		return x >= 0 && x < 16 && y >= 0 && y < 16 && sagoma[y].charAt(x) == '#';
	}

	static void riempi(BufferedImage img, int x1, int y1, int x2, int y2, int c) {
		for (int y = y1; y <= y2; y++) {
			for (int x = x1; x <= x2; x++) {
				img.setRGB(x, y, c);
			}
		}
	}

	// Le texture addosso hanno la disposizione delle armature (64x32): busto da (16,16), braccio da (40,16), gamba da (0,16);
	// i lati di ogni pezzo sono le righe 20..31 (20 = in alto).

	/** Maglietta: tutto il busto con lo scollo davanti, e solo la parte alta delle braccia (maniche corte). */
	static BufferedImage magliettaAddosso(int c) {
		BufferedImage img = new BufferedImage(64, 32, BufferedImage.TYPE_INT_ARGB);
		int scuro = mix(c, rgb(0, 0, 0), 0.25);
		riempi(img, 20, 16, 35, 19, c);
		riempi(img, 16, 20, 39, 31, c);
		riempi(img, 16, 31, 39, 31, scuro);
		// scollo: davanti il busto va da x 20 a 27
		riempi(img, 22, 20, 25, 20, 0);
		riempi(img, 23, 21, 24, 21, 0);
		riempi(img, 21, 20, 21, 20, scuro);
		riempi(img, 26, 20, 26, 20, scuro);
		riempi(img, 22, 21, 22, 21, scuro);
		riempi(img, 25, 21, 25, 21, scuro);
		riempi(img, 23, 22, 24, 22, scuro);
		// maniche corte
		riempi(img, 44, 16, 47, 19, c);
		riempi(img, 40, 20, 55, 24, c);
		riempi(img, 40, 24, 55, 24, scuro);
		return img;
	}

	/** Pantaloni: la vita con la cintura e le gambe intere. */
	static BufferedImage pantaloniAddosso(int c) {
		BufferedImage img = new BufferedImage(64, 32, BufferedImage.TYPE_INT_ARGB);
		int scuro = mix(c, rgb(0, 0, 0), 0.3);
		riempi(img, 16, 27, 39, 31, c);
		riempi(img, 16, 27, 39, 27, scuro);
		riempi(img, 28, 16, 35, 19, c);
		riempi(img, 4, 16, 11, 19, c);
		riempi(img, 0, 20, 15, 31, c);
		riempi(img, 0, 31, 15, 31, scuro);
		return img;
	}

	/** Calzini: il piede e la caviglia, con l'elastico in alto (a righe se i due colori sono diversi). */
	static BufferedImage calziniAddosso(int c, int c2) {
		BufferedImage img = new BufferedImage(64, 32, BufferedImage.TYPE_INT_ARGB);
		riempi(img, 8, 16, 11, 19, c);
		for (int y = 26; y <= 31; y++) {
			riempi(img, 0, y, 15, y, y % 2 == 0 ? c2 : c);
		}
		if (c == c2) {
			riempi(img, 0, 26, 15, 26, mix(c, rgb(0, 0, 0), 0.2));
		}
		return img;
	}

	// ================================================================ modelli a scatole

	record Faccia(String tex, double[] uv) {
	}

	static class El {
		final double[] da, a;
		final Map<String, Faccia> facce = new LinkedHashMap<>();
		int luce;
		/** Rotazione facoltativa: asse, angolo, centro. */
		String asse;
		double angolo;
		double[] centro;

		El ruota(String asse, double angolo, double cx, double cy, double cz) {
			this.asse = asse;
			this.angolo = angolo;
			this.centro = new double[] { cx, cy, cz };
			return this;
		}

		El(double[] da, double[] a) {
			this.da = da;
			this.a = a;
		}

		El luce(int l) {
			this.luce = l;
			return this;
		}

		El faccia(String verso, String tex, double[] uv) {
			facce.put(verso, new Faccia(tex, uv));
			return this;
		}
	}

	static El el(double x1, double y1, double z1, double x2, double y2, double z2, String tex) {
		El e = new El(new double[] { x1, y1, z1 }, new double[] { x2, y2, z2 });
		for (String f : new String[] { "down", "up", "north", "south", "west", "east" }) {
			e.facce.put(f, new Faccia(tex, null));
		}
		return e;
	}

	/** Senza texture: ferro (per i pezzi di rubinetto). */
	static El el(double x1, double y1, double z1, double x2, double y2, double z2) {
		return el(x1, y1, z1, x2, y2, z2, FERRO);
	}

	@SafeVarargs
	static List<El> concat(List<El>... liste) {
		List<El> r = new ArrayList<>();
		for (List<El> l : liste) {
			r.addAll(l);
		}
		return r;
	}

	/**
	 * Coordinate fuori dal blocco: le sposto dentro 0..16 per la texture. Le uv non devono mai uscire da 0..16:
	 * fuori si legge la texture vicina nell'atlante, che cambia con i pacchetti di texture (sedia col minerale di
	 * smeraldo con JICKLUS).
	 */
	static double[] dentro(double a1, double a2) {
		if (a2 - a1 >= 16) {
			return new double[] { 0, 16 };
		}
		double d = Math.floor(a1 / 16) * 16;
		a1 -= d;
		a2 -= d;
		if (a2 > 16) {
			// il pezzo scavalca il bordo del blocco: lo appoggio al bordo
			a1 -= a2 - 16;
			a2 = 16;
		}
		return new double[] { a1, a2 };
	}

	static double[] uv(String f, double[] da, double[] a) {
		double[] x = dentro(da[0], a[0]), y = dentro(da[1], a[1]), z = dentro(da[2], a[2]);
		return switch (f) {
			case "north" -> new double[] { 16 - x[1], 16 - y[1], 16 - x[0], 16 - y[0] };
			case "south" -> new double[] { x[0], 16 - y[1], x[1], 16 - y[0] };
			case "west" -> new double[] { z[0], 16 - y[1], z[1], 16 - y[0] };
			case "east" -> new double[] { 16 - z[1], 16 - y[1], 16 - z[0], 16 - y[0] };
			case "up" -> new double[] { x[0], z[0], x[1], z[1] };
			default -> new double[] { x[0], 16 - z[1], x[1], 16 - z[0] };
		};
	}

	static void modello(String nome, List<El> els) throws IOException {
		modello(nome, els, null);
	}

	static void modello(String nome, List<El> els, String display) throws IOException {
		GENERATI.put(nome, els);
		Map<String, String> tex = new LinkedHashMap<>(); // texture -> variabile
		for (El e : els) {
			for (Faccia f : e.facce.values()) {
				tex.computeIfAbsent(f.tex, k -> "t" + tex.size());
			}
		}
		StringBuilder t = new StringBuilder();
		t.append("    \"particle\": \"").append(els.getFirst().facce.get("north").tex).append('"');
		for (var en : tex.entrySet()) {
			t.append(",\n    \"").append(en.getValue()).append("\": \"").append(en.getKey()).append('"');
		}
		StringBuilder el = new StringBuilder();
		for (int i = 0; i < els.size(); i++) {
			El e = els.get(i);
			StringBuilder fc = new StringBuilder();
			int j = 0;
			for (var en : e.facce.entrySet()) {
				double[] uv = en.getValue().uv != null ? en.getValue().uv : uv(en.getKey(), e.da, e.a);
				fc.append("        \"").append(en.getKey()).append("\": { \"uv\": [ ").append(n(uv[0])).append(", ").append(n(uv[1])).append(", ")
					.append(n(uv[2])).append(", ").append(n(uv[3])).append(" ], \"texture\": \"#").append(tex.get(en.getValue().tex)).append("\" }")
					.append(++j < e.facce.size() ? ",\n" : "\n");
			}
			el.append("    {\n      \"from\": [ ").append(n(e.da[0])).append(", ").append(n(e.da[1])).append(", ").append(n(e.da[2]))
				.append(" ],\n      \"to\": [ ").append(n(e.a[0])).append(", ").append(n(e.a[1])).append(", ").append(n(e.a[2])).append(" ],\n");
			if (e.luce > 0) {
				el.append("      \"light_emission\": ").append(e.luce).append(",\n");
			}
			if (e.asse != null) {
				el.append("      \"rotation\": { \"angle\": ").append(n(e.angolo)).append(", \"axis\": \"").append(e.asse).append("\", \"origin\": [ ")
					.append(n(e.centro[0])).append(", ").append(n(e.centro[1])).append(", ").append(n(e.centro[2])).append(" ] },\n");
			}
			el.append("      \"faces\": {\n").append(fc).append("      }\n    }").append(i + 1 < els.size() ? ",\n" : "\n");
		}
		scrivi("assets/" + NS + "/models/block/" + nome + ".json", """
			{
			  "parent": "minecraft:block/block",
			%s  "textures": {
			%s
			  },
			  "elements": [
			%s  ]
			}
			""".formatted(display == null ? "" : "  \"display\": " + display + ",\n", t, el));
	}

	/** Modello per l'oggetto dei mobili alti 2: le due meta' una sopra l'altra, rimpicciolite. */
	static void modelloOggettoAlto(String nome, String basso, String alto) throws IOException {
		List<El> tutto = new ArrayList<>(leggiModello(basso, 0));
		tutto.addAll(leggiModello(alto, 16));
		modello(nome + "_oggetto", tutto, """
			{
			    "gui": { "rotation": [ 30, 225, 0 ], "translation": [ 0, -3, 0 ], "scale": [ 0.36, 0.36, 0.36 ] },
			    "ground": { "rotation": [ 0, 0, 0 ], "translation": [ 0, 1, 0 ], "scale": [ 0.2, 0.2, 0.2 ] },
			    "fixed": { "rotation": [ 0, 0, 0 ], "translation": [ 0, -4, 0 ], "scale": [ 0.4, 0.4, 0.4 ] },
			    "thirdperson_righthand": { "rotation": [ 75, 45, 0 ], "translation": [ 0, 1.5, 0 ], "scale": [ 0.25, 0.25, 0.25 ] },
			    "firstperson_righthand": { "rotation": [ 0, 45, 0 ], "translation": [ 0, -1, 0 ], "scale": [ 0.3, 0.3, 0.3 ] },
			    "firstperson_lefthand": { "rotation": [ 0, 225, 0 ], "translation": [ 0, -1, 0 ], "scale": [ 0.3, 0.3, 0.3 ] }
			  }""");
	}

	/** Le scatole gia' generate (le ricordo mentre le scrivo). */
	static final Map<String, List<El>> GENERATI = new LinkedHashMap<>();

	static List<El> leggiModello(String nome, double su) {
		List<El> r = new ArrayList<>();
		for (El e : GENERATI.get(nome)) {
			El c = new El(new double[] { e.da[0], e.da[1] + su, e.da[2] }, new double[] { e.a[0], e.a[1] + su, e.a[2] });
			c.facce.putAll(e.facce);
			c.luce = e.luce;
			// le uv calcolate restano quelle del pezzo originale
			for (var en : e.facce.entrySet()) {
				if (en.getValue().uv == null) {
					c.facce.put(en.getKey(), new Faccia(en.getValue().tex, uv(en.getKey(), e.da, e.a)));
				}
			}
			r.add(c);
		}
		return r;
	}

	// ================================================================ stati, oggetti, dati

	static String v(String chiave, String modello, int y) {
		return "    \"" + chiave + "\": { \"model\": \"" + NS + ":block/" + modello + "\"" + (y != 0 ? ", \"y\": " + y : "") + " }";
	}

	static void stati(String nome, List<String> varianti) throws IOException {
		scrivi("assets/" + NS + "/blockstates/" + nome + ".json", "{\n  \"variants\": {\n" + String.join(",\n", varianti) + "\n  }\n}\n");
	}

	/** Solo FACING. */
	static void girato(String nome, String modello) throws IOException {
		List<String> vv = new ArrayList<>();
		for (int f = 0; f < 4; f++) {
			vv.add(v("facing=" + VERSI[f], modello, f * 90));
		}
		stati(nome, vv);
	}

	static void oggetto(String nome, String modello, String it, String en) throws IOException {
		NOMI.put("block." + NS + "." + nome, new String[] { it, en });
		scrivi("assets/" + NS + "/items/" + nome + ".json", """
			{
			  "model": {
			    "type": "minecraft:model",
			    "model": "%s:block/%s"
			  }
			}
			""".formatted(NS, modello));
	}

	/** Un oggetto che non e' un blocco (la padella). */
	static void oggettoSemplice(String nome, String modello, String it, String en) throws IOException {
		oggetto(nome, modello, it, en);
		NOMI.put("item." + NS + "." + nome, NOMI.remove("block." + NS + "." + nome));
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

	/** Mobili alti 2: l'oggetto esce solo dalla meta' bassa. */
	static void bottinoDoppio(String nome) throws IOException {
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
			          "condition": {
			            "type": "minecraft:match_block",
			            "blocks": "%1$s:%2$s",
			            "state": { "half": "lower" }
			          },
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

	static void tag(String attrezzo, List<String> blocchi) throws IOException {
		StringBuilder v = new StringBuilder();
		for (int i = 0; i < blocchi.size(); i++) {
			v.append("    \"").append(NS).append(':').append(blocchi.get(i)).append('"').append(i + 1 < blocchi.size() ? ",\n" : "\n");
		}
		scrivi("data/minecraft/tags/block/mineable/" + attrezzo + ".json", "{\n  \"replace\": false,\n  \"values\": [\n" + v + "  ]\n}\n");
	}

	static void lingua(String file, int col) throws IOException {
		StringBuilder s = new StringBuilder("{\n");
		int i = 0;
		for (var e : NOMI.entrySet()) {
			s.append("  \"").append(e.getKey()).append("\": \"").append(e.getValue()[col]).append('"').append(++i < NOMI.size() ? ",\n" : "\n");
		}
		scrivi("assets/" + NS + "/lang/" + file + ".json", s.append("}\n").toString());
	}

	// ================================================================ texture

	static void texture() throws IOException {
		png("acqua", acquaImg());
		png("schermo_spento", spentoImg());
		png("specchio", specchioImg());
		animata("canale_1", acquario(), 3);
		animata("canale_2", palla(), 2);
		animata("canale_3", fuochi(), 3);
		animata("canale_4", barre(), 4);
		animata("fiamma", fiamme(), 2);
	}

	/** Fiamma del gas: azzurra in basso, blu in alto, che tremola (4 fotogrammi 16x16). */
	static BufferedImage[] fiamme() {
		BufferedImage[] f = new BufferedImage[4];
		Random r = new Random(11);
		for (int i = 0; i < f.length; i++) {
			f[i] = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
			for (int y = 0; y < 16; y++) {
				for (int x = 0; x < 16; x++) {
					double t = y / 15.0 + (r.nextDouble() - 0.5) * 0.25;
					int c = mix(rgb(40, 90, 255), rgb(150, 230, 255), Math.max(0, Math.min(1, t)));
					f[i].setRGB(x, y, mix(c, rgb(255, 255, 255), r.nextDouble() * 0.15 * (i % 2 + 1)));
				}
			}
		}
		return f;
	}

	static BufferedImage acquaImg() {
		BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		Random r = new Random(7);
		for (int y = 0; y < 16; y++) {
			for (int x = 0; x < 16; x++) {
				double o = Math.sin((x + y * 0.6) * 0.8) * 0.5 + r.nextDouble() * 0.3;
				img.setRGB(x, y, rgb(40 + (int) (o * 30), 110 + (int) (o * 40), 220 + (int) (o * 25)));
			}
		}
		return img;
	}

	/** Specchio: argento chiaro un po' azzurro, piu' scuro in basso, con due riflessi in diagonale. */
	static BufferedImage specchioImg() {
		BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		for (int y = 0; y < 16; y++) {
			for (int x = 0; x < 16; x++) {
				int c = mix(rgb(214, 226, 234), rgb(160, 176, 190), y / 15.0);
				int d = x + y;
				if (d == 9 || d == 10 || d == 13) {
					c = mix(c, rgb(255, 255, 255), d == 13 ? 0.45 : 0.7);
				}
				img.setRGB(x, y, c);
			}
		}
		return img;
	}

	/** Icona della padella vista da sopra: tonda e nera col fondo grigio, manico di legno in diagonale. */
	static BufferedImage padellaImg() {
		BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		double cx = 6, cy = 9.5;
		for (int y = 0; y < 16; y++) {
			for (int x = 0; x < 16; x++) {
				double d = Math.hypot(x + 0.5 - cx, y + 0.5 - cy);
				if (d < 4.2) {
					img.setRGB(x, y, (x + y) % 5 == 0 ? rgb(105, 105, 110) : rgb(88, 88, 94));
				} else if (d < 5.6) {
					img.setRGB(x, y, d < 4.9 ? rgb(40, 40, 44) : rgb(20, 20, 22));
				}
			}
		}
		// manico dal bordo in alto a destra verso l'angolo
		for (int i = 0; i < 6; i++) {
			int x = 10 + i, y = 5 - i;
			img.setRGB(x, y, rgb(110, 72, 40));
			if (y + 1 < 16) {
				img.setRGB(x, y + 1, rgb(80, 50, 28));
			}
		}
		return img;
	}

	static void pngOggetto(String nome, BufferedImage img) throws IOException {
		Path p = RES.resolve("assets/" + NS + "/textures/item/" + nome + ".png");
		Files.createDirectories(p.getParent());
		ImageIO.write(img, "png", p.toFile());
	}

	static BufferedImage spentoImg() {
		BufferedImage img = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
		for (int y = 0; y < 32; y++) {
			for (int x = 0; x < 32; x++) {
				// nero lucido con un riflesso in diagonale
				boolean riflesso = Math.abs((x - y) - 6) < 2;
				img.setRGB(x, y, riflesso ? rgb(48, 52, 60) : rgb(22, 24, 28));
			}
		}
		return img;
	}

	/** Lo schermo usa la zona x 2..29, y 7..24 di ogni fotogramma 32x32. */
	static final int SX = 2, SY = 7, SW = 28, SH = 18;

	static BufferedImage[] fotogrammi(int n) {
		BufferedImage[] f = new BufferedImage[n];
		for (int i = 0; i < n; i++) {
			f[i] = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
		}
		return f;
	}

	static void p(BufferedImage img, int x, int y, int c) {
		if (x >= 0 && x < SW && y >= 0 && y < SH) {
			img.setRGB(SX + x, SY + y, c);
		}
	}

	static void sfondo(BufferedImage img, int alto, int basso) {
		for (int y = 0; y < 32; y++) {
			for (int x = 0; x < 32; x++) {
				img.setRGB(x, y, mix(alto, basso, Math.max(0, Math.min(1, (y - SY) / (double) SH))));
			}
		}
	}

	/** Canale 1: acquario, due pesci che nuotano e le bollicine. */
	static BufferedImage[] acquario() {
		int n = 28;
		BufferedImage[] f = fotogrammi(n);
		for (int i = 0; i < n; i++) {
			BufferedImage img = f[i];
			sfondo(img, rgb(60, 150, 230), rgb(15, 60, 140));
			// sabbia e alghe
			for (int x = 0; x < SW; x++) {
				p(img, x, SH - 1, rgb(220, 200, 130));
				p(img, x, SH - 2, (x * 7) % 5 == 0 ? rgb(200, 180, 110) : rgb(230, 210, 140));
			}
			for (int y = 0; y < 6; y++) {
				int ondula = (y + i / 4) % 2;
				p(img, 4 + ondula, SH - 3 - y, rgb(40, 160, 70));
				p(img, 22 - ondula, SH - 3 - y, rgb(50, 180, 80));
			}
			pesce(img, i % n - 5, 5, rgb(255, 140, 30), false);
			pesce(img, SW - (i * 2 % (SW + 10)) + 3, 11, rgb(250, 220, 50), true);
			// bollicine che salgono
			for (int b = 0; b < 3; b++) {
				int y = SH - 3 - ((i + b * 9) % (SH - 2));
				p(img, 10 + b * 5 + (y % 2), y, rgb(200, 235, 255));
			}
		}
		return f;
	}

	static void pesce(BufferedImage img, int x, int y, int c, boolean sinistra) {
		int d = sinistra ? -1 : 1;
		int scuro = mix(c, rgb(0, 0, 0), 0.3);
		// corpo 5x3, coda dietro, occhio davanti
		for (int dx = 0; dx < 5; dx++) {
			for (int dy = -1; dy <= 1; dy++) {
				if (!(Math.abs(dy) == 1 && (dx == 0 || dx == 4))) {
					p(img, x + d * dx, y + dy, c);
				}
			}
		}
		p(img, x - d, y, scuro);
		p(img, x - 2 * d, y - 1, scuro);
		p(img, x - 2 * d, y + 1, scuro);
		p(img, x + d * 3, y - 1, rgb(10, 10, 10));
	}

	/** Canale 2: un cartone con la palla rossa che rimbalza sul prato e il sole. */
	static BufferedImage[] palla() {
		int n = 24;
		BufferedImage[] f = fotogrammi(n);
		for (int i = 0; i < n; i++) {
			BufferedImage img = f[i];
			sfondo(img, rgb(120, 200, 255), rgb(190, 230, 255));
			for (int x = 0; x < SW; x++) {
				for (int y = SH - 4; y < SH; y++) {
					p(img, x, y, (x + y) % 3 == 0 ? rgb(60, 170, 60) : rgb(80, 200, 70));
				}
			}
			// sole
			for (int dx = -2; dx <= 2; dx++) {
				for (int dy = -2; dy <= 2; dy++) {
					if (dx * dx + dy * dy <= 5) {
						p(img, 23 + dx, 3 + dy, rgb(255, 220, 40));
					}
				}
			}
			// nuvoletta che passa
			int nx = (i / 2) % (SW + 8) - 6;
			for (int dx = 0; dx < 6; dx++) {
				p(img, nx + dx, 4, rgb(255, 255, 255));
				if (dx > 0 && dx < 5) p(img, nx + dx, 3, rgb(255, 255, 255));
			}
			// palla: rimbalzo a parabola, va avanti e indietro
			double t = (i % 12) / 12.0;
			int by = (int) Math.round(SH - 7 - 9 * 4 * t * (1 - t));
			int bx = 3 + (i < 12 ? i : 24 - i) * 2;
			boolean schiaccia = i % 12 == 0;
			for (int dx = -2; dx <= 2; dx++) {
				for (int dy = -2; dy <= 2; dy++) {
					if (dx * dx + dy * dy <= (schiaccia && Math.abs(dy) == 2 ? 1 : 5)) {
						p(img, bx + dx, by + dy, dx + dy < -1 ? rgb(255, 150, 150) : rgb(220, 30, 40));
					}
				}
			}
			// ombra
			p(img, bx - 1, SH - 4, rgb(40, 120, 40));
			p(img, bx, SH - 4, rgb(40, 120, 40));
			p(img, bx + 1, SH - 4, rgb(40, 120, 40));
		}
		return f;
	}

	/** Canale 3: fuochi d'artificio nel cielo di notte sopra la citta'. */
	static BufferedImage[] fuochi() {
		int n = 30;
		BufferedImage[] f = fotogrammi(n);
		int[][] scoppi = { { 7, 6, 0, 255, 80, 80 }, { 19, 4, 10, 120, 200, 255 }, { 13, 8, 20, 255, 230, 80 } };
		Random r = new Random(3);
		int[][] stelle = new int[12][2];
		for (int[] s : stelle) {
			s[0] = r.nextInt(SW);
			s[1] = r.nextInt(SH - 6);
		}
		for (int i = 0; i < n; i++) {
			BufferedImage img = f[i];
			sfondo(img, rgb(10, 10, 40), rgb(40, 30, 80));
			for (int[] s : stelle) {
				p(img, s[0], s[1], (s[0] + i) % 7 == 0 ? rgb(120, 120, 140) : rgb(220, 220, 240));
			}
			// palazzi
			int[] alt = { 4, 6, 3, 5, 7, 4, 5, 3 };
			for (int x = 0; x < SW; x++) {
				int h = alt[(x / 4) % alt.length];
				for (int y = SH - h; y < SH; y++) {
					boolean finestra = x % 4 == 1 && y % 2 == 0 && y < SH - 1 && ((x * 3 + y) % 5 != 0);
					p(img, x, y, finestra ? rgb(250, 220, 120) : rgb(20, 20, 30));
				}
			}
			for (int[] s : scoppi) {
				int t = (i - s[2] + n) % n;
				int c = rgb(s[3], s[4], s[5]);
				if (t < 4) {
					// il razzo che sale
					p(img, s[0], s[1] + 8 - t * 2, rgb(255, 240, 200));
				} else if (t < 12) {
					int raggio = t - 3;
					double sbiadito = (t - 4) / 8.0;
					int cc = mix(c, rgb(10, 10, 40), sbiadito * 0.8);
					for (int k = 0; k < 8; k++) {
						double a = k * Math.PI / 4;
						p(img, s[0] + (int) Math.round(Math.cos(a) * raggio), s[1] + (int) Math.round(Math.sin(a) * raggio), cc);
						if (raggio > 2) {
							p(img, s[0] + (int) Math.round(Math.cos(a) * (raggio - 1.5)), s[1] + (int) Math.round(Math.sin(a) * (raggio - 1.5)), mix(cc, rgb(10, 10, 40), 0.4));
						}
					}
				}
			}
		}
		return f;
	}

	/** Canale 4: le barre colorate, con la scritta che lampeggia "TV". */
	static BufferedImage[] barre() {
		int n = 8;
		BufferedImage[] f = fotogrammi(n);
		int[] colori = { rgb(235, 235, 235), rgb(235, 235, 40), rgb(40, 235, 235), rgb(40, 235, 40), rgb(235, 40, 235), rgb(235, 40, 40), rgb(40, 40, 235) };
		String[] tv = {
			"### # #",
			" #  # #",
			" #  # #",
			" #   # " };
		for (int i = 0; i < n; i++) {
			BufferedImage img = f[i];
			sfondo(img, rgb(0, 0, 0), rgb(0, 0, 0));
			for (int x = 0; x < SW; x++) {
				for (int y = 0; y < SH; y++) {
					int c = y < SH - 4 ? colori[x * colori.length / SW] : ((x / 4) % 2 == 0 ? rgb(20, 20, 20) : rgb(60, 60, 60));
					p(img, x, y, c);
				}
			}
			if (i < n / 2) {
				for (int y = 0; y < tv.length; y++) {
					for (int x = 0; x < tv[y].length(); x++) {
						p(img, 10 + x, 5 + y, tv[y].charAt(x) == '#' ? rgb(0, 0, 0) : rgb(255, 255, 255));
					}
				}
			}
		}
		return f;
	}

	static void animata(String nome, BufferedImage[] f, int tempo) throws IOException {
		int w = f[0].getWidth();
		BufferedImage img = new BufferedImage(w, w * f.length, BufferedImage.TYPE_INT_ARGB);
		for (int i = 0; i < f.length; i++) {
			img.getGraphics().drawImage(f[i], 0, w * i, null);
		}
		png(nome, img);
		scrivi("assets/" + NS + "/textures/block/" + nome + ".png.mcmeta", """
			{
			  "animation": {
			    "frametime": %d
			  }
			}
			""".formatted(tempo));
	}

	static int rgb(int r, int g, int b) {
		return new Color(clamp(r), clamp(g), clamp(b)).getRGB();
	}

	static int mix(int a, int b, double t) {
		Color x = new Color(a), y = new Color(b);
		return rgb((int) (x.getRed() + (y.getRed() - x.getRed()) * t), (int) (x.getGreen() + (y.getGreen() - x.getGreen()) * t),
			(int) (x.getBlue() + (y.getBlue() - x.getBlue()) * t));
	}

	static int clamp(int v) {
		return Math.max(0, Math.min(255, v));
	}

	static String n(double d) {
		return d == Math.rint(d) ? Integer.toString((int) d) : String.format(Locale.ROOT, "%s", d);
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
