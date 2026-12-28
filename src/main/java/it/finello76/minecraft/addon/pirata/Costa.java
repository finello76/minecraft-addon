package it.finello76.minecraft.addon.pirata;

import it.finello76.minecraft.addon.casa.Cantiere;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;

/** La carta della costa intorno al baule: dove c'e' terra vera, dove c'e' il mare e a che altezza. Tutto a cielo aperto. */
final class Costa {
	static final int RAGGIO = 76;
	private static final int LATO = 2 * RAGGIO + 1;
	/** Niente mare qui intorno. */
	static final int NIENTE_MARE = Integer.MIN_VALUE;

	private final BlockPos centro;
	private final int[] cima = new int[LATO * LATO];
	/** 0: qui non si costruisce, 1: terra, 2: acqua. */
	private final byte[] tipo = new byte[LATO * LATO];
	/** Su questa terra c'e' un albero. */
	private final boolean[] albero = new boolean[LATO * LATO];
	/** Com'e' il terreno qui intorno: il blocco di sopra e quello subito sotto. */
	final BlockState pelle;
	final BlockState sotto;
	/** L'altezza del pelo dell'acqua. */
	final int mare;

	Costa(final ServerLevel level, final BlockPos centro) {
		this.centro = centro;
		Map<Integer, Integer> altezze = new HashMap<>();
		int sabbia = 0;
		int terreno = 0;
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int j = -RAGGIO; j <= RAGGIO; j++) {
			for (int i = -RAGGIO; i <= RAGGIO; i++) {
				int x = centro.getX() + i;
				int z = centro.getZ() + j;
				if (!level.hasChunkAt(x, z)) {
					continue;
				}
				boolean foglie = false;
				for (int y = Math.min(level.getMaxY(), centro.getY() + 40); y >= centro.getY() - 20; y--) {
					BlockState stato = level.getBlockState(pos.set(x, y, z));
					if (CasaPirati.vuoto(stato)) {
						continue;
					}
					if (stato.is(net.minecraft.tags.BlockTags.LEAVES) || stato.is(net.minecraft.tags.BlockTags.OVERWORLD_NATURAL_LOGS)) {
						foglie = true;
						continue;
					}
					int k = (j + RAGGIO) * LATO + i + RAGGIO;
					this.cima[k] = y;
					if (acqua(level, pos, stato)) {
						this.tipo[k] = 2;
						altezze.merge(y, 1, Integer::sum);
					} else if (CasaPirati.naturale(stato)) {
						this.tipo[k] = 1;
						this.albero[k] = foglie;
						sabbia += stato.is(net.minecraft.tags.BlockTags.SAND) ? 1 : 0;
						terreno++;
					}
					break;
				}
			}
		}
		// in un deserto il monte e' di arenaria, se no ha la terra e l'erba
		boolean deserto = sabbia > terreno * 0.8 && terreno > 400;
		this.pelle = (deserto ? net.minecraft.world.level.block.Blocks.SANDSTONE : net.minecraft.world.level.block.Blocks.GRASS_BLOCK).defaultBlockState();
		this.sotto = (deserto ? net.minecraft.world.level.block.Blocks.SANDSTONE : net.minecraft.world.level.block.Blocks.DIRT).defaultBlockState();
		this.mare = altezze.entrySet().stream().filter(e -> e.getValue() >= 80).max(Map.Entry.comparingByValue()).map(Map.Entry::getKey).orElse(NIENTE_MARE);
	}

	static boolean acqua(final ServerLevel level, final BlockPos pos, final BlockState stato) {
		return stato.getFluidState().is(FluidTags.WATER) && stato.getCollisionShape(level, pos).isEmpty();
	}

	private int k(final BlockPos pos) {
		int i = pos.getX() - this.centro.getX() + RAGGIO;
		int j = pos.getZ() - this.centro.getZ() + RAGGIO;
		return i < 0 || j < 0 || i >= LATO || j >= LATO ? -1 : j * LATO + i;
	}

	boolean terra(final BlockPos pos) {
		int k = this.k(pos);
		return k >= 0 && this.tipo[k] == 1;
	}

	boolean albero(final BlockPos pos) {
		int k = this.k(pos);
		return k >= 0 && this.albero[k];
	}

	/** Mare vero: acqua all'altezza del mare. */
	boolean acqua(final BlockPos pos) {
		int k = this.k(pos);
		return k >= 0 && this.tipo[k] == 2 && this.cima[k] == this.mare;
	}

	/** C'e' terra a non piu' di {@code passi} caselle, in una delle otto direzioni? */
	boolean vicinoAllaRiva(final BlockPos pos, final int passi) {
		for (int n = 1; n <= passi; n++) {
			for (int d = 0; d < 9; d++) {
				if (this.terra(pos.offset((d % 3 - 1) * n, 0, (d / 3 - 1) * n))) {
					return true;
				}
			}
		}
		return false;
	}

	int cima(final BlockPos pos) {
		return this.cima[this.k(pos)];
	}

	/** Le posizioni intorno al baule fino a {@code raggio}, dalla piu' vicina. */
	List<BlockPos> vicini(final int raggio) {
		List<BlockPos> posti = new ArrayList<>();
		for (int j = -raggio; j <= raggio; j++) {
			for (int i = -raggio; i <= raggio; i++) {
				if (i * i + j * j <= raggio * raggio) {
					posti.add(this.centro.offset(i, 0, j));
				}
			}
		}
		posti.sort(Comparator.comparingDouble(p -> p.distSqr(this.centro)));
		return posti;
	}

	/** La casella di terra piu' vicina a {@code pos} (dove si hanno i piedi), fuori dal rettangolo (x0, z0)-(x1, z1). */
	BlockPos aTerra(final BlockPos pos, final int x0, final int z0, final int x1, final int z1) {
		BlockPos migliore = this.centro;
		double vicino = Double.MAX_VALUE;
		for (int j = -RAGGIO; j <= RAGGIO; j++) {
			for (int i = -RAGGIO; i <= RAGGIO; i++) {
				BlockPos p = this.centro.offset(i, 0, j);
				if (this.terra(p) && (p.getX() < x0 || p.getX() > x1 || p.getZ() < z0 || p.getZ() > z1)) {
					double d = p.atY(0).distSqr(pos.atY(0));
					if (d < vicino) {
						vicino = d;
						migliore = p.atY(this.cima(p) + 1);
					}
				}
			}
		}
		return migliore;
	}

	/** La rotazione che porta il nord dei disegni verso {@code verso}. */
	static Rotation giro(final Direction verso) {
		for (Rotation r : Rotation.values()) {
			if (r.rotate(Direction.NORTH) == verso) {
				return r;
			}
		}
		return Rotation.NONE;
	}

	static Rotation alContrario(final Rotation giro) {
		return switch (giro) {
			case CLOCKWISE_90 -> Rotation.COUNTERCLOCKWISE_90;
			case COUNTERCLOCKWISE_90 -> Rotation.CLOCKWISE_90;
			default -> giro;
		};
	}

	static BlockPos gira(final BlockPos l, final Rotation giro) {
		return Cantiere.ruota(l.getX(), l.getY(), l.getZ(), giro);
	}
}
