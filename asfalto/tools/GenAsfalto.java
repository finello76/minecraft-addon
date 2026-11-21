import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import javax.imageio.ImageIO;

/**
 * Genera texture e file JSON del mod Asfalto (stati, modelli, oggetti, bottini, ricette, tag del piccone).
 *
 * Uso (dalla cartella asfalto):
 *   java tools/GenAsfalto.java
 *
 * Tutto e' deterministico (semi fissi): rilanciarlo lascia identiche le texture gia' fatte.
 */
public class GenAsfalto {
	static final String NS = "asfalto";
	static final Path RES = Path.of("src/main/resources");

	static final String ASFALTO = "asfalto";
	static final String TRATTEGGIATA = "asfalto_riga_tratteggiata";
	static final String CONTINUA = "asfalto_riga_continua";

	/** I cartelli: nome, se si puo' girare a destra/sinistra. */
	static final String[] CARTELLI = { "cartello_curva_pericolosa", "cartello_parcheggio", "cartello_divieto_di_accesso", "cartello_senso_unico" };
	static final String[] JERSEY = { "jersey", "jersey_rosso", "jersey_bianco" };
	static final String LAMPIONE = "lampione";

	/** Per il tag del piccone. */
	static final List<String> TUTTI = new ArrayList<>();

	public static void main(String[] args) throws IOException {
		asfalto();
		for (String c : CARTELLI) {
			cartello(c);
		}
		for (String j : JERSEY) {
			jersey(j);
		}
		lampione();

		// --- ricette ---
		String a = "\"A\": \"" + NS + ":" + ASFALTO + "\"";
		// ghiaia + carbone a scacchi -> 4 asfalto
		ricetta(ASFALTO, new String[] { "GC", "CG" }, "\"G\": \"minecraft:gravel\", \"C\": \"minecraft:coal\"", 4);
		// la tinta bianca "disegna" la riga: piena = continua, con un buco = tratteggiata
		ricetta(CONTINUA, new String[] { "WWW", "AAA" }, "\"W\": \"minecraft:white_dye\", " + a, 3);
		ricetta(TRATTEGGIATA, new String[] { "W W", "AAA" }, "\"W\": \"minecraft:white_dye\", " + a, 3);
		// cartelli: tinta sopra un lingotto di ferro sopra un bastone
		String ferro = "\"I\": \"minecraft:iron_ingot\", \"S\": \"minecraft:stick\"";
		ricetta("cartello_curva_pericolosa", new String[] { "R", "I", "S" }, "\"R\": \"minecraft:red_dye\", " + ferro, 1);
		ricetta("cartello_divieto_di_accesso", new String[] { "RWR", " I ", " S " }, "\"R\": \"minecraft:red_dye\", \"W\": \"minecraft:white_dye\", " + ferro, 1);
		ricetta("cartello_parcheggio", new String[] { "B", "I", "S" }, "\"B\": \"minecraft:blue_dye\", " + ferro, 1);
		ricetta("cartello_senso_unico", new String[] { "BWB", " I ", " S " }, "\"B\": \"minecraft:blue_dye\", \"W\": \"minecraft:white_dye\", " + ferro, 1);
		// jersey: a forma di jersey (stretto sopra, largo sotto)
		ricetta("jersey", new String[] { " C ", "CCC" }, "\"C\": \"minecraft:smooth_stone\"", 4);
		ricetta("jersey_rosso", new String[] { " C ", "CCC" }, "\"C\": \"minecraft:red_concrete\"", 4);
		ricetta("jersey_bianco", new String[] { " C ", "CCC" }, "\"C\": \"minecraft:white_concrete\"", 4);		// lampione: palo di ferro con la pietra luminosa in cima
		ricetta(LAMPIONE, new String[] { "IG", "I ", "I " }, "\"I\": \"minecraft:iron_ingot\", \"G\": \"minecraft:glowstone\"", 1);

		// --- piccone ---
		StringBuilder v = new StringBuilder();
		for (int i = 0; i < TUTTI.size(); i++) {
			v.append("    \"").append(NS).append(':').append(TUTTI.get(i)).append('"').append(i + 1 < TUTTI.size() ? ",\n" : "\n");
		}
		scrivi("data/minecraft/tags/block/mineable/pickaxe.json", "{\n  \"replace\": false,\n  \"values\": [\n" + v + "  ]\n}\n");

		System.out.println("Fatto: " + TUTTI.size() + " blocchi.");
	}

	// ================================================================ asfalto

	static void asfalto() throws IOException {
		BufferedImage base = asfaltoImg();
		png("block/asfalto", base);
		png("block/asfalto_riga_tratteggiata", riga(base, true));
		png("block/asfalto_riga_continua", riga(base, false));

		// asfalto semplice: un cubo normale
		scrivi("assets/" + NS + "/blockstates/" + ASFALTO + ".json", """
			{
			  "variants": {
			    "": { "model": "%s:block/%s" }
			  }
			}
			""".formatted(NS, ASFALTO));
		scrivi("assets/" + NS + "/models/block/" + ASFALTO + ".json", """
			{
			  "parent": "minecraft:block/cube_all",
			  "textures": { "all": "%s:block/asfalto" }
			}
			""".formatted(NS));
		oggettoBlocco(ASFALTO, ASFALTO);
		bottino(ASFALTO, null);

		// i due con la riga: la riga corre da nord a sud (axis=z); axis=x e' lo stesso modello girato
		for (String nome : new String[] { TRATTEGGIATA, CONTINUA }) {
			statoAsse(nome, nome);
			scrivi("assets/" + NS + "/models/block/" + nome + ".json", """
				{
				  "parent": "minecraft:block/cube",
				  "textures": {
				    "particle": "%1$s:block/asfalto",
				    "up": "%1$s:block/%2$s",
				    "down": "%1$s:block/asfalto",
				    "north": "%1$s:block/asfalto",
				    "south": "%1$s:block/asfalto",
				    "east": "%1$s:block/asfalto",
				    "west": "%1$s:block/asfalto"
				  }
				}
				""".formatted(NS, nome));
			oggettoBlocco(nome, nome);
			bottino(nome, null);
		}
	}

	/** Grigio scuro granuloso: sassolini piu' chiari e piu' scuri sparsi. */
	static BufferedImage asfaltoImg() {
		Random r = new Random(4242);
		BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		for (int y = 0; y < 16; y++) {
			for (int x = 0; x < 16; x++) {
				int g = 52 + r.nextInt(12);
				int v = r.nextInt(100);
				if (v < 8) {
					g = 80 + r.nextInt(14); // sassolino chiaro
				} else if (v < 16) {
					g = 38 + r.nextInt(6); // buchino scuro
				}
				img.setRGB(x, y, rgb(g, g, g + 3));
			}
		}
		return img;
	}

	/** La riga bianca larga 2 pixel nel mezzo (colonne 7-8), da nord (y=0) a sud (y=15). */
	static BufferedImage riga(BufferedImage base, boolean tratteggiata) {
		Random r = new Random(77);
		BufferedImage img = copia(base);
		for (int y = 0; y < 16; y++) {
			// tratteggiata: pezzo di riga di 8 pixel centrato (4..11), buco ai due bordi: tra due blocchi il buco e' di 8
			if (tratteggiata && (y < 4 || y > 11)) {
				continue;
			}
			for (int x = 7; x <= 8; x++) {
				int w = 226 + r.nextInt(20); // vernice un po' consumata
				img.setRGB(x, y, rgb(w, w, w - 6));
			}
		}
		return img;
	}

	// ================================================================ cartelli

	static final Color ROSSO = new Color(200, 30, 35);
	static final Color BLU = new Color(20, 80, 170);
	static final Color BIANCO = new Color(245, 245, 240);
	static final Color NERO = new Color(25, 25, 25);

	static void cartello(String nome) throws IOException {
		boolean girevole = nome.equals("cartello_curva_pericolosa") || nome.equals("cartello_senso_unico");
		BufferedImage fronte = disegnaCartello(nome);
		png("block/" + nome, fronte);
		png("block/" + nome + "_retro", retro(fronte));
		png("item/" + nome, fronte);
		if (girevole) {
			png("block/" + nome + "_specchio", specchia(fronte));
		}

		// modelli: palo sotto (uguale per tutti), sopra palo + cartello col disegno verso nord
		scrivi("assets/" + NS + "/models/block/cartello_palo.json", """
			{
			  "textures": { "particle": "%1$s:block/metallo", "palo": "%1$s:block/metallo" },
			  "elements": [
			    %2$s
			  ]
			}
			""".formatted(NS, palo(7, 0, 9, 16)));
		for (String var : girevole ? new String[] { "", "_specchio" } : new String[] { "" }) {
			scrivi("assets/" + NS + "/models/block/" + nome + var + ".json", """
				{
				  "textures": {
				    "particle": "%1$s:block/metallo",
				    "palo": "%1$s:block/metallo",
				    "fronte": "%1$s:block/%2$s%3$s",
				    "retro": "%1$s:block/%2$s_retro"
				  },
				  "elements": [
				    %4$s,
				    {
				      "from": [1, 2, 6.5], "to": [15, 16, 7],
				      "faces": {
				        "north": { "uv": [0, 0, 16, 16], "texture": "#fronte" },
				        "south": { "uv": [0, 0, 16, 16], "texture": "#retro" }
				      }
				    }
				  ]
				}
				""".formatted(NS, nome, var, palo(7, 0, 9, 14)));
		}

		// stati: half x facing x specchio
		StringBuilder bs = new StringBuilder("{\n  \"variants\": {\n");
		List<String> righe = new ArrayList<>();
		for (String half : new String[] { "lower", "upper" }) {
			for (String[] f : FACING) {
				for (String sp : new String[] { "false", "true" }) {
					String modello = half.equals("lower") ? "cartello_palo" : nome + (girevole && sp.equals("true") ? "_specchio" : "");
					righe.add("    \"facing=%s,half=%s,specchio=%s\": { \"model\": \"%s:block/%s\"%s }"
						.formatted(f[0], half, sp, NS, modello, f[1].equals("0") ? "" : ", \"y\": " + f[1]));
				}
			}
		}
		bs.append(String.join(",\n", righe)).append("\n  }\n}\n");
		scrivi("assets/" + NS + "/blockstates/" + nome + ".json", bs.toString());

		oggettoPiatto(nome);
		bottino(nome, "\"half\": \"lower\"");
	}

	/** Disegno 32x32 del cartello (sfondo trasparente dove non c'e' lamiera). */
	static BufferedImage disegnaCartello(String nome) {
		BufferedImage img = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = img.createGraphics();
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
		switch (nome) {
			case "cartello_curva_pericolosa" -> {
				// triangolo bianco bordato di rosso, curva nera a destra
				g.setColor(ROSSO);
				g.fill(new Polygon(new int[] { 16, 31, 1 }, new int[] { 1, 29, 29 }, 3));
				g.setColor(BIANCO);
				g.fill(new Polygon(new int[] { 16, 26, 6 }, new int[] { 9, 26, 26 }, 3));
				g.setColor(NERO);
				g.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND));
				Path2D curva = new Path2D.Double();
				curva.moveTo(14, 25);
				curva.curveTo(14, 18, 14, 17, 18, 15);
				g.draw(curva);
				// punta della freccia verso destra
				g.fill(new Polygon(new int[] { 17, 21, 16 }, new int[] { 12, 15, 17 }, 3));
			}
			case "cartello_parcheggio" -> {
				// quadrato blu con bordo bianco e P bianca
				g.setColor(BIANCO);
				g.fillRoundRect(1, 1, 30, 30, 6, 6);
				g.setColor(BLU);
				g.fillRoundRect(3, 3, 26, 26, 4, 4);
				g.setColor(BIANCO);
				g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 26));
				FontMetrics fm = g.getFontMetrics();
				int w = fm.stringWidth("P");
				g.drawString("P", 16 - w / 2f, 16 + (fm.getAscent() - fm.getDescent()) / 2f);
			}
			case "cartello_divieto_di_accesso" -> {
				// cerchio rosso con la sbarra bianca
				g.setColor(ROSSO);
				g.fillOval(1, 1, 30, 30);
				g.setColor(BIANCO);
				g.fillRect(6, 13, 20, 6);
			}
			case "cartello_senso_unico" -> {
				// rettangolo blu con la freccia bianca verso destra
				g.setColor(BIANCO);
				g.fillRect(0, 9, 32, 14);
				g.setColor(BLU);
				g.fillRect(1, 10, 30, 12);
				g.setColor(BIANCO);
				g.fillRect(5, 14, 15, 4);
				g.fill(new Polygon(new int[] { 19, 28, 19 }, new int[] { 11, 16, 21 }, 3));
			}
			default -> throw new IllegalArgumentException(nome);
		}
		g.dispose();
		// niente pixel mezzi trasparenti: Minecraft li disegnerebbe come vetro colorato
		for (int y = 0; y < 32; y++) {
			for (int x = 0; x < 32; x++) {
				int c = img.getRGB(x, y);
				int alfa = c >>> 24;
				img.setRGB(x, y, alfa >= 110 ? (c | 0xFF000000) : 0);
			}
		}
		return img;
	}

	/** Il retro: lamiera grigia con la stessa forma, vista da dietro (specchiata). */
	static BufferedImage retro(BufferedImage fronte) {
		Random r = new Random(9);
		BufferedImage img = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
		for (int y = 0; y < 32; y++) {
			for (int x = 0; x < 32; x++) {
				if ((fronte.getRGB(31 - x, y) >>> 24) != 0) {
					int g = 140 + r.nextInt(14);
					img.setRGB(x, y, rgb(g, g + 2, g + 6));
				}
			}
		}
		return img;
	}

	static BufferedImage specchia(BufferedImage img) {
		BufferedImage out = new BufferedImage(img.getWidth(), img.getHeight(), BufferedImage.TYPE_INT_ARGB);
		for (int y = 0; y < img.getHeight(); y++) {
			for (int x = 0; x < img.getWidth(); x++) {
				out.setRGB(img.getWidth() - 1 - x, y, img.getRGB(x, y));
			}
		}
		return out;
	}

	// ================================================================ jersey

	static void jersey(String nome) throws IOException {
		Random r = new Random(nome.hashCode());
		BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		for (int y = 0; y < 16; y++) {
			for (int x = 0; x < 16; x++) {
				int n = r.nextInt(10);
				int c = switch (nome) {
					case "jersey" -> {
						int g = 168 + n; // cemento
						yield rgb(g, g, g - 4);
					}
					case "jersey_rosso" -> rgb(196 + n, 32 + n / 2, 30 + n / 2);
					default -> rgb(236 + n / 2, 236 + n / 2, 232 + n / 2);
				};
				img.setRGB(x, y, c);
			}
		}
		if (nome.equals("jersey")) {
			// giunture scure alle due estremita' del pezzo
			for (int y = 0; y < 16; y++) {
				img.setRGB(0, y, rgb(120, 120, 118));
				img.setRGB(15, y, rgb(132, 132, 130));
			}
		}
		png("block/" + nome, img);

		// gradini del profilo: { margine, y da, y a }, lungo z (nord-sud)
		double[][] gradini = { { 1, 0, 2 }, { 3, 2, 5 }, { 4.5, 5, 8 }, { 5.5, 8, 13 } };
		List<String> el = new ArrayList<>();
		for (double[] g : gradini) {
			el.add("""
				{
				      "from": [%s, %s, 0], "to": [%s, %s, 16],
				      "faces": {
				        "north": { "texture": "#t", "cullface": "north" },
				        "south": { "texture": "#t", "cullface": "south" },
				        "east": { "texture": "#t" },
				        "west": { "texture": "#t" },
				        "up": { "texture": "#t" },
				        "down": { "texture": "#t", "cullface": "down" }
				      }
				    }""".formatted(n(g[0]), n(g[1]), n(16 - g[0]), n(g[2])));
		}
		scrivi("assets/" + NS + "/models/block/" + nome + ".json", """
			{
			  "parent": "minecraft:block/block",
			  "textures": { "particle": "%1$s:block/%2$s", "t": "%1$s:block/%2$s" },
			  "elements": [
			    %3$s
			  ]
			}
			""".formatted(NS, nome, String.join(",\n    ", el)));
		statoAsse(nome, nome);
		oggettoBlocco(nome, nome);
		bottino(nome, null);
	}

	// ================================================================ lampione

	static void lampione() throws IOException {
		Random r = new Random(31);
		BufferedImage metallo = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		for (int y = 0; y < 16; y++) {
			for (int x = 0; x < 16; x++) {
				int g = 92 + r.nextInt(10) + (x % 4 == 0 ? 8 : 0);
				metallo.setRGB(x, y, rgb(g, g + 3, g + 6));
			}
		}
		png("block/metallo", metallo);
		BufferedImage spenta = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		BufferedImage accesa = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		for (int y = 0; y < 16; y++) {
			for (int x = 0; x < 16; x++) {
				double d = Math.hypot(x - 7.5, y - 7.5) / 10.6; // 0 al centro, 1 negli angoli
				int s = (int) (200 - 40 * d);
				spenta.setRGB(x, y, rgb(s, s + 4, s + 10));
				accesa.setRGB(x, y, rgb(255, (int) (250 - 30 * d), (int) (205 - 80 * d)));
			}
		}
		png("block/lampada_spenta", spenta);
		png("block/lampada_accesa", accesa);

		scrivi("assets/" + NS + "/models/block/lampione_base.json", """
			{
			  "textures": { "particle": "%1$s:block/metallo", "palo": "%1$s:block/metallo" },
			  "elements": [
			    %2$s,
			    %3$s
			  ]
			}
			""".formatted(NS, palo(6, 0, 10, 4), palo(7, 4, 9, 16)));
		scrivi("assets/" + NS + "/models/block/lampione_palo.json", """
			{
			  "textures": { "particle": "%1$s:block/metallo", "palo": "%1$s:block/metallo" },
			  "elements": [
			    %2$s
			  ]
			}
			""".formatted(NS, palo(7, 0, 9, 16)));
		for (boolean acceso : new boolean[] { false, true }) {
			scrivi("assets/" + NS + "/models/block/lampione_testa" + (acceso ? "_accesa" : "") + ".json", """
				{
				  "ambientocclusion": false,
				  "textures": {
				    "particle": "%1$s:block/metallo",
				    "palo": "%1$s:block/metallo",
				    "lampada": "%1$s:block/lampada_%2$s"
				  },
				  "elements": [
				    %3$s,
				    %4$s,
				    {
				      "from": [7, 8, -8], "to": [9, 10, 7],
				      "faces": {
				        "north": { "texture": "#palo" }, "east": { "texture": "#palo" }, "west": { "texture": "#palo" },
				        "up": { "texture": "#palo" }, "down": { "texture": "#palo" }
				      }
				    },
				    {
				      "from": [4.5, 7, -13], "to": [11.5, 9, -5],
				      "faces": {
				        "north": { "texture": "#palo" }, "south": { "texture": "#palo" }, "east": { "texture": "#palo" },
				        "west": { "texture": "#palo" }, "up": { "texture": "#palo" }
				      }
				    },
				    {
				      "from": [5, 6, -12.5], "to": [11, 7, -5.5],%5$s
				      "faces": {
				        "north": { "texture": "#lampada" }, "south": { "texture": "#lampada" }, "east": { "texture": "#lampada" },
				        "west": { "texture": "#lampada" }, "down": { "texture": "#lampada" }
				      }
				    }
				  ]
				}
				""".formatted(NS, acceso ? "accesa" : "spenta", palo(7, 0, 9, 11), palo(6.5, 11, 9.5, 12),
					acceso ? "\n      \"light_emission\": 15," : ""));
		}

		// stati: facing x pezzo x acceso
		List<String> righe = new ArrayList<>();
		for (String[] f : FACING) {
			for (String pezzo : new String[] { "base", "palo", "testa" }) {
				for (String acceso : new String[] { "false", "true" }) {
					String modello = "lampione_" + pezzo + (pezzo.equals("testa") && acceso.equals("true") ? "_accesa" : "");
					String y = pezzo.equals("testa") && !f[1].equals("0") ? ", \"y\": " + f[1] : "";
					righe.add("    \"acceso=%s,facing=%s,pezzo=%s\": { \"model\": \"%s:block/%s\"%s }".formatted(acceso, f[0], pezzo, NS, modello, y));
				}
			}
		}
		scrivi("assets/" + NS + "/blockstates/" + LAMPIONE + ".json", "{\n  \"variants\": {\n" + String.join(",\n", righe) + "\n  }\n}\n");

		// icona: lampione intero visto di lato
		BufferedImage icona = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		int scuro = rgb(70, 74, 80);
		int chiaro = rgb(118, 122, 128);
		for (int y = 2; y <= 15; y++) {
			icona.setRGB(11, y, scuro);
			icona.setRGB(12, y, chiaro);
		}
		for (int x = 4; x <= 12; x++) {
			icona.setRGB(x, 2, scuro);
		}
		for (int x = 10; x <= 13; x++) {
			icona.setRGB(x, 15, scuro);
		}
		for (int x = 2; x <= 7; x++) {
			icona.setRGB(x, 3, scuro);
			icona.setRGB(x, 4, rgb(255, 240, 170));
		}
		png("item/" + LAMPIONE, icona);
		oggettoPiatto(LAMPIONE);
		bottino(LAMPIONE, "\"pezzo\": \"base\"");
	}

	// ================================================================ pezzi comuni

	/** facing, rotazione y del modello che guarda a nord. */
	static final String[][] FACING = { { "north", "0" }, { "east", "90" }, { "south", "180" }, { "west", "270" } };

	/** Un palo quadrato di metallo, da (a, y1, a) a (b, y2, b). */
	static String palo(double a, double y1, double b, double y2) {
		return """
			{
			      "from": [%1$s, %2$s, %1$s], "to": [%3$s, %4$s, %3$s],
			      "faces": {
			        "north": { "texture": "#palo" }, "south": { "texture": "#palo" },
			        "east": { "texture": "#palo" }, "west": { "texture": "#palo" },
			        "up": { "texture": "#palo" }, "down": { "texture": "#palo" }
			      }
			    }""".formatted(n(a), n(y1), n(b), n(y2));
	}

	static String n(double d) {
		return d == Math.rint(d) ? String.valueOf((long) d) : String.valueOf(d);
	}

	static void statoAsse(String nome, String modello) throws IOException {
		scrivi("assets/" + NS + "/blockstates/" + nome + ".json", """
			{
			  "variants": {
			    "axis=z": { "model": "%1$s:block/%2$s" },
			    "axis=x": { "model": "%1$s:block/%2$s", "y": 90 }
			  }
			}
			""".formatted(NS, modello));
	}

	static void oggettoBlocco(String nome, String modello) throws IOException {
		TUTTI.add(nome);
		scrivi("assets/" + NS + "/items/" + nome + ".json", """
			{
			  "model": {
			    "type": "minecraft:model",
			    "model": "%s:block/%s"
			  }
			}
			""".formatted(NS, modello));
	}

	/** Oggetto disegnato piatto (come le porte), con la texture in textures/item. */
	static void oggettoPiatto(String nome) throws IOException {
		TUTTI.add(nome);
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
	}

	/** Bottino: il blocco stesso; con {@code stato} solo dal pezzo indicato (es. la meta' bassa). */
	static void bottino(String nome, String stato) throws IOException {
		String condizione = stato == null ? "" : """
			          "condition": {
			            "type": "minecraft:match_block",
			            "blocks": "%s:%s",
			            "state": { %s }
			          },
			""".formatted(NS, nome, stato);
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
			%3$s          "name": "%1$s:%2$s"
			        }
			      ],
			      "rolls": 1
			    }
			  ],
			  "random_sequence": "%1$s:blocks/%2$s"
			}
			""".formatted(NS, nome, condizione));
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

	static BufferedImage copia(BufferedImage src) {
		BufferedImage img = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_ARGB);
		img.createGraphics().drawImage(src, new AffineTransform(), null);
		return img;
	}

	static int rgb(int r, int g, int b) {
		return 0xFF000000 | (clamp(r) << 16) | (clamp(g) << 8) | clamp(b);
	}

	static int clamp(int v) {
		return Math.max(0, Math.min(255, v));
	}

	static void png(String nome, BufferedImage img) throws IOException {
		Path p = RES.resolve("assets/" + NS + "/textures/" + nome + ".png");
		Files.createDirectories(p.getParent());
		ImageIO.write(img, "png", p.toFile());
	}

	static void scrivi(String percorso, String testo) throws IOException {
		Path p = RES.resolve(percorso);
		Files.createDirectories(p.getParent());
		Files.writeString(p, testo, StandardCharsets.UTF_8);
	}
}
