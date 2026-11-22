package it.finello76.minecraft.addon.casa;

import it.finello76.minecraft.addon.amico.Frase;
import java.util.function.Supplier;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * I castelli del Cubo Castello: quattro castelli medievali veri, rifatti in piccolo partendo dalle loro piante.
 * Coordinate come in {@link Progetto}: x verso destra, y in su, z dall'ingresso (0) verso il fondo; NORTH = verso chi lancia.
 */
public enum TipoCastello implements Modello {
	/** Bodiam (Inghilterra, 1385): quadrato su un'isola nel fossato, torri tonde agli angoli, stanze intorno al cortile. */
	BODIAM("bodiam", TipoCastello::bodiam),
	/** Rocca Scaligera di Sirmione (lago di Garda): nel lago, mastio altissimo, darsena murata, merli a coda di rondine. */
	SIRMIONE("sirmione", TipoCastello::sirmione),
	/** Castello di Fenis (Valle d'Aosta): corpo a pentagono con cortile, torri tonde e quadre, doppia cinta. */
	FENIS("fenis", TipoCastello::fenis),
	/** Carcassonne (Francia) in piccolo: doppie mura con le torri dal tetto a punta, casette e il castello del conte. */
	CARCASSONNE("carcassonne", TipoCastello::carcassonne);

	private static final Direction N = Direction.NORTH;
	private static final Direction S = Direction.SOUTH;
	private static final Direction E = Direction.EAST;
	private static final Direction W = Direction.WEST;
	private static final Direction SU = Direction.UP;

	public final String id;
	private final Supplier<Progetto> progetto;

	TipoCastello(final String id, final Supplier<Progetto> progetto) {
		this.id = id;
		this.progetto = progetto;
	}

	@Override
	public String id() {
		return this.id;
	}

	@Override
	public Component nome() {
		return Component.translatable("superpistoni.castello.tipo." + this.id);
	}

	@Override
	public Progetto progetto() {
		return this.progetto.get();
	}

	@Override
	public String messaggioFatto() {
		return "superpistoni.castello.fatto";
	}

	@Override
	public Frase frase() {
		return Frase.CASTELLO;
	}

	// ------------------------------------------------------------------ pezzi comuni

	/** Acqua a un blocco sotto terra (y = -1), fondo di sabbia, aria sopra. */
	private static void fossato(final Progetto p, final Forma acqua) {
		p.riempi(acqua, -2, -2, Blocks.SAND);
		p.riempi(acqua, -1, -1, Blocks.WATER);
		p.riempi(acqua, 0, 0, Blocks.AIR);
	}

	/** Le sponde: intorno all'acqua, dove il progetto non ha gia' messo niente, terra (cosi' l'acqua non scappa). */
	private static void sponde(final Progetto p, final Forma acqua) {
		acqua.allarga().meno(acqua).per((x, z) -> {
			p.seVuoto(x, -1, z, Blocks.DIRT);
			p.seVuoto(x, -2, z, Blocks.DIRT);
		});
	}

	/** Un pozzo: acqua nel terreno con il bordo di muretto. */
	private static void pozzo(final Progetto p, final int x, final int z, final Block base) {
		p.set(x, -1, z, base);
		p.set(x, 0, z, Blocks.WATER);
		p.riempi(Forma.rett(x - 1, z - 1, x + 1, z + 1).meno(Forma.rett(x, z, x, z)), 1, 1, Blocks.COBBLESTONE_WALL);
	}

	/** Un lampione: palo di staccionata con la lanterna sopra. */
	private static void lampione(final Progetto p, final int x, final int z) {
		p.set(x, 1, z, Blocks.OAK_FENCE);
		p.lanterna(x, 2, z);
	}

	/** Il trono: un gradino con lo schienale verso {@code schienale}, oro ai lati. */
	private static void trono(final Progetto p, final int x, final int y, final int z, final Direction schienale, final Block scale) {
		p.sedia(x, y, z, scale, schienale);
		Direction lato = schienale.getClockWise();
		p.set(x + lato.getStepX(), y, z + lato.getStepZ(), Blocks.GOLD_BLOCK);
		p.set(x - lato.getStepX(), y, z - lato.getStepZ(), Blocks.GOLD_BLOCK);
	}

	/** Merli a coda di rondine sui quattro lati di un rettangolo. */
	private static void merliGhibelliniRett(final Progetto p, final int x1, final int z1, final int x2, final int z2, final int y, final Block blocco, final Block scale) {
		p.merliGhibellini(x1, z1, x2, z1, y, blocco, scale);
		p.merliGhibellini(x2, z1, x2, z2, y, blocco, scale);
		p.merliGhibellini(x2, z2, x1, z2, y, blocco, scale);
		p.merliGhibellini(x1, z2, x1, z1, y, blocco, scale);
	}

	// ------------------------------------------------------------------ 1) Bodiam

	private static Progetto bodiam() {
		Block m = Blocks.SMOOTH_SANDSTONE;
		Block merlo = Blocks.CUT_SANDSTONE;
		Block legno = Blocks.SPRUCE_PLANKS;
		Progetto p = new Progetto(31, 31, 15, m);
		p.riempi(Forma.rett(0, 0, 30, 30), 0, 0, Blocks.GRASS_BLOCK);
		// il fossato tutto intorno all'isola
		Forma isola = Forma.rett(5, 5, 25, 25);
		Forma acqua = Forma.rett(1, 1, 29, 29).meno(isola);
		fossato(p, acqua);
		p.riempi(isola, -2, -1, m);

		// pavimenti: stanze di legno intorno al cortile d'erba
		Forma corpo = Forma.rett(6, 6, 24, 24);
		Forma anelloCorte = Forma.rett(11, 11, 19, 19);
		Forma corte = Forma.rett(12, 12, 18, 18);
		Forma ali = Forma.rett(7, 7, 23, 23).meno(anelloCorte);
		p.riempi(corpo, 0, 0, legno);
		p.riempi(corte, 0, 0, Blocks.GRASS_BLOCK);
		p.riempi(ali, 5, 5, legno);
		// mura esterne e mura del cortile, tetto piatto con i merli
		p.mura(corpo, 1, 9, m);
		p.mura(anelloCorte, 1, 9, m);
		p.riempi(corpo.meno(corte), 10, 10, m);
		p.merli(corpo, 11, merlo);
		p.merli(anelloCorte, 11, merlo);
		// le quattro torri tonde degli angoli
		for (int[] c : new int[][] {{6, 6}, {24, 6}, {6, 24}, {24, 24}}) {
			Forma torre = Forma.disco(c[0], c[1], 2.6);
			p.riempi(torre, -2, 12, m);
			p.merli(torre, 13, merlo);
		}
		// le torri quadrate a meta' dei lati
		for (Forma torre : new Forma[] {Forma.rett(4, 14, 5, 16), Forma.rett(25, 14, 26, 16), Forma.rett(14, 25, 16, 26)}) {
			p.riempi(torre, -2, 11, m);
			p.merli(torre, 12, merlo);
		}
		// il portale: due torri, l'arco con la saracinesca e il passaggio fino al cortile
		Forma torreSx = Forma.rett(11, 3, 13, 6);
		Forma torreDx = Forma.rett(17, 3, 19, 6);
		Forma arco = Forma.rett(14, 3, 16, 6);
		p.riempi(torreSx, -2, 12, m);
		p.riempi(torreDx, -2, 12, m);
		p.merli(torreSx, 13, merlo);
		p.merli(torreDx, 13, merlo);
		p.riempi(arco, -2, 11, m);
		p.merli(arco, 12, merlo);
		p.aria(14, 1, 3, 16, 4, 11);
		p.riempi(Forma.rett(14, 3, 16, 11), 0, 0, m);
		p.riempi(Forma.rett(13, 7, 13, 10), 1, 4, m);
		p.riempi(Forma.rett(17, 7, 17, 10), 1, 4, m);
		p.riempi(Forma.rett(14, 3, 16, 3), 4, 4, Blocks.IRON_BARS);
		// il ponte sul fossato
		p.riempi(Forma.rett(14, 0, 16, 2), 0, 0, legno);
		p.riempi(Forma.rett(13, 0, 13, 2), 1, 1, Blocks.SPRUCE_FENCE);
		p.riempi(Forma.rett(17, 0, 17, 2), 1, 1, Blocks.SPRUCE_FENCE);
		// porte e finestre sul cortile, finestre al primo piano verso fuori
		p.porta(11, 1, 18, Blocks.SPRUCE_DOOR, W, false);
		p.porta(19, 1, 18, Blocks.SPRUCE_DOOR, E, false);
		p.porta(15, 1, 19, Blocks.SPRUCE_DOOR, S, false);
		for (int k : new int[] {13, 16}) {
			p.riempi(11, 2, k, 11, 3, k, Blocks.GLASS_PANE.defaultBlockState());
			p.riempi(19, 2, k, 19, 3, k, Blocks.GLASS_PANE.defaultBlockState());
		}
		for (int k : new int[] {12, 18}) {
			p.riempi(k, 2, 19, k, 3, 19, Blocks.GLASS_PANE.defaultBlockState());
			p.riempi(k, 2, 11, k, 3, 11, Blocks.GLASS_PANE.defaultBlockState());
			p.riempi(k, 7, 19, k, 8, 19, Blocks.GLASS_PANE.defaultBlockState());
			p.riempi(k, 7, 11, k, 8, 11, Blocks.GLASS_PANE.defaultBlockState());
			p.riempi(11, 7, k, 11, 8, k, Blocks.GLASS_PANE.defaultBlockState());
			p.riempi(19, 7, k, 19, 8, k, Blocks.GLASS_PANE.defaultBlockState());
		}
		for (int k : new int[] {11, 19}) {
			p.set(6, 7, k, Blocks.GLASS_PANE);
			p.set(24, 7, k, Blocks.GLASS_PANE);
			p.set(k, 7, 24, Blocks.GLASS_PANE);
		}
		p.set(10, 7, 6, Blocks.GLASS_PANE);
		p.set(20, 7, 6, Blocks.GLASS_PANE);
		// il pozzo e i lampioni nel cortile
		pozzo(p, 15, 15, m);
		lampione(p, 12, 12);
		lampione(p, 18, 12);
		lampione(p, 12, 18);
		lampione(p, 18, 18);
		// le scale a gradini: lungo il muro ovest fino al primo piano, poi verso est fino al cammino di ronda sul tetto
		p.scalaDritta(7, 1, 13, N, 4, Blocks.SPRUCE_STAIRS, legno, 5);
		p.scalaDritta(8, 6, 9, E, 4, Blocks.SPRUCE_STAIRS, legno, 10);

		p.arredo();
		p.torcia(13, 3, 2, N);
		p.torcia(17, 3, 2, N);
		p.torcia(14, 3, 8, E);
		p.torcia(16, 3, 8, W);
		// ala ovest: il salone con la tavolata e il trono
		for (int z = 12; z <= 17; z++) {
			p.tavolo(9, 1, z, Blocks.SPRUCE_FENCE, Blocks.CARPET.red());
			p.sedia(8, 1, z, Blocks.SPRUCE_STAIRS, W);
			p.sedia(10, 1, z, Blocks.SPRUCE_STAIRS, E);
		}
		p.tappeto(9, 19, 9, 20, 1, Blocks.CARPET.red());
		trono(p, 9, 1, 21, S, Blocks.SPRUCE_STAIRS);
		// ala est: la cucina
		p.girato(23, 1, 10, Blocks.FURNACE, W);
		p.girato(23, 1, 11, Blocks.SMOKER, W);
		p.set(23, 1, 12, Blocks.CRAFTING_TABLE);
		p.girato(23, 1, 13, Blocks.BARREL, SU);
		p.girato(23, 1, 14, Blocks.BARREL, SU);
		p.tavolo(21, 1, 16, Blocks.SPRUCE_FENCE, Blocks.CARPET.red());
		p.sedia(21, 1, 15, Blocks.SPRUCE_STAIRS, N);
		p.sedia(21, 1, 17, Blocks.SPRUCE_STAIRS, S);
		p.girato(23, 1, 18, Blocks.CHEST, W);
		// ala sud: l'armeria
		p.girato(12, 1, 23, Blocks.CHEST, N);
		p.girato(13, 1, 23, Blocks.BARREL, SU);
		p.girato(14, 1, 23, Blocks.BARREL, SU);
		p.girato(16, 1, 23, Blocks.ANVIL, E);
		p.set(17, 1, 23, Blocks.SMITHING_TABLE);
		p.girato(18, 1, 23, Blocks.BARREL, SU);
		for (int[] l : new int[][] {{9, 10}, {9, 15}, {9, 20}, {21, 10}, {21, 15}, {21, 20}, {15, 22}, {12, 8}, {18, 8}}) {
			p.lampadario(l[0], 4, l[1], 0);
		}
		// primo piano: camere a ovest e a est, biblioteca a sud
		for (int z : new int[] {12, 14, 16}) {
			p.letto(8, 6, z, W, Blocks.BED.red());
		}
		p.girato(10, 6, 12, Blocks.CHEST, W);
		p.letto(22, 6, 14, E, Blocks.BED.red());
		p.letto(22, 6, 15, E, Blocks.BED.red());
		p.tappeto(20, 13, 21, 16, 6, Blocks.CARPET.red());
		for (int z : new int[] {10, 11, 19, 20}) {
			p.set(23, 6, z, Blocks.BOOKSHELF);
		}
		p.riempi(12, 6, 23, 18, 7, 23, Blocks.BOOKSHELF.defaultBlockState());
		p.girato(15, 6, 8, Blocks.BARREL, SU);
		for (int[] l : new int[][] {{9, 10}, {9, 15}, {9, 20}, {21, 10}, {21, 15}, {21, 20}, {15, 22}, {11, 8}, {19, 8}}) {
			p.lampadario(l[0], 9, l[1], 0);
		}
		sponde(p, acqua);
		return p;
	}

	// ------------------------------------------------------------------ 2) Rocca di Sirmione

	private static Progetto sirmione() {
		Block s = Blocks.STONE_BRICKS;
		Block gradino = Blocks.STONE_BRICK_STAIRS;
		Block legno = Blocks.OAK_PLANKS;
		Progetto p = new Progetto(31, 31, 15, s);
		p.riempi(Forma.rett(0, 0, 30, 30), 0, 0, Blocks.GRASS_BLOCK);
		// tutto intorno il lago
		Forma lago = Forma.rett(1, 1, 29, 29);
		fossato(p, lago);

		// la rocca: mura, stanze a ovest, cortile
		Forma rocca = Forma.rett(8, 9, 22, 19);
		p.riempi(rocca, -2, -1, s);
		p.riempi(rocca, 0, 0, Blocks.GRASS_BLOCK);
		p.riempi(Forma.rett(9, 10, 12, 18), 0, 0, legno);
		p.mura(rocca, 1, 10, s);
		p.riempi(Forma.rett(13, 10, 13, 18), 1, 10, s);
		p.riempi(Forma.rett(9, 10, 12, 18), 5, 5, legno);
		p.riempi(Forma.rett(9, 10, 12, 18), 10, 10, s);
		merliGhibelliniRett(p, 8, 9, 22, 19, 11, s, gradino);
		// torri d'angolo
		for (int[] t : new int[][] {{7, 8}, {21, 8}, {7, 18}}) {
			p.riempi(Forma.rett(t[0], t[1], t[0] + 2, t[1] + 2), -2, 13, s);
			merliGhibelliniRett(p, t[0], t[1], t[0] + 2, t[1] + 2, 14, s, gradino);
		}
		// la darsena: il porto murato dietro la rocca, con l'arco verso il lago
		Forma darsena = Forma.rett(6, 19, 24, 29);
		p.riempi(darsena.bordo(), -2, 6, s);
		p.merliGhibellini(6, 29, 24, 29, 7, s, gradino);
		p.merliGhibellini(6, 19, 6, 29, 7, s, gradino);
		p.merliGhibellini(24, 19, 24, 29, 7, s, gradino);
		p.aria(14, 0, 29, 16, 3, 29);
		p.riempi(Forma.rett(14, 29, 16, 29), -1, -1, Blocks.WATER);
		p.riempi(Forma.rett(14, 29, 16, 29), -2, -2, Blocks.SAND);
		for (int x : new int[] {5, 23}) {
			p.riempi(Forma.rett(x, 27, x + 2, 29), -2, 8, s);
			merliGhibelliniRett(p, x, 27, x + 2, 29, 9, s, gradino);
		}
		// il mastio: la torre altissima, cava, con la scala a chiocciola fino in cima
		p.riempi(Forma.rett(20, 17, 24, 21), -2, 0, s);
		p.mura(Forma.rett(20, 17, 24, 21), 1, 22, s);
		p.aria(21, 1, 18, 23, 21, 20);
		p.riempi(Forma.rett(21, 18, 23, 20), 22, 22, s);
		merliGhibelliniRett(p, 20, 17, 24, 21, 23, s, gradino);
		p.riempi(Forma.rett(21, 18, 23, 20), 0, 0, legno);
		p.chiocciola(21, 18, 1, 21, gradino, s);
		// l'uscita in cima: il buco nel tetto sopra gli ultimi due gradini
		p.aria(23, 22, 19, 23, 22, 20);
		p.porta(20, 1, 18, Blocks.OAK_DOOR, E, false);
		for (int y : new int[] {7, 11, 15, 19}) {
			p.set(24, y, 19, Blocks.GLASS_PANE);
			p.set(22, y, 21, Blocks.GLASS_PANE);
		}
		// la torre della porta, il passaggio con la saracinesca e il ponte
		p.riempi(Forma.rett(13, 5, 17, 9), -2, 14, s);
		merliGhibelliniRett(p, 13, 5, 17, 9, 15, s, gradino);
		p.aria(14, 1, 5, 16, 4, 9);
		p.riempi(Forma.rett(14, 5, 16, 9), 0, 0, s);
		p.riempi(Forma.rett(14, 5, 16, 5), 4, 4, Blocks.IRON_BARS);
		p.riempi(Forma.rett(14, 0, 16, 4), 0, 0, legno);
		p.riempi(Forma.rett(13, 0, 13, 4), 1, 1, Blocks.OAK_FENCE);
		p.riempi(Forma.rett(17, 0, 17, 4), 1, 1, Blocks.OAK_FENCE);
		// porte e finestre delle stanze
		p.porta(13, 1, 11, Blocks.OAK_DOOR, W, false);
		for (int z : new int[] {13, 16}) {
			p.riempi(8, 2, z, 8, 3, z, Blocks.GLASS_PANE.defaultBlockState());
			p.riempi(8, 7, z, 8, 8, z, Blocks.GLASS_PANE.defaultBlockState());
			p.riempi(13, 7, z, 13, 8, z, Blocks.GLASS_PANE.defaultBlockState());
		}
		p.riempi(13, 2, 15, 13, 3, 15, Blocks.GLASS_PANE.defaultBlockState());
		pozzo(p, 17, 13, s);
		// scale a gradini: lungo il muro ovest al primo piano, poi lungo il muro del cortile fino al tetto
		p.scalaDritta(9, 1, 12, S, 4, Blocks.OAK_STAIRS, legno, 5);
		p.scalaDritta(12, 6, 15, N, 4, Blocks.OAK_STAIRS, legno, 10);

		p.arredo();
		p.torcia(13, 3, 4, N);
		p.torcia(17, 3, 4, N);
		p.torcia(14, 3, 7, E);
		p.torcia(16, 3, 7, W);
		lampione(p, 15, 16);
		lampione(p, 20, 11);
		// sala con la tavolata e il trono
		for (int z = 12; z <= 15; z++) {
			p.tavolo(11, 1, z, Blocks.OAK_FENCE, Blocks.CARPET.red());
			p.sedia(10, 1, z, Blocks.OAK_STAIRS, W);
			p.sedia(12, 1, z, Blocks.OAK_STAIRS, E);
		}
		p.tappeto(11, 16, 11, 17, 1, Blocks.CARPET.red());
		trono(p, 11, 1, 18, S, Blocks.OAK_STAIRS);
		p.girato(12, 1, 16, Blocks.SMOKER, W);
		p.set(9, 1, 17, Blocks.CRAFTING_TABLE);
		p.girato(12, 1, 17, Blocks.BARREL, SU);
		for (int z : new int[] {11, 14, 17}) {
			p.lampadario(11, 4, z, 0);
		}
		// sopra: le camere
		p.letto(10, 6, 11, W, Blocks.BED.blue());
		p.letto(10, 6, 13, W, Blocks.BED.blue());
		p.girato(11, 6, 17, Blocks.CHEST, N);
		p.set(10, 6, 18, Blocks.BOOKSHELF);
		p.set(11, 6, 18, Blocks.BOOKSHELF);
		p.lampadario(11, 9, 12, 0);
		p.lampadario(11, 9, 16, 0);
		// nel mastio: le lanterne appese sotto i gradini della chiocciola (al 6°, 12° e 18° gradino)
		for (int i : new int[] {6, 12, 18}) {
			int[] g = Progetto.GIRO[i % 8];
			p.lampadario(21 + g[0], i, 18 + g[1], 0);
		}
		sponde(p, lago);
		return p;
	}

	// ------------------------------------------------------------------ 3) Castello di Fenis

	private static double[] pentagono(final double cx, final double cz, final double r) {
		double[] p = new double[10];
		for (int i = 0; i < 5; i++) {
			double t = Math.toRadians(90 + 72 * i);
			p[2 * i] = cx + r * Math.cos(t);
			p[2 * i + 1] = cz + r * Math.sin(t);
		}
		return p;
	}

	private static Progetto fenis() {
		Block bianco = Blocks.CALCITE;
		Block ardesia = Blocks.DEEPSLATE_TILES;
		Block pietra = Blocks.STONE_BRICKS;
		Block legno = Blocks.SPRUCE_PLANKS;
		Progetto p = new Progetto(31, 29, 15, pietra);
		p.riempi(Forma.rett(0, 0, 30, 28), 0, 0, Blocks.GRASS_BLOCK);
		// la cinta esterna, con i merli e le torrette
		Forma recinto = Forma.poligono(2, 0.6, 28, 0.6, 30.4, 13, 27, 27.4, 3, 27.4, 0.6, 13);
		p.mura(recinto, 1, 4, pietra);
		p.merli(recinto, 5, pietra);
		for (double[] t : new double[][] {{2, 1.5}, {28, 1.5}, {1.5, 13}, {29.5, 13}, {3, 27}, {27, 27}}) {
			p.riempi(Forma.disco(t[0], t[1], 1.4), 0, 6, pietra);
			p.cono(t[0], t[1], 1.6, 7, ardesia);
		}
		p.aria(14, 1, 1, 16, 3, 1);
		p.riempi(Forma.rett(14, 0, 16, 5), 0, 0, Blocks.DIRT_PATH);

		// il corpo a pentagono con il cortile in mezzo
		Forma corpo = Forma.poligono(pentagono(15, 14, 11));
		Forma corte = Forma.poligono(pentagono(15, 14, 5));
		Forma muroCorte = corte.allarga().meno(corte);
		p.riempi(corpo, 0, 0, legno);
		p.riempi(corte, 0, 0, Blocks.GRASS_BLOCK);
		p.riempi(corpo.meno(corte), 4, 4, legno);
		p.mura(corpo, 1, 8, bianco);
		p.riempi(muroCorte, 1, 8, bianco);
		p.riempi(corpo.dentro().meno(muroCorte).meno(corte), 8, 8, ardesia);
		p.merli(corpo, 9, bianco);
		// le torri: tre tonde con il tetto a cono, una quadra e il grande mastio quadrato
		for (double[] t : new double[][] {{8.53, 5.10}, {21.47, 5.10}, {25.46, 17.40}}) {
			p.riempi(Forma.disco(t[0], t[1], 2.4), -1, 11, bianco);
			p.cono(t[0], t[1], 2.9, 12, ardesia);
		}
		p.riempi(Forma.rett(2, 15, 7, 20), -1, 11, bianco);
		p.piramide(1, 14, 8, 21, 12, ardesia);
		p.riempi(Forma.rett(12, 23, 18, 28), -1, 14, bianco);
		p.piramide(11, 22, 19, 29, 15, ardesia);
		// l'ingresso: un passaggio dalla facciata al cortile
		p.aria(14, 1, 6, 16, 3, 9);
		p.riempi(Forma.rett(13, 7, 13, 8), 1, 3, bianco);
		p.riempi(Forma.rett(17, 7, 17, 8), 1, 3, bianco);
		// porte sul cortile e finestre
		p.porta(10, 1, 15, Blocks.SPRUCE_DOOR, W, false);
		p.porta(19, 1, 12, Blocks.SPRUCE_DOOR, E, false);
		p.porta(15, 1, 19, Blocks.SPRUCE_DOOR, S, false);
		for (int y : new int[] {2, 6}) {
			p.set(6, y, 14, Blocks.GLASS_PANE);
			p.set(24, y, 14, Blocks.GLASS_PANE);
			p.set(12, y, 6, Blocks.GLASS_PANE);
			p.set(18, y, 6, Blocks.GLASS_PANE);
			p.set(12, y, 22, Blocks.GLASS_PANE);
			p.set(18, y, 22, Blocks.GLASS_PANE);
		}
		p.set(10, 2, 16, Blocks.GLASS_PANE);
		p.set(20, 2, 16, Blocks.GLASS_PANE);
		pozzo(p, 15, 14, pietra);
		// scala a gradini nell'ala ovest: si sale verso il fondo e si arriva al primo piano in (9, 4, 14)
		p.scalaDritta(9, 1, 11, S, 3, Blocks.SPRUCE_STAIRS, legno, 4);

		p.arredo();
		p.torcia(13, 3, 0, N);
		p.torcia(17, 3, 0, N);
		lampione(p, 12, 11);
		lampione(p, 18, 11);
		lampione(p, 13, 17);
		lampione(p, 17, 17);
		// ala ovest: la cucina
		p.girato(8, 1, 11, Blocks.SMOKER, E);
		p.girato(7, 1, 14, Blocks.FURNACE, E);
		p.set(8, 1, 16, Blocks.CRAFTING_TABLE);
		p.girato(8, 1, 17, Blocks.BARREL, SU);
		// ala est: il salone con la tavolata
		for (int z = 14; z <= 16; z++) {
			p.tavolo(22, 1, z, Blocks.SPRUCE_FENCE, Blocks.CARPET.red());
			p.sedia(21, 1, z, Blocks.SPRUCE_STAIRS, W);
			p.sedia(23, 1, z, Blocks.SPRUCE_STAIRS, E);
		}
		// in fondo: la sala del trono
		p.tappeto(15, 20, 15, 21, 1, Blocks.CARPET.red());
		trono(p, 15, 1, 22, S, Blocks.SPRUCE_STAIRS);
		// davanti: le guardie con i bauli
		p.girato(10, 1, 7, Blocks.CHEST, S);
		p.girato(11, 1, 7, Blocks.BARREL, SU);
		p.girato(19, 1, 7, Blocks.CHEST, S);
		p.girato(20, 1, 7, Blocks.BARREL, SU);
		for (int[] l : new int[][] {{11, 8}, {19, 8}, {9, 14}, {22, 12}, {15, 20}}) {
			p.lampadario(l[0], 3, l[1], 0);
		}
		// primo piano: le camere
		p.letto(8, 5, 15, S, Blocks.BED.red());
		p.letto(9, 5, 15, S, Blocks.BED.red());
		p.girato(8, 5, 17, Blocks.CHEST, E);
		p.letto(22, 5, 14, S, Blocks.BED.red());
		p.letto(23, 5, 14, S, Blocks.BED.red());
		p.set(21, 5, 17, Blocks.BOOKSHELF);
		p.set(22, 5, 17, Blocks.BOOKSHELF);
		for (int[] l : new int[][] {{11, 8}, {19, 8}, {9, 14}, {22, 12}, {15, 20}}) {
			p.lampadario(l[0], 7, l[1], 0);
		}
		return p;
	}

	// ------------------------------------------------------------------ 4) Carcassonne in piccolo

	/** Una casetta 4x4 della citta': muri bianchi, tetto di coppi, letto, baule e una torcia. */
	private static void casetta(final Progetto p, final int x1, final int z1, final boolean portaAEst, final boolean lettoDietro) {
		int x2 = x1 + 3;
		int z2 = z1 + 3;
		Block muro = Blocks.DYED_TERRACOTTA.white();
		p.riempi(Forma.rett(x1, z1, x2, z2), 0, 0, Blocks.OAK_PLANKS);
		p.mura(Forma.rett(x1, z1, x2, z2), 1, 3, muro);
		p.tetto(x1, z1, x2, z2, 4, 0, Blocks.BRICK_STAIRS, Progetto.lastra(Blocks.BRICK_SLAB), muro, true);
		int xPorta = portaAEst ? x2 : x1;
		int zPorta = lettoDietro ? z1 + 2 : z1 + 1;
		p.porta(xPorta, 1, zPorta, Blocks.OAK_DOOR, portaAEst ? W : E, false);
		p.set(portaAEst ? x1 : x2, 2, lettoDietro ? z1 + 1 : z1 + 2, Blocks.GLASS_PANE);
	}

	private static void arredaCasetta(final Progetto p, final int x1, final int z1, final boolean portaAEst, final boolean lettoDietro) {
		int lontano = portaAEst ? x1 + 1 : x1 + 2;
		int vicino = portaAEst ? x1 + 2 : x1 + 1;
		int zLetto = lettoDietro ? z1 + 1 : z1 + 1;
		p.letto(lontano, 1, zLetto, S, Blocks.BED.orange());
		p.girato(vicino, 1, lettoDietro ? z1 + 1 : z1 + 2, Blocks.CHEST, portaAEst ? W : E);
		// la torcia sopra l'ingresso, attaccata al muro di fronte
		int zIngresso = lettoDietro ? z1 + 2 : z1 + 1;
		p.torcia(vicino, 2, zIngresso, lettoDietro ? N : S);
	}

	private static Progetto carcassonne() {
		Block pietra = Blocks.STONE_BRICKS;
		Block ardesia = Blocks.DEEPSLATE_TILES;
		Progetto p = new Progetto(35, 32, 17, pietra);
		p.riempi(Forma.rett(0, 0, 34, 31), 0, 0, Blocks.GRASS_BLOCK);
		Forma esterne = Forma.ellisse(17, 15, 16.5, 14.5);
		Forma interne = Forma.ellisse(17, 15, 12.5, 10.5);
		// le mura esterne (piu' basse) e le interne (piu' alte), con i merli
		p.mura(esterne, 1, 5, pietra);
		p.merli(esterne, 6, pietra);
		p.mura(interne, 1, 7, pietra);
		p.merli(interne, 8, pietra);
		// le torri tonde con il tetto a punta di ardesia
		// (poche torri e tetti stretti: con troppe punte la citta' dentro non si vedeva piu')
		for (double a : new double[] {30, 90, 150, 210, 250, 290, 330}) {
			double tx = 17 + 16.5 * Math.cos(Math.toRadians(a));
			double tz = 15 + 14.5 * Math.sin(Math.toRadians(a));
			p.riempi(Forma.disco(tx, tz, 1.8), 0, 7, pietra);
			p.cono(tx, tz, 2.0, 8, ardesia);
		}
		for (double a : new double[] {0, 50, 90, 130, 180, 220, 252, 288, 320}) {
			double tx = 17 + 12.5 * Math.cos(Math.toRadians(a));
			double tz = 15 + 10.5 * Math.sin(Math.toRadians(a));
			p.riempi(Forma.disco(tx, tz, 2.2), 0, 9, pietra);
			p.cono(tx, tz, 2.4, 10, ardesia);
		}
		// le due porte della citta' e la strada fino al castello del conte
		p.aria(16, 1, 1, 18, 3, 1);
		p.aria(16, 1, 5, 18, 3, 5);
		p.riempi(Forma.rett(16, 0, 18, 14), 0, 0, Blocks.DIRT_PATH);
		// le casette
		casetta(p, 10, 10, true, false);
		casetta(p, 21, 10, false, false);
		casetta(p, 10, 17, true, true);
		casetta(p, 21, 17, false, true);
		// il castello del conte
		Forma conte = Forma.rett(15, 15, 19, 22);
		p.riempi(conte, 0, 0, Blocks.OAK_PLANKS);
		p.mura(conte, 1, 9, pietra);
		p.riempi(conte.dentro(), 5, 5, Blocks.OAK_PLANKS);
		p.riempi(conte, 10, 10, pietra);
		p.merli(conte, 11, pietra);
		for (int[] t : new int[][] {{15, 15}, {19, 15}, {15, 22}, {19, 22}}) {
			p.riempi(Forma.disco(t[0], t[1], 1.2), 0, 11, pietra);
			p.cono(t[0], t[1], 1.6, 12, ardesia);
		}
		p.porta(17, 1, 15, Blocks.OAK_DOOR, S, false);
		p.riempi(17, 6, 15, 17, 7, 15, Blocks.GLASS_PANE.defaultBlockState());
		p.riempi(15, 6, 18, 15, 7, 18, Blocks.GLASS_PANE.defaultBlockState());
		p.riempi(19, 6, 18, 19, 7, 18, Blocks.GLASS_PANE.defaultBlockState());
		// scala a gradini lungo il muro ovest: si arriva al primo piano in (16, 5, 21)
		p.scalaDritta(16, 1, 17, S, 4, Blocks.OAK_STAIRS, Blocks.OAK_PLANKS, 5);

		p.arredo();
		p.torcia(15, 3, 0, N);
		p.torcia(19, 3, 0, N);
		arredaCasetta(p, 10, 10, true, false);
		arredaCasetta(p, 21, 10, false, false);
		arredaCasetta(p, 10, 17, true, true);
		arredaCasetta(p, 21, 17, false, true);
		for (int[] l : new int[][] {{15, 8}, {19, 8}, {15, 12}, {19, 12}, {14, 19}, {20, 19}}) {
			lampione(p, l[0], l[1]);
		}
		// dentro il castello del conte: il trono, poi su le camere
		p.tappeto(17, 17, 17, 20, 1, Blocks.CARPET.red());
		trono(p, 17, 1, 21, S, Blocks.OAK_STAIRS);
		p.lampadario(17, 4, 18, 0);
		p.letto(18, 6, 20, S, Blocks.BED.red());
		p.girato(17, 6, 21, Blocks.CHEST, N);
		p.set(18, 6, 17, Blocks.BOOKSHELF);
		p.lampadario(17, 9, 18, 0);
		return p;
	}
}
