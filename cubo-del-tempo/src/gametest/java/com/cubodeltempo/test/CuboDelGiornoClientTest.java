package com.cubodeltempo.test;

import com.cubodeltempo.CuboDelGiornoBlock;
import com.cubodeltempo.CuboDelTempo;
import com.cubodeltempo.GiornoEterno;
import java.util.Locale;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.clock.ServerClockManager;
import net.minecraft.world.clock.WorldClocks;
import net.minecraft.world.phys.Vec3;

/**
 * Test "visivo" del Cubo del Giorno: al tramonto mette il cubo (torna mezzogiorno), lo preme davvero col tasto
 * destro (diventa notte), poi lo rompe (torna il tramonto). Gli screenshot finiscono in
 * build/run/clientGameTest/screenshots.
 */
public class CuboDelGiornoClientTest implements FabricClientGameTest {
	/** Il tramonto: l'ora "di prima" che deve tornare quando si toglie il cubo. */
	private static final int TRAMONTO = 12000;

	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext sp = context.worldBuilder().create()) {
			sp.getConnection().waitForChunksRender();

			BlockPos feet = sp.getServer().computeOnServer(server -> server.getPlayerList().getPlayers().getFirst().blockPosition());
			sp.getServer().runCommand("gamemode creative @p");
			sp.getServer().runCommand("gamerule advance_time true");
			sp.getServer().runCommand("weather clear");
			sp.getServer().runCommand("time set " + TRAMONTO);
			context.waitTicks(5);

			BlockPos cubo = feet.offset(0, 0, 3);
			Vec3 occhi = Vec3.atBottomCenterOf(feet).add(0, 1.62, 0);
			Vec3 centroCubo = Vec3.atCenterOf(cubo);
			Vec3 camera = centroCubo.add(2.5, 1.2, -3.5);
			shot(context, sp, camera, centroCubo, "a_prima_tramonto");

			// 1) il cubo nel mondo: in 3 secondi il sole risale a mezzogiorno e si ferma
			sp.getServer().runOnServer(server -> server.overworld().setBlockAndUpdate(cubo, CuboDelTempo.CUBO_DEL_GIORNO.defaultBlockState()));
			context.waitTicks(90);
			controlla(sp, GiornoEterno.MEZZOGIORNO, true);
			shot(context, sp, camera, centroCubo, "b_giorno");
			context.waitTicks(100);
			controlla(sp, GiornoEterno.MEZZOGIORNO, true);

			// 2) click vero col tasto destro: notte, e resta notte
			teleport(context, sp, occhi, centroCubo);
			context.getInput().pressKey(options -> options.keyUse);
			context.waitTicks(90);
			controlla(sp, GiornoEterno.MEZZANOTTE, true);
			boolean notte = sp.getServer().computeOnServer(server -> server.overworld().getBlockState(cubo).getValue(CuboDelGiornoBlock.NOTTE));
			check(notte, "Dopo il click il cubo deve mostrare la luna");
			shot(context, sp, camera, centroCubo, "c_notte");
			// il cielo visto dal basso: la luna ferma in alto
			shot(context, sp, centroCubo.add(0, 0.5, -1.5), centroCubo.add(0.3, 40, 0.5), "d_notte_cielo");

			// 3) rompo il cubo: torna il tramonto e il tempo riparte
			sp.getServer().runOnServer(server -> server.overworld().destroyBlock(cubo, true));
			context.waitTicks(90);
			long fase = sp.getServer().computeOnServer(server -> Math.floorMod(orologio(server.clockManager(), server).totalTicks(), GiornoEterno.GIORNO));
			boolean corre = sp.getServer().computeOnServer(server -> !orologio(server.clockManager(), server).isPaused());
			CuboDelTempo.LOGGER.info("[TEST VISIVO] cubo rotto: ora {} (corre={})", fase, corre);
			check(corre && fase >= TRAMONTO && fase < TRAMONTO + 200, "Tolto il cubo doveva tornare il tramonto e ripartire, invece ora " + fase + " corre=" + corre);
			shot(context, sp, camera, centroCubo, "e_dopo_tramonto");
		}
	}

	private static ServerClockManager.ServerClockInstance orologio(ServerClockManager orologi, net.minecraft.server.MinecraftServer server) {
		return orologi.getInstance(server.registryAccess().getOrThrow(WorldClocks.OVERWORLD));
	}

	/** Controlla l'ora (0-23999) e se l'orologio e' fermo. */
	private static void controlla(TestSingleplayerContext sp, int fase, boolean fermo) {
		String errore = sp.getServer().computeOnServer(server -> {
			ServerClockManager.ServerClockInstance orologio = orologio(server.clockManager(), server);
			long ora = Math.floorMod(orologio.totalTicks(), GiornoEterno.GIORNO);
			if (ora != fase || orologio.isPaused() != fermo) {
				return "ora=" + ora + " fermo=" + orologio.isPaused();
			}
			return null;
		});
		check(errore == null, "Atteso ora=" + fase + " fermo=" + fermo + ", invece " + errore);
		CuboDelTempo.LOGGER.info("[TEST VISIVO] Cubo del Giorno: ora {} ferma", fase);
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
		context.takeScreenshot("cubodelgiorno_" + name);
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
