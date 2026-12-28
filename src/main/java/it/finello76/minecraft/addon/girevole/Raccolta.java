package it.finello76.minecraft.addon.girevole;

import it.finello76.minecraft.addon.girevole.Struttura.Pezzo;
import it.finello76.minecraft.addon.girevole.Struttura.Sede;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChainBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Trova che cosa gira con il pistone: tutti i blocchi attaccati (anche solo per uno spigolo, come le pale in diagonale) che
 * stanno davanti alla sua testa. Quello che sta di fianco o dietro, per esempio la torre del mulino, non si muove mai. Se la
 * ruota e' tenuta anche dall'altra parte da un secondo pistone girevole rivolto verso il primo, ci si ferma anche li'.
 * <p>
 * Quello che pende da una catena verticale e' una cabina: gira con la ruota ma resta dritto. Lo stesso vale per i sedili.
 */
public final class Raccolta {
	public static final int MAX_PEZZI = 1500;
	public static final int RAGGIO = 32;
	/** Una cabina piu' larga di cosi' probabilmente tocca il marciapiede o un'altra costruzione. */
	public static final int CABINA = 9;
	private static final double SEDUTA = 7.0 / 16.0;
	private static final List<BlockPos> VICINI = vicini();

	private Raccolta() {
	}

	/** O la struttura, o il nome del messaggio che spiega perche' non puo' girare. */
	public record Esito(Struttura struttura, @Nullable String errore) {
	}

	public static Esito raccogli(final Level level, final BlockPos pistone, final Direction fronte) {
		BlockPos primo = pistone.relative(fronte);
		if (!materiale(level, primo, level.getBlockState(primo))) {
			return new Esito(Struttura.VUOTA, null);
		}
		int fine = fine(level, pistone, fronte);

		Set<BlockPos> tutti = new LinkedHashSet<>();
		Deque<BlockPos> coda = new ArrayDeque<>();
		tutti.add(primo);
		coda.add(primo);
		while (!coda.isEmpty()) {
			BlockPos pos = coda.poll();
			for (BlockPos passo : VICINI) {
				BlockPos vicino = pos.offset(passo);
				BlockPos off = vicino.subtract(pistone);
				int avanti = off.getX() * fronte.getStepX() + off.getY() * fronte.getStepY() + off.getZ() * fronte.getStepZ();
				if (avanti < 1 || avanti >= fine || tutti.contains(vicino) || !materiale(level, vicino, level.getBlockState(vicino))) {
					continue;
				}
				if (tutti.size() >= MAX_PEZZI || Math.max(Math.abs(off.getX()), Math.max(Math.abs(off.getY()), Math.abs(off.getZ()))) > RAGGIO) {
					return new Esito(Struttura.VUOTA, "superpistoni.pistone_girevole.troppo_grande");
				}
				tutti.add(vicino);
				coda.add(vicino);
			}
		}

		Map<BlockPos, Integer> gruppi = new HashMap<>();
		List<Vec3> perni = new ArrayList<>();
		// con l'asse verticale (una giostra) tutto resta gia' dritto: gira tutto insieme
		if (fronte.getAxis() != Direction.Axis.Y) {
			if (!cabine(level, pistone, primo, tutti, gruppi, perni)) {
				return new Esito(Struttura.VUOTA, "superpistoni.pistone_girevole.cabina_tocca");
			}
			sediliDaSoli(level, pistone, tutti, gruppi, perni);
		}

		List<Pezzo> pezzi = new ArrayList<>(tutti.size());
		List<Sede> sedi = new ArrayList<>();
		for (BlockPos pos : tutti) {
			BlockState stato = level.getBlockState(pos);
			BlockPos off = pos.subtract(pistone);
			int gruppo = gruppi.getOrDefault(pos, 0);
			if (stato.is(ModGirevole.POSTI_A_SEDERE)) {
				float yaw = stato.hasProperty(BlockStateProperties.HORIZONTAL_FACING) ? stato.getValue(BlockStateProperties.HORIZONTAL_FACING).toYRot() : 0.0F;
				sedi.add(new Sede(Vec3.atLowerCornerOf(off).add(0.0, SEDUTA - 0.5, 0.0), gruppo, yaw, pezzi.size(), true));
			}
			pezzi.add(new Pezzo(off, stato, gruppo));
		}
		return new Esito(new Struttura(List.copyOf(pezzi), List.copyOf(perni), List.copyOf(sedi)), null);
	}

	/** Puo' girare? Tutto tranne aria, acqua, erba, terreno e i blocchi che non si possono rompere. */
	public static boolean materiale(final Level level, final BlockPos pos, final BlockState stato) {
		if (stato.isAir() || stato.getBlock() instanceof LiquidBlock || stato.canBeReplaced() || stato.getDestroySpeed(level, pos) < 0.0F) {
			return false;
		}
		if (stato.is(ModGirevole.PISTONE_GIREVOLE) && stato.getValue(PistoneGirevoleBlock.PARTE) != PistoneGirevoleBlock.Parte.INTERO) {
			return false; // sta gia' girando per conto suo
		}
		return !(stato.is(Blocks.MOVING_PISTON) || stato.is(Blocks.PISTON_HEAD) || stato.is(BlockTags.DIRT) || stato.is(BlockTags.SUBSTRATE_OVERWORLD)
			|| stato.is(BlockTags.SAND) || stato.is(Blocks.GRAVEL) || stato.is(Blocks.CLAY));
	}

	/** Quanto lontano si puo' arrivare: fino al pistone girevole che regge la ruota dall'altra parte, se c'e'. */
	private static int fine(final Level level, final BlockPos pistone, final Direction fronte) {
		for (int i = 2; i <= RAGGIO; i++) {
			BlockState stato = level.getBlockState(pistone.relative(fronte, i));
			if (stato.is(ModGirevole.PISTONE_GIREVOLE) && stato.getValue(PistoneGirevoleBlock.FACING) == fronte.getOpposite()) {
				return i;
			}
		}
		return RAGGIO + 1;
	}

	// ---------------------------------------------------------------- cabine

	/** Falso se una cabina e' troppo larga (tocca qualcos'altro). */
	private static boolean cabine(final Level level, final BlockPos pistone, final BlockPos primo, final Set<BlockPos> tutti,
		final Map<BlockPos, Integer> gruppi, final List<Vec3> perni) {
		Set<BlockPos> catene = new LinkedHashSet<>();
		for (BlockPos pos : tutti) {
			if (!pos.equals(primo) && catena(level.getBlockState(pos))) {
				catene.add(pos);
			}
		}
		if (catene.isEmpty()) {
			return true;
		}
		// senza le catene la struttura si divide in parti: quella con il primo blocco e' la ruota, le altre possono essere cabine
		Map<BlockPos, Integer> parti = new HashMap<>();
		List<Set<BlockPos>> elenco = new ArrayList<>();
		elenco.add(parte(primo, tutti, catene, parti, 0));
		for (BlockPos pos : tutti) {
			if (!catene.contains(pos) && !parti.containsKey(pos)) {
				elenco.add(parte(pos, tutti, catene, parti, elenco.size()));
			}
		}

		Map<Integer, List<BlockPos>> ganci = new LinkedHashMap<>();
		Map<Integer, List<BlockPos>> catenePerCabina = new HashMap<>();
		int catenaLibera = -1; // catene senza niente appeso: ognuna e' una "cabina" per conto suo
		for (BlockPos cima : catene) {
			if (catene.contains(cima.above()) || !Integer.valueOf(0).equals(parti.get(cima.above()))) {
				continue;
			}
			List<BlockPos> fila = new ArrayList<>();
			BlockPos pos = cima;
			for (; catene.contains(pos); pos = pos.below()) {
				fila.add(pos);
			}
			Integer sotto = parti.get(pos);
			if (sotto != null && sotto == 0) {
				continue; // tutt'e due i capi sono attaccati alla ruota: gira con lei
			}
			int cabina = sotto == null ? catenaLibera-- : sotto;
			ganci.computeIfAbsent(cabina, c -> new ArrayList<>()).add(cima.above());
			catenePerCabina.computeIfAbsent(cabina, c -> new ArrayList<>()).addAll(fila);
		}
		for (Map.Entry<Integer, List<BlockPos>> cabina : ganci.entrySet()) {
			Set<BlockPos> blocchi = new HashSet<>(catenePerCabina.get(cabina.getKey()));
			if (cabina.getKey() > 0) {
				blocchi.addAll(elenco.get(cabina.getKey()));
				// le catene dentro la cabina (una lanterna appesa al soffitto) restano con lei
				for (BlockPos pos : catene) {
					if (blocchi.contains(pos.above()) || blocchi.contains(pos.below())) {
						blocchi.add(pos);
					}
				}
			}
			if (largo(blocchi)) {
				return false;
			}
			aggiungi(pistone, blocchi, cabina.getValue(), gruppi, perni);
		}
		return true;
	}

	/** I sedili attaccati direttamente alla ruota restano dritti anche loro, girando intorno al proprio centro. */
	private static void sediliDaSoli(final Level level, final BlockPos pistone, final Set<BlockPos> tutti, final Map<BlockPos, Integer> gruppi, final List<Vec3> perni) {
		for (BlockPos pos : tutti) {
			if (gruppi.containsKey(pos) || !level.getBlockState(pos).is(ModGirevole.POSTI_A_SEDERE)) {
				continue;
			}
			Set<BlockPos> divano = new LinkedHashSet<>(Set.of(pos));
			Deque<BlockPos> coda = new ArrayDeque<>(divano);
			while (!coda.isEmpty()) {
				BlockPos qui = coda.poll();
				for (Direction lato : Direction.Plane.HORIZONTAL) {
					BlockPos vicino = qui.relative(lato);
					if (tutti.contains(vicino) && !gruppi.containsKey(vicino) && level.getBlockState(vicino).is(ModGirevole.POSTI_A_SEDERE) && divano.add(vicino)) {
						coda.add(vicino);
					}
				}
			}
			aggiungi(pistone, divano, List.copyOf(divano), gruppi, perni);
		}
	}

	private static void aggiungi(final BlockPos pistone, final Set<BlockPos> blocchi, final List<BlockPos> ganci, final Map<BlockPos, Integer> gruppi, final List<Vec3> perni) {
		Vec3 perno = Vec3.ZERO;
		for (BlockPos gancio : ganci) {
			perno = perno.add(Vec3.atLowerCornerOf(gancio.subtract(pistone)));
		}
		perni.add(perno.scale(1.0 / ganci.size()));
		for (BlockPos pos : blocchi) {
			gruppi.put(pos, perni.size());
		}
	}

	private static Set<BlockPos> parte(final BlockPos inizio, final Set<BlockPos> tutti, final Set<BlockPos> catene, final Map<BlockPos, Integer> parti, final int numero) {
		Set<BlockPos> parte = new LinkedHashSet<>(Set.of(inizio));
		Deque<BlockPos> coda = new ArrayDeque<>(parte);
		parti.put(inizio, numero);
		while (!coda.isEmpty()) {
			BlockPos pos = coda.poll();
			for (BlockPos passo : VICINI) {
				BlockPos vicino = pos.offset(passo);
				if (tutti.contains(vicino) && !catene.contains(vicino) && parti.putIfAbsent(vicino, numero) == null) {
					parte.add(vicino);
					coda.add(vicino);
				}
			}
		}
		return parte;
	}

	private static boolean largo(final Set<BlockPos> blocchi) {
		int minX = Integer.MAX_VALUE;
		int minZ = Integer.MAX_VALUE;
		int maxX = Integer.MIN_VALUE;
		int maxZ = Integer.MIN_VALUE;
		for (BlockPos pos : blocchi) {
			minX = Math.min(minX, pos.getX());
			maxX = Math.max(maxX, pos.getX());
			minZ = Math.min(minZ, pos.getZ());
			maxZ = Math.max(maxZ, pos.getZ());
		}
		return maxX - minX >= CABINA || maxZ - minZ >= CABINA;
	}

	private static boolean catena(final BlockState stato) {
		return stato.getBlock() instanceof ChainBlock && stato.getValue(ChainBlock.AXIS) == Direction.Axis.Y;
	}

	/** Le 18 caselle che toccano un blocco con una faccia o uno spigolo. */
	private static List<BlockPos> vicini() {
		List<BlockPos> vicini = new ArrayList<>();
		for (BlockPos pos : BlockPos.betweenClosed(-1, -1, -1, 1, 1, 1)) {
			int lontano = Math.abs(pos.getX()) + Math.abs(pos.getY()) + Math.abs(pos.getZ());
			if (lontano == 1 || lontano == 2) {
				vicini.add(pos.immutable());
			}
		}
		return List.copyOf(vicini);
	}
}
