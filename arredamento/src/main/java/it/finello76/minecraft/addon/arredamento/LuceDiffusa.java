package it.finello76.minecraft.addon.arredamento;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * Luce piu' forte per le lampade. In Minecraft un blocco fa al massimo luce 15 e la luce cala di 1 a ogni blocco, cosi'
 * gia' a 6-7 blocchi dalla lampada la stanza e' scura. Quando una lampada si accende mette nell'aria della stessa
 * stanza (solo dove si arriva passando per l'aria: non dietro ai muri) fino a 8 lucine invisibili tutto intorno, a circa
 * 5 blocchi: cosi' la stanza e' chiara dappertutto. Quando la lampada si spegne o si rompe le lucine spariscono, a meno
 * che non servano ancora a un'altra lampada accesa. Le lucine sono come il blocco luce di vanilla: non si vedono, ci si
 * passa attraverso e piazzandoci un blocco vengono sostituite.
 */
public final class LuceDiffusa {
	/** Quanti passi nell'aria al massimo tra la lampada e una lucina. */
	public static final int RAGGIO = 9;
	private static final int[][] DIREZIONI = { { 1, 0 }, { -1, 0 }, { 0, 1 }, { 0, -1 }, { 1, 1 }, { 1, -1 }, { -1, 1 }, { -1, -1 } };
	/** Altezze provate per le lucine: per le lampade basse alla stessa altezza, per il lampadario un po' piu' giu'. */
	private static final int[] ALTEZZE_BASSE = { 0, 1, -1 };
	private static final int[] ALTEZZE_SOFFITTO = { -1, -2, 0, -3 };

	private LuceDiffusa() {
	}

	/** Da chiamare in {@code onPlace}: lo stato della lampada a {@code pos} e' cambiato (accesa, spenta, appena messa). */
	public static void cambiata(Level level, BlockPos pos, BlockState prima, BlockState ora) {
		if (!(level instanceof ServerLevel server)) {
			return;
		}
		boolean accesaPrima = prima.is(ora.getBlock()) && prima.getLightEmission() > 0;
		boolean accesaOra = ora.getLightEmission() > 0;
		if (accesaOra && !accesaPrima) {
			accendi(server, pos, ora.is(Arredamento.LAMPADARIO) ? ALTEZZE_SOFFITTO : ALTEZZE_BASSE);
		} else if (!accesaOra && accesaPrima) {
			spegni(server, pos, null);
		}
	}

	/**
	 * Da chiamare in {@code affectNeighborsAfterRemoval}: la lampada che faceva luce da {@code luce} sta sparendo (puo'
	 * esserci ancora per un attimo, come la meta' alta della lampada da terra quando rompi il palo: non conta).
	 */
	public static void tolta(ServerLevel level, BlockPos luce) {
		spegni(level, luce, luce);
	}

	static void accendi(ServerLevel level, BlockPos lampada, int[] altezze) {
		Set<BlockPos> aria = stanza(level, lampada, false, null);
		for (int[] d : DIREZIONI) {
			boolean diagonale = d[0] != 0 && d[1] != 0;
			cerca:
			for (int k = diagonale ? 4 : 5; k >= (diagonale ? 2 : 3); k--) {
				for (int dy : altezze) {
					BlockPos p = lampada.offset(d[0] * k, dy, d[1] * k);
					if (aria.contains(p)) {
						if (level.getBlockState(p).isAir()) {
							level.setBlock(p, Arredamento.LUCE_DIFFUSA.defaultBlockState(), Block.UPDATE_ALL);
						}
						break cerca;
					}
				}
			}
		}
	}

	static void spegni(ServerLevel level, BlockPos lampada, @Nullable BlockPos ignora) {
		for (BlockPos p : stanza(level, lampada, false, null)) {
			if (level.getBlockState(p).is(Arredamento.LUCE_DIFFUSA) && !servita(level, p, ignora)) {
				level.removeBlock(p, false);
			}
		}
	}

	/** C'e' ancora una lampada accesa (non a {@code ignora}) che arriva fino a questa lucina passando per l'aria? */
	static boolean servita(ServerLevel level, BlockPos lucina, @Nullable BlockPos ignora) {
		return stanza(level, lucina, true, ignora) == null;
	}

	/**
	 * L'aria (o le lucine) raggiungibile da {@code origine} in al massimo {@link #RAGGIO} passi. Con {@code cercaLampada}
	 * si ferma e restituisce {@code null} appena tocca una lampada accesa (o un pezzo di mondo non caricato, nel dubbio).
	 */
	private static @Nullable Set<BlockPos> stanza(ServerLevel level, BlockPos origine, boolean cercaLampada, @Nullable BlockPos ignora) {
		Set<BlockPos> visti = new HashSet<>();
		ArrayDeque<BlockPos> coda = new ArrayDeque<>();
		ArrayDeque<Integer> passi = new ArrayDeque<>();
		visti.add(origine);
		coda.add(origine);
		passi.add(0);
		Set<BlockPos> aria = new HashSet<>();
		while (!coda.isEmpty()) {
			BlockPos p = coda.poll();
			int n = passi.poll();
			for (Direction dir : Direction.values()) {
				BlockPos q = p.relative(dir);
				if (!visti.add(q)) {
					continue;
				}
				if (!level.isLoaded(q)) {
					if (cercaLampada) {
						return null;
					}
					continue;
				}
				BlockState s = level.getBlockState(q);
				if (s.isAir() || s.is(Arredamento.LUCE_DIFFUSA)) {
					aria.add(q);
					if (n + 1 < RAGGIO) {
						coda.add(q);
						passi.add(n + 1);
					}
				} else if (cercaLampada && !q.equals(ignora) && s.getBlock() instanceof Lampada && s.getLightEmission() > 0) {
					return null;
				}
			}
		}
		return aria;
	}

	/** La lucina invisibile: luce 15, niente forma, sparisce da sola se nessuna lampada accesa la raggiunge piu'. */
	public static class LucinaBlock extends Block {
		public LucinaBlock(BlockBehaviour.Properties properties) {
			super(properties);
		}

		@Override
		protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
			return Shapes.empty();
		}

		@Override
		protected boolean propagatesSkylightDown(BlockState state) {
			return true;
		}

		@Override
		protected RenderShape getRenderShape(BlockState state) {
			return RenderShape.INVISIBLE;
		}

		@Override
		protected float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
			return 1.0F;
		}

		@Override
		protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
			if (!servita(level, pos, null)) {
				level.removeBlock(pos, false);
			}
		}
	}
}
