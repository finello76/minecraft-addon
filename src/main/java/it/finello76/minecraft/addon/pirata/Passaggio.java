package it.finello76.minecraft.addon.pirata;

import it.finello76.minecraft.addon.pirata.Bozza.Cubo;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.WallTorchBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/**
 * Il passaggio segreto dalla casa alla grotta: nel pavimento della casa un'asse segreta (sembra un'asse come le altre, ma
 * accovacciandosi ci si passa attraverso), sotto una scala a pioli, un cunicolo illuminato e un'altra scala che sbuca nel molo
 * della grotta, sotto una pietra segreta. Prima si riveste tutto di pietra (cosi' non entra il mare), poi si scava.
 */
final class Passaggio {
	static final String TIPO = "PASSAGGIO";
	/** Quanti cubi tenere da parte per il passaggio quando si progetta la grotta. */
	static final int CUBI = 150;

	private Passaggio() {
	}

	static @Nullable CasaPirati progetta(final ServerLevel level, final CasaPirati.Pianta casa, final Grotta grotta) {
		BlockPos arrivo = grotta.botola();
		int fondo = Math.min(casa.pavimento(), arrivo.getY()) - 6;
		List<BlockPos> partenze = caselle(level, casa);
		for (int n = 0; n < Math.min(12, partenze.size()); n++) {
			BlockPos partenza = partenze.get(n);
			for (int verso = 0; verso < 2; verso++) {
				CasaPirati lavoro = prova(level, casa, partenza, arrivo, fondo, verso == 0);
				if (lavoro != null) {
					return lavoro;
				}
			}
		}
		return null;
	}

	/** Le caselle del pavimento di casa dove nascondere la botola: dentro, libere, le piu' lontane dalla porta per prime. */
	private static List<BlockPos> caselle(final ServerLevel level, final CasaPirati.Pianta casa) {
		BlockPos porta = casa.porta().atY(casa.piedi(0));
		Direction dentro = casa.davanti().getOpposite();
		BlockPos inizio = porta.relative(dentro, 2);
		BlockPos davantiScala = casa.scala().relative(casa.davanti());
		Map<BlockPos, Integer> passi = new HashMap<>();
		ArrayDeque<BlockPos> coda = new ArrayDeque<>();
		passi.put(inizio, 0);
		coda.add(inizio);
		List<BlockPos> buone = new ArrayList<>();
		while (!coda.isEmpty()) {
			BlockPos pos = coda.poll();
			BlockState sotto = level.getBlockState(pos.below());
			if (level.getBlockState(pos).isAir() && !pos.equals(davantiScala) && (sotto.is(Blocks.OAK_PLANKS) || sotto.is(Blocks.SPRUCE_PLANKS))) {
				buone.add(pos);
			}
			for (Direction d : Direction.Plane.HORIZONTAL) {
				BlockPos v = pos.relative(d);
				if (casa.scatola().isInside(v) && !passi.containsKey(v) && !(level.getBlockState(v).getBlock() instanceof DoorBlock)
					&& level.getBlockState(v).getCollisionShape(level, v).max(Direction.Axis.Y) < 0.2) {
					passi.put(v, passi.get(pos) + 1);
					coda.add(v);
				}
			}
		}
		buone.sort(Comparator.comparingInt((BlockPos p) -> passi.get(p)).reversed());
		return buone;
	}

	private static @Nullable CasaPirati prova(final ServerLevel level, final CasaPirati.Pianta casa, final BlockPos partenza, final BlockPos arrivo, final int fondo, final boolean primaX) {
		int assi = casa.pavimento();
		// le caselle da scavare: i due pozzi e il cunicolo a L, alto due
		Set<BlockPos> pozzi = new LinkedHashSet<>();
		for (int y = assi - 1; y >= fondo; y--) {
			pozzi.add(partenza.atY(y));
		}
		for (int y = arrivo.getY() - 1; y >= fondo; y--) {
			pozzi.add(arrivo.atY(y));
		}
		List<BlockPos> strada = new ArrayList<>();
		BlockPos p = partenza.atY(fondo);
		BlockPos meta = arrivo.atY(fondo);
		strada.add(p);
		for (int giro = 0; giro < 2; giro++) {
			boolean x = primaX == (giro == 0);
			while (x ? p.getX() != meta.getX() : p.getZ() != meta.getZ()) {
				p = x ? p.offset(Integer.signum(meta.getX() - p.getX()), 0, 0) : p.offset(0, 0, Integer.signum(meta.getZ() - p.getZ()));
				strada.add(p);
			}
		}
		Set<BlockPos> scavo = new LinkedHashSet<>(pozzi);
		for (BlockPos s : strada) {
			scavo.add(s);
			scavo.add(s.above());
		}
		Map<BlockPos, Cubo> elenco = new LinkedHashMap<>();
		for (BlockPos pos : scavo) {
			if (!level.isLoaded(pos) || pos.getY() <= level.getMinY() + 1) {
				return null;
			}
			BlockState ora = level.getBlockState(pos);
			boolean bagnato = !ora.getFluidState().isEmpty() && ora.getCollisionShape(level, pos).isEmpty();
			if (!bagnato && !CasaPirati.vuoto(ora) && !CasaPirati.scavabile(ora)) {
				return null; // passerebbe attraverso qualcosa del giocatore
			}
		}
		// 1) il rivestimento: pietra dove intorno c'e' acqua, aria o sabbia che cadrebbe; e tappata anche l'acqua nel cunicolo
		for (BlockPos pos : scavo) {
			if (!level.getBlockState(pos).getFluidState().isEmpty()) {
				elenco.put(pos, new Cubo(Blocks.STONE.defaultBlockState(), 0));
			}
			for (Direction d : Direction.values()) {
				BlockPos v = pos.relative(d);
				if (scavo.contains(v) || v.equals(partenza.atY(assi)) || v.equals(arrivo)) {
					continue;
				}
				BlockState muro = level.getBlockState(v);
				boolean cade = muro.getBlock() instanceof FallingBlock;
				if (cade || muro.isAir() || muro.canBeReplaced() || !muro.getFluidState().isEmpty()) {
					elenco.put(v, new Cubo(Blocks.STONE.defaultBlockState(), 0));
				}
			}
		}
		Set<BlockPos> tappati = new HashSet<>(elenco.keySet());
		List<Map.Entry<BlockPos, Cubo>> ordine = new ArrayList<>(elenco.entrySet());
		// 2) si scava, 3) le scale a pioli e le torce, 4) per ultime le assi segrete
		Direction appoggio = null;
		for (Direction d : Direction.Plane.HORIZONTAL) {
			if (!scavo.contains(partenza.atY(fondo).relative(d)) && !scavo.contains(arrivo.atY(fondo).relative(d))) {
				appoggio = d;
				break;
			}
		}
		if (appoggio == null) {
			return null;
		}
		BlockState scala = Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, appoggio.getOpposite());
		for (BlockPos pos : scavo) {
			if (tappati.contains(pos) || !level.getBlockState(pos).isAir()) {
				ordine.add(Map.entry(pos, new Cubo(Blocks.AIR.defaultBlockState(), 100)));
			}
		}
		for (BlockPos pos : pozzi) {
			ordine.add(Map.entry(pos, new Cubo(scala, 200)));
		}
		for (int n = 3; n < strada.size() - 2; n += 6) {
			for (Direction d : Direction.Plane.HORIZONTAL) {
				BlockPos torcia = strada.get(n).above();
				if (!scavo.contains(torcia.relative(d))) {
					ordine.add(Map.entry(torcia, new Cubo(Blocks.WALL_TORCH.defaultBlockState().setValue(WallTorchBlock.FACING, d.getOpposite()), 300)));
					break;
				}
			}
		}
		BlockState asse = level.getBlockState(partenza.atY(assi)).is(Blocks.OAK_PLANKS) ? ModPirati.ASSE_SEGRETA_QUERCIA.defaultBlockState() : ModPirati.ASSE_SEGRETA_ABETE.defaultBlockState();
		ordine.add(Map.entry(partenza.atY(assi), new Cubo(asse, 400)));
		ordine.add(Map.entry(arrivo, new Cubo((level.getBlockState(arrivo).is(Blocks.SPRUCE_PLANKS) ? ModPirati.ASSE_SEGRETA_ABETE : ModPirati.PIETRA_SEGRETA).defaultBlockState(), 400)));
		return CasaPirati.impacchetta(ordine, casa, TIPO);
	}
}
