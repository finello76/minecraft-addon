package com.cubodeltempo.test;

import com.cubodeltempo.CuboDelGiornoBlock;
import com.cubodeltempo.CuboDelTempo;
import com.cubodeltempo.GiornoEterno;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.clock.ServerClockManager;
import net.minecraft.world.clock.WorldClock;
import net.minecraft.world.clock.WorldClocks;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * Test automatici del Cubo del Giorno in un server Minecraft vero. L'ora e' unica per tutto il mondo, quindi e' un
 * solo test in ordine, in un "ambiente" tutto suo (cosi' non gira insieme al test del Cubo del Tempo, che usa
 * /time set noon).
 */
public class CuboDelGiornoGameTests {
	/** Sera del sesto giorno: il sole sta tramontando. */
	private static final long SERA = 5L * GiornoEterno.GIORNO + 12500;

	@GameTest(maxTicks = 900, environment = "cubodeltempo-test:giorno")
	public void cuboDelGiorno(GameTestHelper h) {
		MinecraftServer server = h.getLevel().getServer();
		Holder<WorldClock> holder = server.registryAccess().getOrThrow(WorldClocks.OVERWORLD);
		ServerClockManager orologi = server.clockManager();
		ServerClockManager.ServerClockInstance orologio = orologi.getInstance(holder);
		BlockPos a = new BlockPos(1, 1, 1);
		BlockPos b = new BlockPos(4, 1, 1);
		Player giocatore = h.makeMockPlayer(GameType.SURVIVAL);

		h.startSequence()
			// l'orologio va normale, di sera
			.thenExecute(() -> {
				comando(server, "gamerule advance_time true");
				orologi.setRate(holder, 1.0F);
				orologi.setPaused(holder, false);
				orologi.setTotalTicks(holder, SERA);
			})
			.thenIdle(5)

			// 1) metto il cubo: il sole torna su fino a mezzogiorno (all'indietro, e' la strada piu' corta) e si ferma
			.thenExecute(() -> h.setBlock(a, CuboDelTempo.CUBO_DEL_GIORNO))
			.thenExecute(() -> h.assertTrue(!orologio.isPaused() && orologio.rate() < 0, "Il sole doveva tornare indietro verso mezzogiorno"))
			.thenWaitUntil(() -> fermoAlle(h, orologio, GiornoEterno.MEZZOGIORNO))
			.thenExecute(() -> h.assertTrue(orologio.totalTicks() == 5L * GiornoEterno.GIORNO + GiornoEterno.MEZZOGIORNO,
				"Doveva essere il mezzogiorno dello stesso giorno, invece " + orologio.totalTicks()))
			.thenIdle(40)
			.thenExecute(() -> {
				fermoAlle(h, orologio, GiornoEterno.MEZZOGIORNO);
				h.assertBlockProperty(a, CuboDelGiornoBlock.NOTTE, false);
				h.assertTrue(h.getLevel().isBrightOutside(), "Col cubo deve essere giorno");
			})

			// 2) premo il cubo: notte (il sole va avanti fino a mezzanotte) e resta notte
			.thenExecute(() -> {
				h.useBlock(a, giocatore);
				h.assertBlockProperty(a, CuboDelGiornoBlock.NOTTE, true);
				h.assertTrue(orologio.rate() > 0, "Verso la notte il sole deve andare avanti");
			})
			.thenWaitUntil(() -> fermoAlle(h, orologio, GiornoEterno.MEZZANOTTE))
			.thenIdle(40)
			.thenExecute(() -> {
				fermoAlle(h, orologio, GiornoEterno.MEZZANOTTE);
				h.assertTrue(h.getLevel().isDarkOutside(), "Dopo il click deve essere notte");
			})

			// 3) dormire nel letto o /time set non cambiano l'ora finche' c'e' il cubo
			.thenExecute(() -> orologi.setTotalTicks(holder, orologio.totalTicks() + 6000))
			.thenIdle(2)
			.thenExecute(() -> fermoAlle(h, orologio, GiornoEterno.MEZZANOTTE))

			// 4) anche con l'orologio fermo da /gamerule advance_time false il cubo cambia l'ora
			.thenExecute(() -> {
				comando(server, "gamerule advance_time false");
				h.useBlock(a, giocatore);
				h.assertBlockProperty(a, CuboDelGiornoBlock.NOTTE, false);
			})
			.thenWaitUntil(() -> fermoAlle(h, orologio, GiornoEterno.MEZZOGIORNO))
			.thenExecute(() -> {
				comando(server, "gamerule advance_time true");
				h.useBlock(a, giocatore);
			})
			.thenWaitUntil(() -> fermoAlle(h, orologio, GiornoEterno.MEZZANOTTE))

			// 5) un secondo cubo mostra subito la notte; togliendo il primo resta notte
			.thenExecute(() -> h.setBlock(b, CuboDelTempo.CUBO_DEL_GIORNO))
			.thenIdle(12)
			.thenExecute(() -> {
				h.assertBlockProperty(b, CuboDelGiornoBlock.NOTTE, true);
				h.destroyBlock(a);
			})
			.thenIdle(20)
			.thenExecute(() -> {
				fermoAlle(h, orologio, GiornoEterno.MEZZANOTTE);
				h.assertTrue(GiornoEterno.stato(server).cubi().size() == 1, "Deve restare un cubo nella lista");
			})

			// 6) tolgo l'ultimo cubo "di nascosto" (senza avvisare i blocchi vicini, come certi comandi):
			// il controllo periodico se ne accorge e l'ora torna quella di prima (la sera) e riparte
			.thenExecute(() -> h.getLevel().setBlock(h.absolutePos(b), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS))
			.thenWaitUntil(() -> {
				long fase = Math.floorMod(orologio.totalTicks(), GiornoEterno.GIORNO);
				h.assertTrue(!orologio.isPaused() && orologio.rate() == 1.0F && fase >= 12500 && fase <= 12600,
					"L'ora doveva tornare alla sera (12500) e ripartire, invece fase=" + fase + " pausa=" + orologio.isPaused() + " velocita=" + orologio.rate());
			})
			.thenExecute(() -> {
				h.assertTrue(!GiornoEterno.stato(server).attivo() && GiornoEterno.stato(server).orarioPrima().isEmpty(),
					"Senza cubi lo stato salvato deve essere vuoto");
				CuboDelTempo.LOGGER.info("[TEST] Cubo del Giorno: tolto l'ultimo cubo l'ora e' tornata a {}", orologio.totalTicks());
			})
			.thenSucceed();
	}

	/** Controlla che l'orologio sia fermo e segni {@code fase} (0-23999). */
	private static void fermoAlle(GameTestHelper h, ServerClockManager.ServerClockInstance orologio, int fase) {
		long ora = Math.floorMod(orologio.totalTicks(), GiornoEterno.GIORNO);
		h.assertTrue(orologio.isPaused() && ora == fase, "Atteso orologio fermo alle " + fase + ", invece " + ora + " (pausa=" + orologio.isPaused() + ")");
	}

	private static void comando(MinecraftServer server, String comando) {
		server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), comando);
	}
}
