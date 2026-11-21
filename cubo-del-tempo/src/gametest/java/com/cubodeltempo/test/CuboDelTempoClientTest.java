package com.cubodeltempo.test;

import com.cubodeltempo.CuboDelTempo;
import com.cubodeltempo.CuboDelTempoBlock;
import com.cubodeltempo.Meteo;
import java.util.Locale;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Test "visivo": apre il gioco vero, mette i 5 cubi in vetrina, poi clicca davvero col tasto destro su un cubo
 * e scatta degli screenshot (in build/run/clientGameTest/screenshots) con pioggia, temporale, neve, sole e luna.
 */
public class CuboDelTempoClientTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext sp = context.worldBuilder().create()) {
			sp.getConnection().waitForChunksRender();

			BlockPos feet = sp.getServer().computeOnServer(server -> server.getPlayerList().getPlayers().getFirst().blockPosition());
			sp.getServer().runCommand("gamemode creative @p");
			sp.getServer().runCommand("time set noon");
			sp.getServer().runCommand("weather clear");

			// 1) vetrina con i 5 tempi; il gioco e' fermo ("tick freeze") cosi' i cubi non si aggiornano subito
			BlockPos vetrina = feet.offset(-4, 0, 6);
			sp.getServer().runCommand("tick freeze");
			sp.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				Meteo[] tutti = Meteo.values();
				for (int i = 0; i < tutti.length; i++) {
					level.setBlockAndUpdate(vetrina.offset(i * 2, 0, 0), CuboDelTempo.CUBO_DEL_TEMPO.defaultBlockState().setValue(CuboDelTempoBlock.METEO, tutti[i]));
				}
			});
			context.waitTicks(5);
			Vec3 centroVetrina = Vec3.atCenterOf(vetrina.offset(4, 0, 0));
			shot(context, sp, centroVetrina.add(0, 2.5, -6), centroVetrina, "a_vetrina");
			sp.getServer().runCommand("tick unfreeze");
			context.waitTicks(25);
			int aggiornati = sp.getServer().computeOnServer(server -> {
				int n = 0;
				for (int i = 0; i < Meteo.values().length; i++) {
					if (server.overworld().getBlockState(vetrina.offset(i * 2, 0, 0)).getValue(CuboDelTempoBlock.METEO) == Meteo.SOLE) {
						n++;
					}
				}
				return n;
			});
			check(aggiornati == 5, "Dopo lo sblocco tutti i cubi devono mostrare il sole (tempo vero), invece " + aggiornati + " su 5");
			sp.getServer().runOnServer(server -> {
				for (int i = 0; i < Meteo.values().length; i++) {
					server.overworld().setBlockAndUpdate(vetrina.offset(i * 2, 0, 0), Blocks.AIR.defaultBlockState());
				}
			});

			// 2) click veri col tasto destro su un cubo davanti al giocatore
			BlockPos cubo = feet.offset(0, 0, 3);
			sp.getServer().runOnServer(server -> server.overworld().setBlockAndUpdate(cubo, CuboDelTempo.CUBO_DEL_TEMPO.defaultBlockState()));
			Vec3 occhi = Vec3.atBottomCenterOf(feet).add(0, 1.62, 0);
			Vec3 centroCubo = Vec3.atCenterOf(cubo);
			Vec3 camera = centroCubo.add(4.5, 3.5, -6);

			clickDestro(context, sp, occhi, centroCubo);
			context.waitTicks(5);
			controlla(sp, cubo, Meteo.PIOGGIA, true, false);
			context.waitTicks(100);
			shot(context, sp, camera, centroCubo, "b_pioggia");

			clickDestro(context, sp, occhi, centroCubo);
			context.waitTicks(5);
			controlla(sp, cubo, Meteo.TEMPORALE, true, true);
			context.waitTicks(60);
			shot(context, sp, camera, centroCubo, "c_temporale");

			// neve: la pioggia diventa neve anche in pianura e si posa per terra (tick casuali veloci per non aspettare)
			sp.getServer().runCommand("gamerule random_tick_speed 300");
			clickDestro(context, sp, occhi, centroCubo);
			context.waitTicks(5);
			controlla(sp, cubo, Meteo.NEVE, true, false);
			context.waitTicks(200);
			shot(context, sp, camera, centroCubo, "d_neve");
			int neveCaduta = contaNeve(sp, cubo);
			CuboDelTempo.LOGGER.info("[TEST VISIVO] strati di neve per terra intorno al cubo: {}", neveCaduta);
			check(neveCaduta > 50, "Doveva nevicare per terra intorno al cubo, invece ci sono solo " + neveCaduta + " strati di neve");

			// sole: smette di nevicare e la neve si scioglie
			clickDestro(context, sp, occhi, centroCubo);
			context.waitTicks(5);
			controlla(sp, cubo, Meteo.SOLE, false, false);
			context.waitTicks(400);
			int neveRimasta = contaNeve(sp, cubo);
			CuboDelTempo.LOGGER.info("[TEST VISIVO] strati di neve rimasti dopo il sole: {}", neveRimasta);
			shot(context, sp, camera, centroCubo, "e_sole");
			check(neveRimasta < neveCaduta / 10, "Al sole la neve doveva sciogliersi: prima " + neveCaduta + ", dopo " + neveRimasta);
			sp.getServer().runCommand("gamerule random_tick_speed 3");

			// di notte, col sereno, il cubo mostra la luna
			sp.getServer().runCommand("time set midnight");
			context.waitTicks(25);
			controlla(sp, cubo, Meteo.LUNA, false, false);
			shot(context, sp, centroCubo.add(2, 1.5, -3.5), centroCubo, "f_luna");
		}
	}

	/** Mette il giocatore fermo in {@code occhi}, lo fa guardare il cubo e preme il tasto destro del mouse. */
	private static void clickDestro(ClientGameTestContext context, TestSingleplayerContext sp, Vec3 occhi, Vec3 bersaglio) {
		teleport(context, sp, occhi, bersaglio);
		// il tasto "Usa" di Minecraft, che di serie e' il tasto destro del mouse
		context.getInput().pressKey(options -> options.keyUse);
	}

	private static void controlla(TestSingleplayerContext sp, BlockPos cubo, Meteo atteso, boolean pioggia, boolean temporale) {
		String stato = sp.getServer().computeOnServer(server -> {
			Meteo mostrato = server.overworld().getBlockState(cubo).getValue(CuboDelTempoBlock.METEO);
			boolean piove = server.getWeatherData().isRaining();
			boolean tuona = server.getWeatherData().isThundering();
			if (mostrato != atteso || piove != pioggia || tuona != temporale) {
				return "cubo=" + mostrato + " pioggia=" + piove + " temporale=" + tuona;
			}
			return null;
		});
		check(stato == null, "Atteso " + atteso + " (pioggia=" + pioggia + " temporale=" + temporale + "), invece " + stato);
		CuboDelTempo.LOGGER.info("[TEST VISIVO] il cubo mostra {}", atteso);
	}

	private static int contaNeve(TestSingleplayerContext sp, BlockPos centro) {
		return sp.getServer().computeOnServer(server -> {
			int n = 0;
			for (BlockPos pos : BlockPos.betweenClosed(centro.offset(-12, -3, -12), centro.offset(12, 3, 12))) {
				if (server.overworld().getBlockState(pos).is(Blocks.SNOW)) {
					n++;
				}
			}
			return n;
		});
	}

	private static void check(boolean condizione, String messaggio) {
		if (!condizione) {
			throw new AssertionError(messaggio);
		}
	}

	/** Mette la telecamera in {@code eye} (in volo, senza cadere) puntata verso {@code target} e scatta. */
	private static void shot(ClientGameTestContext context, TestSingleplayerContext sp, Vec3 eye, Vec3 target, String name) {
		teleport(context, sp, eye, target);
		sp.getConnection().waitForChunksRender();
		context.takeScreenshot("cubodeltempo_" + name);
	}

	private static void teleport(ClientGameTestContext context, TestSingleplayerContext sp, Vec3 eye, Vec3 target) {
		double dx = target.x - eye.x;
		double dy = target.y - eye.y;
		double dz = target.z - eye.z;
		float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
		float pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
		sp.getServer().runOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			player.getAbilities().flying = true;
			player.onUpdateAbilities();
		});
		sp.getServer().runCommand(String.format(Locale.ROOT, "tp @p %.2f %.2f %.2f %.1f %.1f", eye.x, eye.y - 1.62, eye.z, yaw, pitch));
		context.waitTicks(10);
	}
}
