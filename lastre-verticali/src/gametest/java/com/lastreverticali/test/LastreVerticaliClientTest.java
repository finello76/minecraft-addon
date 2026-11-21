package com.lastreverticali.test;

import com.lastreverticali.LastraVerticaleBlock;
import com.lastreverticali.LastreVerticali;
import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Test "visivo": costruisce un muro rivestito di lastre verticali (tutti i 101 materiali) e una stanzetta con lastre
 * nei 4 versi, poi scatta screenshot in build/run/clientGameTest/screenshots.
 */
public class LastreVerticaliClientTest implements FabricClientGameTest {
	private static final int LARGHEZZA = 17;

	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext sp = context.worldBuilder().create()) {
			sp.getConnection().waitForChunksRender();
			BlockPos feet = sp.getServer().computeOnServer(server -> server.getPlayerList().getPlayers().getFirst().blockPosition());
			sp.getServer().runCommand("gamemode creative @p");
			sp.getServer().runCommand("time set noon");
			sp.getServer().runCommand("weather clear");
			sp.getServer().runCommand("gamerule advance_time false");

			// muro di pietra largo 17 e alto 6; davanti (verso il giocatore) tutte le lastre, appoggiate al muro
			BlockPos angolo = feet.offset(-LARGHEZZA / 2, 0, 10);
			List<Block> lastre = LastreVerticali.TUTTE;
			int altezza = (lastre.size() + LARGHEZZA - 1) / LARGHEZZA;
			sp.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				for (int i = 0; i < LARGHEZZA * altezza; i++) {
					BlockPos muro = angolo.offset(i % LARGHEZZA, i / LARGHEZZA, 0);
					level.setBlockAndUpdate(muro, Blocks.STONE_BRICKS.defaultBlockState());
					if (i < lastre.size()) {
						level.setBlockAndUpdate(muro.north(), lastre.get(i).defaultBlockState().setValue(LastraVerticaleBlock.FACING, Direction.SOUTH));
					}
				}
			});
			Vec3 centro = Vec3.atCenterOf(angolo.offset(LARGHEZZA / 2, altezza / 2, 0));
			shot(context, sp, centro.add(0, 1, -13), centro, "a_muro");
			shot(context, sp, centro.add(-10, 3, -6), centro.add(-2, 0, 0), "b_muro_di_lato");

			// stanzetta 3x3: pareti di lastre nei 4 versi (quercia, ciliegio, calcestruzzo blu, lana gialla), un angolo doppio
			BlockPos stanza = feet.offset(-12, 0, 2);
			sp.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				Block[] pareti = { lastra("oak"), lastra("cherry"), lastra("blue_concrete"), lastra("yellow_wool") };
				for (int y = 0; y < 3; y++) {
					for (int k = 0; k < 3; k++) {
						level.setBlockAndUpdate(stanza.offset(k, y, 0), pareti[0].defaultBlockState().setValue(LastraVerticaleBlock.FACING, Direction.NORTH));
						level.setBlockAndUpdate(stanza.offset(2, y, k), pareti[1].defaultBlockState().setValue(LastraVerticaleBlock.FACING, Direction.EAST));
						level.setBlockAndUpdate(stanza.offset(k, y, 2), pareti[2].defaultBlockState().setValue(LastraVerticaleBlock.FACING, Direction.SOUTH));
						if (k < 2) {
							level.setBlockAndUpdate(stanza.offset(0, y, k), pareti[3].defaultBlockState().setValue(LastraVerticaleBlock.FACING, Direction.WEST));
						}
					}
					level.setBlockAndUpdate(stanza.offset(0, y, 2), lastra("quartz").defaultBlockState().setValue(LastraVerticaleBlock.DOPPIA, true));
				}
			});
			Vec3 centroStanza = Vec3.atCenterOf(stanza.offset(1, 1, 1));
			shot(context, sp, centroStanza.add(5, 5, -5), centroStanza, "c_stanzetta");
			shot(context, sp, centroStanza.add(-4, 4, 5), centroStanza, "d_stanzetta_retro");
		}
	}

	private static Block lastra(String materiale) {
		return net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(LastreVerticali.id("lastra_verticale_" + materiale));
	}

	/** Mette la telecamera in {@code eye} (in volo) puntata verso {@code target} e scatta. */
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
		context.waitTicks(10);
		sp.getConnection().waitForChunksRender();
		context.takeScreenshot("lastreverticali_" + name);
	}
}
