package it.finello76.minecraft.addon.test;

import it.finello76.minecraft.addon.persona.Aspetto;
import it.finello76.minecraft.addon.persona.ModPersona;
import it.finello76.minecraft.addon.persona.Persona;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Random;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Foto delle persone: una fila di adulti tutti diversi con davanti i bambini, da davanti, da vicino e da dietro.
 * Copiate anche in anteprime/persona_*.png.
 */
public class PersonaClientTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext sp = context.worldBuilder().create()) {
			sp.getConnection().waitForChunksRender();
			sp.getServer().runCommand("gamemode creative @p");
			sp.getServer().runCommand("time set noon");
			sp.getServer().runCommand("weather clear");
			sp.getServer().runCommand("gamerule advance_time false");
			BlockPos feet = sp.getServer().computeOnServer(server -> server.getPlayerList().getPlayers().getFirst().blockPosition());
			BlockPos o = feet.offset(0, 20, 10);
			sp.getServer().runOnServer(server -> fila(server.overworld(), o));
			context.waitTicks(10);
			context.runOnClient(client -> {
				if (!client.gui.hud.isHidden()) {
					client.gui.hud.toggle();
				}
			});
			Vec3 c = Vec3.atBottomCenterOf(o);
			camera(context, sp, c.add(5, 1.9, -7), c.add(5, 1.0, 0));
			foto(context, "persona_a_fila");
			camera(context, sp, c.add(2, 1.7, -2.6), c.add(2, 1.2, 0));
			foto(context, "persona_b_vicino");
			camera(context, sp, c.add(8, 1.7, -2.6), c.add(8, 1.2, 0));
			foto(context, "persona_c_vicino");
			camera(context, sp, c.add(5, 2.2, 6), c.add(5, 1.0, 0));
			foto(context, "persona_d_dietro");
			camera(context, sp, c.add(5, 1.2, -3.2), c.add(5, 0.5, -1.5));
			foto(context, "persona_e_bambini");
			context.runOnClient(client -> client.gui.hud.toggle());
		}
	}

	/** 11 adulti in fila (x 0..10, z 0) e 5 bambini davanti (z -1.5), tutti fermi e girati verso la telecamera. */
	private static void fila(ServerLevel level, BlockPos o) {
		for (int x = -2; x <= 12; x++) {
			for (int z = -5; z <= 4; z++) {
				level.setBlockAndUpdate(o.offset(x, -1, z), Blocks.GRASS_BLOCK.defaultBlockState());
			}
		}
		Random r = new Random(5);
		for (int i = 0; i < 11; i++) {
			metti(level, o, i, 0, Aspetto.aCaso(r, false), false);
		}
		for (int i = 0; i < 5; i++) {
			metti(level, o, 1 + i * 2, -1.5, Aspetto.aCaso(r, true), true);
		}
	}

	private static void metti(ServerLevel level, BlockPos o, double x, double z, int aspetto, boolean bambino) {
		Persona p = ModPersona.PERSONA.create(level, EntitySpawnReason.COMMAND);
		p.snapTo(o.getX() + 0.5 + x, o.getY(), o.getZ() + 0.5 + z, 180.0F, 0.0F);
		p.setYHeadRot(180.0F);
		p.setYBodyRot(180.0F);
		p.setNoAi(true);
		if (bambino) {
			p.setAge(-24000);
		}
		p.setCodiceAspetto(aspetto);
		level.addFreshEntity(p);
	}

	private static void camera(ClientGameTestContext context, TestSingleplayerContext sp, Vec3 eye, Vec3 target) {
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
	}

	private static void foto(ClientGameTestContext context, String name) {
		Path foto = context.takeScreenshot(name);
		try {
			Path anteprime = Path.of("").toAbsolutePath().resolve("../../../anteprime").normalize();
			if (Files.isDirectory(anteprime)) {
				Files.copy(foto, anteprime.resolve(name + ".png"), StandardCopyOption.REPLACE_EXISTING);
			}
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}
}
