package it.finello76.minecraft.addon.pirata;

import it.finello76.minecraft.addon.nave.ModNave;
import it.finello76.minecraft.addon.nave.PezzoNaveBlock;
import it.finello76.minecraft.addon.nave.Rotta;
import it.finello76.minecraft.addon.nave.Varo;
import it.finello76.minecraft.addon.pirata.Bozza.Cubo;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.jspecify.annotations.Nullable;

/**
 * Le navi che i pirati si costruiscono con le monete di rame: dalla barchetta con una vela al galeone con due alberi e i
 * cannoni. Hanno il timone e la bandiera dei pirati, quindi poi ci vanno per mare. Se c'e' una grotta sul mare con il posto
 * libero la nave nasce li' dentro, se no all'ancora vicino alla riva.
 */
final class Veliero {
	static final String TIPO = "VELIERO";
	/** Con meno monete non si fa nemmeno la barchetta. */
	static final int MONETE_MINIME = 3;
	/** Quanto lontano dal baule puo' stare all'ancora (devono poterci arrivare i pirati). */
	private static final int LONTANO = 40;

	final int larga;
	final int lunga;
	/** Quanto e' alta sopra il pelo dell'acqua, bandiera compresa. */
	private int alta;
	private BlockPos timone = BlockPos.ZERO;
	/** La prua a z = 0 (guarda a nord), lo scafo a y = 0. */
	final Map<BlockPos, Cubo> cubi = new LinkedHashMap<>();

	private Veliero(final int larga, final int lunga, final RandomSource caso) {
		this.larga = larga;
		this.lunga = lunga;
		if (larga == 3) {
			this.barchetta(caso);
		} else {
			this.galeone(caso);
		}
		for (BlockPos pos : this.cubi.keySet()) {
			this.alta = Math.max(this.alta, pos.getY());
		}
	}

	int alta() {
		return this.alta;
	}

	static List<Veliero> tutti(final RandomSource caso) {
		List<Veliero> tutti = new ArrayList<>();
		for (int[] m : new int[][] {{3, 5}, {3, 7}, {5, 9}, {5, 11}, {7, 13}, {7, 15}, {9, 17}, {9, 19}}) {
			tutti.add(new Veliero(m[0], m[1], caso));
		}
		tutti.sort(Comparator.comparingInt((Veliero v) -> v.cubi.size()).reversed());
		return tutti;
	}

	// ================================================================ i disegni

	private void metti(final int x, final int y, final int z, final BlockState stato) {
		this.cubi.put(new BlockPos(x, y, z), new Cubo(stato, y * 10));
	}

	private void arredo(final int x, final int y, final int z, final BlockState stato) {
		this.cubi.put(new BlockPos(x, y, z), new Cubo(stato, 1000 + y * 10));
	}

	private static BlockState girato(final Block block, final Direction verso) {
		return block.defaultBlockState().setValue(PezzoNaveBlock.FACING, verso);
	}

	private static BlockState scafo(final int colore) {
		return ModNave.SCAFO.get(colore * 3).defaultBlockState();
	}

	private int mezza(final int z) {
		return Math.min(this.larga / 2, z + (this.larga > 5 ? 1 : 0));
	}

	/** Uno scafo piatto, un albero con la vela e il timone. */
	private void barchetta(final RandomSource caso) {
		int colore = caso.nextInt(ModNave.COLORI.size());
		for (int z = 0; z < this.lunga; z++) {
			int m = this.mezza(z);
			for (int x = 1 - m; x <= 1 + m; x++) {
				this.metti(x, 0, z, scafo(colore));
			}
		}
		this.albero(2, 1, 5, 1, caso.nextInt(ModNave.VELE.size()));
		this.timone(1, 1, this.lunga - 2);
		if (this.lunga > 5) {
			this.arredo(0, 1, this.lunga - 1, Blocks.LANTERN.defaultBlockState());
			this.arredo(2, 1, this.lunga - 1, Blocks.BARREL.defaultBlockState());
		}
	}

	/** Chiglia nera, fascia colorata con gli oblo', ponte di legno col parapetto e i cannoni, uno o due alberi. */
	private void galeone(final RandomSource caso) {
		int h = this.larga / 2;
		int fascia = 1 + caso.nextInt(3);
		int vela = caso.nextInt(ModNave.VELE.size());
		BlockState assi = Blocks.SPRUCE_PLANKS.defaultBlockState();
		boolean stiva = this.larga >= 7;
		int ponte = stiva ? 2 : 1;
		for (int z = 0; z < this.lunga; z++) {
			int m = this.mezza(z);
			int prima = z == 0 ? -1 : this.mezza(z - 1);
			for (int x = h - m; x <= h + m; x++) {
				int d = Math.abs(x - h);
				boolean bordo = d == m || d > prima || z == this.lunga - 1;
				this.metti(x, 0, z, scafo(4));
				if (stiva && bordo) {
					this.metti(x, 1, z, d == h && z % 3 == 1 && z < this.lunga - 1 ? ModNave.OBLO.defaultBlockState() : scafo(fascia));
				}
				this.metti(x, ponte, z, bordo ? scafo(stiva ? 0 : fascia) : assi);
				if (bordo) {
					boolean cannone = d == h && z > this.lunga / 3 && z < this.lunga - 5 && z % 3 == 0;
					this.arredo(x, ponte + 1, z, cannone ? girato(ModNave.CANNONE, x > h ? Direction.EAST : Direction.WEST) : ModNave.PARAPETTO.defaultBlockState());
				}
			}
		}
		int cima = ponte + (this.larga == 5 ? 8 : this.larga == 7 ? 11 : 13);
		if (this.larga == 9) {
			this.albero(5, ponte + 1, cima - 2, 3, vela);
			this.albero(10, ponte + 1, cima, h, vela);
		} else {
			this.albero(this.larga == 5 ? 4 : 6, ponte + 1, cima, h, vela);
		}
		this.timone(h, ponte + 1, this.lunga - 3);
		this.arredo(1, ponte + 1, this.lunga - 2, Blocks.BARREL.defaultBlockState());
		this.arredo(0, ponte + 2, this.lunga - 1, Blocks.LANTERN.defaultBlockState());
		this.arredo(this.larga - 1, ponte + 2, this.lunga - 1, Blocks.LANTERN.defaultBlockState());
	}

	/** L'albero da {@code y0} a {@code y1} con il pennone, la vela davanti (verso prua) e la bandiera in cima. */
	private void albero(final int z, final int y0, final int y1, final int mezza, final int vela) {
		int h = this.larga / 2;
		for (int y = y0; y <= y1; y++) {
			this.metti(h, y, z, Bozza.asta());
		}
		for (int x = h - mezza; x <= h + mezza; x++) {
			if (x != h) {
				this.metti(x, y1 - 1, z, ModNave.ALBERO.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
			}
			for (int y = Math.max(y0 + 1, y1 - 6); y < y1 - 1; y++) {
				this.metti(x, y, z - 1, girato(ModNave.VELE.get(vela), Direction.NORTH));
			}
		}
		this.metti(h, y1 + 1, z, girato(ModNave.BANDIERA_PIRATA, Direction.WEST));
	}

	/** Il timone: il capitano gli sta dietro, verso poppa, e guarda la prua. */
	private void timone(final int x, final int y, final int z) {
		this.timone = new BlockPos(x, y, z);
		this.arredo(x, y, z, girato(ModNave.TIMONE, Direction.SOUTH));
	}

	// ================================================================ dove metterla

	/** La nave come sara' all'ormeggio, per guardare se da li' si riesce a uscire in mare. */
	private Varo.Ferma ferma(final BlockPos origine, final Rotation giro) {
		Set<BlockPos> blocchi = new HashSet<>();
		for (BlockPos l : this.cubi.keySet()) {
			blocchi.add(origine.offset(Costa.gira(l, giro)));
		}
		BlockPos a = origine;
		BlockPos b = origine.offset(Costa.gira(new BlockPos(this.larga - 1, 0, this.lunga - 1), giro));
		return new Varo.Ferma(origine.offset(Costa.gira(this.timone, giro)), blocchi, Set.of(), origine.getY(), origine.getY(),
			(a.getX() + b.getX() + 1) / 2.0, (a.getZ() + b.getZ() + 1) / 2.0, giro.rotate(Direction.NORTH).toYRot());
	}

	private CasaPirati lavoro(final Costa costa, final BlockPos origine, final Rotation giro) {
		Map<BlockPos, Cubo> elenco = new LinkedHashMap<>();
		for (Map.Entry<BlockPos, Cubo> e : this.cubi.entrySet()) {
			elenco.put(origine.offset(Costa.gira(e.getKey(), giro)), new Cubo(e.getValue().stato().rotate(giro), e.getValue().fase()));
		}
		BoundingBox scatola = BoundingBox.encapsulatingPositions(elenco.keySet()).orElseThrow();
		BlockPos riva = costa.aTerra(scatola.getCenter(), scatola.minX(), scatola.minZ(), scatola.maxX(), scatola.maxZ());
		CasaPirati.Pianta pianta = new CasaPirati.Pianta(scatola, origine.getY(), 0, origine.getY(), riva, riva, Direction.NORTH);
		return CasaPirati.impacchetta(elenco, pianta, TIPO);
	}

	/** La nave piu' grande che si puo' fare con {@code cubi} cubi: nella grotta, se c'e' posto, se no vicino alla riva. */
	static @Nullable CasaPirati progetta(final ServerLevel level, final BlockPos baule, final int cubi, final RandomSource caso, final @Nullable Grotta grotta) {
		List<Veliero> tutti = tutti(caso);
		tutti.removeIf(v -> v.cubi.size() > cubi);
		if (tutti.isEmpty()) {
			return null;
		}
		Costa costa = new Costa(level, baule);
		if (grotta != null && grotta.libera(level)) {
			for (Veliero v : tutti) {
				if (grotta.ciSta(v.larga, v.lunga, v.alta)) {
					BlockPos origine = grotta.nelMondo(grotta.ormeggio(v.larga));
					if (Rotta.progetta(level, v.ferma(origine, grotta.giro()), caso) != null) {
						return v.lavoro(costa, origine, grotta.giro());
					}
				}
			}
		}
		if (costa.mare == Costa.NIENTE_MARE) {
			return null;
		}
		List<BlockPos> posti = costa.vicini(LONTANO);
		int prove = 0;
		for (Veliero v : tutti) {
			int fatte = 0;
			for (BlockPos pos : posti) {
				if (!costa.acqua(pos) || prove >= 8 || fatte >= 3) {
					continue;
				}
				for (Rotation giro : Rotation.values()) {
					BlockPos origine = pos.atY(costa.mare).subtract(Costa.gira(new BlockPos(v.larga / 2, 0, v.lunga / 2), giro));
					if (fatte < 3 && v.galleggia(costa, origine, giro, grotta)) {
						fatte++;
						prove++;
						if (Rotta.progetta(level, v.ferma(origine, giro), caso) != null) {
							return v.lavoro(costa, origine, giro);
						}
					}
				}
			}
		}
		return null;
	}

	/** Acqua sotto tutta la nave e due caselle intorno, senza chiudere la bocca della grotta. */
	private boolean galleggia(final Costa costa, final BlockPos origine, final Rotation giro, final @Nullable Grotta grotta) {
		for (int z = -2; z <= this.lunga + 1; z++) {
			for (int x = -2; x <= this.larga + 1; x++) {
				BlockPos pos = origine.offset(Costa.gira(new BlockPos(x, 0, z), giro));
				if (!costa.acqua(pos) || grotta != null && grotta.davantiAllaBocca(pos)) {
					return false;
				}
			}
		}
		return true;
	}
}
