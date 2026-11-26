package it.finello76.minecraft.addon.test;

import it.finello76.minecraft.addon.SuperPistoni;
import it.finello76.minecraft.addon.amico.Frase;
import it.finello76.minecraft.addon.amico.ModAmico;
import it.finello76.minecraft.addon.amico.Rotellino;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import it.finello76.minecraft.addon.amico.gadget.ModGadget;
import it.finello76.minecraft.addon.amico.gadget.PortaleBlock;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Test "visivo" di Rotellino: fa nascere qualche robottino davanti alla telecamera, li fa parlare
 * e scatta degli screenshot (in build/run/clientGameTest/screenshots) di giorno e di notte.
 */
public class RotellinoClientTest implements FabricClientGameTest {
	private final List<Rotellino> robots = new ArrayList<>();

	@Override
	public void runTest(ClientGameTestContext context) {
		// foto con il gioco in italiano, come quello di casa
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

			BlockPos feet = sp.getServer().computeOnServer(server -> server.getPlayerList().getPlayers().getFirst().blockPosition());
			BlockPos o = feet.offset(0, 0, 8);
			sp.getServer().runOnServer(server -> this.showcase(server.overworld(), o));
			context.waitTicks(10);
			context.runOnClient(client -> {
				if (!client.gui.hud.isHidden()) {
					client.gui.hud.toggle();
				}
			});

			Vec3 center = Vec3.atBottomCenterOf(o);
			// 1) i tre robottini: arancione che saluta, rosa seduto, verde
			shot(context, sp, center.add(0, 1.7, -4.6), center.add(0, 0.9, 0), "rotellino_a_gruppo", () -> this.say(sp, 0, Frase.SALUTO));

			// 2) primo piano mentre parla
			shot(context, sp, center.add(0.7, 1.05, -2.1), center.add(0, 0.95, 0), "rotellino_b_primo_piano", () -> this.say(sp, 0, Frase.CHIACCHIERA));

			// 3) di tre quarti da dietro: zainetto, orecchie e antenna
			shot(context, sp, center.add(0.4, 1.5, 3.3), center.add(0, 0.7, 0), "rotellino_c_dietro", null);

			// 3b) con le magliette: rossa, gialla e blu, davanti e dietro
			sp.getServer().runOnServer(server -> {
				this.robots.get(0).setMaglietta(ConiglioClientTest.maglietta(0xD63030));
				this.robots.get(1).setMaglietta(ConiglioClientTest.maglietta(0xF4D034));
				this.robots.get(2).setMaglietta(ConiglioClientTest.maglietta(0x345CD6));
			});
			java.nio.file.Path foto = shot(context, sp, center.add(0, 1.5, -3.6), center.add(0, 0.7, 0), "rotellino_h_magliette", null);
			try {
				java.nio.file.Path anteprime = java.nio.file.Path.of("").toAbsolutePath().resolve("../../../anteprime").normalize();
				if (java.nio.file.Files.isDirectory(anteprime)) {
					java.nio.file.Files.copy(foto, anteprime.resolve("rotellino_h_magliette.png"), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
				}
			} catch (java.io.IOException e) {
				throw new java.io.UncheckedIOException(e);
			}
			sp.getServer().runOnServer(server -> this.robots.forEach(r -> r.setMaglietta(net.minecraft.world.item.ItemStack.EMPTY)));

			// 4) di notte: occhi e lampadina che si illuminano
			sp.getServer().runCommand("time set midnight");
			shot(context, sp, center.add(0, 1.4, -3.4), center.add(0, 0.8, 0), "rotellino_d_notte", () -> this.say(sp, 0, Frase.NOTTE));

			// 5) l'uovo in mano e i gadget nella barra
			sp.getServer().runCommand("time set noon");
			sp.getServer().runCommand("item replace entity @p weapon.mainhand with superpistoni:uovo_rotellino");
			sp.getServer().runCommand("item replace entity @p hotbar.1 with superpistoni:pompa_gonfiacubi");
			sp.getServer().runCommand("item replace entity @p hotbar.2 with superpistoni:portale_chissadove");
			sp.getServer().runCommand("item replace entity @p hotbar.3 with superpistoni:cappello_elica");
			context.runOnClient(client -> {
				if (client.gui.hud.isHidden()) {
					client.gui.hud.toggle();
				}
			});
			shot(context, sp, center.add(-1.5, 1.7, -4.0), center.add(0, 0.6, 0), "rotellino_e_uovo", null);

			// 6) i portali Chissadove (viola) e di ritorno (oro) sullo sfondo
			context.runOnClient(client -> client.gui.hud.toggle());
			shot(context, sp, center.add(0, 1.7, 1.6), center.add(0, 1.0, 4.0), "rotellino_f_portali", null);

			// 7) il cappello a elica in testa, visto in terza persona
			sp.getServer().runCommand("item replace entity @p armor.head with superpistoni:cappello_elica");
			sp.getServer().runOnServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				player.getAbilities().flying = false;
				player.onUpdateAbilities();
			});
			sp.getServer().runCommand(String.format(Locale.ROOT, "tp @p %.2f %.2f %.2f 180 15", center.x, center.y, center.z - 2.5));
			context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
			context.waitTicks(20);
			sp.getConnection().waitForChunksRender();
			context.takeScreenshot("rotellino_g_cappello");
			context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));

			int vivi = sp.getServer().computeOnServer(server -> (int) this.robots.stream().filter(Rotellino::isAlive).count());
			SuperPistoni.LOGGER.info("[TEST VISIVO] robottini vivi: {}", vivi);
			if (vivi != 3) {
				throw new AssertionError("Dovevano esserci 3 robottini, invece sono " + vivi);
			}
		}
	}

	private void showcase(ServerLevel level, BlockPos o) {
		ServerPlayer player = level.getServer().getPlayerList().getPlayers().getFirst();
		// prato pulito su cui mettere i robottini
		for (int x = -4; x <= 4; x++) {
			for (int z = -3; z <= 3; z++) {
				level.setBlockAndUpdate(o.offset(x, -1, z), Blocks.GRASS_BLOCK.defaultBlockState());
				for (int y = 0; y <= 3; y++) {
					level.setBlockAndUpdate(o.offset(x, y, z), Blocks.AIR.defaultBlockState());
				}
			}
		}
		// i due portali, rivolti verso la telecamera (nord)
		BlockState viola = ModGadget.PORTALE_CHISSADOVE.defaultBlockState().setValue(PortaleBlock.FACING, Direction.NORTH);
		BlockState oro = ModGadget.PORTALE_RITORNO.defaultBlockState().setValue(PortaleBlock.FACING, Direction.NORTH);
		for (BlockPos p : new BlockPos[] {o.offset(-2, 0, 3), o.offset(2, 0, 3)}) {
			BlockState s = p.getX() < o.getX() ? viola : oro;
			level.setBlock(p.above(), s.setValue(PortaleBlock.HALF, DoubleBlockHalf.UPPER), Block.UPDATE_CLIENTS);
			level.setBlock(p, s.setValue(PortaleBlock.HALF, DoubleBlockHalf.LOWER), Block.UPDATE_ALL);
		}
		level.setBlockAndUpdate(o.offset(-3, 0, 2), Blocks.POPPY.defaultBlockState());
		level.setBlockAndUpdate(o.offset(3, 0, 1), Blocks.DANDELION.defaultBlockState());

		this.robots.add(spawn(level, player, o, null, false));
		this.robots.add(spawn(level, player, o.offset(-2, 0, 1), DyeColor.PINK, true));
		this.robots.add(spawn(level, player, o.offset(2, 0, 1), DyeColor.LIME, false));
	}

	/** Un robottino fermo (senza IA, cosi' non si muove durante le foto) girato verso la telecamera. */
	private static Rotellino spawn(ServerLevel level, ServerPlayer player, BlockPos pos, @Nullable DyeColor color, boolean seduto) {
		Rotellino robot = ModAmico.ROTELLINO.create(level, EntitySpawnReason.COMMAND);
		robot.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 180.0F, 0.0F);
		robot.setYHeadRot(180.0F);
		robot.setYBodyRot(180.0F);
		robot.tame(player);
		robot.setColore(color);
		robot.setNoAi(true);
		if (seduto) {
			robot.setOrderedToSit(true);
			robot.setInSittingPose(true);
		}
		level.addFreshEntity(robot);
		return robot;
	}

	private void say(TestSingleplayerContext sp, int index, Frase frase) {
		sp.getServer().runOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			Rotellino robot = this.robots.get(index);
			if (frase == Frase.SALUTO) {
				robot.diciSalutando(frase, player.getName(), robot.getName());
			} else {
				robot.dici(frase, player.getName());
			}
		});
	}

	/**
	 * Mette la telecamera in {@code eye} (in volo) puntata verso {@code target} e scatta.
	 * {@code action} (se c'e') viene eseguita a telecamera pronta, poco prima dello scatto: cosi' il fumetto e' gia' aperto.
	 */
	private static java.nio.file.Path shot(ClientGameTestContext context, TestSingleplayerContext sp, Vec3 eye, Vec3 target, String name, @Nullable Runnable action) {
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
		if (action != null) {
			action.run();
			context.waitTicks(14);
		}
		return context.takeScreenshot(name);
	}
}
