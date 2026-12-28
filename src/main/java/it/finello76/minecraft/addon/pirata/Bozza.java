package it.finello76.minecraft.addon.pirata;

import it.finello76.minecraft.addon.nave.ModNave;
import it.finello76.minecraft.addon.nave.PezzoNaveBlock;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SkullBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TripWireHookBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/**
 * Il disegno di una casa dei pirati, gia' arredata: tende, tettoie, taverne, torri di vedetta e case a forma di nave, di
 * tutte le misure. La porta sta in mezzo al lato z = 0 (che guarda a nord), il pavimento a y = 0 e i piani di sopra ogni 4
 * blocchi. Ogni cubo ha la sua fase: si costruisce uno strato alla volta, con la scala a pioli prima del piano di sopra, e
 * alla fine si mettono i mobili.
 */
final class Bozza {
	enum Tipo {
		TENDA, TETTOIA, TAVERNA, TORRE, NAVE
	}

	/** Un cubo e quando si mette. */
	record Cubo(BlockState stato, int fase) {
	}

	/** I materiali: ogni casa sceglie i suoi. */
	enum Stile {
		ABETE(Blocks.SPRUCE_PLANKS, Blocks.STRIPPED_SPRUCE_LOG, Blocks.DARK_OAK_STAIRS, Blocks.DARK_OAK_PLANKS, Blocks.OAK_PLANKS, Blocks.SPRUCE_DOOR, Blocks.SPRUCE_FENCE, Blocks.SPRUCE_SLAB, Blocks.SPRUCE_STAIRS, 3, 0),
		QUERCIA(Blocks.OAK_PLANKS, Blocks.SPRUCE_LOG, Blocks.SPRUCE_STAIRS, Blocks.SPRUCE_PLANKS, Blocks.SPRUCE_PLANKS, Blocks.OAK_DOOR, Blocks.OAK_FENCE, Blocks.OAK_SLAB, Blocks.OAK_STAIRS, 6, 1),
		MANGROVIA(Blocks.MANGROVE_PLANKS, Blocks.DARK_OAK_LOG, Blocks.DARK_OAK_STAIRS, Blocks.DARK_OAK_PLANKS, Blocks.OAK_PLANKS, Blocks.DARK_OAK_DOOR, Blocks.DARK_OAK_FENCE, Blocks.DARK_OAK_SLAB, Blocks.DARK_OAK_STAIRS, 12, 2);

		final BlockState muro;
		final BlockState angolo;
		final BlockState tetto;
		final BlockState colmo;
		final BlockState pavimento;
		final BlockState porta;
		final BlockState staccionata;
		final BlockState lastra;
		final BlockState sedia;
		final BlockState pietra = Blocks.COBBLESTONE.defaultBlockState();
		/** La fascia colorata dello scafo della casa-nave (il numero del colore in ModNave.SCAFO) e la sua vela. */
		final int fascia;
		final int vela;

		Stile(final Block muro, final Block angolo, final Block tetto, final Block colmo, final Block pavimento, final Block porta, final Block staccionata, final Block lastra,
			final Block sedia, final int fascia, final int vela) {
			this.muro = muro.defaultBlockState();
			this.angolo = angolo.defaultBlockState();
			this.tetto = tetto.defaultBlockState();
			this.colmo = colmo.defaultBlockState();
			this.pavimento = pavimento.defaultBlockState();
			this.porta = porta.defaultBlockState();
			this.staccionata = staccionata.defaultBlockState();
			this.lastra = lastra.defaultBlockState();
			this.sedia = sedia.defaultBlockState();
			this.fascia = fascia;
			this.vela = vela;
		}
	}

	/** Nell'elenco dei cubi questo e' il segnaposto della mappa del tesoro appesa al muro (vedi {@link MappaDelTesoro}). */
	static final Block MAPPA = Blocks.TRIPWIRE_HOOK;

	final Tipo tipo;
	final Stile stile;
	final int larga;
	final int lunga;
	/** I piani dove si puo' stare (0: tenda o tettoia, si lavora sempre da terra). */
	int piani;
	/** Da quest'altezza in su si lavora anche stando sui muri e sul tetto. */
	int cima = 1000;
	/** La colonna della scala a pioli. */
	int scalaX;
	int scalaZ;
	final Map<BlockPos, Cubo> cubi = new LinkedHashMap<>();

	private Bozza(final Tipo tipo, final Stile stile, final int larga, final int lunga) {
		this.tipo = tipo;
		this.stile = stile;
		this.larga = larga;
		this.lunga = lunga;
		this.scalaX = larga - 2;
		this.scalaZ = lunga - 2;
	}

	int costo() {
		return this.cubi.size();
	}

	static List<Bozza> tutte(final Stile stile) {
		List<Bozza> tutte = new ArrayList<>();
		for (int l = 1; l <= 5; l++) {
			tutte.add(tenda(stile, l));
		}
		for (int larga = 4; larga <= 7; larga++) {
			for (int lunga = 4; lunga <= 6; lunga++) {
				tutte.add(tettoia(stile, larga, lunga));
			}
		}
		tutte.add(taverna(stile, 5, 4, 1, false));
		tutte.add(taverna(stile, 5, 5, 1, false));
		for (int larga = 5; larga <= 15; larga += 2) {
			for (int lunga = larga - 1; lunga <= Math.min(larga + 6, 19); lunga++) {
				// quelle larghe hanno sempre almeno un piano di sopra: se no sarebbero tutte tetto
				for (int piani = larga >= 11 ? 2 : 1; piani <= Math.max(1, (larga - 1) / 4); piani++) {
					tutte.add(taverna(stile, larga, lunga, piani, true));
				}
			}
		}
		for (int larga = 5; larga <= 9; larga += 2) {
			for (int lunga = larga; lunga <= larga + 1; lunga++) {
				for (int piani = larga / 2; piani <= 5; piani++) {
					tutte.add(torre(stile, larga, lunga, piani));
				}
			}
		}
		for (int larga = 7; larga <= 13; larga += 2) {
			for (int lunga = larga + 6; lunga <= larga + 12 && lunga <= 23; lunga++) {
				tutte.add(nave(stile, larga, lunga));
			}
		}
		return tutte;
	}

	// ================================================================ mettere i cubi

	/** Muri, pavimenti e tetto crescono uno strato alla volta. */
	private void muro(final int x, final int y, final int z, final BlockState stato) {
		this.cubi.put(new BlockPos(x, y, z), new Cubo(stato, y * 10));
	}

	/** La scala a pioli si fa appena c'e' il muro dietro: prima del piano di sopra, cosi' ci si sale a costruirlo. */
	private void scala(final int cima) {
		for (int y = 1; y <= cima; y++) {
			this.cubi.put(new BlockPos(this.scalaX, y, this.scalaZ),
				new Cubo(Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.NORTH), (y % 4 == 0 ? y : y / 4 * 4 + 3) * 10 + 5));
		}
	}

	/** I mobili: un piano alla volta, prima quelli per terra e poi quello che ci sta sopra. Dove c'e' gia' qualcosa niente. */
	private void arredo(final int x, final int y, final int z, final BlockState stato) {
		if (this.piani > 1 && x == this.scalaX && z == this.scalaZ - 1 && y % 4 != 3) {
			return; // davanti alla scala a pioli si passa
		}
		this.cubi.putIfAbsent(new BlockPos(x, y, z), new Cubo(stato, 1000 + y * 10));
	}

	private boolean libero(final int x, final int y, final int z) {
		return !this.cubi.containsKey(new BlockPos(x, y, z));
	}

	/** Un letto coi piedi in (x, z) e la testa verso {@code verso}. */
	private void letto(final int x, final int y, final int z, final Direction verso) {
		if (this.libero(x, y, z) && this.libero(x + verso.getStepX(), y, z + verso.getStepZ())) {
			this.arredo(x, y, z, Blocks.BED.red().defaultBlockState().setValue(BedBlock.FACING, verso).setValue(BedBlock.PART, BedPart.FOOT));
		}
	}

	private void lanterna(final int x, final int y, final int z) {
		this.arredo(x, y, z, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
	}

	/** La mappa del tesoro appesa a un muro; {@code verso} e' da dove la si guarda. */
	private void mappa(final int x, final int y, final int z, final Direction verso) {
		this.arredo(x, y, z, MAPPA.defaultBlockState().setValue(TripWireHookBlock.FACING, verso));
	}

	private void botte(final int x, final int y, final int z) {
		this.arredo(x, y, z, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP));
	}

	/** Una botte con sopra un teschio che guarda verso {@code verso}. */
	private void teschio(final int x, final int y, final int z, final Direction verso) {
		this.botte(x, y, z);
		this.arredo(x, y + 1, z, Blocks.SKELETON_SKULL.defaultBlockState().setValue(SkullBlock.ROTATION, net.minecraft.world.level.block.state.properties.RotationSegment.convertToSegment(verso.getOpposite())));
	}

	/** Un tavolino (gamba e tovaglia) con le due sedie, lungo il muro in direzione z. */
	private void tavolo(final int x, final int y, final int z) {
		this.arredo(x, y, z, this.stile.staccionata);
		this.arredo(x, y + 1, z, Blocks.CARPET.brown().defaultBlockState());
		this.arredo(x, y, z - 1, this.stile.sedia.setValue(StairBlock.FACING, Direction.NORTH));
		this.arredo(x, y, z + 1, this.stile.sedia.setValue(StairBlock.FACING, Direction.SOUTH));
	}

	private void tappeto(final int x0, final int x1, final int y, final int z0, final int z1) {
		for (int z = z0; z <= z1; z++) {
			for (int x = x0; x <= x1; x++) {
				this.arredo(x, y, z, Blocks.CARPET.red().defaultBlockState());
			}
		}
	}

	/** Il timone da mettere in casa, girato verso chi lo guarda da {@code verso}. */
	private void timone(final int x, final int y, final int z, final Direction verso) {
		this.arredo(x, y, z, ModPirati.TIMONE_DI_CASA.defaultBlockState().setValue(PezzoNaveBlock.FACING, verso));
	}

	/** L'asta con la bandiera dei pirati in cima. */
	private void bandiera(final int x, final int y, final int z, final int alta) {
		for (int k = 0; k < alta; k++) {
			this.muro(x, y + k, z, asta());
		}
		this.muro(x, y + alta, z, ModNave.BANDIERA_PIRATA.defaultBlockState().setValue(PezzoNaveBlock.FACING, Direction.WEST));
	}

	static BlockState asta() {
		return ModNave.ALBERO.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y);
	}

	private static BlockState oblo() {
		return ModNave.OBLO.defaultBlockState();
	}

	// ================================================================ tenda e tettoia

	/** Una tenda di tela a strisce rosse e bianche, con dentro il letto. */
	private static Bozza tenda(final Stile stile, final int lunga) {
		Bozza b = new Bozza(Tipo.TENDA, stile, 5, lunga);
		for (int z = 0; z < lunga; z++) {
			BlockState tela = (z % 2 == 0 ? Blocks.WOOL.red() : Blocks.WOOL.white()).defaultBlockState();
			b.muro(0, 1, z, tela);
			b.muro(4, 1, z, tela);
			b.muro(1, 2, z, tela);
			b.muro(3, 2, z, tela);
			b.muro(2, 3, z, tela);
		}
		b.letto(2, 1, Math.max(0, lunga - 2), Direction.SOUTH);
		if (lunga >= 3) {
			b.botte(1, 1, lunga - 1);
			b.botte(3, 1, lunga - 1);
		}
		return b;
	}

	/** Quattro pali, un tetto piatto e la parete di fondo con la mappa. */
	private static Bozza tettoia(final Stile stile, final int larga, final int lunga) {
		Bozza b = new Bozza(Tipo.TETTOIA, stile, larga, lunga);
		for (int y = 1; y <= 2; y++) {
			for (int x : new int[] {0, larga - 1}) {
				b.muro(x, y, 0, stile.angolo);
				b.muro(x, y, lunga - 1, stile.angolo);
			}
			for (int x = 1; x < larga - 1; x++) {
				b.muro(x, y, lunga - 1, stile.muro);
			}
		}
		for (int z = 0; z < lunga; z++) {
			for (int x = 0; x < larga; x++) {
				b.muro(x, 3, z, stile.lastra);
			}
		}
		for (int x = 1; x < larga - 1; x += 2) {
			b.letto(x, 1, lunga - 3, Direction.SOUTH);
		}
		b.mappa(larga / 2, 2, lunga - 2, Direction.NORTH);
		b.teschio(larga - 1, 1, 1, Direction.WEST);
		b.lanterna(larga / 2, 2, 1);
		return b;
	}

	// ================================================================ taverna

	/** Muri con gli oblo', tetto a punta con la bandiera e, se e' grande, un piano di sopra (o due) con la scala a pioli. */
	private static Bozza taverna(final Stile stile, final int larga, final int lunga, final int piani, final boolean assi) {
		Bozza b = new Bozza(Tipo.TAVERNA, stile, larga, lunga);
		int c = larga / 2;
		b.piani = piani;
		b.cima = piani * 4 - 1;
		b.scatola(0, b.cima, assi, piani > 1);
		// il tetto a punta, che sporge di un blocco tutto intorno
		int cima = piani * 4;
		for (int z = -1; z <= lunga; z++) {
			for (int k = 0; k <= c; k++) {
				b.muro(k - 1, cima - 1 + k, z, stile.tetto.setValue(StairBlock.FACING, Direction.EAST));
				b.muro(larga - k, cima - 1 + k, z, stile.tetto.setValue(StairBlock.FACING, Direction.WEST));
			}
			b.muro(c, cima + c, z, stile.colmo);
		}
		for (int x = 1; x < larga - 1; x++) {
			for (int y = cima; y < cima + Math.min(x, larga - 1 - x); y++) {
				BlockState stato = larga >= 7 && x == c && y == cima + 1 ? oblo() : stile.muro;
				b.muro(x, y, 0, stato);
				b.muro(x, y, lunga - 1, stato);
			}
		}
		if (assi) {
			b.bandiera(c, cima + c + 1, 0, 1);
		}
		b.porta();
		b.arredaTerra(piani > 1);
		for (int p = 1; p < piani; p++) {
			b.arredaSopra(p, 0, lunga - 1);
			b.lanterne(p * 4 - 1);
		}
		b.lanterne(cima + c - 1);
		return b;
	}

	/** I quattro muri da {@code y0} a {@code y1}, coi pavimenti ogni 4 blocchi e gli oblo'. */
	private void scatola(final int y0, final int y1, final boolean assi, final boolean scala) {
		int c = this.larga / 2;
		for (int y = assi ? y0 : y0 + 1; y <= y1; y++) {
			for (int z = 0; z < this.lunga; z++) {
				for (int x = 0; x < this.larga; x++) {
					boolean lato = x == 0 || x == this.larga - 1;
					boolean fronte = z == 0 || z == this.lunga - 1;
					if (y % 4 == 0) {
						// il pavimento (il buco della scala a pioli resta aperto)
						if (y == 0 || !scala || x != this.scalaX || z != this.scalaZ) {
							this.muro(x, y, z, y == 0 && (lato || fronte) ? this.stile.pietra : lato && fronte ? this.stile.angolo : this.stile.pavimento);
						}
					} else if (lato && fronte) {
						this.muro(x, y, z, this.stile.angolo);
					} else if (lato || fronte) {
						if (z == 0 && x == c && y <= 2) {
							continue; // la porta
						}
						boolean oblo = y % 4 == 2 && (lato ? finestra(z, this.lunga) : x == c ? z == 0 : finestra(x, this.larga) && Math.abs(x - c) != 1);
						this.muro(x, y, z, oblo ? oblo() : this.stile.muro);
					}
				}
			}
		}
		if (scala) {
			this.scala(y1 / 4 * 4);
		}
	}

	private static boolean finestra(final int i, final int lato) {
		return i % 3 == 2 && i <= lato - 3;
	}

	private void porta() {
		this.cubi.put(new BlockPos(this.larga / 2, 1, 0),
			new Cubo(this.stile.porta.setValue(DoorBlock.FACING, Direction.SOUTH).setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER), 1000));
	}

	/** Una fila di lanterne appese al soffitto; se e' molto alto pendono da una catena. {@code y}: subito sotto il soffitto. */
	private void lanterne(final int y) {
		int giu = y % 4 == 3 ? y : Math.max(y / 4 * 4 + 3, y - 3);
		for (int z = Math.min(2, this.lunga / 2); z < this.lunga - 1; z += this.lunga >= 9 ? 4 : 6) {
			for (int k = y; k > giu; k--) {
				// (dall'alto in basso: ogni anello si attacca a quello sopra)
				this.cubi.putIfAbsent(new BlockPos(this.larga / 2, k, z), new Cubo(Blocks.IRON_CHAIN.defaultBlockState(), 1900 + y - k));
			}
			this.cubi.putIfAbsent(new BlockPos(this.larga / 2, giu, z), new Cubo(Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true), 1950));
		}
	}

	/** Il piano terra: le cuccette lungo un muro; dall'altra parte botti e tavolini; in fondo la mappa del tesoro. */
	private void arredaTerra(final boolean scala) {
		int destra = this.larga - 2;
		int c = this.larga / 2;
		this.mappa(c, 2, this.lunga - 2, Direction.NORTH);
		for (int z = 2; z <= this.lunga - 2 && z <= 8; z += 2) {
			this.letto(2, 1, z, Direction.WEST);
		}
		int fondo = scala ? this.lunga - 4 : this.lunga - 2;
		if (!scala && this.lunga >= 5) {
			this.teschio(destra, 1, this.lunga - 2, Direction.WEST);
			fondo--;
		}
		if (this.larga < 7) {
			return;
		}
		this.botte(destra, 1, 1);
		if (this.lunga >= 9) {
			this.botte(destra, 2, 1);
			this.arredo(destra, 3, 1, Blocks.LANTERN.defaultBlockState());
		}
		for (int z = 3; z + 1 <= fondo; z += 4) {
			this.tavolo(destra, 1, z);
		}
		if (this.larga >= 9) {
			this.mappa(c - 2, 2, this.lunga - 2, Direction.NORTH);
			this.tappeto(c, c, 1, 1, this.lunga - 4);
		}
		if (this.larga >= 11) {
			this.tappeto(c - 1, c + 1, 1, 3, this.lunga - 5);
		}
	}

	/** Un piano di sopra: la stanza del capitano, col timone, i libri, il tavolo, il teschio e un'altra mappa. */
	private void arredaSopra(final int piano, final int z0, final int z1) {
		int y = piano * 4 + 1;
		int c = this.larga / 2;
		this.mappa(c, y + 1, z1 - 1, Direction.NORTH);
		this.teschio(1, y, z0 + 1, Direction.SOUTH);
		if (piano % 2 == 1) {
			this.letto(1, y, z1 - 2, Direction.SOUTH);
			if (this.larga >= 7) {
				this.timone(c, y, z0 + 2, Direction.SOUTH);
				this.tavolo(this.larga - 2, y, z0 + 2);
			}
		} else {
			this.botte(1, y, z1 - 1);
			this.botte(this.larga - 2, y, z0 + 1);
			this.botte(this.larga - 2, y + 1, z0 + 1);
		}
		if (this.larga >= 11) {
			// una sala grande: altri tavoli da una parte, cuccette e botti con la lanterna dall'altra
			for (int z = z0 + 6; z + 1 < z1 - 3; z += 4) {
				this.tavolo(this.larga - 2, y, z);
			}
			for (int z = z0 + 6; z < z1 - 3; z += 3) {
				this.letto(2, y, z, Direction.WEST);
				this.botte(1, y, z + 1);
				this.arredo(1, y + 1, z + 1, Blocks.LANTERN.defaultBlockState());
			}
			this.tavolo(c, y, z0 + 8);
		}
		if (this.larga >= 9) {
			for (int z = z0 + 3; z <= z0 + 4 && z < z1 - 3; z++) {
				this.arredo(1, y, z, Blocks.BOOKSHELF.defaultBlockState());
				this.arredo(1, y + 1, z, Blocks.BOOKSHELF.defaultBlockState());
			}
			this.tappeto(c - 1, c + 1, y, z0 + 3, Math.min(z0 + 5, z1 - 3));
		}
	}

	// ================================================================ torre di vedetta

	/** Alta e stretta: pietra in basso, assi in alto e in cima la terrazza della vedetta col parapetto e la bandiera. */
	private static Bozza torre(final Stile stile, final int larga, final int lunga, final int piani) {
		Bozza b = new Bozza(Tipo.TORRE, stile, larga, lunga);
		int c = larga / 2;
		int cima = piani * 4;
		b.piani = piani + 1;
		b.scatola(0, cima - 1, true, true);
		for (Map.Entry<BlockPos, Cubo> e : b.cubi.entrySet()) {
			if (e.getKey().getY() < 4 && e.getValue().stato() == stile.muro) {
				e.setValue(new Cubo(stile.pietra, e.getValue().fase()));
			}
		}
		// la terrazza sporge di un blocco tutto intorno
		for (int z = -1; z <= lunga; z++) {
			for (int x = -1; x <= larga; x++) {
				boolean bordo = x == -1 || z == -1 || x == larga || z == lunga;
				if (x != b.scalaX || z != b.scalaZ) {
					b.muro(x, cima, z, bordo ? stile.colmo : stile.pavimento);
				}
				if (bordo) {
					b.arredo(x, cima + 1, z, ModNave.PARAPETTO.defaultBlockState());
				}
			}
		}
		b.scala(cima);
		for (int k = 0; k < 4; k++) {
			b.arredo(c, cima + 1 + k, c, asta());
		}
		b.arredo(c, cima + 5, c, ModNave.BANDIERA_PIRATA.defaultBlockState().setValue(PezzoNaveBlock.FACING, Direction.WEST));
		b.arredo(0, cima + 1, 0, Blocks.LANTERN.defaultBlockState());
		b.arredo(larga - 1, cima + 1, 0, Blocks.LANTERN.defaultBlockState());
		b.porta();
		b.arredaTerra(true);
		b.lanterne(3);
		for (int p = 1; p < piani; p++) {
			b.arredaSopra(p, 0, lunga - 1);
			b.lanterne(p * 4 + 3);
		}
		return b;
	}

	// ================================================================ casa a forma di nave

	/**
	 * Un galeone tirato in secca: nello scafo (con gli oblo') si dorme e si mangia, per la scala si sale sul ponte, con la
	 * cabina del capitano a poppa, l'albero con la vela, il timone sopra la cabina e la bandiera.
	 */
	private static Bozza nave(final Stile stile, final int larga, final int lunga) {
		Bozza b = new Bozza(Tipo.NAVE, stile, larga, lunga);
		int c = larga / 2;
		int cabina = larga >= 9 ? 6 : 5;
		int albero = cabina + 3;
		b.piani = 2;
		b.cima = 7;
		b.scalaX = c;
		b.scalaZ = albero - 1;
		BlockState chiglia = ModNave.SCAFO.get(12).defaultBlockState();
		BlockState fascia = ModNave.SCAFO.get(stile.fascia).defaultBlockState();
		BlockState legno = ModNave.SCAFO.get(0).defaultBlockState();
		for (int z = 0; z < lunga; z++) {
			int m = mezza(larga, lunga, z);
			int dopo = z + 1 < lunga ? mezza(larga, lunga, z + 1) : -1;
			for (int x = c - m; x <= c + m; x++) {
				int d = Math.abs(x - c);
				boolean bordo = d == m || z == 0 || d > dopo;
				b.muro(x, 0, z, bordo ? chiglia : stile.pavimento);
				boolean scala = x == c && z == b.scalaZ;
				if (!scala) {
					b.muro(x, 4, z, x == c && z == albero ? stile.angolo : bordo ? legno : stile.pavimento);
				}
				if (bordo) {
					for (int y = 1; y <= 3; y++) {
						if (z == 0 && x == c && y <= 2) {
							continue; // la porta, a poppa
						}
						boolean oblo = y == 2 && (z == 0 ? d == 2 : d == m && m == c && z % 3 == 2);
						b.muro(x, y, z, oblo ? oblo() : y == 1 ? chiglia : y == 3 ? legno : fascia);
					}
					if (z >= cabina) {
						b.arredo(x, 5, z, ModNave.PARAPETTO.defaultBlockState());
					}
				}
			}
		}
		// l'albero maestro parte dalla stiva; la scala a pioli e' appoggiata li'
		for (int y = 1; y <= 3; y++) {
			b.muro(c, y, albero, stile.angolo);
		}
		b.scala(4);
		int alto = larga >= 9 ? 16 : 14;
		for (int y = 5; y <= alto; y++) {
			b.muro(c, y, albero, asta());
		}
		b.muro(c, alto + 1, albero, ModNave.BANDIERA_PIRATA.defaultBlockState().setValue(PezzoNaveBlock.FACING, Direction.WEST));
		int pennone = Math.min(4, c);
		for (int x = c - pennone; x <= c + pennone; x++) {
			if (x != c) {
				b.muro(x, alto - 1, albero, ModNave.ALBERO.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
			}
			for (int y = alto - 5; y < alto - 1; y++) {
				b.muro(x, y, albero + 1, ModNave.VELE.get(stile.vela).defaultBlockState().setValue(PezzoNaveBlock.FACING, Direction.SOUTH));
			}
		}
		// la cabina del capitano a poppa
		for (int z = 0; z < cabina; z++) {
			for (int x = 0; x < larga; x++) {
				boolean lato = x == 0 || x == larga - 1;
				boolean fronte = z == 0 || z == cabina - 1;
				for (int y = 5; y <= 7; y++) {
					if (!lato && !fronte || z == cabina - 1 && x == c && y <= 6) {
						continue; // dentro, e l'apertura verso il ponte
					}
					boolean oblo = y == 6 && (lato ? z == cabina / 2 : z == 0 && Math.abs(x - c) == 2 || z == cabina - 1 && larga >= 9 && Math.abs(x - c) == 2);
					b.muro(x, y, z, lato && fronte ? stile.angolo : oblo ? oblo() : stile.muro);
				}
				b.muro(x, 8, z, lato || fronte ? stile.colmo : stile.pavimento);
				if (lato || z == 0) {
					b.arredo(x, 9, z, ModNave.PARAPETTO.defaultBlockState());
				}
			}
		}
		b.timone(c, 9, cabina - 2, Direction.NORTH);
		b.arredo(1, 9, 1, Blocks.LANTERN.defaultBlockState());
		b.arredo(larga - 2, 9, 1, Blocks.LANTERN.defaultBlockState());

		// la stiva: cuccette da una parte, botti e tavolini dall'altra, la mappa accanto alla porta e una verso prua
		b.porta();
		for (int z = 2; z <= lunga - c - 3 && z <= 10; z += 2) {
			b.letto(2, 1, z, Direction.WEST);
		}
		int destra = larga - 2;
		b.teschio(destra, 1, 1, Direction.WEST);
		for (int z = 4; z + 1 <= lunga - c - 2; z += 4) {
			b.tavolo(destra, 1, z);
		}
		for (int z = lunga - c - 1; z <= lunga - c; z++) {
			b.botte(c, 1, z);
			b.botte(c + 1, 1, z);
		}
		b.botte(c, 2, lunga - c - 1);
		b.mappa(c - 1, 2, 1, Direction.SOUTH);
		b.lanterna(c, 3, 3);
		b.lanterna(c, 3, albero + 2);
		// la cabina: letto, mappa, tavolo e teschio
		b.mappa(c, 6, 1, Direction.SOUTH);
		b.letto(1, 5, cabina - 3, Direction.NORTH);
		b.tavolo(destra, 5, 2);
		b.teschio(destra, 5, cabina - 2, Direction.WEST);
		b.lanterna(c, 7, cabina / 2);
		return b;
	}

	/** Mezza larghezza dello scafo: a prua si stringe. */
	private static int mezza(final int larga, final int lunga, final int z) {
		return Math.min(larga / 2, lunga - 1 - z);
	}
}
