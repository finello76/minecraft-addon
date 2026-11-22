import java.io.File;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Genera i modelli (block model, blockstate, item) dei pezzi della carrozzeria che si uniscono ai vicini:
 * sportelli (rosso, blu, giallo), sedili (nero, crema), portabagagli (rosso, blu, giallo) e il vetro.
 * Ogni pezzo ha un modello per ogni combinazione di "unito a sinistra" / "unito a destra" (nel modello girato a nord la
 * sinistra e' a ovest, x = 0, e la destra a est, x = 16); gli sportelli anche aperti e chiusi, con il cardine a sinistra
 * o a destra.
 *
 * Uso: java tools/GenAutoPezzi.java src/main/resources/assets/superpistoni
 */
public class GenAutoPezzi {
	static final String NS = "superpistoni";
	static final String[] CARROZZERIA = {"rosso", "blu", "giallo"};
	static final String[] SEDILI = {"nero", "crema"};
	static final String[] FACING = {"north", "east", "south", "west"};

	public static void main(String[] args) throws Exception {
		File assets = new File(args[0]);
		File models = new File(assets, "models/block");
		File states = new File(assets, "blockstates");
		File items = new File(assets, "items");
		models.mkdirs();
		states.mkdirs();
		items.mkdirs();

		for (String c : CARROZZERIA) {
			// ---- sportello
			String nome = "sportello_" + c;
			Map<String, String> tex = textures("vernice", "auto_vernice_" + c, "vetro", "auto_vetro", "cromo", "auto_cromo");
			List<String> varianti = new ArrayList<>();
			for (int f = 0; f < 4; f++) {
				for (boolean sx : new boolean[] {false, true}) {
					for (boolean dx : new boolean[] {false, true}) {
						for (boolean aperto : new boolean[] {false, true}) {
							for (String cerniera : new String[] {"left", "right"}) {
								String m = nome + "_" + suffisso(sx, dx) + (aperto ? "_aperto_" + (cerniera.equals("left") ? "s" : "d") : "_" + (cerniera.equals("left") ? "s" : "d"));
								if (f == 0) {
									model(models, m, "auto_vernice_" + c, tex, sportello(sx, dx, aperto, cerniera.equals("left")));
								}
								varianti.add(variante("facing=" + FACING[f] + ",sinistra=" + sx + ",destra=" + dx + ",open=" + aperto + ",hinge=" + cerniera, m, f));
							}
						}
					}
				}
			}
			blockstate(states, nome, varianti);
			item(items, nome, nome + "_no_s");

			// ---- portabagagli
			nome = "portabagagli_" + c;
			tex = textures("vernice", "auto_vernice_" + c, "baule", "auto_baule_" + c, "cromo", "auto_cromo", "gomma", "auto_volante");
			varianti = new ArrayList<>();
			for (boolean sx : new boolean[] {false, true}) {
				for (boolean dx : new boolean[] {false, true}) {
					String m = nome + "_" + suffisso(sx, dx);
					model(models, m, "auto_vernice_" + c, tex, portabagagli(sx, dx));
					for (int f = 0; f < 4; f++) {
						varianti.add(variante("facing=" + FACING[f] + ",sinistra=" + sx + ",destra=" + dx, m, f));
					}
				}
			}
			blockstate(states, nome, varianti);
			item(items, nome, nome + "_no");
		}

		// ---- sedili
		for (String c : SEDILI) {
			String nome = "sedile_" + c;
			Map<String, String> tex = textures("stoffa", "auto_sedile_" + c, "telaio", "auto_cruscotto");
			List<String> varianti = new ArrayList<>();
			for (boolean sx : new boolean[] {false, true}) {
				for (boolean dx : new boolean[] {false, true}) {
					String m = nome + "_" + suffisso(sx, dx);
					model(models, m, "auto_sedile_" + c, tex, sedile(sx, dx));
					for (int f = 0; f < 4; f++) {
						varianti.add(variante("facing=" + FACING[f] + ",sinistra=" + sx + ",destra=" + dx, m, f));
					}
				}
			}
			blockstate(states, nome, varianti);
			item(items, nome, nome + "_no");
		}

		// ---- vetro
		String nome = "vetro_auto";
		Map<String, String> tex = textures("vetro", "auto_vetro", "gomma", "auto_volante");
		List<String> varianti = new ArrayList<>();
		for (boolean sx : new boolean[] {false, true}) {
			for (boolean dx : new boolean[] {false, true}) {
				String m = nome + "_" + suffisso(sx, dx);
				model(models, m, "auto_vetro", tex, vetro(sx, dx));
				for (int f = 0; f < 4; f++) {
					varianti.add(variante("facing=" + FACING[f] + ",sinistra=" + sx + ",destra=" + dx, m, f));
				}
			}
		}
		blockstate(states, nome, varianti);
		item(items, nome, nome + "_no");
	}

	/** no = da solo, s = unito a sinistra, d = a destra, sd = da tutte e due le parti. */
	static String suffisso(boolean sx, boolean dx) {
		return sx && dx ? "sd" : sx ? "s" : dx ? "d" : "no";
	}

	// ------------------------------------------------------------------ pezzi (girati a nord)

	/**
	 * Sportello: pannello spesso 2 pixel sul lato nord, verniciato sotto, con il finestrino sopra e la maniglia cromata
	 * dalla parte opposta al cardine. Aperto: il pannello sta sul lato del cardine, verso l'interno (come le porte).
	 */
	static List<El> sportello(boolean sx, boolean dx, boolean aperto, boolean cernieraSinistra) {
		List<El> el = new ArrayList<>();
		el.add(El.box6(0, 0, 0, 16, 9, 2, "vernice"));
		el.add(El.box6(0, 14, 0, 16, 16, 2, "vernice"));
		if (!sx) {
			el.add(El.box6(0, 9, 0, 2, 14, 2, "vernice"));
		}
		if (!dx) {
			el.add(El.box6(14, 9, 0, 16, 14, 2, "vernice"));
		}
		El vetro = new El(sx ? 0 : 2, 9, 0.75, dx ? 16 : 14, 14, 1.25);
		vetro.faccia("north", "vetro").faccia("south", "vetro");
		el.add(vetro);
		if (!aperto) {
			double x = cernieraSinistra ? 11 : 2;
			el.add(El.box6(x, 7, -1, x + 3, 8, 0, "cromo"));
			return el;
		}
		List<El> girati = new ArrayList<>();
		for (El e : el) {
			girati.add(cernieraSinistra ? e.apertoSinistra() : e.apertoDestra());
		}
		return girati;
	}

	/** Portabagagli: un cubo verniciato con la riga del coperchio e la serratura; bordi scuri solo alle estremita'. */
	static List<El> portabagagli(boolean sx, boolean dx) {
		List<El> el = new ArrayList<>();
		El cubo = new El(0, 0, 0, 16, 16, 16);
		cubo.faccia("north", "baule").faccia("south", "vernice").faccia("east", "vernice").faccia("west", "vernice")
			.faccia("up", "vernice").faccia("down", "vernice").cull();
		el.add(cubo);
		el.add(El.box6(7, 9, -0.5, 9, 11, 0, "cromo"));
		if (!sx) {
			el.add(El.box6(0, 0, -0.25, 0.75, 16, 0, "gomma"));
			el.add(El.box6(0, 16, 0, 0.75, 16.25, 16, "gomma"));
		}
		if (!dx) {
			el.add(El.box6(15.25, 0, -0.25, 16, 16, 0, "gomma"));
			el.add(El.box6(15.25, 16, 0, 16, 16.25, 16, "gomma"));
		}
		return el;
	}

	/** Sedile che guarda a nord: telaio, cuscino, schienale (a sud), poggiatesta; i braccioli solo alle estremita'. */
	static List<El> sedile(boolean sx, boolean dx) {
		List<El> el = new ArrayList<>();
		double x0 = sx ? 0 : 2;
		double x1 = dx ? 16 : 14;
		el.add(El.box6(sx ? 0 : 1, 0, 1, dx ? 16 : 15, 3, 15, "telaio"));
		el.add(El.box6(x0, 3, 1, x1, 7, 13, "stoffa"));
		el.add(El.box6(x0, 3, 13, x1, 16, 16, "stoffa"));
		el.add(El.box6(4, 16, 13.5, 12, 20, 15.5, "stoffa"));
		if (!sx) {
			el.add(El.box6(0, 3, 1, 2, 10, 16, "stoffa"));
		}
		if (!dx) {
			el.add(El.box6(14, 3, 1, 16, 10, 16, "stoffa"));
		}
		return el;
	}

	/**
	 * Vetro inclinato di 20 gradi: in basso sul lato sud, la parte alta pende verso nord (dove sta chi guida).
	 * La cornice di gomma c'e' sopra, sotto e solo alle estremita' non unite.
	 */
	static List<El> vetro(boolean sx, boolean dx) {
		List<El> el = new ArrayList<>();
		El lastra = new El(sx ? 0 : 1, 0.5, 14.25, dx ? 16 : 15, 16.5, 14.75);
		lastra.faccia("north", "vetro").faccia("south", "vetro");
		el.add(lastra);
		el.add(El.box6(0, 0, 13.5, 16, 1, 15.5, "gomma"));
		el.add(El.box6(0, 16.5, 13.5, 16, 17.5, 15.5, "gomma"));
		if (!sx) {
			el.add(El.box6(0, 1, 13.5, 1, 16.5, 15.5, "gomma"));
		}
		if (!dx) {
			el.add(El.box6(15, 1, 13.5, 16, 16.5, 15.5, "gomma"));
		}
		for (El e : el) {
			e.rotazione = "\"rotation\": {\"origin\": [8, 0, 15], \"axis\": \"x\", \"angle\": -20}";
		}
		return el;
	}

	// ------------------------------------------------------------------ elementi

	/** Un elemento del modello: una scatola con le sue facce (direzione -> texture e uv). */
	static class El {
		double x0, y0, z0, x1, y1, z1;
		final Map<String, String[]> facce = new LinkedHashMap<>();
		boolean cull;
		String rotazione;

		El(double x0, double y0, double z0, double x1, double y1, double z1) {
			this.x0 = x0;
			this.y0 = y0;
			this.z0 = z0;
			this.x1 = x1;
			this.y1 = y1;
			this.z1 = z1;
		}

		/** Scatola con tutte e 6 le facce della stessa texture (uv prese dalla posizione, dentro 0..16). */
		static El box6(double x0, double y0, double z0, double x1, double y1, double z1, String tex) {
			El e = new El(x0, y0, z0, x1, y1, z1);
			for (String d : new String[] {"north", "south", "east", "west", "up", "down"}) {
				e.faccia(d, tex);
			}
			return e;
		}

		El faccia(String dir, String tex) {
			double[] uv = switch (dir) {
				case "north", "south" -> new double[] {x0, 16 - y1, x1, 16 - y0};
				case "east", "west" -> new double[] {z0, 16 - y1, z1, 16 - y0};
				default -> new double[] {x0, z0, x1, z1};
			};
			for (int i = 0; i < 4; i++) {
				uv[i] = Math.max(0, Math.min(16, uv[i]));
			}
			if (uv[2] - uv[0] < 0.01) {
				uv[2] = Math.min(16, uv[0] + 1);
			}
			if (uv[3] - uv[1] < 0.01) {
				uv[3] = Math.min(16, uv[1] + 1);
			}
			this.facce.put(dir, new String[] {tex, String.format(Locale.ROOT, "[%s, %s, %s, %s]", n(uv[0]), n(uv[1]), n(uv[2]), n(uv[3]))});
			return this;
		}

		El cull() {
			this.cull = true;
			return this;
		}

		/** Ruotato di 90 gradi sul cardine di sinistra (x = 0): il pannello va lungo il lato ovest, verso sud. */
		El apertoSinistra() {
			El e = new El(z0, y0, x0, z1, y1, x1);
			e.copiaFacce(this, Map.of("north", "west", "south", "east", "east", "south", "west", "north", "up", "up", "down", "down"));
			return e;
		}

		/** Ruotato di 90 gradi sul cardine di destra (x = 16): il pannello va lungo il lato est, verso sud. */
		El apertoDestra() {
			El e = new El(16 - z1, y0, 16 - x1, 16 - z0, y1, 16 - x0);
			e.copiaFacce(this, Map.of("north", "east", "south", "west", "east", "north", "west", "south", "up", "up", "down", "down"));
			return e;
		}

		private void copiaFacce(El da, Map<String, String> verso) {
			for (Map.Entry<String, String[]> f : da.facce.entrySet()) {
				this.facce.put(verso.get(f.getKey()), f.getValue());
			}
		}

		String json() {
			StringBuilder faces = new StringBuilder();
			for (Map.Entry<String, String[]> f : this.facce.entrySet()) {
				if (faces.length() > 0) {
					faces.append(", ");
				}
				faces.append(String.format(Locale.ROOT, "\"%s\": {\"uv\": %s, \"texture\": \"#%s\"%s}",
					f.getKey(), f.getValue()[1], f.getValue()[0], this.cull ? ", \"cullface\": \"" + f.getKey() + "\"" : ""));
			}
			String s = String.format(Locale.ROOT, "{\"from\": [%s, %s, %s], \"to\": [%s, %s, %s], \"faces\": {%s}",
				n(x0), n(y0), n(z0), n(x1), n(y1), n(z1), faces);
			return s + (this.rotazione != null ? ", " + this.rotazione : "") + "}";
		}
	}

	// ------------------------------------------------------------------ json

	static String n(double v) {
		return v == Math.rint(v) ? Integer.toString((int) v) : Double.toString(v);
	}

	static Map<String, String> textures(String... coppie) {
		Map<String, String> m = new LinkedHashMap<>();
		for (int i = 0; i < coppie.length; i += 2) {
			m.put(coppie[i], NS + ":block/" + coppie[i + 1]);
		}
		return m;
	}

	static void model(File dir, String name, String particle, Map<String, String> tex, List<El> elements) throws Exception {
		List<String> t = new ArrayList<>();
		t.add("\"particle\": \"" + NS + ":block/" + particle + "\"");
		for (Map.Entry<String, String> e : tex.entrySet()) {
			t.add("\"" + e.getKey() + "\": \"" + e.getValue() + "\"");
		}
		List<String> els = new ArrayList<>();
		for (El e : elements) {
			els.add(e.json());
		}
		String json = "{\n  \"parent\": \"minecraft:block/block\",\n  \"textures\": {" + String.join(", ", t) + "},\n  \"elements\": [\n    "
			+ String.join(",\n    ", els) + "\n  ]\n}\n";
		Files.writeString(new File(dir, name + ".json").toPath(), json);
	}

	static String variante(String chiave, String modello, int facing) {
		String y = facing == 0 ? "" : ", \"y\": " + (facing * 90);
		return String.format(Locale.ROOT, "\"%s\": {\"model\": \"%s:block/%s\"%s}", chiave, NS, modello, y);
	}

	static void blockstate(File dir, String name, List<String> varianti) throws Exception {
		Files.writeString(new File(dir, name + ".json").toPath(), "{\n  \"variants\": {\n    " + String.join(",\n    ", varianti) + "\n  }\n}\n");
	}

	static void item(File dir, String name, String modello) throws Exception {
		Files.writeString(new File(dir, name + ".json").toPath(),
			"{\n  \"model\": {\n    \"type\": \"minecraft:model\",\n    \"model\": \"" + NS + ":block/" + modello + "\"\n  }\n}\n");
	}
}
