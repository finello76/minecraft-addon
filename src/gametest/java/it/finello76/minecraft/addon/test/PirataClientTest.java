package it.finello76.minecraft.addon.test;

import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import it.finello76.minecraft.addon.nave.ModNave;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** Test "visivo" del cappello da pirata con la benda: davanti, di lato, da dietro e nella barra. Foto in anteprime/pirata_*.png. */
public class PirataClientTest implements FabricClientGameTest {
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
			sp.getServer().runCommand("item replace entity @p armor.head with superpistoni:cappello_pirata");
			sp.getServer().runOnServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				player.getAbilities().flying = false;
				player.onUpdateAbilities();
			});
			BlockPos feet = sp.getServer().computeOnServer(server -> server.getPlayerList().getPlayers().getFirst().blockPosition());
			context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
			ruota(context, sp, feet, 180.0F, 10.0F, "pirata_a_in_testa");
			context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));

			// il manichino con il cappello, fotografato da vicino girandogli intorno
			Vec3 m = Vec3.atBottomCenterOf(feet.offset(0, 0, 6));
			sp.getServer().runOnServer(server -> {
				ArmorStand stand = new ArmorStand(server.overworld(), m.x, m.y, m.z);
				stand.snapTo(m.x, m.y, m.z, 180.0F, 0.0F);
				stand.setYHeadRot(180.0F);
				stand.setYBodyRot(180.0F);
				stand.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ModNave.CAPPELLO_PIRATA));
				server.overworld().addFreshEntity(stand);
			});
			Vec3 testa = m.add(0, 1.75, 0);
			guarda(context, sp, testa.add(0, 0.2, -1.6), testa, "pirata_b_davanti");
			guarda(context, sp, testa.add(1.2, 0.3, -1.2), testa, "pirata_c_tre_quarti");
			guarda(context, sp, testa.add(1.7, 0.1, 0), testa, "pirata_d_di_lato");
			guarda(context, sp, testa.add(-0.8, 0.5, 1.5), testa, "pirata_e_dietro");

			sp.getServer().runCommand("item replace entity @p armor.head with air");
			sp.getServer().runCommand("item replace entity @p weapon.mainhand with superpistoni:cappello_pirata");
			sp.getServer().runOnServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				player.getAbilities().flying = false;
				player.onUpdateAbilities();
			});
			ruota(context, sp, feet, 0.0F, 30.0F, "pirata_f_in_mano");
		}
	}

	private static void guarda(final ClientGameTestContext context, final TestSingleplayerContext sp, final Vec3 eye, final Vec3 target, final String name) {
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
		scatta(context, name);
	}

	private static void ruota(final ClientGameTestContext context, final TestSingleplayerContext sp, final BlockPos feet, final float yaw, final float pitch,
		final String name) {
		sp.getServer().runCommand(String.format(Locale.ROOT, "tp @p %d %d %d %.1f %.1f", feet.getX(), feet.getY(), feet.getZ(), yaw, pitch));
		context.waitTicks(20);
		sp.getConnection().waitForChunksRender();
		scatta(context, name);
	}

	private static void scatta(final ClientGameTestContext context, final String name) {
		java.nio.file.Path foto = context.takeScreenshot(name);
		try {
			java.nio.file.Path anteprime = java.nio.file.Path.of("").toAbsolutePath().resolve("../../../anteprime").normalize();
			if (java.nio.file.Files.isDirectory(anteprime)) {
				java.nio.file.Files.copy(foto, anteprime.resolve(name + ".png"), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
			}
		} catch (java.io.IOException e) {
			throw new java.io.UncheckedIOException(e);
		}
	}
}
