package it.finello76.minecraft.addon.test;

import it.finello76.minecraft.addon.amico.ModAmico;
import it.finello76.minecraft.addon.amico.Rotellino;
import it.finello76.minecraft.addon.amico.gadget.Gonfiatore;
import it.finello76.minecraft.addon.amico.gadget.ModGadget;
import it.finello76.minecraft.addon.amico.gadget.PortaleBlock;
import it.finello76.minecraft.addon.amico.gadget.PortaleBlockEntity;
import it.finello76.minecraft.addon.amico.gadget.Viaggio;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.Vec3;

/** Test automatici dei gadget di Gattodoro. */
@SuppressWarnings("removal")
public class GadgetGameTests {
	private static void check(GameTestHelper h, boolean condition, String message) {
		h.assertTrue(condition, Component.literal(message));
	}

	@GameTest(maxTicks = 40)
	public void pompaRaddoppiaEAnnulla(GameTestHelper h) {
		ServerPlayer player = h.makeMockServerPlayerInLevel();
		BlockPos a = new BlockPos(1, 1, 1);
		BlockPos b = new BlockPos(2, 1, 1);
		h.setBlock(a, Blocks.STONE);
		h.setBlock(b, Blocks.OAK_PLANKS);

		Gonfiatore.segnaAngolo(h.getLevel(), player, h.absolutePos(a));
		Gonfiatore.segnaAngolo(h.getLevel(), player, h.absolutePos(b));
		Gonfiatore.gonfia(h.getLevel(), player);

		// la pietra diventa un cubo 2x2x2 da (1,1,1) a (2,2,2), il legno da (3,1,1) a (4,2,2)
		for (int x = 0; x < 2; x++) {
			for (int y = 0; y < 2; y++) {
				for (int z = 0; z < 2; z++) {
					h.assertBlockPresent(Blocks.STONE, a.offset(x, y, z));
					h.assertBlockPresent(Blocks.OAK_PLANKS, a.offset(2 + x, y, z));
				}
			}
		}

		Gonfiatore.annulla(h.getLevel(), player);
		h.assertBlockPresent(Blocks.STONE, a);
		h.assertBlockPresent(Blocks.OAK_PLANKS, b);
		h.assertBlockPresent(Blocks.AIR, a.above());
		h.assertBlockPresent(Blocks.AIR, b.east());
		h.succeed();
	}

	@GameTest(maxTicks = 40)
	public void pompaSgonfiaEAnnulla(GameTestHelper h) {
		ServerPlayer player = h.makeMockServerPlayerInLevel();
		BlockPos a = new BlockPos(1, 1, 1);
		// un cubo 2x2x2 di pietra e accanto uno di legno
		for (int x = 0; x < 2; x++) {
			for (int y = 0; y < 2; y++) {
				for (int z = 0; z < 2; z++) {
					h.setBlock(a.offset(x, y, z), Blocks.STONE);
					h.setBlock(a.offset(2 + x, y, z), Blocks.OAK_PLANKS);
				}
			}
		}

		Gonfiatore.segnaAngolo(h.getLevel(), player, h.absolutePos(a));
		Gonfiatore.segnaAngolo(h.getLevel(), player, h.absolutePos(a.offset(3, 1, 1)));
		Gonfiatore.sgonfia(h.getLevel(), player);

		h.assertBlockPresent(Blocks.STONE, a);
		h.assertBlockPresent(Blocks.OAK_PLANKS, a.east());
		h.assertBlockPresent(Blocks.AIR, a.above());
		h.assertBlockPresent(Blocks.AIR, a.offset(2, 0, 0));
		h.assertBlockPresent(Blocks.AIR, a.offset(0, 0, 1));

		Gonfiatore.annulla(h.getLevel(), player);
		h.assertBlockPresent(Blocks.STONE, a.offset(1, 1, 1));
		h.assertBlockPresent(Blocks.OAK_PLANKS, a.offset(3, 1, 1));
		h.succeed();
	}

	@GameTest(maxTicks = 40)
	public void timbroCopiaIncollaEGira(GameTestHelper h) {
		ServerPlayer player = h.makeMockServerPlayerInLevel();
		// una "strada" lunga 2 verso sud: pietra e poi legno
		h.setBlock(new BlockPos(1, 1, 1), Blocks.STONE);
		h.setBlock(new BlockPos(1, 1, 2), Blocks.OAK_PLANKS);

		player.setYRot(0.0F); // guarda a sud
		it.finello76.minecraft.addon.amico.gadget.Timbro.segnaAngolo(h.getLevel(), player, h.absolutePos(new BlockPos(1, 1, 1)));
		it.finello76.minecraft.addon.amico.gadget.Timbro.segnaAngolo(h.getLevel(), player, h.absolutePos(new BlockPos(1, 1, 2)));

		// incollata dritta: continua verso sud dal blocco cliccato
		it.finello76.minecraft.addon.amico.gadget.Timbro.incolla(h.getLevel(), player, h.absolutePos(new BlockPos(4, 1, 1)));
		h.assertBlockPresent(Blocks.STONE, new BlockPos(4, 1, 1));
		h.assertBlockPresent(Blocks.OAK_PLANKS, new BlockPos(4, 1, 2));

		// guardando a est la copia gira: si allunga verso est
		player.setYRot(-90.0F);
		it.finello76.minecraft.addon.amico.gadget.Timbro.incolla(h.getLevel(), player, h.absolutePos(new BlockPos(4, 1, 5)));
		h.assertBlockPresent(Blocks.STONE, new BlockPos(4, 1, 5));
		h.assertBlockPresent(Blocks.OAK_PLANKS, new BlockPos(5, 1, 5));

		it.finello76.minecraft.addon.amico.gadget.Timbro.annulla(h.getLevel(), player);
		h.assertBlockPresent(Blocks.AIR, new BlockPos(4, 1, 5));
		h.assertBlockPresent(Blocks.AIR, new BlockPos(5, 1, 5));
		h.assertBlockPresent(Blocks.STONE, new BlockPos(4, 1, 1));
		h.succeed();
	}

	@GameTest(maxTicks = 400)
	public void portaleAndataERitorno(GameTestHelper h) {
		ServerPlayer player = h.makeMockServerPlayerInLevel();
		BlockPos rel = new BlockPos(4, 1, 4);
		h.setBlock(rel.below(), Blocks.STONE);
		h.setBlock(rel.offset(0, -1, 2), Blocks.STONE);
		BlockState portale = ModGadget.PORTALE_CHISSADOVE.defaultBlockState().setValue(PortaleBlock.FACING, Direction.SOUTH);
		BlockPos lower = h.absolutePos(rel);
		h.getLevel().setBlock(lower.above(), portale.setValue(PortaleBlock.HALF, DoubleBlockHalf.UPPER), Block.UPDATE_CLIENTS);
		h.getLevel().setBlock(lower, portale.setValue(PortaleBlock.HALF, DoubleBlockHalf.LOWER), Block.UPDATE_ALL);

		Vec3 partenza = Vec3.atBottomCenterOf(lower);
		player.teleportTo(partenza.x, partenza.y, partenza.z);
		Viaggio.entra(h.getLevel(), player, lower);

		h.runAfterDelay(5, () -> {
			check(h, player.position().distanceTo(partenza) > 700, "il portale doveva portare lontano, invece la distanza e' " + (int) player.position().distanceTo(partenza));
			PortaleBlockEntity origine = (PortaleBlockEntity) h.getLevel().getBlockEntity(lower);
			BlockPos ritorno = origine.getGemello();
			check(h, ritorno != null && h.getLevel().getBlockState(ritorno).is(ModGadget.PORTALE_RITORNO), "all'arrivo doveva esserci il portale di ritorno");
			check(h, player.position().distanceTo(Vec3.atBottomCenterOf(ritorno)) < 6, "si arriva davanti al portale di ritorno");

			h.runAfterDelay(50, () -> {
				Viaggio.entra(h.getLevel(), player, ritorno);
				h.runAfterDelay(5, () -> {
					check(h, player.position().distanceTo(partenza) < 6, "il portale di ritorno doveva riportare a casa");
					h.succeed();
				});
			});
		});
	}

	@GameTest(maxTicks = 200)
	public void colCappelloGattodoroVolaConTe(GameTestHelper h) {
		ServerPlayer player = h.makeMockServerPlayerInLevel();
		BlockPos pos = new BlockPos(2, 1, 2);
		h.setBlock(pos.below(), Blocks.STONE);
		Rotellino robot = h.spawn(ModAmico.ROTELLINO, pos);
		robot.tame(player);
		double partenza = robot.getY();

		player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new net.minecraft.world.item.ItemStack(ModGadget.CAPPELLO_ELICA));
		Vec3 inAria = Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(5, 7, 5)));
		player.getAbilities().flying = true;
		player.teleportTo(inAria.x, inAria.y, inAria.z);
		player.setOnGround(false);

		h.succeedWhen(() -> {
			check(h, robot.haCappello(), "Gattodoro doveva mettersi il cappello a elica");
			check(h, robot.getY() > partenza + 4.0, "Gattodoro doveva volare verso il suo amico (e' a " + (int) (robot.getY() - partenza) + " blocchi di altezza)");
		});
	}

	@GameTest(maxTicks = 100)
	public void colCappelloATerraNonVola(GameTestHelper h) {
		ServerPlayer player = h.makeMockServerPlayerInLevel();
		BlockPos pos = new BlockPos(2, 1, 2);
		h.setBlock(pos.below(), Blocks.STONE);
		h.setBlock(new BlockPos(4, 0, 4), Blocks.STONE);
		Rotellino robot = h.spawn(ModAmico.ROTELLINO, pos);
		robot.tame(player);
		player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new net.minecraft.world.item.ItemStack(ModGadget.CAPPELLO_ELICA));
		Vec3 aTerra = Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(4, 1, 4)));
		player.teleportTo(aTerra.x, aTerra.y, aTerra.z);
		player.setOnGround(true);

		// per un po' il suo amico salta (pochi tick in aria): Gattodoro non deve mettersi a volare a scatti
		for (int t = 0; t < 60; t += 10) {
			h.runAfterDelay(t, () -> player.setOnGround(false));
			h.runAfterDelay(t + 5, () -> player.setOnGround(true));
		}
		h.runAtTickTime(80, () -> {
			check(h, robot.haCappello(), "Gattodoro doveva mettersi il cappello");
			check(h, !robot.staVolando(), "con il suo amico a terra (o che salta) Gattodoro non deve volare");
			h.succeed();
		});
	}

	@GameTest(maxTicks = 40)
	public void loZainettoDaIGadget(GameTestHelper h) {
		ServerPlayer player = h.makeMockServerPlayerInLevel();
		BlockPos pos = new BlockPos(4, 1, 4);
		h.setBlock(pos.below(), Blocks.STONE);
		Rotellino robot = h.spawn(ModAmico.ROTELLINO, pos);
		robot.tame(player);
		robot.setYBodyRot(0.0F);
		player.setItemInHand(InteractionHand.MAIN_HAND, net.minecraft.world.item.ItemStack.EMPTY);
		player.getInventory().clearContent();

		// clic sullo zainetto: il robot guarda a sud, quindi lo zaino e' verso nord (z negativa)
		Vec3 dietro = new Vec3(0.0, 0.6, -0.3);
		for (int i = 0; i < ModGadget.GADGET.size(); i++) {
			robot.interact(player, InteractionHand.MAIN_HAND, dietro);
		}
		check(h, player.getInventory().contains(s -> s.is(ModGadget.POMPA_GONFIACUBI)), "manca la pompa");
		check(h, player.getInventory().contains(s -> s.is(ModGadget.POMPA_SGONFIACUBI)), "manca la pompa che sgonfia");
		check(h, player.getInventory().contains(s -> s.is(ModGadget.PORTALE_CHISSADOVE_ITEM)), "manca il portale");
		check(h, player.getInventory().contains(s -> s.is(ModGadget.CAPPELLO_ELICA)), "manca il cappello");
		h.succeed();
	}
}
