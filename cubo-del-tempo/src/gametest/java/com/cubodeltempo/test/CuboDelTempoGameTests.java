package com.cubodeltempo.test;

import com.cubodeltempo.CuboDelTempo;
import com.cubodeltempo.CuboDelTempoBlock;
import com.cubodeltempo.Meteo;
import com.cubodeltempo.MeteoGlobale;
import com.cubodeltempo.NeveOvunque;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.saveddata.WeatherData;

/**
 * Test automatici in un server Minecraft vero: il cubo cambia il tempo col tasto destro, si aggiorna da solo
 * quando il tempo cambia per conto suo, fa nevicare anche in pianura e la neve poi si scioglie al sole.
 * Il tempo e' unico per tutto il mondo, quindi e' tutto in un solo test che va in ordine.
 */
public class CuboDelTempoGameTests {
	@GameTest(maxTicks = 400)
	public void cuboDelTempo(GameTestHelper h) {
		ServerLevel level = h.getLevel();
		MinecraftServer server = level.getServer();
		WeatherData tempo = server.getWeatherData();
		BlockPos cubo = new BlockPos(2, 1, 2);
		BlockPos pilastro = new BlockPos(5, 1, 5);
		BlockPos sopraPilastro = pilastro.above();
		Player giocatore = h.makeMockPlayer(GameType.SURVIVAL);

		server.setWeatherParameters(12000, 0, false, false);
		// il mondo dei test e' un deserto, dove non piove mai: l'area del test diventa pianura (bioma caldo con pioggia)
		BlockPos da = h.absolutePos(BlockPos.ZERO);
		BlockPos a = h.absolutePos(new BlockPos(7, 7, 7));
		server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), String.format(
			"fillbiome %d %d %d %d %d %d minecraft:plains", da.getX(), da.getY(), da.getZ(), a.getX(), a.getY(), a.getZ()));
		h.setBlock(cubo, CuboDelTempo.CUBO_DEL_TEMPO);
		h.setBlock(pilastro, Blocks.STONE);

		h.startSequence()
			// 1) il cubo si aggiorna da solo quando il tempo cambia senza cliccarlo
			.thenExecute(() -> server.setWeatherParameters(0, 6000, true, true))
			.thenIdle(15)
			.thenExecute(() -> h.assertBlockProperty(cubo, CuboDelTempoBlock.METEO, Meteo.TEMPORALE))
			.thenExecute(() -> server.setWeatherParameters(12000, 0, false, false))
			.thenIdle(15)
			.thenExecute(() -> h.assertTrue(meteo(h, cubo).sereno(), "Col sereno il cubo deve mostrare sole o luna, invece " + meteo(h, cubo)))

			// 2) tasto destro: sereno -> pioggia -> temporale -> neve
			.thenExecute(() -> {
				h.useBlock(cubo, giocatore);
				h.assertBlockProperty(cubo, CuboDelTempoBlock.METEO, Meteo.PIOGGIA);
				h.assertTrue(tempo.isRaining() && !tempo.isThundering(), "Dopo il 1o click deve piovere");
				h.assertTrue(!NeveOvunque.attiva(), "Con la pioggia la neve ovunque deve essere spenta");

				h.useBlock(cubo, giocatore);
				h.assertBlockProperty(cubo, CuboDelTempoBlock.METEO, Meteo.TEMPORALE);
				h.assertTrue(tempo.isRaining() && tempo.isThundering(), "Dopo il 2o click deve esserci il temporale");

				h.useBlock(cubo, giocatore);
				h.assertBlockProperty(cubo, CuboDelTempoBlock.METEO, Meteo.NEVE);
				h.assertTrue(tempo.isRaining() && !tempo.isThundering(), "La neve e' una pioggia senza tuoni");
				h.assertTrue(NeveOvunque.attiva(), "Dopo il 3o click deve nevicare ovunque");

				BlockPos abs = h.absolutePos(cubo);
				h.assertValueEqual(h.getBlockState(cubo).getAnalogOutputSignal(level, abs, Direction.NORTH), 5, "segnale del comparatore con la neve");
				Biome biome = level.getBiome(abs).value();
				if (biome.hasPrecipitation()) {
					h.assertValueEqual(biome.getPrecipitationAt(abs, level.getSeaLevel()), Biome.Precipitation.SNOW, "precipitazione nel bioma del test");
				}
			})

			// 3) la neve si posa anche se il bioma e' caldo (serve che la pioggia sia partita: ~20 tick)
			.thenIdle(30)
			.thenExecute(() -> {
				String bioma = level.getBiome(h.absolutePos(sopraPilastro)).getRegisteredName();
				if (!level.getBiome(h.absolutePos(sopraPilastro)).value().hasPrecipitation()) {
					CuboDelTempo.LOGGER.info("[TEST] bioma {} senza pioggia: controllo della neve saltato", bioma);
					return; // bioma senza pioggia (es. il vuoto): qui non puo' nevicare, lo controlla il test visivo
				}
				// l'area dei test ha un tetto, quindi qui non cade niente dal cielo: si chiede direttamente a Minecraft se la
				// neve si poserebbe sul pilastro (la neve vera che cade la controlla il test visivo in un mondo normale)
				BlockPos abs = h.absolutePos(sopraPilastro);
				h.assertTrue(level.isRaining(), "La precipitazione doveva essere partita");
				h.assertTrue(level.getBiome(abs).value().shouldSnow(level, abs), "In " + bioma + " la neve doveva potersi posare sul pilastro");
				CuboDelTempo.LOGGER.info("[TEST] nel bioma {} (caldo) la neve si poserebbe sul pilastro", bioma);
			})

			// 4) tasto destro: neve -> sereno. L'interruttore della neve si spegne quando non cade piu' niente
			.thenExecute(() -> {
				h.useBlock(cubo, giocatore);
				h.assertTrue(meteo(h, cubo).sereno(), "Dopo il 4o click deve essere sereno, invece " + meteo(h, cubo));
				h.assertTrue(!tempo.isRaining(), "Col sereno non deve piovere");
			})
			.thenWaitUntil(() -> h.assertTrue(!NeveOvunque.attiva(), "La neve ovunque deve spegnersi quando smette di nevicare"))

			// 5) al sole, di giorno e all'aperto, la neve nei biomi caldi si scioglie
			.thenExecute(() -> {
				server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "time set noon");
				h.setBlock(sopraPilastro, Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, 2));
			})
			.thenIdle(2)
			.thenExecute(() -> {
				BlockPos abs = h.absolutePos(sopraPilastro);
				if (!level.getBiome(abs).value().warmEnoughToRain(abs, level.getSeaLevel())) {
					CuboDelTempo.LOGGER.info("[TEST] bioma freddo: controllo dello scioglimento saltato");
					return; // bioma freddo: la neve deve restare, come in vanilla
				}
				h.assertTrue(level.isBrightOutside(), "A mezzogiorno deve essere giorno");
				MeteoGlobale.forseSciogliNeve(level, abs);
				h.assertBlockProperty(sopraPilastro, SnowLayerBlock.LAYERS, 1);
				MeteoGlobale.forseSciogliNeve(level, abs);
				h.assertBlockPresent(Blocks.AIR, sopraPilastro);
				CuboDelTempo.LOGGER.info("[TEST] al sole la neve si e' sciolta");
			})
			.thenSucceed();
	}

	private static Meteo meteo(GameTestHelper h, BlockPos pos) {
		return h.getBlockState(pos).getValue(CuboDelTempoBlock.METEO);
	}
}
