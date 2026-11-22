package it.finello76.minecraft.addon.casa;

import it.finello76.minecraft.addon.amico.Frase;
import java.util.function.Supplier;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * I tipi di casa del Cubo Casa. Ognuno ha i suoi colori (sempre gli stessi, cosi' le vie restano ordinate) e pochi mobili:
 * letto, baule, banco da lavoro, fornace, tavolo con sedia, un vaso di fiori e una luce per piano (di notte dentro non nascono mostri).
 *
 * Le coordinate sono quelle di {@link Progetto}: x verso destra, y in su, z dalla porta (0) verso il retro; NORTH = verso la strada.
 */
public enum TipoCasa implements Modello {
	/** Marrone: tronchi e assi di abete, tetto scuro, un piano. */
	BAITA("baita", TipoCasa::baita),
	/** Rossa: mattoni con fasce di pietra, tetto di ardesia, due piani. */
	MATTONI("mattoni", TipoCasa::mattoni),
	/** Bianca e turchese, tetto piatto, due piani, persiane. */
	VILLETTA("villetta", TipoCasa::villetta),
	/** Gialla con il tetto di coppi e le persiane verdi, un piano. */
	CASALE("casale", TipoCasa::casale),
	/** Grigia, tetto piatto e grandi vetrate, due piani. */
	MODERNA("moderna", TipoCasa::moderna),
	/** Rosa: legno di ciliegio, tetto color lampone, due piani. */
	CILIEGIO("ciliegio", TipoCasa::ciliegio);

	private static final Direction N = Direction.NORTH;
	private static final Direction S = Direction.SOUTH;
	private static final Direction E = Direction.EAST;
	private static final Direction W = Direction.WEST;
	private static final Direction SU = Direction.UP;

	public final String id;
	private final Supplier<Progetto> progetto;

	TipoCasa(final String id, final Supplier<Progetto> progetto) {
		this.id = id;
		this.progetto = progetto;
	}

	@Override
	public String id() {
		return this.id;
	}

	@Override
	public Component nome() {
		return Component.translatable("superpistoni.casa.tipo." + this.id);
	}

	/** Un progetto nuovo (si rifa' ogni volta, costa poco). */
	@Override
	public Progetto progetto() {
		return this.progetto.get();
	}

	@Override
	public String messaggioFatto() {
		return "superpistoni.casa.fatta";
	}

	@Override
	public Frase frase() {
		return Frase.CASETTA;
	}

	/** Larghezza della facciata, profondita' e colonna della porta (per i test e le foto). */
	public int[] misure() {
		Progetto p = this.progetto();
		return new int[] {p.larghezza, p.profondita, p.portaX};
	}

	public static TipoCasa casuale(final RandomSource random) {
		return values()[random.nextInt(values().length)];
	}

	// ------------------------------------------------------------------ 1) baita di legno

	private static Progetto baita() {
		Progetto p = new Progetto(7, 7, 3, Blocks.COBBLESTONE);
		BlockState vetro = Blocks.GLASS_PANE.defaultBlockState();
		p.pavimento(0, Blocks.COBBLESTONE, Blocks.SPRUCE_PLANKS);
		p.muri(1, 3, Blocks.SPRUCE_PLANKS);
		p.angoli(1, 3, Blocks.SPRUCE_LOG);
		p.porta(Blocks.SPRUCE_DOOR);
		p.set(1, 2, 0, vetro);
		p.set(5, 2, 0, vetro);
		p.set(0, 2, 3, vetro);
		p.set(6, 2, 3, vetro);
		p.set(3, 2, 6, vetro);
		p.tettoAFalde(3, Blocks.DARK_OAK_STAIRS, Progetto.lastra(Blocks.DARK_OAK_SLAB), Blocks.SPRUCE_PLANKS, false);
		p.set(3, 5, 0, vetro);
		p.set(3, 5, 6, vetro);
		p.torcia(2, 2, -1, N);
		p.torcia(4, 2, -1, N);

		p.letto(1, 1, 4, S, Blocks.BED.red());
		p.set(1, 1, 3, Blocks.POTTED_RED_TULIP);
		p.girato(5, 1, 5, Blocks.CHEST, W);
		p.set(5, 1, 4, Blocks.CRAFTING_TABLE);
		p.girato(5, 1, 3, Blocks.FURNACE, W);
		p.girato(5, 1, 1, Blocks.BARREL, SU);
		p.tavolo(1, 1, 1, Blocks.SPRUCE_FENCE, Blocks.CARPET.red());
		p.sedia(2, 1, 1, Blocks.SPRUCE_STAIRS, E);
		p.tappeto(2, 2, 4, 4, 1, Blocks.CARPET.red());
		p.lampadario(3, 5, 3, 1);
		return p;
	}

	// ------------------------------------------------------------------ 2) casa di mattoni

	private static Progetto mattoni() {
		Progetto p = new Progetto(7, 8, 3, Blocks.STONE_BRICKS);
		BlockState vetro = Blocks.GLASS_PANE.defaultBlockState();
		p.pavimento(0, Blocks.STONE_BRICKS, Blocks.DARK_OAK_PLANKS);
		p.muri(1, 3, Blocks.BRICKS);
		p.pavimento(4, Blocks.STONE_BRICKS, Blocks.DARK_OAK_PLANKS);
		p.muri(5, 7, Blocks.BRICKS);
		p.porta(Blocks.DARK_OAK_DOOR);
		// piano terra: finestre alte due blocchi
		p.riempi(1, 2, 0, 1, 3, 0, vetro);
		p.riempi(5, 2, 0, 5, 3, 0, vetro);
		p.riempi(0, 2, 3, 0, 3, 3, vetro);
		p.riempi(6, 2, 3, 6, 3, 3, vetro);
		p.riempi(3, 2, 7, 3, 3, 7, vetro);
		// primo piano
		p.riempi(1, 6, 0, 1, 7, 0, vetro);
		p.riempi(3, 6, 0, 3, 7, 0, vetro);
		p.riempi(5, 6, 0, 5, 7, 0, vetro);
		p.riempi(0, 6, 3, 0, 7, 3, vetro);
		p.riempi(6, 6, 3, 6, 7, 3, vetro);
		p.riempi(3, 6, 7, 3, 7, 7, vetro);
		p.tettoAFalde(7, Blocks.DEEPSLATE_TILE_STAIRS, Progetto.lastra(Blocks.DEEPSLATE_TILE_SLAB), Blocks.BRICKS, true);
		p.torcia(2, 2, -1, N);
		p.torcia(4, 2, -1, N);

		// piano terra: cucina e tavolo
		// scala a gradini lungo il muro ovest: si sale verso il fondo e si arriva in (1, 4, 5)
		p.scalaDritta(1, 1, 2, S, 3, Blocks.DARK_OAK_STAIRS, Blocks.DARK_OAK_PLANKS, 4);
		p.girato(3, 1, 6, Blocks.BARREL, SU);
		p.girato(4, 1, 6, Blocks.SMOKER, N);
		p.set(5, 1, 6, Blocks.CRAFTING_TABLE);
		p.girato(5, 1, 5, Blocks.CHEST, W);
		p.tavolo(2, 1, 3, Blocks.DARK_OAK_FENCE, Blocks.CARPET.red());
		p.sedia(2, 1, 2, Blocks.DARK_OAK_STAIRS, N);
		p.sedia(2, 1, 4, Blocks.DARK_OAK_STAIRS, S);
		p.set(5, 1, 1, Blocks.POTTED_POPPY);
		p.lampadario(3, 3, 3, 0);
		// primo piano: camera
		p.letto(4, 5, 5, S, Blocks.BED.red());
		p.letto(5, 5, 5, S, Blocks.BED.red());
		p.girato(3, 5, 6, Blocks.CHEST, N);
		p.set(1, 5, 1, Blocks.BOOKSHELF);
		p.set(2, 5, 1, Blocks.BOOKSHELF);
		p.tappeto(2, 2, 4, 3, 5, Blocks.CARPET.red());
		p.set(5, 5, 1, Blocks.POTTED_RED_TULIP);
		p.lampadario(3, 8, 3, 2);
		return p;
	}

	// ------------------------------------------------------------------ 3) villetta bianca e turchese

	private static Progetto villetta() {
		Progetto p = new Progetto(9, 7, 4, Blocks.SMOOTH_STONE);
		Block bianco = Blocks.CONCRETE.white();
		Block turchese = Blocks.CONCRETE.cyan();
		Block persiana = Blocks.WARPED_TRAPDOOR;
		BlockState vetro = Blocks.GLASS_PANE.defaultBlockState();
		p.pavimento(0, turchese, Blocks.BIRCH_PLANKS);
		p.muri(1, 3, bianco);
		p.pavimento(4, turchese, Blocks.BIRCH_PLANKS);
		p.muri(5, 7, bianco);
		p.tettoPiatto(8, turchese, bianco, bianco);
		p.porta(Blocks.WARPED_DOOR);
		// davanti: finestre larghe 2 con le persiane aperte, ai due piani
		for (int y : new int[] {2, 6}) {
			p.riempi(1, y, 0, 2, y + 1, 0, vetro);
			p.riempi(6, y, 0, 7, y + 1, 0, vetro);
			for (int x : new int[] {0, 3, 5, 8}) {
				p.scuro(x, y, persiana);
				p.scuro(x, y + 1, persiana);
			}
		}
		p.riempi(0, 2, 3, 0, 3, 3, vetro);
		p.riempi(8, 2, 3, 8, 3, 3, vetro);
		p.riempi(4, 2, 6, 4, 3, 6, vetro);
		p.riempi(0, 6, 3, 0, 7, 3, vetro);
		p.riempi(8, 6, 3, 8, 7, 3, vetro);
		p.riempi(2, 6, 6, 3, 7, 6, vetro);

		// piano terra
		p.scalaDritta(1, 1, 2, S, 3, Blocks.BIRCH_STAIRS, Blocks.BIRCH_PLANKS, 4);
		p.set(5, 1, 5, Blocks.CRAFTING_TABLE);
		p.girato(6, 1, 5, Blocks.SMOKER, N);
		p.girato(7, 1, 5, Blocks.BARREL, SU);
		p.girato(7, 1, 3, Blocks.CHEST, W);
		p.tavolo(4, 1, 3, Blocks.BIRCH_FENCE, Blocks.CARPET.cyan());
		p.sedia(3, 1, 3, Blocks.BIRCH_STAIRS, W);
		p.sedia(5, 1, 3, Blocks.BIRCH_STAIRS, E);
		p.set(2, 1, 1, Blocks.POTTED_AZURE_BLUET);
		p.set(7, 1, 1, Blocks.POTTED_CORNFLOWER);
		p.lampadario(4, 3, 3, 0);
		// primo piano
		p.letto(5, 5, 4, S, Blocks.BED.cyan());
		p.letto(7, 5, 4, S, Blocks.BED.cyan());
		p.girato(6, 5, 5, Blocks.BARREL, SU);
		p.lanterna(6, 6, 5);
		p.girato(3, 5, 5, Blocks.CHEST, N);
		p.tappeto(3, 1, 5, 2, 5, Blocks.CARPET.cyan());
		p.set(1, 5, 1, Blocks.POTTED_AZURE_BLUET);
		p.lampadario(4, 7, 3, 0);
		return p;
	}

	// ------------------------------------------------------------------ 4) casale giallo

	private static Progetto casale() {
		Progetto p = new Progetto(9, 7, 4, Blocks.MUD_BRICKS);
		Block giallo = Blocks.DYED_TERRACOTTA.yellow();
		Block persiana = Blocks.COPPER_TRAPDOOR.waxed().oxidized();
		BlockState vetro = Blocks.GLASS_PANE.defaultBlockState();
		p.pavimento(0, Blocks.MUD_BRICKS, Blocks.OAK_PLANKS);
		// muri alti 4: con il tetto che scende verso la strada si vede bene il giallo
		p.muri(1, 4, giallo);
		p.porta(Blocks.OAK_DOOR);
		p.riempi(2, 2, 0, 2, 3, 0, vetro);
		p.riempi(6, 2, 0, 6, 3, 0, vetro);
		for (int x : new int[] {1, 3, 5, 7}) {
			p.scuro(x, 2, persiana);
			p.scuro(x, 3, persiana);
		}
		p.riempi(0, 2, 3, 0, 3, 3, vetro);
		p.riempi(8, 2, 3, 8, 3, 3, vetro);
		p.riempi(4, 2, 6, 4, 3, 6, vetro);
		p.tettoAFalde(4, Blocks.BRICK_STAIRS, Progetto.lastra(Blocks.BRICK_SLAB), giallo, true);
		p.set(0, 6, 3, vetro);
		p.set(8, 6, 3, vetro);

		p.letto(1, 1, 4, S, Blocks.BED.orange());
		p.letto(2, 1, 4, S, Blocks.BED.orange());
		p.set(3, 1, 5, Blocks.POTTED_ORANGE_TULIP);
		p.set(1, 1, 1, Blocks.BOOKSHELF);
		p.set(1, 1, 2, Blocks.BOOKSHELF);
		p.set(5, 1, 5, Blocks.CRAFTING_TABLE);
		p.girato(6, 1, 5, Blocks.FURNACE, N);
		p.girato(7, 1, 5, Blocks.BARREL, SU);
		p.girato(7, 1, 4, Blocks.CHEST, W);
		p.tavolo(6, 1, 2, Blocks.OAK_FENCE, Blocks.CARPET.orange());
		p.sedia(5, 1, 2, Blocks.OAK_STAIRS, W);
		p.sedia(7, 1, 2, Blocks.OAK_STAIRS, E);
		p.tappeto(3, 3, 4, 4, 1, Blocks.CARPET.orange());
		p.lampadario(4, 5, 3, 2);
		return p;
	}

	// ------------------------------------------------------------------ 5) casa moderna

	private static Progetto moderna() {
		Progetto p = new Progetto(9, 8, 2, Blocks.SMOOTH_STONE);
		Block chiaro = Blocks.CONCRETE.lightGray();
		Block scuro = Blocks.CONCRETE.gray();
		BlockState vetro = Blocks.GLASS.defaultBlockState();
		p.pavimento(0, scuro, Blocks.PALE_OAK_PLANKS);
		p.muri(1, 3, chiaro);
		p.angoli(1, 3, scuro);
		p.pavimento(4, scuro, Blocks.PALE_OAK_PLANKS);
		p.muri(5, 7, chiaro);
		p.angoli(5, 7, scuro);
		p.tettoPiatto(8, scuro, chiaro, Blocks.AIR);
		p.cornice(8, Blocks.CONCRETE_SLAB.gray());
		p.porta(Blocks.PALE_OAK_DOOR);
		// vetrata dal pavimento al soffitto e finestre a nastro al primo piano
		p.riempi(4, 1, 0, 7, 3, 0, vetro);
		p.riempi(0, 2, 3, 0, 3, 4, vetro);
		p.riempi(8, 2, 3, 8, 3, 4, vetro);
		p.riempi(3, 2, 7, 5, 3, 7, vetro);
		p.riempi(1, 6, 0, 7, 7, 0, vetro);
		p.riempi(0, 6, 2, 0, 7, 5, vetro);
		p.riempi(8, 6, 2, 8, 7, 5, vetro);
		p.riempi(2, 6, 7, 6, 7, 7, vetro);
		// luci nel soffitto
		p.set(4, 4, 3, Blocks.SEA_LANTERN);
		p.set(4, 8, 3, Blocks.SEA_LANTERN);

		// piano terra: cucina, divano, tavolo davanti alla vetrata
		p.scalaDritta(7, 1, 3, S, 3, Blocks.PALE_OAK_STAIRS, Blocks.PALE_OAK_PLANKS, 4);
		p.set(1, 1, 6, Blocks.CRAFTING_TABLE);
		p.girato(2, 1, 6, Blocks.SMOKER, N);
		p.girato(1, 1, 5, Blocks.CHEST, E);
		p.sedia(4, 1, 6, Blocks.WOOL_STAIRS.gray(), S);
		p.sedia(5, 1, 6, Blocks.WOOL_STAIRS.gray(), S);
		p.tavolo(5, 1, 2, Blocks.PALE_OAK_FENCE, Blocks.CARPET.lightGray());
		p.sedia(4, 1, 2, Blocks.PALE_OAK_STAIRS, W);
		p.sedia(6, 1, 2, Blocks.PALE_OAK_STAIRS, E);
		p.set(1, 1, 1, Blocks.POTTED_BAMBOO);
		p.set(7, 1, 1, Blocks.POTTED_BAMBOO);
		// primo piano
		p.letto(1, 5, 5, S, Blocks.BED.gray());
		p.letto(2, 5, 5, S, Blocks.BED.gray());
		p.girato(3, 5, 6, Blocks.BARREL, SU);
		p.set(4, 5, 6, Blocks.BOOKSHELF);
		p.set(5, 5, 6, Blocks.BOOKSHELF);
		p.girato(6, 5, 1, Blocks.CHEST, S);
		p.tappeto(1, 2, 3, 3, 5, Blocks.CARPET.lightGray());
		p.set(7, 5, 1, Blocks.POTTED_BAMBOO);
		return p;
	}

	// ------------------------------------------------------------------ 6) casetta dei ciliegi

	private static Progetto ciliegio() {
		Progetto p = new Progetto(7, 7, 3, Blocks.POLISHED_DIORITE);
		// vetri trasparenti: quelli rosa sparivano contro i muri rosa
		BlockState vetro = Blocks.GLASS_PANE.defaultBlockState();
		p.pavimento(0, Blocks.POLISHED_DIORITE, Blocks.CHERRY_PLANKS);
		p.muri(1, 3, Blocks.CHERRY_PLANKS);
		p.angoli(1, 3, Blocks.CHERRY_LOG);
		p.pavimento(4, Blocks.CHERRY_WOOD, Blocks.CHERRY_PLANKS);
		p.muri(5, 7, Blocks.CHERRY_PLANKS);
		p.angoli(5, 7, Blocks.CHERRY_LOG);
		p.porta(Blocks.CHERRY_DOOR);
		p.riempi(1, 2, 0, 1, 3, 0, vetro);
		p.riempi(5, 2, 0, 5, 3, 0, vetro);
		p.riempi(0, 2, 3, 0, 3, 3, vetro);
		p.riempi(6, 2, 3, 6, 3, 3, vetro);
		p.riempi(3, 2, 6, 3, 3, 6, vetro);
		p.riempi(1, 6, 0, 1, 7, 0, vetro);
		p.riempi(3, 6, 0, 3, 7, 0, vetro);
		p.riempi(5, 6, 0, 5, 7, 0, vetro);
		p.riempi(0, 6, 3, 0, 7, 3, vetro);
		p.riempi(6, 6, 3, 6, 7, 3, vetro);
		p.tettoAFalde(7, Blocks.CRIMSON_STAIRS, Progetto.lastra(Blocks.CRIMSON_SLAB), Blocks.CHERRY_PLANKS, false);
		p.set(3, 9, 0, vetro);
		p.set(3, 9, 6, vetro);
		p.torcia(2, 2, -1, N);
		p.torcia(4, 2, -1, N);

		// piano terra
		p.scaletta(5, 5, 1, 4, N);
		p.set(1, 1, 5, Blocks.CRAFTING_TABLE);
		p.girato(2, 1, 5, Blocks.FURNACE, N);
		p.girato(3, 1, 5, Blocks.BARREL, SU);
		p.girato(1, 1, 4, Blocks.CHEST, E);
		p.tavolo(1, 1, 2, Blocks.CHERRY_FENCE, Blocks.CARPET.pink());
		p.sedia(2, 1, 2, Blocks.CHERRY_STAIRS, E);
		p.set(1, 1, 1, Blocks.POTTED_CHERRY_SAPLING);
		p.set(5, 1, 1, Blocks.POTTED_PINK_TULIP);
		p.lampadario(3, 3, 3, 0);
		// primo piano
		p.letto(1, 5, 4, S, Blocks.BED.pink());
		p.letto(2, 5, 4, S, Blocks.BED.pink());
		p.girato(3, 5, 5, Blocks.CHEST, N);
		p.tappeto(2, 1, 4, 2, 5, Blocks.CARPET.pink());
		p.set(5, 5, 1, Blocks.POTTED_ALLIUM);
		p.lampadario(3, 8, 3, 2);
		return p;
	}
}
