package it.finello76.minecraft.addon.test;

import it.finello76.minecraft.addon.SuperPistoni;
import it.finello76.minecraft.addon.amico.gadget.ModMattoneSegreto;
import java.util.Locale;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Test "dal vero" del mattone segreto: in un muro di mattoni c'e' una porta segreta. Il giocatore (quello vero, con i tasti)
 * ci cammina attraverso e poi scende da una botola segreta accovacciandosi. Scatta anche qualche screenshot.
 */
public class MattoneSegretoClientTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext sp = context.worldBuilder().create()) {
			sp.getConnection().waitForChunksRender();
			sp.getServer().runCommand("gamemode creative @p");
			sp.getServer().runCommand("time set noon");
			sp.getServer().runCommand("weather clear");
			sp.getServer().runCommand("difficulty peaceful");
			sp.getServer().runCommand("item replace entity @p weapon.mainhand with superpistoni:mattone_segreto 16");

			BlockPos feet = sp.getServer().computeOnServer(server -> server.getPlayerList().getPlayers().getFirst().blockPosition());
			BlockPos o = feet.offset(0, 0, 6);
			sp.getServer().runOnServer(server -> costruisci(server.overworld(), o));
			context.waitTicks(10);

			Vec3 porta = Vec3.atBottomCenterOf(o).add(0, 1.0, 0);
			// 1) il muro: la porta segreta in mezzo non si distingue, se non per qualche scintillina
			shot(context, sp, porta.add(1.2, 1.0, -5.0), porta, "mattone_a_muro");
			// 2) da vicino, per vedere le scintille
			shot(context, sp, porta.add(0.4, 0.3, -1.9), porta.add(0, 0, -0.5), "mattone_b_vicino");

			// 3) a piedi (niente volo) verso la porta segreta, con il tasto "avanti"
			sp.getServer().runCommand("gamemode survival @p");
			sp.getServer().runCommand(String.format(Locale.ROOT, "tp @p %.2f %d %.2f 0 10", o.getX() + 0.5, o.getY(), o.getZ() - 2.5));
			context.waitTicks(15);
			// (se il server non fosse d'accordo, rimanderebbe indietro il giocatore davanti al muro a ogni passo)
			context.getInput().holdKeyFor(options -> options.keyUp, 26);
			context.waitTicks(10);
			double z = sp.getServer().computeOnServer(server -> server.getPlayerList().getPlayers().getFirst().getZ());
			SuperPistoni.LOGGER.info("[TEST MATTONE] dopo la porta segreta il giocatore e' a z={} (il muro e' a z={})", z, o.getZ());
			if (z < o.getZ() + 1.5) {
				throw new AssertionError("Il giocatore non e' passato attraverso la porta segreta (z=" + z + ", muro a z=" + o.getZ() + ")");
			}
			// voltandosi indietro: dall'altra parte il muro e' ancora li', intero
			sp.getServer().runCommand(String.format(Locale.ROOT, "tp @p %.2f %d %.2f 180 5", o.getX() + 0.5, o.getY(), o.getZ() + 3.0));
			context.waitTicks(10);
			sp.getConnection().waitForChunksRender();
			context.takeScreenshot("mattone_c_dall_altra_parte");

			// 4) botola segreta: ci si sta in piedi sopra...
			BlockPos botola = o.offset(2, -1, 3);
			sp.getServer().runCommand(String.format(Locale.ROOT, "tp @p %.2f %d %.2f 0 0", botola.getX() + 0.5, o.getY(), botola.getZ() + 0.5));
			context.waitTicks(20);
			double sopra = sp.getServer().computeOnServer(server -> server.getPlayerList().getPlayers().getFirst().getY());
			if (Math.abs(sopra - o.getY()) > 0.01) {
				throw new AssertionError("Sopra la botola segreta il giocatore doveva restare in piedi (y=" + sopra + ", pavimento a y=" + o.getY() + ")");
			}
			// ...e accovacciandosi si scende giu'
			context.getInput().holdKeyFor(options -> options.keyShift, 20);
			context.waitTicks(5);
			double sotto = sp.getServer().computeOnServer(server -> server.getPlayerList().getPlayers().getFirst().getY());
			SuperPistoni.LOGGER.info("[TEST MATTONE] botola: in piedi a y={}, dopo essersi accovacciato y={}", sopra, sotto);
			if (sotto > o.getY() - 1.5) {
				throw new AssertionError("Accovacciandosi il giocatore doveva scendere attraverso la botola segreta (y=" + sotto + ")");
			}
			float vita = sp.getServer().computeOnServer(server -> server.getPlayerList().getPlayers().getFirst().getHealth());
			if (vita < 20.0F) {
				throw new AssertionError("Il giocatore si e' fatto male passando nei mattoni segreti (vita=" + vita + ")");
			}
		}
	}

	/** Prato con un muro di mattoni (est-ovest) e in mezzo una porta segreta alta due; dietro, una botola segreta su una buca. */
	private static void costruisci(ServerLevel level, BlockPos o) {
		BlockState aria = Blocks.AIR.defaultBlockState();
		for (int x = -5; x <= 5; x++) {
			for (int z = -5; z <= 6; z++) {
				level.setBlockAndUpdate(o.offset(x, -2, z), Blocks.DIRT.defaultBlockState());
				level.setBlockAndUpdate(o.offset(x, -1, z), Blocks.GRASS_BLOCK.defaultBlockState());
				for (int y = 0; y <= 5; y++) {
					level.setBlockAndUpdate(o.offset(x, y, z), aria);
				}
			}
		}
		for (int x = -3; x <= 3; x++) {
			for (int y = 0; y <= 3; y++) {
				level.setBlockAndUpdate(o.offset(x, y, 0), Blocks.BRICKS.defaultBlockState());
			}
		}
		level.setBlockAndUpdate(o, ModMattoneSegreto.MATTONE_SEGRETO.defaultBlockState());
		level.setBlockAndUpdate(o.above(), ModMattoneSegreto.MATTONE_SEGRETO.defaultBlockState());

		BlockPos botola = o.offset(2, -1, 3);
		level.setBlockAndUpdate(botola.below(), aria);
		level.setBlockAndUpdate(botola.below(2), Blocks.STONE.defaultBlockState());
		level.setBlockAndUpdate(botola, ModMattoneSegreto.MATTONE_SEGRETO.defaultBlockState());
	}

	/** Telecamera in {@code eye} (in volo) puntata verso {@code target}. */
	private static void shot(ClientGameTestContext context, TestSingleplayerContext sp, Vec3 eye, Vec3 target, String name) {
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
		context.waitTicks(25);
		sp.getConnection().waitForChunksRender();
		context.takeScreenshot(name);
	}
}
