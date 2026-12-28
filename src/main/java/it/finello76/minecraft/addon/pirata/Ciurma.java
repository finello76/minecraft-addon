package it.finello76.minecraft.addon.pirata;

import it.finello76.minecraft.addon.nave.ModNave;
import it.finello76.minecraft.addon.nave.Nave;
import it.finello76.minecraft.addon.nave.Rotta;
import it.finello76.minecraft.addon.nave.TimoneBlock;
import it.finello76.minecraft.addon.nave.Varo;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * I pirati della stessa isola insieme: cercano una nave, si radunano e salpano. Usano solo le navi in acqua con la
 * <b>bandiera dei pirati</b>, ormeggiate vicino a casa loro: tutte le altre non le toccano.
 */
public final class Ciurma {
	/** Quanto lontano da casa dei pirati puo' essere ormeggiata la nave. */
	public static final int RAGGIO_NAVE = 48;
	/** Quanti pirati al massimo salgono a bordo. */
	public static final int MAX_A_BORDO = 7;

	/** Com'e' andata la chiamata a salpare (il nome e' anche quello del messaggio: "pirata.salpa.si"...). */
	public enum Esito {
		SI, ARRIVANO, NIENTE_NAVE, ATTACCATA, POCO_MARE
	}

	private Ciurma() {
	}

	/** I blocchi di un certo tipo intorno a {@code centro}, dal piu' vicino (solo nel mondo gia' caricato). */
	public static List<BlockPos> cerca(final ServerLevel level, final BlockPos centro, final int raggio, final int altezza, final Predicate<BlockState> quale) {
		List<BlockPos> trovati = new ArrayList<>();
		int minY = Math.max(level.getMinY(), centro.getY() - altezza);
		int maxY = Math.min(level.getMaxY(), centro.getY() + altezza);
		for (int cx = centro.getX() - raggio >> 4; cx <= centro.getX() + raggio >> 4; cx++) {
			for (int cz = centro.getZ() - raggio >> 4; cz <= centro.getZ() + raggio >> 4; cz++) {
				LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
				if (chunk == null) {
					continue;
				}
				for (int sy = minY >> 4; sy <= maxY >> 4; sy++) {
					LevelChunkSection sezione = chunk.getSection(level.getSectionIndexFromSectionY(sy));
					if (sezione.hasOnlyAir() || !sezione.maybeHas(quale)) {
						continue;
					}
					for (BlockPos pos : BlockPos.betweenClosed(cx << 4, sy << 4, cz << 4, (cx << 4) + 15, (sy << 4) + 15, (cz << 4) + 15)) {
						if (Math.abs(pos.getX() - centro.getX()) <= raggio && Math.abs(pos.getZ() - centro.getZ()) <= raggio && pos.getY() >= minY && pos.getY() <= maxY
							&& quale.test(sezione.getBlockState(SectionPos.sectionRelative(pos.getX()), SectionPos.sectionRelative(pos.getY()), SectionPos.sectionRelative(pos.getZ())))) {
							trovati.add(pos.immutable());
						}
					}
				}
			}
		}
		trovati.sort(Comparator.comparingDouble(pos -> pos.distSqr(centro)));
		return trovati;
	}

	/** I pirati che abitano vicino a {@code casa} e sono liberi. */
	private static List<Pirata> liberi(final ServerLevel level, final BlockPos casa) {
		List<Pirata> liberi = level.getEntitiesOfClass(Pirata.class, new AABB(casa).inflate(64.0), p -> p.isAlive() && !p.isPassenger()
			&& !p.isNoAi() && !p.isLeashed() && p.chiamata() == null && p.cantiere(level) == null && p.getHomePosition().closerThan(casa, RAGGIO_NAVE));
		return new ArrayList<>(liberi);
	}

	/**
	 * {@code capo} vuole salpare: cerca la nave e chiama la ciurma, che si mette in cammino.
	 *
	 * @param chiede il giocatore che glielo ha chiesto (null: e' un'idea dei pirati, che allora lasciano stare le navi con
	 *               un giocatore sul ponte)
	 */
	public static Esito chiama(final ServerLevel level, final Pirata capo, final @Nullable Player chiede) {
		if (capo.chiamata() != null) {
			return Esito.ARRIVANO;
		}
		BlockPos casa = capo.getHomePosition();
		Esito problema = Esito.NIENTE_NAVE;
		List<BlockPos> timoni = cerca(level, casa, RAGGIO_NAVE, 24, s -> s.getBlock() instanceof TimoneBlock);
		// la nave di prima, se hanno traslocato vicino al tesoro: e' rimasta al suo ormeggio
		BlockPos solita = capo.laMiaNave();
		if (solita != null && !timoni.contains(solita) && solita.closerThan(casa, 320.0) && level.isLoaded(solita) && level.getBlockState(solita).getBlock() instanceof TimoneBlock) {
			timoni.add(solita);
		}
		for (BlockPos timone : timoni) {
			if (!level.getEntitiesOfClass(Pirata.class, new AABB(timone).inflate(360.0), p -> timone.equals(p.chiamata())).isEmpty()) {
				return Esito.ARRIVANO; // ci sta gia' andando qualcun altro
			}
			Varo.Ferma nave = Varo.guarda(level, timone);
			if (nave == null || nave.blocchi().stream().noneMatch(pos -> level.getBlockState(pos).is(ModNave.BANDIERA_PIRATA))) {
				continue;
			}
			if (appoggiata(level, nave)) {
				problema = Esito.ATTACCATA;
				continue;
			}
			if (chiede == null && giocatoreSulPonte(level, nave)) {
				continue;
			}
			if (Rotta.progetta(level, nave, capo.getRandom()) == null) {
				problema = Esito.POCO_MARE;
				continue;
			}
			List<Pirata> liberi = liberi(level, casa);
			liberi.remove(capo);
			liberi.sort(Comparator.comparingDouble(p -> p.distanceToSqr(Vec3.atCenterOf(timone))));
			// se sono in tanti qualcuno resta a guardia dell'isola
			int quanti = Math.min(MAX_A_BORDO - 1, liberi.size() >= 3 ? liberi.size() - 1 : liberi.size());
			capo.chiama(timone, true, chiede != null);
			for (Pirata p : liberi.subList(0, quanti)) {
				p.chiama(timone, false, false);
			}
			return Esito.SI;
		}
		return problema;
	}

	/**
	 * La nave e' attaccata al molo o a una casa? Cioe': qualche suo blocco sopra il pelo dell'acqua sta su un blocco che non
	 * e' della nave. Salpando si porterebbe via un pezzo dell'isola.
	 */
	private static boolean appoggiata(final ServerLevel level, final Varo.Ferma nave) {
		for (BlockPos pos : nave.blocchi()) {
			BlockPos sotto = pos.below();
			if (pos.getY() > nave.superficie() && !nave.blocchi().contains(sotto) && !level.getBlockState(sotto).getCollisionShape(level, sotto).isEmpty()) {
				return true;
			}
		}
		return false;
	}

	private static boolean giocatoreSulPonte(final ServerLevel level, final Varo.Ferma nave) {
		for (Player p : level.players()) {
			if (nave.blocchi().contains(BlockPos.containing(p.getX(), p.getY() - 0.2, p.getZ())) || nave.blocchi().contains(p.blockPosition())
				|| p.isPassenger() && nave.blocchi().contains(BlockPos.containing(p.getVehicle().position()))) {
				return true;
			}
		}
		return false;
	}

	/** Tutti alla nave: salgono sul ponte, il capo al timone, e si salpa. */
	static boolean salpa(final ServerLevel level, final Pirata capo, final List<Pirata> altri, final boolean ospiti) {
		BlockPos timone = capo.chiamata();
		Varo.Ferma ferma = timone == null ? null : Varo.guarda(level, timone);
		if (ferma == null || appoggiata(level, ferma) || !ospiti && giocatoreSulPonte(level, ferma)) {
			return false;
		}
		// se c'e' una grotta col posto libero, al ritorno la nave si ormeggia li' dentro
		Grotta grotta = capo.grotta(level);
		Varo.Ferma nellaGrotta = grotta == null || grotta.contiene(timone) || !grotta.libera(level) ? null : grotta.ormeggia(ferma);
		Rotta rotta = Rotta.progetta(level, ferma, capo.getRandom(), nellaGrotta);
		if (rotta == null) {
			return false;
		}
		BlockPos dopo = nellaGrotta != null && rotta.cambiaOrmeggio() ? nellaGrotta.timone() : timone;
		BlockPos dietro = timone.relative(level.getBlockState(timone).getValue(TimoneBlock.FACING));
		List<Vec3> posti = ponte(level, ferma, dietro);
		List<Pirata> aBordo = new ArrayList<>();
		capo.saliSulPonte(Vec3.atBottomCenterOf(dietro), ferma.yaw());
		aBordo.add(capo);
		for (int i = 0; i < altri.size() && i < posti.size(); i++) {
			altri.get(i).saliSulPonte(posti.get(i), ferma.yaw());
			aBordo.add(altri.get(i));
		}
		Nave nave = Varo.vara(level, timone, null, ospiti);
		if (nave == null) {
			return false;
		}
		nave.setRotta(rotta);
		// di solito sono gia' saliti con chi era sul ponte; se il posto del timoniere e' nel vuoto sale lo stesso
		for (Pirata p : aBordo) {
			p.laMiaNave(dopo);
			if (!p.isPassenger()) {
				nave.sulPonte(p);
			}
		}
		nave.imbarca();
		level.playSound(null, timone, SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 1.5F, 0.9F);
		return true;
	}

	/** I posti liberi sul ponte, all'altezza del timone (piu' o meno), dal piu' vicino al timoniere, un po' distanti tra loro. */
	private static List<Vec3> ponte(final ServerLevel level, final Varo.Ferma nave, final BlockPos timoniere) {
		List<BlockPos> liberi = new ArrayList<>();
		for (BlockPos pos : nave.blocchi()) {
			BlockPos sopra = pos.above();
			if (Math.abs(sopra.getY() - timoniere.getY()) <= 2 && level.getBlockState(pos).isCollisionShapeFullBlock(level, pos)
				&& vuoto(level, sopra) && vuoto(level, sopra.above())) {
				liberi.add(sopra);
			}
		}
		liberi.sort(Comparator.comparingDouble(pos -> pos.distSqr(timoniere)));
		List<Vec3> posti = new ArrayList<>();
		posti.add(Vec3.atBottomCenterOf(timoniere));
		for (BlockPos pos : liberi) {
			Vec3 posto = Vec3.atBottomCenterOf(pos);
			if (posti.stream().allMatch(p -> p.distanceToSqr(posto) > 3.5)) {
				posti.add(posto);
			}
		}
		return posti.subList(1, posti.size());
	}

	private static boolean vuoto(final ServerLevel level, final BlockPos pos) {
		return level.getBlockState(pos).getCollisionShape(level, pos).isEmpty() && level.getFluidState(pos).isEmpty();
	}
}
