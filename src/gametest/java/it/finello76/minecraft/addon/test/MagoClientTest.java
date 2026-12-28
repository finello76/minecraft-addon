package it.finello76.minecraft.addon.test;

import it.finello76.minecraft.addon.SuperPistoni;
import it.finello76.minecraft.addon.mago.ModMago;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/**
 * Il mago dal vero: il vestito visto da tutte le parti, poi una passeggiata (con il tasto avanti) in un prato con un albero,
 * una casetta e una collina. Alla fine ogni cubo deve essere tornato dov'era. Foto in anteprime/mago_*.png.
 */
public class MagoClientTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		context.runOnClient(client -> {
			client.options.languageCode = "it_it";
			client.getLanguageManager().setSelected("it_it");
		});
		CompletableFuture<Void> reload = context.computeOnClient(Minecraft::reloadResourcePacks);
		context.waitFor(client -> reload.isDone(), 1200);

		try (TestSingleplayerContext sp = context.worldBuilder().create()) {
			sp.getConnection().waitForChunksRender();
			for (String comando : new String[] { "gamemode creative @p", "time set noon", "weather clear", "gamerule advance_time false", "difficulty peaceful",
				"item replace entity @p armor.head with superpistoni:cappello_mago", "item replace entity @p armor.chest with superpistoni:vestito_mago" }) {
				sp.getServer().runCommand(comando);
			}
			BlockPos o = sp.getServer().computeOnServer(server -> server.getPlayerList().getPlayers().getFirst().blockPosition());
			sp.getServer().runOnServer(server -> costruisci(server.overworld(), o));
			sp.getServer().runCommand("gamemode survival @p");
			context.waitTicks(10);

			// 1) l'abito, senza bastone: davanti, dietro, guardando in basso e camminando
			context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
			sp.getServer().runCommand("attribute @p minecraft:camera_distance base set 3.4");
			context.runOnClient(client -> client.gui.hud.toggle());
			gira(context, sp, o, 0.0F, 8.0F, "mago_a_davanti");
			gira(context, sp, o, 0.0F, 55.0F, "mago_b_guarda_in_basso");
			context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_BACK));
			gira(context, sp, o, 0.0F, 8.0F, "mago_c_dietro");
			context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
			sp.getServer().runCommand(String.format(Locale.ROOT, "tp @p %d %d %d 180 12", o.getX(), o.getY(), o.getZ() + 3));
			context.waitTicks(10);
			context.getInput().holdKey(options -> options.keyUp);
			context.waitTicks(9);
			scatta(context, "mago_d_cammina");
			context.getInput().releaseKey(options -> options.keyUp);

			Map<BlockPos, BlockState> prima = foto(sp, o);

			// accovacciato e a cavallo
			context.getInput().holdKey(options -> options.keyShift);
			gira(context, sp, o, 40.0F, 8.0F, "mago_d2_accovacciato");
			context.getInput().releaseKey(options -> options.keyShift);
			context.waitTicks(10);
			sp.getServer().runCommand(String.format(Locale.ROOT, "summon horse %d %d %d {Tame:1b,NoAI:1b,Tags:[\"mago\"],equipment:{saddle:{id:\"minecraft:saddle\",count:1}}}", o.getX(), o.getY(), o.getZ()));
			sp.getServer().runCommand("ride @p mount @e[tag=mago,limit=1]");
			context.waitTicks(20);
			scatta(context, "mago_d3_a_cavallo");
			sp.getServer().runCommand("ride @p dismount");
			sp.getServer().runCommand("kill @e[tag=mago]");
			sp.getServer().runCommand("kill @e[type=item]");
			context.waitTicks(25);
			sp.getServer().runCommand("kill @e[type=item]");
			sp.getServer().runCommand("clear @p minecraft:leather");
			sp.getServer().runCommand("clear @p minecraft:saddle");

			// 2) il bastone in mano, fermo in mezzo al prato: la cupola vista da fuori e da dentro
			sp.getServer().runCommand("item replace entity @p weapon.mainhand with superpistoni:bastone_magico");
			sp.getServer().runCommand("item replace entity @p hotbar.1 with superpistoni:cappello_mago");
			sp.getServer().runCommand("item replace entity @p hotbar.2 with superpistoni:vestito_mago");
			gira(context, sp, o, 0.0F, 10.0F, "mago_e_bastone");
			sp.getServer().runCommand("attribute @p minecraft:camera_distance base set 10");
			gira(context, sp, o, 180.0F, 20.0F, "mago_f_cupola");
			context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));
			context.runOnClient(client -> client.gui.hud.toggle());
			gira(context, sp, o, 0.0F, 5.0F, "mago_g_prima_persona");

			// 3) a piedi verso la casetta, l'albero e la collina
			context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_BACK));
			sp.getServer().runCommand(String.format(Locale.ROOT, "tp @p %.1f %d %.1f 0 22", o.getX() + 0.5, o.getY(), o.getZ() + 0.5));
			context.waitTicks(10);
			context.getInput().holdKey(options -> options.keyUp);
			for (int i = 0; i < 5; i++) {
				context.waitTicks(20);
				scatta(context, "mago_h_passeggiata_" + (i + 1));
				int fps = context.computeOnClient(Minecraft::getFps);
				float mspt = sp.getServer().computeOnServer(server -> server.getAverageTickTimeNanos() / 1.0E6F);
				SuperPistoni.LOGGER.info("[TEST MAGO] passeggiata {}: {} fps, tick del server {} ms", i + 1, fps, mspt);
			}
			context.getInput().releaseKey(options -> options.keyUp);
			context.waitTicks(10);
			double[] dove = sp.getServer().computeOnServer(server -> {
				ServerPlayer p = server.getPlayerList().getPlayers().getFirst();
				return new double[] { p.getY() - o.getY(), p.getZ() - o.getZ(), p.getHealth() };
			});
			SuperPistoni.LOGGER.info("[TEST MAGO] dopo la passeggiata: y{} z+{} vita={}", dove[0], dove[1], dove[2]);
			context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));
			context.waitTicks(5);
			scatta(context, "mago_i_dentro_la_collina");
			if (dove[1] < 19.0 || Math.abs(dove[0]) > 0.01 || dove[2] < 20.0) {
				throw new AssertionError("Il mago doveva attraversare tutto camminando in piano, senza farsi male: y=" + dove[0] + " z=" + dove[1] + " vita=" + dove[2]);
			}

			// 4) si torna indietro e si mette via il bastone: tutto com'era
			sp.getServer().runCommand(String.format(Locale.ROOT, "tp @p %.1f %d %.1f 0 15", o.getX() + 0.5, o.getY(), o.getZ() - 6.5));
			sp.getServer().runCommand("item replace entity @p weapon.mainhand with air");
			context.waitTicks(30);
			scatta(context, "mago_l_tutto_a_posto");
			int raccolti = sp.getServer().computeOnServer(server -> server.getPlayerList().getPlayers().getFirst().getInventory().getNonEquipmentItems().stream().mapToInt(net.minecraft.world.item.ItemStack::getCount).sum());
			if (raccolti != 2) {
				throw new AssertionError("Dai cubi sollevati non doveva cadere niente, ma il mago ha raccolto qualcosa: " + raccolti);
			}
			Map<BlockPos, BlockState> dopo = foto(sp, o);
			prima.forEach((pos, stato) -> {
				// (l'erba al buio e' normale che cambi in terra e viceversa)
				boolean erba = (stato.is(Blocks.GRASS_BLOCK) || stato.is(Blocks.DIRT)) && (dopo.get(pos).is(Blocks.GRASS_BLOCK) || dopo.get(pos).is(Blocks.DIRT));
				if (dopo.get(pos) != stato && !erba) {
					throw new AssertionError("A " + pos.subtract(o).toShortString() + " c'era " + stato + " e adesso c'e' " + dopo.get(pos));
				}
			});
		}
	}

	/** Prato fiorito; davanti (verso sud) una casetta con la porta di lato e una torcia, un albero e una collina. */
	private static void costruisci(final ServerLevel level, final BlockPos o) {
		metti(level, o, -12, -3, -8, 12, -2, 30, Blocks.DIRT);
		metti(level, o, -12, -1, -8, 12, -1, 30, Blocks.GRASS_BLOCK);
		metti(level, o, -12, 0, -8, 12, 9, 30, Blocks.AIR);
		for (int x = -11; x <= 11; x++) {
			for (int z = -7; z <= 14; z++) {
				int n = Math.floorMod(x * 31 + z * 17, 11);
				if (n < 3) {
					level.setBlock(o.offset(x, 0, z), (n == 0 ? Blocks.POPPY : n == 1 ? Blocks.DANDELION : Blocks.SHORT_GRASS).defaultBlockState(), 2);
				}
			}
		}
		// la casetta: pareti di assi, angoli di tronco, tetto di lastre
		metti(level, o, -2, 0, 6, 3, 3, 10, Blocks.OAK_PLANKS);
		metti(level, o, -1, 0, 7, 2, 3, 9, Blocks.AIR);
		metti(level, o, -2, 4, 6, 3, 4, 10, Blocks.COBBLESTONE);
		metti(level, o, -2, 1, 8, -2, 2, 8, Blocks.GLASS);
		BlockState porta = Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.FACING, net.minecraft.core.Direction.WEST);
		level.setBlock(o.offset(3, 0, 8), porta, 2);
		level.setBlock(o.offset(3, 1, 8), porta.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER), 2);
		level.setBlock(o.offset(2, 0, 9), Blocks.CHEST.defaultBlockState(), 2);
		// l'albero
		for (BlockPos pos : BlockPos.betweenClosed(o.offset(-2, 3, 12), o.offset(2, 5, 16))) {
			level.setBlock(pos, Blocks.OAK_LEAVES.defaultBlockState().setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true), 2);
		}
		metti(level, o, 0, 0, 14, 0, 4, 14, Blocks.OAK_LOG);
		// la collina a gradoni
		for (int k = 0; k < 5; k++) {
			metti(level, o, -9 + k, k, 17 + k, 9 - k, k, 30, Blocks.STONE);
			metti(level, o, -9 + k, k, 17 + k, 9 - k, k, 17 + k, Blocks.GRASS_BLOCK);
		}
		metti(level, o, -5, 5, 21, 5, 5, 30, Blocks.GRASS_BLOCK);
	}

	private static void metti(final ServerLevel level, final BlockPos o, final int x1, final int y1, final int z1, final int x2, final int y2, final int z2, final Block block) {
		for (BlockPos pos : BlockPos.betweenClosed(o.offset(x1, y1, z1), o.offset(x2, y2, z2))) {
			level.setBlock(pos, block.defaultBlockState(), 2 | 16);
		}
	}

	private static Map<BlockPos, BlockState> foto(final TestSingleplayerContext sp, final BlockPos o) {
		return sp.getServer().computeOnServer(server -> {
			Map<BlockPos, BlockState> foto = new HashMap<>();
			for (BlockPos pos : BlockPos.betweenClosed(o.offset(-12, -4, -12), o.offset(12, 10, 32))) {
				foto.put(pos.immutable(), server.overworld().getBlockState(pos));
			}
			return foto;
		});
	}

	private static void gira(final ClientGameTestContext context, final TestSingleplayerContext sp, final BlockPos o, final float yaw, final float pitch, final String nome) {
		sp.getServer().runCommand(String.format(Locale.ROOT, "tp @p %.1f %d %.1f %.1f %.1f", o.getX() + 0.5, o.getY(), o.getZ() + 0.5, yaw, pitch));
		context.waitTicks(20);
		sp.getConnection().waitForChunksRender();
		scatta(context, nome);
	}

	private static void scatta(final ClientGameTestContext context, final String nome) {
		java.nio.file.Path foto = context.takeScreenshot(nome);
		try {
			java.nio.file.Path anteprime = java.nio.file.Path.of("").toAbsolutePath().resolve("../../../anteprime").normalize();
			if (java.nio.file.Files.isDirectory(anteprime)) {
				java.nio.file.Files.copy(foto, anteprime.resolve(nome + ".png"), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
			}
		} catch (java.io.IOException e) {
			throw new java.io.UncheckedIOException(e);
		}
	}
}
