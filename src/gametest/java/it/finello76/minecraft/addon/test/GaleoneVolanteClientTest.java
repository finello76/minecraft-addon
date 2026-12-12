package it.finello76.minecraft.addon.test;

import it.finello76.minecraft.addon.SuperPistoni;
import it.finello76.minecraft.addon.nave.ModNave;
import it.finello76.minecraft.addon.nave.Nave;
import it.finello76.minecraft.addon.nave.Varo;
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
import net.minecraft.world.phys.Vec3;

/**
 * Test "visivo" del galeone volante: lo stesso galeone del test delle navi, ma costruito in cielo, con la chiglia di cubi
 * volanti neri. Si sale al timone, si vola in su guardando in alto, si scende guardando in basso, si resta sospesi e si
 * ormeggia in aria. Le foto vanno in anteprime/galeone_volante_*.png.
 */
public class GaleoneVolanteClientTest implements FabricClientGameTest {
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
			// il galeone e' 8 blocchi sopra il prato, guarda a sud (+z)
			BlockPos o = feet.offset(0, 8, 26);
			sp.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				for (BlockPos pos : BlockPos.betweenClosed(feet.offset(-20, 0, 0), feet.offset(20, 40, 60))) {
					if (!level.getBlockState(pos).isAir()) {
						level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
					}
				}
				NaveClientTest.galeone(level, o);
				// la chiglia nera diventa di cubi volanti neri: identici, ma ora il galeone vola
				Block neroGalleggiante = ModNave.SCAFO.get(12);
				Block neroVolante = ModNave.VOLANTI.get(4);
				for (BlockPos pos : BlockPos.betweenClosed(o.offset(-5, 0, -12), o.offset(5, 0, 12))) {
					if (level.getBlockState(pos).is(neroGalleggiante)) {
						level.setBlock(pos, neroVolante.defaultBlockState(), Block.UPDATE_CLIENTS);
					}
				}
			});
			context.waitTicks(20);
			context.runOnClient(client -> {
				client.options.setCameraType(CameraType.FIRST_PERSON);
				if (!client.gui.hud.isHidden()) {
					client.gui.hud.toggle();
				}
			});

			Vec3 c = Vec3.atBottomCenterOf(o);
			NaveClientTest.shot(context, sp, c.add(-16, 2, 18), c.add(0, 4, 0), "galeone_volante_a_in_cielo");

			// al timone (il timone e' a z=-4, il capitano dietro, a nord)
			sp.getServer().runOnServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				player.getAbilities().flying = false;
				player.onUpdateAbilities();
				player.snapTo(c.x, c.y + 3, c.z - 5, 0.0F, 10.0F);
				Varo.salpa(server.overworld(), o.offset(0, 3, -4), player);
			});
			context.waitTicks(10);
			boolean vola = sp.getServer().computeOnServer(server -> server.getPlayerList().getPlayers().getFirst().getVehicle() instanceof Nave n && n.volante());
			if (!vola) {
				throw new AssertionError("Il giocatore doveva essere al timone di un galeone volante");
			}

			// guardando in su con W il galeone sale
			context.runOnClient(client -> client.player.setXRot(-35.0F));
			context.getInput().holdKey(options -> options.keyUp);
			context.waitTicks(70);
			double y1 = altezza(sp);
			SuperPistoni.LOGGER.info("[TEST GALEONE VOLANTE] salito da {} a {}", c.y, y1);
			if (y1 < c.y + 4.0) {
				throw new AssertionError("Guardando in su il galeone doveva salire, invece e' a y=" + y1 + " (partito da " + c.y + ")");
			}
			context.runOnClient(client -> {
				client.options.setCameraType(CameraType.THIRD_PERSON_BACK);
				client.player.setXRot(20.0F);
			});
			context.waitTicks(4);
			NaveClientTest.foto(context, "galeone_volante_b_vola");

			// guardando in giu' scende
			context.runOnClient(client -> client.player.setXRot(40.0F));
			context.waitTicks(25);
			context.getInput().releaseKey(options -> options.keyUp);
			context.runOnClient(client -> client.player.setXRot(0.0F)); // dritto davanti: smette di scendere
			context.waitTicks(30);
			double y2 = altezza(sp);
			SuperPistoni.LOGGER.info("[TEST GALEONE VOLANTE] sceso a {}", y2);
			if (y2 > y1 - 2.0) {
				throw new AssertionError("Guardando in giu' il galeone doveva scendere: da " + y1 + " a " + y2);
			}
			// fermo, senza W: resta sospeso in aria
			context.waitTicks(40);
			double y3 = altezza(sp);
			if (Math.abs(y3 - y2) > 0.01) {
				throw new AssertionError("Fermo il galeone doveva restare sospeso: da " + y2 + " a " + y3);
			}
			context.getInput().pressKey(options -> options.keyJump); // BUM, anche in cielo
			context.waitTicks(3);
			NaveClientTest.foto(context, "galeone_volante_c_cannoni_in_cielo");

			// si scende: il galeone ormeggia in aria, dov'e'
			Vec3 dove = sp.getServer().computeOnServer(server -> server.getPlayerList().getPlayers().getFirst().getVehicle().position());
			context.getInput().holdKeyFor(options -> options.keyShift, 5);
			context.waitTicks(10);
			context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));
			int navi = sp.getServer().computeOnServer(server -> server.overworld().getEntities(ModNave.NAVE, e -> true).size());
			if (navi != 0) {
				throw new AssertionError("Scendendo il galeone doveva ormeggiarsi, galeoni in viaggio: " + navi);
			}
			int volanti = sp.getServer().computeOnServer(server -> {
				int n = 0;
				for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(dove).offset(-14, -2, -14), BlockPos.containing(dove).offset(14, 2, 14))) {
					if (ModNave.eVolante(server.overworld().getBlockState(pos))) {
						n++;
					}
				}
				return n;
			});
			if (volanti < 20) {
				throw new AssertionError("La chiglia di cubi volanti doveva restare in aria dove si e' ormeggiato il galeone: " + volanti);
			}
			NaveClientTest.shot(context, sp, dove.add(-18, 3, 14), dove.add(0, 4, 0), "galeone_volante_d_ormeggiato_in_cielo");
		}
	}

	private static double altezza(final TestSingleplayerContext sp) {
		return sp.getServer().computeOnServer(server -> server.getPlayerList().getPlayers().getFirst().getVehicle().getY());
	}
}
