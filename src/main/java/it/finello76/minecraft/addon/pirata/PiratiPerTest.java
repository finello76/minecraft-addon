package it.finello76.minecraft.addon.pirata;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;

/** Una finestra per i test sulle cose che i pirati tengono per se'. */
public final class PiratiPerTest {
	private PiratiPerTest() {
	}

	/** Che grotta farebbero con questi cubi, e quanto costerebbe davvero. */
	public static String grotta(final ServerLevel level, final BlockPos baule, final int cubi, final long seme) {
		long inizio = System.nanoTime();
		Grotta.Progetto p = Grotta.progetta(level, baule, cubi, RandomSource.create(seme));
		long ms = (System.nanoTime() - inizio) / 1000000L;
		return p == null ? "niente (" + ms + " ms)" : (p.grotta().mare() ? "mare " : "secco ") + p.grotta().canale() + "x" + p.grotta().lunga() + "x" + p.grotta().alta() + ", " + p.lavoro().costo() + " cubi (" + ms + " ms)";
	}
}
