package it.finello76.minecraft.addon.test;

import it.finello76.minecraft.addon.natale.BabboNatale;
import it.finello76.minecraft.addon.natale.Elfo;
import it.finello76.minecraft.addon.natale.ModNatale;
import it.finello76.minecraft.addon.natale.Renna;
import it.finello76.minecraft.addon.natale.Slitta;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Foto di Natale: Babbo Natale, un elfo, quattro renne attaccate alla slitta piena di regali; poi la slitta in volo con
 * Babbo Natale che guida e il giocatore seduto dietro. Copiate anche in anteprime/natale_*.png.
 */
public class NataleClientTest implements FabricClientGameTest {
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
			sp.getServer().runOnServer(server -> scena(server.overworld(), o));
			context.waitTicks(20);
			context.runOnClient(client -> {
				if (!client.gui.hud.isHidden()) {
					client.gui.hud.toggle();
				}
			});
			Vec3 c = Vec3.atBottomCenterOf(o);
			camera(context, sp, c.add(-9, 4, -2), c.add(0, 1, 4));
			foto(context, "natale_a_slitta");
			camera(context, sp, c.add(-3.2, 1.8, -3.2), c.add(-1.5, 1.2, 0));
			foto(context, "natale_b_babbo_ed_elfo");
			camera(context, sp, c.add(3.5, 2.2, 6), c.add(0, 1.2, 6));
			foto(context, "natale_c_renne");
			camera(context, sp, c.add(1.5, 3.0, -3.5), c.add(0, 0.8, 0.5));
			foto(context, "natale_d_regali");

			// in volo: Babbo Natale guida, il giocatore e' seduto dietro
			sp.getServer().runOnServer(server -> volo(server.overworld(), o));
			context.waitTicks(30);
			camera(context, sp, c.add(-9, 13, 3), c.add(0, 10, 4));
			foto(context, "natale_e_in_volo");
			context.runOnClient(client -> {
				client.player.setYRot(75.0F);
				client.player.setXRot(12.0F);
			});
			context.waitTicks(5);
			foto(context, "natale_f_in_volo_di_fianco");
			context.runOnClient(client -> client.gui.hud.toggle());
		}
	}

	private static void scena(ServerLevel level, BlockPos o) {
		for (int x = -6; x <= 6; x++) {
			for (int z = -6; z <= 16; z++) {
				level.setBlockAndUpdate(o.offset(x, -1, z), Blocks.SNOW_BLOCK.defaultBlockState());
			}
		}
		Slitta s = ModNatale.SLITTA.create(level, EntitySpawnReason.COMMAND);
		s.snapTo(o.getX() + 0.5, o.getY(), o.getZ() + 0.5, 0.0F, 0.0F); // guarda verso sud (+z)
		for (int i = 0; i < 20; i++) {
			s.getRegali().addItem(new ItemStack(i % 2 == 0 ? Items.CAKE : Items.COOKIE));
		}
		level.addFreshEntity(s);
		Renna prima = null;
		for (int i = 0; i < 4; i++) {
			Renna r = ModNatale.RENNA.create(level, EntitySpawnReason.COMMAND);
			r.snapTo(o.getX() + 0.5 + i, o.getY(), o.getZ() + 4.5, 0.0F, 0.0F);
			r.setNoAi(true);
			level.addFreshEntity(r);
			r.setLeashedTo(i < 2 ? s : prima, true);
			if (i == 0) {
				prima = r;
			}
		}
		BabboNatale b = ModNatale.BABBO_NATALE.create(level, EntitySpawnReason.COMMAND);
		b.snapTo(o.getX() - 1.5, o.getY(), o.getZ() + 0.5, 225.0F, 0.0F);
		b.setYHeadRot(225.0F);
		b.setYBodyRot(225.0F);
		b.setNoAi(true);
		level.addFreshEntity(b);
		b.dici("natale.babbo.ciao.2", 1);
		Elfo e = ModNatale.ELFO.create(level, EntitySpawnReason.COMMAND);
		e.snapTo(o.getX() - 2.5, o.getY(), o.getZ() + 1.2, 225.0F, 0.0F);
		e.setYHeadRot(225.0F);
		e.setYBodyRot(225.0F);
		e.setNoAi(true);
		level.addFreshEntity(e);
	}

	private static void volo(ServerLevel level, BlockPos o) {
		Slitta s = level.getEntitiesOfClass(Slitta.class, new net.minecraft.world.phys.AABB(o).inflate(4)).getFirst();
		BabboNatale b = level.getEntitiesOfClass(BabboNatale.class, new net.minecraft.world.phys.AABB(o).inflate(4)).getFirst();
		s.teleportTo(o.getX() + 0.5, o.getY() + 9, o.getZ() + 0.5);
		b.startRiding(s, true, true);
		ServerPlayer p = level.getServer().getPlayerList().getPlayers().getFirst();
		p.startRiding(s, true, true);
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
		boolean inSlitta = sp.getServer().computeOnServer(server -> server.getPlayerList().getPlayers().getFirst().isPassenger());
		if (inSlitta) {
			// seduto in slitta: si usa la terza persona davanti
			context.runOnClient(client -> {
				client.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK);
				client.player.setYRot(-25.0F);
				client.player.setXRot(18.0F);
			});
		} else {
			sp.getServer().runCommand(String.format(Locale.ROOT, "tp @p %.2f %.2f %.2f %.1f %.1f", eye.x, eye.y - 1.62, eye.z, yaw, pitch));
		}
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
