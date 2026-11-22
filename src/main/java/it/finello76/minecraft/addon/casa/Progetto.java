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
	/** Il punto piu' basso scritto nel progetto (sotto zero: fossati, fondamenta, cantine). */
	private int fondo;
	private boolean arredo;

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

	/** Il punto piu' basso (0, o meno se ci sono fossati e cantine). */
	int fondo() {
		return this.fondo;
	}

	boolean dentro(final int x, final int z) {
		return x >= 0 && x < this.larghezza && z >= 0 && z < this.profondita;
	}

	// ------------------------------------------------------------------ blocchi singoli e riempimenti

	void set(final int x, final int y, final int z, final BlockState stato) {
		BlockPos pos = new BlockPos(x, y, z);
		if (this.arredo) {
			BlockState prima = this.blocchi.get(pos);
			if (prima != null && !prima.isAir()) {
				throw new IllegalStateException("Il mobile " + stato + " in " + pos.toShortString() + " finirebbe dentro " + prima);
			}
		}
		this.blocchi.put(pos, stato);
		this.cima = Math.max(this.cima, y);
		this.fondo = Math.min(this.fondo, y);
	}

	/** Mette il blocco solo se li' il progetto non ha ancora niente. */
	void seVuoto(final int x, final int y, final int z, final Block blocco) {
		if (!this.blocchi.containsKey(new BlockPos(x, y, z))) {
			this.set(x, y, z, blocco);
		}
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
		return this.tetto(0, 0, this.larghezza - 1, this.profondita - 1, gronda, 1, scale, colmo, timpano, colmoLungoX);
	}

	/**
	 * Tetto a due falde sopra il rettangolo (x1, z1)-(x2, z2), con {@code sporgenza} blocchi di gronda (0 o 1).
	 * Con sporgenza 1 la gronda e' all'altezza della riga piu' alta dei muri, con 0 il tetto parte subito sopra.
	 */
	int tetto(final int x1, final int z1, final int x2, final int z2, final int gronda, final int sporgenza,
		final Block scale, final BlockState colmo, final Block timpano, final boolean colmoLungoX) {
		int s1 = colmoLungoX ? z1 : x1;
		int s2 = colmoLungoX ? z2 : x2;
		int t1 = colmoLungoX ? x1 : z1;
		int t2 = colmoLungoX ? x2 : z2;
		Direction salitaA = colmoLungoX ? Direction.SOUTH : Direction.EAST;
		int y = gronda;
		for (int k = 0; ; k++) {
			int a = s1 - sporgenza + k;
			int b = s2 + sporgenza - k;
			if (a > b) {
				break;
			}
			y = gronda + k;
			for (int t = t1 - sporgenza; t <= t2 + sporgenza; t++) {
				if (a == b) {
					this.setTetto(colmoLungoX, t, y, a, colmo);
				} else {
					this.setTetto(colmoLungoX, t, y, a, scala(scale, salitaA));
					this.setTetto(colmoLungoX, t, y, b, scala(scale, salitaA.getOpposite()));
				}
			}
			// i due triangoli di muro sotto le falde
			if (k >= sporgenza) {
				for (int s = a + 1; s <= b - 1; s++) {
					this.setTetto(colmoLungoX, t1, y, s, timpano.defaultBlockState());
					this.setTetto(colmoLungoX, t2, y, s, timpano.defaultBlockState());
				}
			}
		}
		return y;
	}

	// ------------------------------------------------------------------ forme (per i castelli)

	void riempi(final Forma forma, final int y1, final int y2, final BlockState stato) {
		forma.per((x, z) -> {
			for (int y = y1; y <= y2; y++) {
				this.set(x, y, z, stato);
			}
		});
	}

	void riempi(final Forma forma, final int y1, final int y2, final Block blocco) {
		this.riempi(forma, y1, y2, blocco.defaultBlockState());
	}

	/** Solo il bordo della forma: mura chiuse. */
	void mura(final Forma forma, final int y1, final int y2, final Block blocco) {
		this.riempi(forma.bordo(), y1, y2, blocco);
	}

	/** Merli sul bordo della forma: un blocco si' e uno no. */
	void merli(final Forma forma, final int y, final Block blocco) {
		forma.bordo().per((x, z) -> {
			if (((x + z) & 1) == 0) {
				this.set(x, y, z, blocco);
			}
		});
	}

	/**
	 * Merli a coda di rondine (ghibellini) lungo un tratto dritto di muro, da (x1, z1) a (x2, z2):
	 * due blocchi con sopra due scalini girati a V, poi un buco.
	 */
	void merliGhibellini(final int x1, final int z1, final int x2, final int z2, final int y, final Block blocco, final Block scale) {
		int dx = Integer.signum(x2 - x1);
		int dz = Integer.signum(z2 - z1);
		Direction avanti = Direction.getApproximateNearest(dx, 0, dz);
		int n = Math.max(Math.abs(x2 - x1), Math.abs(z2 - z1));
		for (int i = 0; i <= n; i++) {
			int x = x1 + dx * i;
			int z = z1 + dz * i;
			switch (i % 3) {
				case 0 -> {
					this.set(x, y, z, blocco);
					this.set(x, y + 1, z, scala(scale, avanti.getOpposite()));
				}
				case 1 -> {
					this.set(x, y, z, blocco);
					this.set(x, y + 1, z, scala(scale, avanti));
				}
				default -> {
				}
			}
		}
	}

	/** Tetto a cono (a scalini) sopra una torre tonda: dischi sempre piu' piccoli. */
	void cono(final double cx, final double cz, final double raggio, final int y, final Block blocco) {
		int piano = 0;
		for (double r = raggio; r >= 0.0; r -= 1.0) {
			this.riempi(Forma.disco(cx, cz, Math.max(r, 0.4)), y + piano, y + piano, blocco);
			piano++;
		}
	}

	/** Tetto a piramide (a scalini) sopra un rettangolo. */
	void piramide(final int x1, final int z1, final int x2, final int z2, final int y, final Block blocco) {
		for (int k = 0; x1 + k <= x2 - k && z1 + k <= z2 - k; k++) {
			this.riempi(Forma.rett(x1 + k, z1 + k, x2 - k, z2 - k), y + k, y + k, blocco);
		}
	}

	/** Toglie (mette aria) in un parallelepipedo: porte, passaggi, buchi per le scale. */
	void aria(final int x1, final int y1, final int z1, final int x2, final int y2, final int z2) {
		this.riempi(x1, y1, z1, x2, y2, z2, Blocks.AIR.defaultBlockState());
	}

	/**
	 * Da qui in poi si arreda: ogni mobile deve finire in un posto vuoto (aria), altrimenti il progetto e' sbagliato
	 * e il test se ne accorge subito.
	 */
	void arredo() {
		this.arredo = true;
	}

	/** Una porta in un muro qualsiasi: {@code verso} e' la direzione in cui guarda chi entra. */
	void porta(final int x, final int y, final int z, final Block porta, final Direction verso, final boolean cardineDestro) {
		BlockState sotto = porta.defaultBlockState()
			.setValue(DoorBlock.FACING, verso)
			.setValue(DoorBlock.HINGE, cardineDestro ? DoorHingeSide.RIGHT : DoorHingeSide.LEFT)
			.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER);
		this.set(x, y, z, sotto);
		this.set(x, y + 1, z, sotto.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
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

	/**
	 * Scala a gradini dritta: il primo gradino in (x, y, z), poi uno piu' in alto a ogni passo verso {@code verso}.
	 * Sotto i gradini mette il blocco {@code pieno}; nel solaio all'altezza {@code ySolaio} apre il buco dove passa la testa.
	 * Dopo l'ultimo gradino, un passo piu' avanti, c'e' il pavimento del piano di sopra.
	 */
	void scalaDritta(final int x, final int y, final int z, final Direction verso, final int gradini, final Block scale, final Block pieno, final int ySolaio) {
		for (int k = 0; k < gradini; k++) {
			int gx = x + verso.getStepX() * k;
			int gz = z + verso.getStepZ() * k;
			for (int yy = y; yy < y + k; yy++) {
				this.set(gx, yy, gz, pieno);
			}
			this.set(gx, y + k, gz, scala(scale, verso));
			if (ySolaio == y + k + 1 || ySolaio == y + k + 2) {
				this.set(gx, ySolaio, gz, Blocks.AIR.defaultBlockState());
			}
		}
	}

	/** Il giro della chiocciola in un vano 3x3: si parte dall'angolo (0, 0) e si sale verso est, poi sud, ovest, nord. */
	static final int[][] GIRO = {{0, 0}, {1, 0}, {2, 0}, {2, 1}, {2, 2}, {1, 2}, {0, 2}, {0, 1}};

	/**
	 * Scala a chiocciola in un vano 3x3 con l'angolo in (x1, z1): un gradino per casella attorno al pilastro centrale,
	 * il primo in (x1, y1, z1) che sale verso est.
	 */
	void chiocciola(final int x1, final int z1, final int y1, final int gradini, final Block scale, final Block pilastro) {
		for (int i = 0; i < gradini; i++) {
			int[] qui = GIRO[i % 8];
			int[] dopo = GIRO[(i + 1) % 8];
			Direction verso = Direction.getApproximateNearest(dopo[0] - qui[0], 0, dopo[1] - qui[1]);
			this.set(x1 + qui[0], y1 + i, z1 + qui[1], scala(scale, verso));
			this.set(x1 + 1, y1 + i, z1 + 1, pilastro);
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
