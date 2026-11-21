package it.finello76.minecraft.addon.casa;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.WallTorchBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.SlabType;

/**
 * Il progetto di una casa, in coordinate "di casa":
 * <ul>
 *   <li>x da 0 a larghezza-1, z da 0 (la parete con la porta) a profondita-1 (il retro), y = 0 il pavimento;</li>
 *   <li>davanti alla porta (z negativa) e' NORD: chi lancia il cubo sta li' e guarda verso SUD.</li>
 * </ul>
 * Tutto quello che non e' scritto qui dentro la casa diventa aria. Il {@link Cantiere} gira la casa verso chi l'ha lanciata.
 */
final class Progetto {
	final int larghezza;
	final int profondita;
	/** La colonna della porta (sulla parete z = 0): il cubo cade sul gradino davanti, in (portaX, 0, -1). */
	final int portaX;
	/** Il blocco con cui si riempie sotto la casa, se il terreno e' in discesa o c'e' acqua. */
	final BlockState fondamenta;
	private final Map<BlockPos, BlockState> blocchi = new LinkedHashMap<>();
	private int cima;

	Progetto(final int larghezza, final int profondita, final int portaX, final Block fondamenta) {
		this.larghezza = larghezza;
		this.profondita = profondita;
		this.portaX = portaX;
		this.fondamenta = fondamenta.defaultBlockState();
	}

	Map<BlockPos, BlockState> blocchi() {
		return Collections.unmodifiableMap(this.blocchi);
	}

	/** Il punto piu' alto della casa (colmo del tetto o parapetto). */
	int cima() {
		return this.cima;
	}

	boolean dentro(final int x, final int z) {
		return x >= 0 && x < this.larghezza && z >= 0 && z < this.profondita;
	}

	// ------------------------------------------------------------------ blocchi singoli e riempimenti

	void set(final int x, final int y, final int z, final BlockState stato) {
		this.blocchi.put(new BlockPos(x, y, z), stato);
		this.cima = Math.max(this.cima, y);
	}

	void set(final int x, final int y, final int z, final Block blocco) {
		this.set(x, y, z, blocco.defaultBlockState());
	}

	void riempi(final int x1, final int y1, final int z1, final int x2, final int y2, final int z2, final BlockState stato) {
		for (int x = Math.min(x1, x2); x <= Math.max(x1, x2); x++) {
			for (int y = Math.min(y1, y2); y <= Math.max(y1, y2); y++) {
				for (int z = Math.min(z1, z2); z <= Math.max(z1, z2); z++) {
					this.set(x, y, z, stato);
				}
			}
		}
	}

	void riempi(final int x1, final int y1, final int z1, final int x2, final int y2, final int z2, final Block blocco) {
		this.riempi(x1, y1, z1, x2, y2, z2, blocco.defaultBlockState());
	}

	/** Un piano intero: il bordo con un blocco (fondamenta o fascia), l'interno con un altro (pavimento). */
	void pavimento(final int y, final Block bordo, final Block dentro) {
		this.riempi(0, y, 0, this.larghezza - 1, y, this.profondita - 1, dentro);
		this.muri(y, y, bordo);
	}

	/** Le quattro pareti, da y1 a y2. */
	void muri(final int y1, final int y2, final Block muro) {
		int w = this.larghezza - 1;
		int d = this.profondita - 1;
		this.riempi(0, y1, 0, w, y2, 0, muro);
		this.riempi(0, y1, d, w, y2, d, muro);
		this.riempi(0, y1, 0, 0, y2, d, muro);
		this.riempi(w, y1, 0, w, y2, d, muro);
	}

	/** I quattro spigoli, da y1 a y2. */
	void angoli(final int y1, final int y2, final Block angolo) {
		int w = this.larghezza - 1;
		int d = this.profondita - 1;
		this.riempi(0, y1, 0, 0, y2, 0, angolo);
		this.riempi(w, y1, 0, w, y2, 0, angolo);
		this.riempi(0, y1, d, 0, y2, d, angolo);
		this.riempi(w, y1, d, w, y2, d, angolo);
	}

	// ------------------------------------------------------------------ tetti

	/**
	 * Tetto a due falde fatto di scale, con 1 blocco di sporgenza tutto intorno. La gronda e' all'altezza della riga piu' alta dei muri.
	 * {@code colmoLungoX}: il colmo corre da sinistra a destra (le falde scendono verso la porta e verso il retro);
	 * altrimenti corre dalla porta al retro e sopra la porta c'e' il timpano a triangolo.
	 *
	 * @return l'altezza del colmo
	 */
	int tettoAFalde(final int gronda, final Block scale, final BlockState colmo, final Block timpano, final boolean colmoLungoX) {
		int falda = colmoLungoX ? this.profondita : this.larghezza;
		int lungo = colmoLungoX ? this.larghezza : this.profondita;
		Direction salitaA = colmoLungoX ? Direction.SOUTH : Direction.EAST;
		int y = gronda;
		for (int k = 0; ; k++) {
			int a = -1 + k;
			int b = falda - k;
			if (a > b) {
				break;
			}
			y = gronda + k;
			for (int t = -1; t <= lungo; t++) {
				if (a == b) {
					this.setTetto(colmoLungoX, t, y, a, colmo);
				} else {
					this.setTetto(colmoLungoX, t, y, a, scala(scale, salitaA));
					this.setTetto(colmoLungoX, t, y, b, scala(scale, salitaA.getOpposite()));
				}
			}
			// i due triangoli di muro sotto le falde
			if (k >= 1) {
				for (int s = a + 1; s <= b - 1; s++) {
					this.setTetto(colmoLungoX, 0, y, s, timpano.defaultBlockState());
					this.setTetto(colmoLungoX, lungo - 1, y, s, timpano.defaultBlockState());
				}
			}
		}
		return y;
	}

	private void setTetto(final boolean colmoLungoX, final int lungo, final int y, final int falda, final BlockState stato) {
		if (colmoLungoX) {
			this.set(lungo, y, falda, stato);
		} else {
			this.set(falda, y, lungo, stato);
		}
	}

	/** Tetto piatto: un solaio (bordo + interno) e, se c'e', il parapetto tutto intorno. */
	void tettoPiatto(final int y, final Block bordo, final Block dentro, final Block parapetto) {
		this.pavimento(y, bordo, dentro);
		if (parapetto != Blocks.AIR) {
			this.muri(y + 1, y + 1, parapetto);
		}
	}

	/** Una cornice di mezzi blocchi (lastre in alto) che sporge di 1 tutto intorno alla casa, all'altezza y. */
	void cornice(final int y, final Block lastra) {
		BlockState stato = lastra.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP);
		for (int x = -1; x <= this.larghezza; x++) {
			this.set(x, y, -1, stato);
			this.set(x, y, this.profondita, stato);
		}
		for (int z = 0; z < this.profondita; z++) {
			this.set(-1, y, z, stato);
			this.set(this.larghezza, y, z, stato);
		}
	}

	// ------------------------------------------------------------------ porte, finestre, luci

	/** La porta d'ingresso nella parete davanti: si apre verso l'interno. */
	void porta(final Block porta) {
		BlockState sotto = porta.defaultBlockState()
			.setValue(DoorBlock.FACING, Direction.SOUTH)
			.setValue(DoorBlock.HINGE, DoorHingeSide.LEFT)
			.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER);
		this.set(this.portaX, 1, 0, sotto);
		this.set(this.portaX, 2, 0, sotto.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
	}

	/** Uno scuro aperto appoggiato alla parete davanti (sta nella riga z = -1, davanti al muro). */
	void scuro(final int x, final int y, final Block botola) {
		this.set(x, y, -1, botola.defaultBlockState().setValue(TrapDoorBlock.FACING, Direction.NORTH).setValue(TrapDoorBlock.OPEN, true));
	}

	/** Torcia attaccata al muro: {@code verso} e' dove guarda la fiamma (lontano dal muro). */
	void torcia(final int x, final int y, final int z, final Direction verso) {
		this.set(x, y, z, Blocks.WALL_TORCH.defaultBlockState().setValue(WallTorchBlock.FACING, verso));
	}

	/** Lanterna appoggiata su un blocco. */
	void lanterna(final int x, final int y, final int z) {
		this.set(x, y, z, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, false));
	}

	/** Lanterna appesa in (x, y, z) con {@code catene} anelli di catena sopra: sopra le catene ci deve essere un blocco pieno. */
	void lampadario(final int x, final int y, final int z, final int catene) {
		this.set(x, y, z, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
		for (int i = 1; i <= catene; i++) {
			this.set(x, y + i, z, Blocks.IRON_CHAIN);
		}
	}

	/** Scala a pioli da y1 a y2 (y2 e' il buco nel solaio di sopra); {@code verso} = lontano dal muro a cui e' appoggiata. */
	void scaletta(final int x, final int z, final int y1, final int y2, final Direction verso) {
		for (int y = y1; y <= y2; y++) {
			this.set(x, y, z, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, verso));
		}
	}

	// ------------------------------------------------------------------ mobili

	/** Letto con i piedi in (x, y, z) e il cuscino verso {@code verso}. */
	void letto(final int x, final int y, final int z, final Direction verso, final Block letto) {
		BlockState piedi = letto.defaultBlockState().setValue(BedBlock.FACING, verso).setValue(BedBlock.PART, BedPart.FOOT);
		this.set(x, y, z, piedi);
		this.set(x + verso.getStepX(), y, z + verso.getStepZ(), piedi.setValue(BedBlock.PART, BedPart.HEAD));
	}

	/** Tavolino: una gamba di staccionata con sopra una tovaglia (tappeto). */
	void tavolo(final int x, final int y, final int z, final Block gamba, final Block tovaglia) {
		this.set(x, y, z, gamba);
		this.set(x, y + 1, z, tovaglia);
	}

	/** Sedia fatta con un gradino: {@code schienale} e' il lato dello schienale (chi si siede guarda dall'altra parte). */
	void sedia(final int x, final int y, final int z, final Block scale, final Direction schienale) {
		this.set(x, y, z, scala(scale, schienale));
	}

	/** Un blocco girato (baule, fornace, barile, ...): {@code verso} e' dove guarda il davanti. */
	void girato(final int x, final int y, final int z, final Block blocco, final Direction verso) {
		BlockState stato = blocco.defaultBlockState();
		if (stato.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
			stato = stato.setValue(BlockStateProperties.HORIZONTAL_FACING, verso);
		} else if (stato.hasProperty(BlockStateProperties.FACING)) {
			stato = stato.setValue(BlockStateProperties.FACING, verso);
		}
		this.set(x, y, z, stato);
	}

	/** Tappeto rettangolare. */
	void tappeto(final int x1, final int z1, final int x2, final int z2, final int y, final Block tappeto) {
		this.riempi(x1, y, z1, x2, y, z2, tappeto);
	}

	static BlockState scala(final Block scale, final Direction verso) {
		return scale.defaultBlockState().setValue(StairBlock.FACING, verso);
	}

	static BlockState lastra(final Block lastra) {
		return lastra.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM);
	}
}
