import java.io.File;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Genera i modelli (block model, blockstate, item) dei pezzi per le automobili.
 * Ogni pezzo ha tre varianti: "tutto" (il blocco normale), "base" (solo il cubo) e "mobile" (solo la parte che si muove:
 * la ruota o il volante; per i pulsanti e' il bottone premuto).
 *
 * Uso: java tools/GenAutoModelli.java src/main/resources/assets/superpistoni
 */
public class GenAutoModelli {
	static final String NS = "superpistoni";

	public static void main(String[] args) throws Exception {
		File assets = new File(args[0]);
		File models = new File(assets, "models/block");
		File states = new File(assets, "blockstates");
		File items = new File(assets, "items");
		models.mkdirs();
		states.mkdirs();
		items.mkdirs();

		// ---- ruota: cubo di telaio + ruota sul lato nord (che il blockstate gira)
		List<String> cuboRuota = List.of(cubo("telaio", "telaio"));
		List<String> ruota = ruota();
		model(models, "ruota", "telaio", concat(cuboRuota, ruota));
		model(models, "ruota_base", "telaio", cuboRuota);
		model(models, "ruota_mobile", "telaio", ruota);
		blockstate(states, "ruota", "ruota", "ruota_base", "ruota_mobile");
		item(items, "ruota");

		// ---- volante: cubo del cruscotto + volante inclinato verso chi guida (a nord) con il clacson
		List<String> cuboCruscotto = List.of(cubo("cruscotto", "cruscotto"));
		List<String> volante = volante();
		model(models, "volante", "cruscotto", concat(cuboCruscotto, volante));
		model(models, "volante_base", "cruscotto", cuboCruscotto);
		model(models, "volante_mobile", "cruscotto", volante);
		blockstate(states, "volante", "volante", "volante_base", "volante_mobile");
		item(items, "volante");

		// ---- pulsanti: cubo del cruscotto + bottone sopra (alto o premuto)
		for (String nome : new String[] {"avanti", "indietro"}) {
			String tex = "pulsante_" + nome;
			model(models, "pulsante_" + nome, "cruscotto", concat(cuboCruscotto, List.of(bottone(tex, 2.0))));
			model(models, "pulsante_" + nome + "_premuto", "cruscotto", concat(cuboCruscotto, List.of(bottone(tex, 0.75))));
			blockstate(states, "pulsante_" + nome, "pulsante_" + nome, "pulsante_" + nome, "pulsante_" + nome + "_premuto");
			item(items, "pulsante_" + nome);
		}
	}

	// ------------------------------------------------------------------ pezzi

	static String cubo(String lati, String sopra) {
		StringBuilder faces = new StringBuilder();
		String[] dirs = {"north", "south", "east", "west", "up", "down"};
		for (int i = 0; i < dirs.length; i++) {
			String tex = dirs[i].equals("up") ? sopra : lati;
			faces.append(String.format(Locale.ROOT, "\"%s\": {\"uv\": [0, 0, 16, 16], \"texture\": \"#%s\", \"cullface\": \"%s\"}%s",
				dirs[i], tex, dirs[i], i < dirs.length - 1 ? ", " : ""));
		}
		return "{\"from\": [0, 0, 0], \"to\": [16, 16, 16], \"faces\": {" + faces + "}}";
	}

	/** Raggio della ruota e altezza del suo centro (pixel): tocca terra in basso e sporge un po' sopra il cubo. */
	static final double RAGGIO = 10.0;
	static final double CENTRO_Y = 10.0;
	static final double SPESSORE = 4.0;

	/** Una ruota rotonda (fatta a fette) di 20 pixel, sporgente di 4 pixel dal lato nord, con il cerchione e il bullone. */
	static List<String> ruota() {
		List<String> el = new ArrayList<>();
		double lato = 2 * RAGGIO;
		int y = 0;
		while (y < lato) {
			// fette alte 1 pixel; quelle uguali una sopra l'altra si uniscono
			int mezza = larghezza(y);
			int fine = y + 1;
			while (fine < lato && larghezza(fine) == mezza) {
				fine++;
			}
			double x0 = 8 - mezza;
			double x1 = 8 + mezza;
			double y0 = CENTRO_Y - RAGGIO + y;
			double y1 = CENTRO_Y - RAGGIO + fine;
			// la texture della gomma (16x16) copre tutta la ruota (20x20)
			double s = 16.0 / lato;
			double u0 = (lato - (x1 - (8 - RAGGIO))) * s;
			double u1 = (lato - (x0 - (8 - RAGGIO))) * s;
			double v0 = (lato - fine) * s;
			double v1 = (lato - y) * s;
			el.add(box(x0, y0, -SPESSORE, x1, y1, 0,
				face("north", u0, v0, u1, v1, "gomma"),
				face("up", 0, 0, 16, SPESSORE, "battistrada"),
				face("down", 0, 0, 16, SPESSORE, "battistrada"),
				face("east", 0, 0, SPESSORE, fine - y, "battistrada"),
				face("west", 0, 0, SPESSORE, fine - y, "battistrada")));
			y = fine;
		}
		// cerchione (10 pixel) e bullone
		double cy = CENTRO_Y;
		el.add(box(3, cy - 5, -SPESSORE - 1, 13, cy + 5, -SPESSORE,
			face("north", 3, 3, 13, 13, "cerchione"),
			face("up", 3, 0, 13, 1, "cerchione"),
			face("down", 3, 0, 13, 1, "cerchione"),
			face("east", 3, 3, 4, 13, "cerchione"),
			face("west", 3, 3, 4, 13, "cerchione")));
		el.add(box(7, cy - 1, -SPESSORE - 2, 9, cy + 1, -SPESSORE - 1,
			face("north", 7, 7, 9, 9, "cerchione"),
			face("up", 7, 7, 9, 8, "cerchione"),
			face("down", 7, 7, 9, 8, "cerchione"),
			face("east", 7, 7, 8, 9, "cerchione"),
			face("west", 7, 7, 8, 9, "cerchione")));
		return el;
	}

	/** Mezza larghezza (pixel interi) della fetta {@code riga} della ruota, contando dal basso. */
	static int larghezza(int riga) {
		double d = riga + 0.5 - RAGGIO;
		return (int) Math.round(Math.sqrt(Math.max(0.0, RAGGIO * RAGGIO - d * d)));
	}

	/**
	 * Volante inclinato di 30 gradi, centrato in (8, 18, 3), con il clacson rosso in mezzo. Sta un po' dentro il
	 * cruscotto, cosi' chi guida ci vede sopra (gli occhi sono a circa 23 pixel d'altezza).
	 */
	static List<String> volante() {
		String rot = "\"rotation\": {\"origin\": [8, 18, 3], \"axis\": \"x\", \"angle\": 30}";
		List<String> el = new ArrayList<>();
		// anello (4 lati)
		el.add(rotated(rot, box6(4.5, 21.5, 2, 11.5, 23, 4, "volante")));
		el.add(rotated(rot, box6(4.5, 13, 2, 11.5, 14.5, 4, "volante")));
		el.add(rotated(rot, box6(3, 14.5, 2, 4.5, 21.5, 4, "volante")));
		el.add(rotated(rot, box6(11.5, 14.5, 2, 13, 21.5, 4, "volante")));
		// razze
		el.add(rotated(rot, box6(4.5, 17.5, 2.5, 6.5, 18.5, 3.5, "volante")));
		el.add(rotated(rot, box6(9.5, 17.5, 2.5, 11.5, 18.5, 3.5, "volante")));
		el.add(rotated(rot, box6(7.5, 14.5, 2.5, 8.5, 16.5, 3.5, "volante")));
		// clacson
		el.add(rotated(rot, box(6.5, 16.5, 1.5, 9.5, 19.5, 4,
			face("north", 6.5, 6.5, 9.5, 9.5, "clacson"),
			face("south", 6.5, 6.5, 9.5, 9.5, "clacson"),
			face("up", 6.5, 5, 9.5, 7.5, "clacson"),
			face("down", 6.5, 9, 9.5, 11.5, "clacson"),
			face("east", 5, 6.5, 7.5, 9.5, "clacson"),
			face("west", 9, 6.5, 11.5, 9.5, "clacson"))));
		// piantone (va dentro il cruscotto)
		el.add(rotated(rot, box6(7, 17, 4, 9, 19, 10, "volante")));
		return el;
	}

	/** Bottone rotondo sopra il cubo: alto {@code altezza} pixel. */
	static String bottone(String tex, double altezza) {
		return box(3, 16, 3, 13, 16 + altezza, 13,
			face("up", 0, 0, 16, 16, tex),
			face("north", 0, 14, 16, 16, tex),
			face("south", 0, 14, 16, 16, tex),
			face("east", 0, 14, 16, 16, tex),
			face("west", 0, 14, 16, 16, tex));
	}

	// ------------------------------------------------------------------ json

	static String box(double x0, double y0, double z0, double x1, double y1, double z1, String... faces) {
		return String.format(Locale.ROOT, "{\"from\": [%s, %s, %s], \"to\": [%s, %s, %s], \"faces\": {%s}}",
			n(x0), n(y0), n(z0), n(x1), n(y1), n(z1), String.join(", ", faces));
	}

	/** Scatola con le 6 facce della stessa texture (uv della misura giusta, dentro 0..16). */
	static String box6(double x0, double y0, double z0, double x1, double y1, double z1, String tex) {
		double w = x1 - x0;
		double h = y1 - y0;
		double d = z1 - z0;
		return box(x0, y0, z0, x1, y1, z1,
			face("north", 0, 0, w, h, tex), face("south", 0, 0, w, h, tex),
			face("up", 0, 0, w, d, tex), face("down", 0, 0, w, d, tex),
			face("east", 0, 0, d, h, tex), face("west", 0, 0, d, h, tex));
	}

	static String rotated(String rot, String element) {
		return element.substring(0, element.length() - 1) + ", " + rot + "}";
	}

	static String face(String dir, double u0, double v0, double u1, double v1, String tex) {
		return String.format(Locale.ROOT, "\"%s\": {\"uv\": [%s, %s, %s, %s], \"texture\": \"#%s\"}", dir, n(u0), n(v0), n(u1), n(v1), tex);
	}

	static String n(double v) {
		return v == Math.rint(v) ? Integer.toString((int) v) : Double.toString(v);
	}

	static List<String> concat(List<String> a, List<String> b) {
		List<String> r = new ArrayList<>(a);
		r.addAll(b);
		return r;
	}

	static void model(File dir, String name, String particle, List<String> elements) throws Exception {
		String textures = String.join(", ",
			"\"particle\": \"" + NS + ":block/auto_" + particle + "\"",
			"\"telaio\": \"" + NS + ":block/auto_telaio\"",
			"\"cruscotto\": \"" + NS + ":block/auto_cruscotto\"",
			"\"gomma\": \"" + NS + ":block/auto_gomma\"",
			"\"battistrada\": \"" + NS + ":block/auto_battistrada\"",
			"\"cerchione\": \"" + NS + ":block/auto_cerchione\"",
			"\"volante\": \"" + NS + ":block/auto_volante\"",
			"\"clacson\": \"" + NS + ":block/auto_clacson\"",
			"\"pulsante_avanti\": \"" + NS + ":block/auto_pulsante_avanti\"",
			"\"pulsante_indietro\": \"" + NS + ":block/auto_pulsante_indietro\"");
		String json = "{\n  \"parent\": \"minecraft:block/block\",\n  \"textures\": {" + textures + "},\n  \"elements\": [\n    "
			+ String.join(",\n    ", elements) + "\n  ]\n}\n";
		Files.writeString(new File(dir, name + ".json").toPath(), json);
	}

	static void blockstate(File dir, String name, String tutto, String base, String mobile) throws Exception {
		String[] facing = {"north", "east", "south", "west"};
		String[] parti = {"tutto", "base", "mobile"};
		String[] modelli = {tutto, base, mobile};
		List<String> varianti = new ArrayList<>();
		for (int f = 0; f < 4; f++) {
			for (int p = 0; p < 3; p++) {
				String y = f == 0 ? "" : ", \"y\": " + (f * 90);
				varianti.add(String.format(Locale.ROOT, "\"facing=%s,parte=%s\": {\"model\": \"%s:block/%s\"%s}", facing[f], parti[p], NS, modelli[p], y));
			}
		}
		Files.writeString(new File(dir, name + ".json").toPath(), "{\n  \"variants\": {\n    " + String.join(",\n    ", varianti) + "\n  }\n}\n");
	}

	static void item(File dir, String name) throws Exception {
		Files.writeString(new File(dir, name + ".json").toPath(),
			"{\n  \"model\": {\n    \"type\": \"minecraft:model\",\n    \"model\": \"" + NS + ":block/" + name + "\"\n  }\n}\n");
	}
}
