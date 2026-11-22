package it.finello76.minecraft.addon.nuvole.test;

import it.finello76.minecraft.addon.nuvole.Nuvole;
import java.util.Locale;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.Vec3;

/**
 * Test "visivo": prima un vero clic destro nel vuoto (la nuvola deve comparire davanti), poi costruisce un'isola di nuvole
 * in cielo con un tempio greco e un castello, e scatta screenshot in build/run/clientGameTest/screenshots.
 */
public class NuvoleClientTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext sp = context.worldBuilder().create()) {
			sp.getConnection().waitForChunksRender();
			BlockPos feet = sp.getServer().computeOnServer(server -> server.getPlayerList().getPlayers().getFirst().blockPosition());
			sp.getServer().runCommand("gamemode creative @p");
			sp.getServer().runCommand("time set noon");
			sp.getServer().runCommand("weather clear");
			sp.getServer().runCommand("gamerule advance_time false");

			// ---- clic destro vero nel cielo: la nuvola compare 3 blocchi davanti agli occhi
			Vec3 occhi = Vec3.atBottomCenterOf(feet).add(0, 30 + 1.62, 0);
			sp.getServer().runOnServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				player.getInventory().setItem(0, new ItemStack(Nuvole.NUVOLA, 16));
				player.getInventory().setSelectedSlot(0);
			});
			guarda(context, sp, occhi, occhi.add(0, 0, 10)); // verso sud, dritto
			context.getInput().pressKey(options -> options.keyUse);
			context.waitTicks(10);
			BlockPos attesa = BlockPos.containing(occhi.add(0, 0, 3));
			boolean c = sp.getServer().computeOnServer(server -> server.overworld().getBlockState(attesa).is(Nuvole.NUVOLA));
			if (!c) {
				throw new AssertionError("Il clic destro nel vuoto non ha fatto comparire la nuvola in " + attesa);
			}
			context.takeScreenshot("nuvole_a_clic_nel_vuoto");
			// e una seconda piu' in alto: guardando in su
			guarda(context, sp, occhi, occhi.add(0, 6, 10));
			context.getInput().pressKey(options -> options.keyUse);
			context.waitTicks(10);
			context.takeScreenshot("nuvole_b_due_nuvole_sospese");

			// ---- l'isola di nuvole con il tempio e il castello
			BlockPos centro = feet.offset(0, 42, 30);
			sp.getServer().runOnServer(server -> costruisci(server.overworld(), centro));

			Vec3 o = Vec3.atCenterOf(centro);
			shot(context, sp, o.add(-14, 12, -30), o.add(0, 2, 0), "c_isola");
			shot(context, sp, o.add(-7, 4, -14), o.add(-7, 5, 0), "d_tempio");
			shot(context, sp, o.add(-3.5, 3.2, -5.5), o.add(-7, 4, -1), "e_colonne");
			shot(context, sp, o.add(9, 5, -16), o.add(9, 3, 0), "f_castello");
			shot(context, sp, o.add(-4, -14, -26), o.add(0, 0, 0), "g_da_sotto");
		}
	}

	private static void costruisci(ServerLevel level, BlockPos centro) {
		BlockState nuvola = Nuvole.NUVOLA.defaultBlockState();
		// isola: un'ellisse 41x23, con due strati sotto sempre piu' piccoli
		for (int x = -20; x <= 20; x++) {
			for (int z = -11; z <= 11; z++) {
				double d = (x / 20.0) * (x / 20.0) + (z / 11.5) * (z / 11.5);
				if (d <= 1) {
					level.setBlockAndUpdate(centro.offset(x, 0, z), nuvola);
				}
				if (d <= 0.6) {
					level.setBlockAndUpdate(centro.offset(x, -1, z), nuvola);
				}
				if (d <= 0.25) {
					level.setBlockAndUpdate(centro.offset(x, -2, z), nuvola);
				}
			}
		}
		tempio(level, centro.offset(-7, 1, 0));
		castello(level, centro.offset(9, 1, 0));
	}

	/** Tempio 9x7 con 14 colonne, trabeazione e tetto a capanna di quarzo. */
	private static void tempio(ServerLevel level, BlockPos b) {
		for (int x = -4; x <= 4; x++) {
			for (int z = -3; z <= 3; z++) {
				level.setBlockAndUpdate(b.offset(x, 0, z), Nuvole.BLOCCO_DI_MARMO.defaultBlockState());
				boolean bordo = Math.abs(x) == 4 || Math.abs(z) == 3;
				if (bordo && (x + 4) % 2 == 0 && (z + 3) % 2 == 0) {
					BlockPos p = b.offset(x, 1, z);
					level.setBlockAndUpdate(p, Nuvole.COLONNA_BASE.defaultBlockState());
					level.setBlockAndUpdate(p.above(), Nuvole.COLONNA_FUSTO.defaultBlockState());
					level.setBlockAndUpdate(p.above(2), Nuvole.COLONNA_FUSTO.defaultBlockState());
					level.setBlockAndUpdate(p.above(3), Nuvole.COLONNA_CAPITELLO.defaultBlockState());
				}
				level.setBlockAndUpdate(b.offset(x, 5, z), Nuvole.TRABEAZIONE.defaultBlockState());
			}
			// gradini di nuvola davanti
			level.setBlockAndUpdate(b.offset(x, 0, -4), Nuvole.SCALINI_DI_NUVOLA.defaultBlockState().setValue(StairBlock.FACING, Direction.SOUTH));
			// tetto: scalini di quarzo che salgono verso il colmo (lungo x)
			for (int r = 0; r < 3; r++) {
				level.setBlockAndUpdate(b.offset(x, 6 + r, -3 + r), Blocks.QUARTZ_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.SOUTH));
				level.setBlockAndUpdate(b.offset(x, 6 + r, 3 - r), Blocks.QUARTZ_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH));
				for (int z = -2 + r; z <= 2 - r; z++) {
					level.setBlockAndUpdate(b.offset(x, 6 + r, z), Blocks.QUARTZ_BLOCK.defaultBlockState());
				}
			}
			level.setBlockAndUpdate(b.offset(x, 9, 0), Blocks.QUARTZ_SLAB.defaultBlockState());
		}
	}

	/** Castello di nuvole 9x9 con le merlature, 4 torri e la porta verso nord. */
	private static void castello(ServerLevel level, BlockPos b) {
		Block n = Nuvole.NUVOLA;
		for (int x = -4; x <= 4; x++) {
			for (int z = -4; z <= 4; z++) {
				boolean muro = Math.abs(x) == 4 || Math.abs(z) == 4;
				boolean torre = Math.abs(x) >= 3 && Math.abs(z) >= 3;
				int alto = torre ? 7 : muro ? 4 : 0;
				for (int y = 0; y < alto; y++) {
					boolean porta = z == -4 && Math.abs(x) <= 1 && y < 3;
					if (!porta) {
						level.setBlockAndUpdate(b.offset(x, y, z), n.defaultBlockState());
					}
				}
				// merli: uno si', uno no
				if ((muro || torre) && (x + z) % 2 == 0) {
					level.setBlockAndUpdate(b.offset(x, alto, z), Nuvole.LASTRA_DI_NUVOLA.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM));
				}
			}
		}
	}

	private static void guarda(ClientGameTestContext context, TestSingleplayerContext sp, Vec3 eye, Vec3 target) {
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
	}

	/** Mette la telecamera in {@code eye} (in volo) puntata verso {@code target} e scatta. */
	private static void shot(ClientGameTestContext context, TestSingleplayerContext sp, Vec3 eye, Vec3 target, String name) {
		guarda(context, sp, eye, target);
		context.takeScreenshot("nuvole_" + name);
	}
}
