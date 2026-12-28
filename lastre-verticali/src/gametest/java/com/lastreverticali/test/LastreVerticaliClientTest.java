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

			// albero nascosto: il tronco cavo con l'entrata alta 2 e una buca sotto; accanto un camino di mattoni
			BlockPos albero = feet.offset(-3, 0, -10);
			sp.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				for (int t = 0; t < 2; t++) {
					BlockPos base = albero.offset(t * 6, 0, 0);
					for (int y = 0; y < 6; y++) {
						level.setBlockAndUpdate(base.above(y), LastreVerticali.CUBI_CAVI.get(t * 2 + (y < 2 ? 1 : 0)).defaultBlockState()
							.trySetValue(com.lastreverticali.CuboCavoApertoBlock.FACING, Direction.SOUTH));
					}
					level.setBlockAndUpdate(base.offset(-2, 0, 0), LastreVerticali.CUBI_CAVI.get(t * 2).defaultBlockState());
				}
				for (BlockPos p : BlockPos.betweenClosed(albero.offset(-2, 4, -2), albero.offset(2, 6, 2))) {
					if (level.getBlockState(p).isAir()) {
						level.setBlockAndUpdate(p, Blocks.OAK_LEAVES.defaultBlockState());
					}
				}
				level.setBlockAndUpdate(albero.below(), Blocks.AIR.defaultBlockState());
				level.setBlockAndUpdate(albero.below(2), Blocks.AIR.defaultBlockState());
				level.setBlockAndUpdate(albero.offset(2, 0, 0), Blocks.OAK_LOG.defaultBlockState());
				for (int i = 0; i < 4; i++) {
					server.getPlayerList().getPlayers().getFirst().getInventory().setItem(i, new net.minecraft.world.item.ItemStack(LastreVerticali.CUBI_CAVI.get(i)));
				}
			});
			Vec3 centroAlbero = Vec3.atCenterOf(albero.offset(3, 2, 0));
			shot(context, sp, centroAlbero.add(0, 0.5, 9), centroAlbero, "e_albero_nascosto");
			shot(context, sp, Vec3.atCenterOf(albero.offset(6, 0, 0)).add(-3.5, 2.5, 3), Vec3.atCenterOf(albero.offset(5, 0, 0)), "f_cubi_cavi_vicino");

			// la lana: torre bianca e torre rossa con l'entrata, e accanto un cubo chiuso
			BlockPos lana = feet.offset(12, 0, -10);
			sp.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				for (int t = 0; t < 2; t++) {
					BlockPos base = lana.offset(t * 3, 0, 0);
					for (int y = 0; y < 4; y++) {
						level.setBlockAndUpdate(base.above(y), LastreVerticali.CUBI_CAVI.get(4 + t * 2 + (y < 2 ? 1 : 0)).defaultBlockState()
							.trySetValue(com.lastreverticali.CuboCavoApertoBlock.FACING, Direction.SOUTH));
					}
					level.setBlockAndUpdate(base.offset(0, 0, 2).east(), LastreVerticali.CUBI_CAVI.get(4 + t * 2).defaultBlockState());
				}
			});
			shot(context, sp, Vec3.atCenterOf(lana).add(2, 3, 7), Vec3.atCenterOf(lana).add(2, 1, 0), "j_cubi_cavi_lana");

			// con i tasti veri: attacca la porta al buco, contro la porta chiusa si ferma, poi la apre
			sp.getServer().runCommand("gamemode survival @p");
			sp.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst().getInventory().setItem(0, new net.minecraft.world.item.ItemStack(Blocks.OAK_DOOR)));
			sp.getServer().runCommand(String.format(Locale.ROOT, "tp @p %.2f %d %.2f 180 0", albero.getX() + 0.5, albero.getY(), albero.getZ() + 3.5));
			context.waitTicks(10);
			context.getInput().pressKey(options -> options.keyUse);
			context.waitTicks(10);
			context.takeScreenshot("lastreverticali_h_porta_chiusa");
			context.getInput().holdKeyFor(options -> options.keyUp, 25);
			context.waitTicks(5);
			double zPorta = sp.getServer().computeOnServer(server -> server.getPlayerList().getPlayers().getFirst().getZ());
			if (zPorta < albero.getZ() + 1.29) {
				throw new AssertionError("La porta chiusa non ha fermato il giocatore: z=" + zPorta);
			}
			context.getInput().pressKey(options -> options.keyUse);
			context.waitTicks(10);
			boolean aperta = sp.getServer().computeOnServer(server -> server.overworld().getBlockState(albero).getValue(com.lastreverticali.CuboCavoApertoBlock.OPEN));
			if (!aperta) {
				throw new AssertionError("La porta non si e' attaccata o non si e' aperta");
			}
			shot(context, sp, Vec3.atCenterOf(albero).add(1.8, 1.5, 3.5), Vec3.atCenterOf(albero.above()), "i_porta_aperta");

			// un giocatore vero ci entra camminando, anche storto: nel tronco (con la porta aperta) cade nella buca, nel camino resta dentro
			sp.getServer().runOnServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				player.getAbilities().flying = false;
				player.onUpdateAbilities();
			});
			for (int t = 1; t >= 0; t--) {
				BlockPos entrata = albero.offset(t * 6, 0, 0);
				BlockPos arrivo = t == 0 ? entrata.below(2) : entrata;
				for (double[] prova : new double[][] { { -0.15, 180 }, { 0.15, 180 }, { 0.6, 165 }, { -0.6, 195 }, { 0, 180 } }) {
					sp.getServer().runCommand(String.format(Locale.ROOT, "tp @p %.2f %d %.2f %.0f 0", entrata.getX() + 0.5 + prova[0], entrata.getY(), entrata.getZ() + 2.8, prova[1]));
					context.waitTicks(5);
					context.getInput().holdKeyFor(options -> options.keyUp, 20);
					context.waitTicks(15);
					Vec3 dove = sp.getServer().computeOnServer(server -> server.getPlayerList().getPlayers().getFirst().position());
					LastreVerticali.LOGGER.info("[TEST CAVO] spostato {} girato {}: giocatore a {}, arrivo {}", prova[0], prova[1], dove, arrivo);
					if (!BlockPos.containing(dove).equals(arrivo)) {
						throw new AssertionError("Il giocatore non e' entrato: e' a " + dove + ", doveva essere in " + arrivo + " (prova " + prova[0] + ", " + prova[1] + ")");
					}
				}
			}
			context.takeScreenshot("lastreverticali_g_dentro");
			sp.getServer().runCommand("gamemode creative @p");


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
