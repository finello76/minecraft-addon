package it.finello76.minecraft.addon.test;

import it.finello76.minecraft.addon.mare.AnimaleDiSpiaggia;
import it.finello76.minecraft.addon.mare.CavalluccioMarino;
import it.finello76.minecraft.addon.mare.Gestuale;
import it.finello76.minecraft.addon.mare.ModMare;
import it.finello76.minecraft.addon.nave.PezzoNaveBlock;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Test "visivo" della spiaggia: gli animali da vicino, i loro gesti, la palma e la noce che cade. Foto in anteprime/mare_*.png. */
public class MareClientTest implements FabricClientGameTest {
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
			for (String c : List.of("gamerule send_command_feedback false", "gamemode creative @p", "time set noon", "weather clear", "gamerule advance_time false", "gamerule spawn_mobs false",
				"kill @e[type=!player]")) {
				sp.getServer().runCommand(c);
			}
			BlockPos o = sp.getServer().computeOnServer(server -> server.getPlayerList().getPlayers().getFirst().blockPosition());
			sp.getServer().runOnServer(server -> spiaggia(server.overworld(), o));
			sp.getServer().runCommand("item replace entity @p weapon.mainhand with air");

			// gli animali in fila sulla sabbia, girati verso chi guarda (nord)
			Vec3 fila = Vec3.atBottomCenterOf(o.offset(0, 0, 4));
			sp.getServer().runOnServer(server -> {
				mob(server.overworld(), ModMare.GRANCHIO, fila.add(-1.5, 0, 0), 180);
				mob(server.overworld(), ModMare.ARAGOSTA, fila, 180);
				mob(server.overworld(), ModMare.PAGURO, fila.add(1.5, 0, 0), 180);
			});
			guarda(context, sp, fila.add(0, 1.1, -2.2), fila.add(0, 0.2, 0), "mare_a_in_fila");
			guarda(context, sp, fila.add(-1.9, 0.6, -1.2), fila.add(-1.5, 0.25, 0), "mare_b_granchio");
			guarda(context, sp, fila.add(-0.7, 0.8, -1.1), fila.add(0, 0.15, 0), "mare_c_aragosta");
			guarda(context, sp, fila.add(2.4, 0.6, -0.9), fila.add(1.5, 0.3, 0), "mare_d_paguro");
			guarda(context, sp, fila.add(1.6, 1.0, 1.7), fila.add(0.6, 0.2, 0), "mare_e_dietro");
			gesti(sp);
			guarda(context, sp, fila.add(0, 1.1, -2.2), fila.add(0, 0.2, 0), "mare_f_gesti");

			// la palma
			BlockPos base = o.offset(8, 0, 6);
			Vec3 palma = Vec3.atBottomCenterOf(base);
			guarda(context, sp, palma.add(-4, 2.5, -6), palma.add(0, 3, 0), "mare_i_palma");
			guarda(context, sp, palma.add(-1.8, 2.4, -2.2), palma.add(0, 4.2, 0), "mare_j_noci_da_sotto");
			guarda(context, sp, palma.add(2.5, 8, -3), palma.add(0, 4.5, 0), "mare_k_palma_da_sopra");

			// 3 tocchi: la noce cade
			mettiti(context, sp, palma.add(-0.6, 1.9, -3.4), palma.add(0, 1.2, 0));
			sp.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst().setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY));
			for (int i = 0; i < 3; i++) {
				context.getInput().pressKey(options -> options.keyUse);
				context.waitTicks(6);
			}
			context.waitTicks(4);
			scatta(context, "mare_l_noce_che_cade");
			int noci = sp.getServer().computeOnServer(server -> {
				ServerPlayer p = server.getPlayerList().getPlayers().getFirst();
				int terra = server.overworld().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, p.getBoundingBox().inflate(8),
					e -> e.getItem().is(ModMare.NOCE_DI_COCCO)).size();
				return terra + p.getInventory().countItem(ModMare.NOCE_DI_COCCO);
			});
			if (noci != 1) {
				throw new AssertionError("Con 3 clic veri dovevano cadere 1 noce, non " + noci);
			}

			// finite le noci (altri 6 tocchi), il decimo tocco fa cadere la palma dalla parte opposta
			for (int i = 0; i < 6; i++) {
				context.getInput().pressKey(options -> options.keyUse);
				context.waitTicks(3);
			}
			mettiti(context, sp, palma.add(-2.5, 1.9, -3.4), palma.add(0, 1.6, 0));
			context.getInput().pressKey(options -> options.keyUse);
			context.waitTicks(15);
			scatta(context, "mare_n_palma_che_cade");
			context.waitTicks(8);
			scatta(context, "mare_o_palma_quasi_a_terra");
			context.waitTicks(20);
			scatta(context, "mare_p_pezzi_a_terra");
			sp.getServer().runOnServer(server -> spiaggia(server.overworld(), o));

			// gli oggetti nella barra
			sp.getServer().runOnServer(server -> {
				ServerPlayer p = server.getPlayerList().getPlayers().getFirst();
				Item[] oggetti = { ModMare.NOCE_DI_COCCO, ModMare.TRONCO_DI_PALMA.asItem(), ModMare.CIMA_DI_PALMA.asItem(), ModMare.FOGLIA_DI_PALMA.asItem(),
					ModMare.UOVO_PAGURO, ModMare.UOVO_GRANCHIO, ModMare.UOVO_ARAGOSTA, ModMare.UOVO_CAVALLUCCIO_MARINO };
				for (int i = 0; i < oggetti.length; i++) {
					p.getInventory().setItem(i, new ItemStack(oggetti[i]));
				}
			});
			guarda(context, sp, palma.add(-7, 2.2, -4), palma.add(-3, 1.2, 0), "mare_m_barra");

			// i cavallucci nella vasca
			Vec3 vasca = Vec3.atBottomCenterOf(o.offset(-8, 1, 4));
			sp.getServer().runOnServer(server -> {
				for (int i = 0; i < CavalluccioMarino.COLORI; i++) {
					((CavalluccioMarino) mob(server.overworld(), ModMare.CAVALLUCCIO_MARINO, vasca.add(-1.2 + i * 0.8, 0.4, 0), i % 2 == 0 ? 180 : 130)).setColore(i);
				}
			});
			sp.getServer().runCommand("clear @p");
			sp.getServer().runCommand("effect give @p minecraft:night_vision infinite 0 true");
			guarda(context, sp, vasca.add(0, 0.9, -1.9), vasca.add(0, 0.8, 0), "mare_g_cavallucci");
			guarda(context, sp, vasca.add(-1.6, 0.9, -1.3), vasca.add(-0.9, 0.85, 0), "mare_h_cavalluccio_vicino");

		}
	}

	private static void spiaggia(final ServerLevel l, final BlockPos o) {
		for (BlockPos p : BlockPos.betweenClosed(o.offset(-14, -1, -6), o.offset(14, -1, 14))) {
			l.setBlock(p, Blocks.SAND.defaultBlockState(), Block.UPDATE_ALL);
		}
		// la vasca: aperta sul davanti per chi guarda da dentro l'acqua
		for (BlockPos p : BlockPos.betweenClosed(o.offset(-12, 0, 0), o.offset(-4, 4, 8))) {
			boolean bordo = p.getX() == o.getX() - 12 || p.getX() == o.getX() - 4 || p.getZ() == o.getZ() || p.getZ() == o.getZ() + 8;
			l.setBlock(p, (p.getY() == o.getY() ? Blocks.SAND : bordo ? Blocks.GLASS : Blocks.WATER).defaultBlockState(), Block.UPDATE_ALL);
		}
		BlockPos base = o.offset(8, 0, 6);
		for (int i = 0; i < 4; i++) {
			l.setBlock(base.above(i), ModMare.TRONCO_DI_PALMA.defaultBlockState(), Block.UPDATE_ALL);
		}
		l.setBlock(base.above(4), ModMare.CIMA_DI_PALMA.defaultBlockState(), Block.UPDATE_ALL);
		for (Direction d : Direction.Plane.HORIZONTAL) {
			l.setBlock(base.above(4).relative(d), ModMare.FOGLIA_DI_PALMA.defaultBlockState().setValue(PezzoNaveBlock.FACING, d), Block.UPDATE_ALL);
		}
	}

	private static Mob mob(final ServerLevel l, final EntityType<? extends Mob> tipo, final Vec3 dove, final float giro) {
		Mob m = tipo.create(l, EntitySpawnReason.COMMAND);
		m.setNoAi(true);
		m.snapTo(dove.x, dove.y, dove.z, giro, 0.0F);
		m.setYHeadRot(giro);
		m.setYBodyRot(giro);
		l.addFreshEntity(m);
		return m;
	}

	private static void gesti(final TestSingleplayerContext sp) {
		sp.getServer().runOnServer(server -> {
			for (var e : server.overworld().getAllEntities()) {
				if (e instanceof AnimaleDiSpiaggia a && e instanceof Gestuale) {
					a.faiGesto();
				}
			}
		});
	}

	private static void mettiti(final ClientGameTestContext context, final TestSingleplayerContext sp, final Vec3 eye, final Vec3 target) {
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

	private static void guarda(final ClientGameTestContext context, final TestSingleplayerContext sp, final Vec3 eye, final Vec3 target, final String name) {
		mettiti(context, sp, eye, target);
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
