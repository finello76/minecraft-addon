package it.finello76.minecraft.addon.test;

import it.finello76.minecraft.addon.SuperPistoni;
import it.finello76.minecraft.addon.auto.Automobile;
import it.finello76.minecraft.addon.auto.ModAuto;
import it.finello76.minecraft.addon.auto.Montaggio;
import it.finello76.minecraft.addon.auto.PezzoAutoBlock;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Test "visivo" delle automobili: costruisce una macchinina rossa, ci sale, guida (W + A per curvare), scende e la
 * ritrova parcheggiata. Le foto finiscono in build/run/clientGameTest/screenshots (prefisso "auto_").
 */
public class AutoClientTest implements FabricClientGameTest {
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
			sp.getServer().runCommand("gamemode creative @p");
			sp.getServer().runCommand("time set noon");
			sp.getServer().runCommand("weather clear");
			sp.getServer().runCommand("gamerule advance_time false");

			BlockPos feet = sp.getServer().computeOnServer(server -> server.getPlayerList().getPlayers().getFirst().blockPosition());
			BlockPos o = feet.offset(0, 0, 6);
			sp.getServer().runOnServer(server -> costruisci(server.overworld(), o));
			context.waitTicks(10);
			context.runOnClient(client -> {
				if (!client.gui.hud.isHidden()) {
					client.gui.hud.toggle();
				}
			});

			// 1) la macchina parcheggiata, di tre quarti
			Vec3 centro = Vec3.atBottomCenterOf(o);
			shot(context, sp, centro.add(-4.0, 3.2, 5.5), centro.add(0, 0.8, 0.5), "auto_a_parcheggiata");
			shot(context, sp, centro.add(3.5, 2.6, -4.0), centro.add(0, 1.0, 0.5), "auto_b_dietro");

			// 2) si sale al volante
			sp.getServer().runOnServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				player.getAbilities().flying = false;
				player.onUpdateAbilities();
				player.snapTo(o.getX() + 0.5, o.getY() + 1, o.getZ() - 0.5, 0.0F, 15.0F);
				Montaggio.sali(server.overworld(), o.offset(0, 1, 1), player);
			});
			context.waitTicks(10);
			boolean seduto = sp.getServer().computeOnServer(server -> server.getPlayerList().getPlayers().getFirst().getVehicle() instanceof Automobile);
			if (!seduto) {
				throw new AssertionError("Il giocatore doveva essere seduto nella macchina");
			}
			context.runOnClient(client -> client.player.setXRot(12.0F));
			context.waitTicks(5);
			context.takeScreenshot("auto_c_al_volante");

			// 3) si guida: W per 30 tick, poi W + A (curva a sinistra)
			context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_BACK));
			context.getInput().holdKey(options -> options.keyUp);
			context.waitTicks(30);
			context.getInput().holdKey(options -> options.keyLeft);
			context.waitTicks(10);
			context.takeScreenshot("auto_d_curva");
			context.waitTicks(10);
			context.getInput().releaseKey(options -> options.keyLeft);
			context.getInput().releaseKey(options -> options.keyUp);
			context.getInput().pressKey(options -> options.keyJump); // clacson
			context.waitTicks(40);
			Vec3 dove = sp.getServer().computeOnServer(server -> server.getPlayerList().getPlayers().getFirst().getVehicle().position());
			SuperPistoni.LOGGER.info("[TEST AUTO] la macchina e' arrivata in {}", dove);
			if (dove.distanceTo(centro) < 6.0) {
				throw new AssertionError("La macchina doveva andare avanti, invece e' in " + dove);
			}

			// 4) si scende: la macchina si parcheggia
			context.getInput().holdKeyFor(options -> options.keyShift, 5);
			context.waitTicks(10);
			context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));
			int auto = sp.getServer().computeOnServer(server -> server.overworld().getEntities(ModAuto.AUTOMOBILE, e -> true).size());
			int volanti = sp.getServer().computeOnServer(server -> conta(server.overworld(), dove, ModAuto.VOLANTE.defaultBlockState()));
			SuperPistoni.LOGGER.info("[TEST AUTO] macchine in viaggio: {}, volanti parcheggiati vicino: {}", auto, volanti);
			if (auto != 0 || volanti != 1) {
				throw new AssertionError("Scendendo la macchina doveva parcheggiarsi (in viaggio: " + auto + ", volanti: " + volanti + ")");
			}
			shot(context, sp, dove.add(-4.5, 4.0, -4.5), dove.add(0, 0.8, 0), "auto_e_parcheggiata_dopo");
		}
	}

	/** Prato di pietra liscia e una macchinina rossa 3x4 che guarda verso sud. */
	private static void costruisci(final ServerLevel level, final BlockPos o) {
		for (int x = -20; x <= 20; x++) {
			for (int z = -12; z <= 40; z++) {
				level.setBlockAndUpdate(o.offset(x, -1, z), (x + z) % 7 == 0 ? Blocks.STONE_BRICKS.defaultBlockState() : Blocks.SMOOTH_STONE.defaultBlockState());
				for (int y = 0; y <= 5; y++) {
					level.setBlockAndUpdate(o.offset(x, y, z), Blocks.AIR.defaultBlockState());
				}
			}
		}
		BlockState ruota = ModAuto.RUOTA.defaultBlockState();
		BlockState rosso = Blocks.CONCRETE.red().defaultBlockState();
		// pianale con le 4 ruote agli angoli
		level.setBlockAndUpdate(o.offset(-1, 0, -1), ruota.setValue(PezzoAutoBlock.FACING, Direction.WEST));
		level.setBlockAndUpdate(o.offset(1, 0, -1), ruota.setValue(PezzoAutoBlock.FACING, Direction.EAST));
		level.setBlockAndUpdate(o.offset(-1, 0, 2), ruota.setValue(PezzoAutoBlock.FACING, Direction.WEST));
		level.setBlockAndUpdate(o.offset(1, 0, 2), ruota.setValue(PezzoAutoBlock.FACING, Direction.EAST));
		for (int z = -1; z <= 2; z++) {
			level.setBlockAndUpdate(o.offset(0, 0, z), rosso);
		}
		for (int z = 0; z <= 1; z++) {
			level.setBlockAndUpdate(o.offset(-1, 0, z), rosso);
			level.setBlockAndUpdate(o.offset(1, 0, z), rosso);
		}
		// cruscotto: pulsante avanti, volante, pulsante indietro
		level.setBlockAndUpdate(o.offset(-1, 1, 1), ModAuto.PULSANTE_AVANTI.defaultBlockState().setValue(PezzoAutoBlock.FACING, Direction.SOUTH));
		level.setBlockAndUpdate(o.offset(0, 1, 1), ModAuto.VOLANTE.defaultBlockState().setValue(PezzoAutoBlock.FACING, Direction.NORTH));
		level.setBlockAndUpdate(o.offset(1, 1, 1), ModAuto.PULSANTE_INDIETRO.defaultBlockState().setValue(PezzoAutoBlock.FACING, Direction.SOUTH));
		// cofano con i fari e il retro
		level.setBlockAndUpdate(o.offset(-1, 1, 2), Blocks.CONCRETE.yellow().defaultBlockState());
		level.setBlockAndUpdate(o.offset(0, 1, 2), rosso);
		level.setBlockAndUpdate(o.offset(1, 1, 2), Blocks.CONCRETE.yellow().defaultBlockState());
		level.setBlockAndUpdate(o.offset(-1, 1, -1), rosso);
		level.setBlockAndUpdate(o.offset(1, 1, -1), rosso);
		level.setBlockAndUpdate(o.offset(0, 1, -1), rosso);
	}

	private static int conta(final ServerLevel level, final Vec3 centro, final BlockState stato) {
		int n = 0;
		BlockPos c = BlockPos.containing(centro);
		for (BlockPos pos : BlockPos.betweenClosed(c.offset(-4, -2, -4), c.offset(4, 3, 4))) {
			if (level.getBlockState(pos).getBlock() == stato.getBlock()) {
				n++;
			}
		}
		return n;
	}

	private static void shot(final ClientGameTestContext context, final TestSingleplayerContext sp, final Vec3 eye, final Vec3 target, final String name) {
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
		context.waitTicks(12);
		sp.getConnection().waitForChunksRender();
		context.takeScreenshot(name);
	}
}
