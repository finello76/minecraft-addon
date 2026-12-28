package it.finello76.minecraft.addon.test;

import it.finello76.minecraft.addon.SuperPistoni;
import it.finello76.minecraft.addon.mare.ModMare;
import it.finello76.minecraft.addon.nave.ModNave;
import it.finello76.minecraft.addon.nave.Nave;
import it.finello76.minecraft.addon.pirata.ModPirati;
import it.finello76.minecraft.addon.pirata.Pirata;
import java.util.concurrent.CompletableFuture;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Test "visivo" dei pirati: un'isola con la palma e il falo' e il galeone ormeggiato accanto. Il giocatore sale sul ponte,
 * chiede ai pirati di salpare, fa il giro con loro e torna; poi viene notte. Foto in anteprime/pirati_*.png.
 */
public class PiratiClientTest implements FabricClientGameTest {
	private static final int FLAGS = Block.UPDATE_CLIENTS;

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
			for (String c : new String[] {"gamemode creative @p", "time set noon", "weather clear", "gamerule advance_time false", "gamerule spawn_mobs false"}) {
				sp.getServer().runCommand(c);
			}
			BlockPos feet = sp.getServer().computeOnServer(server -> server.getPlayerList().getPlayers().getFirst().blockPosition());
			BlockPos o = feet.below();
			BlockPos g = o.offset(16, 0, 0); // il galeone, a est dell'isola
			sp.getServer().runOnServer(server -> {
				mare(server.overworld(), o);
				NaveClientTest.galeone(server.overworld(), g);
				for (int i = 0; i < 5; i++) {
					Pirata p = ModPirati.PIRATA.spawn(server.overworld(), o.offset(-4 + i * 2, 1, -4), EntitySpawnReason.SPAWN_ITEM_USE);
					p.setNoAi(true);
					p.snapTo(o.getX() - 3.5 + i * 2, o.getY() + 1, o.getZ() - 3.5, 180.0F, 0.0F);
					p.setYHeadRot(180.0F);
					p.setYBodyRot(180.0F);
					p.setItemSlot(EquipmentSlot.HEAD, i % 2 == 0 ? new ItemStack(ModNave.CAPPELLO_PIRATA) : ItemStack.EMPTY);
					p.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
				}
			});
			context.waitTicks(20);
			context.runOnClient(client -> {
				if (!client.gui.hud.isHidden()) {
					client.gui.hud.toggle();
				}
			});
			Vec3 c = Vec3.atBottomCenterOf(o);
			NaveClientTest.shot(context, sp, c.add(0.5, 2.6, -9.0), c.add(0.5, 2.0, -3.5), "pirati_a_ciurma");
			NaveClientTest.shot(context, sp, c.add(-16, 9, -16), c.add(5, 3, 0), "pirati_b_isola");

			// il giocatore sale sul ponte e chiede di salpare
			Vec3 ponte = Vec3.atBottomCenterOf(g).add(2.0, 3.0, 1.0);
			sp.getServer().runOnServer(server -> {
				server.overworld().getEntities(ModPirati.PIRATA, p -> true).forEach(p -> p.setNoAi(false));
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				player.getAbilities().flying = false;
				player.onUpdateAbilities();
				player.teleportTo(ponte.x, ponte.y, ponte.z);
			});
			context.waitTicks(20);
			sp.getServer().runOnServer(server -> server.overworld().getEntities(ModPirati.PIRATA, p -> true).getFirst()
				.interact(server.getPlayerList().getPlayers().getFirst(), InteractionHand.MAIN_HAND, Vec3.ZERO));
			for (int i = 0; i < 60 && !aBordo(sp); i++) {
				context.waitTicks(10);
			}
			if (!aBordo(sp)) {
				throw new AssertionError("Il giocatore sul ponte doveva partire coi pirati");
			}
			int ciurma = sp.getServer().computeOnServer(server -> (int) server.getPlayerList().getPlayers().getFirst().getVehicle().getPassengers().stream().filter(e -> e instanceof Pirata).count());
			SuperPistoni.LOGGER.info("[TEST PIRATI] pirati a bordo: {}", ciurma);
			if (ciurma != 4) {
				throw new AssertionError("Dei 5 pirati uno resta di guardia e 4 salgono a bordo, invece sono " + ciurma);
			}
			picco(sp, "chiamata e partenza");
			context.waitTicks(150);
			picco(sp, "in mare");
			context.runOnClient(client -> {
				client.player.setYRot(client.player.getVehicle().getYRot() + 100.0F);
				client.player.setXRot(10.0F);
			});
			context.waitTicks(3);
			NaveClientTest.foto(context, "pirati_c_a_bordo");

			// scende (Shift): la nave non si ferma e non ormeggia; il giocatore la guarda da fuori
			context.getInput().holdKeyFor(options -> options.keyShift, 5);
			context.waitTicks(5);
			if (aBordo(sp)) {
				throw new AssertionError("Con Shift il giocatore doveva scendere");
			}
			Vec3 nave = posizione(sp);
			if (nave == null) {
				throw new AssertionError("Quando scende un ospite la nave deve andare avanti");
			}
			NaveClientTest.shot(context, sp, nave.add(-20, 9, -14), nave.add(0, 5, 0), "pirati_d_in_mare");
			context.waitTicks(60);
			nave = posizione(sp);
			if (nave != null) {
				NaveClientTest.shot(context, sp, nave.add(9, 8, -9), nave.add(0, 3.5, -2), "pirati_e_ponte");
			}
			// il giocatore torna sull'isola ad aspettarli (lontano dai giocatori il mondo e' fermo, e la nave aspetta); il tempo corre
			NaveClientTest.shot(context, sp, c.add(-3, 12, -3), c.add(16, 3, 0), "pirati_g_ormeggio_vuoto");
			sp.getServer().runCommand("tick rate 80");
			long inizio = System.nanoTime();
			double peggiore = 0.0;
			for (int i = 0; i < 300 && posizione(sp) != null; i++) {
				context.waitTicks(10);
				peggiore = Math.max(peggiore, sp.getServer().computeOnServer(server -> server.getAverageTickTimeNanos() / 1.0E6));
			}
			sp.getServer().runCommand("tick rate 20");
			SuperPistoni.LOGGER.info("[TEST PIRATI] rientro in {} s, tick medio piu' lento {} ms", (System.nanoTime() - inizio) / 1000000000L, peggiore);
			String tornata = sp.getServer().computeOnServer(server -> {
				ServerLevel level = server.overworld();
				for (Nave n : level.getEntities(ModNave.NAVE, n -> true)) {
					SuperPistoni.LOGGER.info("[TEST PIRATI] nave ancora in {} (isola {}), fase {}, mondo vivo {}", n.position(), o, n.getRotta() == null ? -1 : n.getRotta().fase(), level.isPositionEntityTicking(n.blockPosition()));
				}
				return level.getBlockState(g.offset(0, 3, -4)).is(ModNave.TIMONE) && level.getBlockState(g.offset(0, 16, 0)).is(ModNave.BANDIERA_PIRATA)
					&& level.getBlockState(g.offset(3, 0, 11)).is(Blocks.WATER) && level.getEntities(ModNave.NAVE, n -> true).isEmpty() ? "si" : "no: " + level.getEntities(ModNave.NAVE, n -> true).size() + " navi in viaggio";
			});
			if (!tornata.equals("si")) {
				throw new AssertionError("Il galeone doveva tornare al suo ormeggio: " + tornata);
			}
			context.waitTicks(80);

			// la notte: chi dorme e chi sta al falo'
			sp.getServer().runCommand("time set midnight");
			for (int i = 0; i < 80 && sp.getServer().computeOnServer(server -> server.overworld().getEntities(ModPirati.PIRATA, Pirata::isSeduto).size()) < 3; i++) {
				context.waitTicks(10);
			}
			NaveClientTest.shot(context, sp, c.add(-1.5, 3.2, 8.5), c.add(-1.5, 1.2, 2.0), "pirati_f_falo");
		}
	}

	/** Il tick del server piu' lento degli ultimi 100 (salpare e guidare la nave non devono bloccare il gioco). */
	private static void picco(final TestSingleplayerContext sp, final String quando) {
		double ms = sp.getServer().computeOnServer(server -> java.util.Arrays.stream(server.getTickTimesNanos()).max().orElse(0L) / 1.0E6);
		SuperPistoni.LOGGER.info("[TEST PIRATI] {}: tick piu' lento {} ms", quando, ms);
		if (ms > 1000.0) {
			throw new AssertionError("Il gioco si blocca (" + quando + "): " + ms + " ms");
		}
	}

	private static boolean aBordo(final TestSingleplayerContext sp) {
		return sp.getServer().computeOnServer(server -> server.getPlayerList().getPlayers().getFirst().getVehicle() instanceof Nave);
	}

	private static Vec3 posizione(final TestSingleplayerContext sp) {
		return sp.getServer().computeOnServer(server -> server.overworld().getEntities(ModNave.NAVE, n -> true).stream().findFirst().map(n -> n.position()).orElse(null));
	}

	/** Un mare 140x140 profondo 3 con un'isola di sabbia ed erba, una palma, il falo' e due letti. */
	private static void mare(final ServerLevel level, final BlockPos o) {
		BlockState acqua = Blocks.WATER.defaultBlockState();
		for (int x = -70; x <= 70; x++) {
			for (int z = -70; z <= 70; z++) {
				double d = Math.sqrt(x * x + z * z);
				boolean riva = Math.abs(x) == 70 || Math.abs(z) == 70;
				level.setBlock(o.offset(x, -3, z), Blocks.SAND.defaultBlockState(), FLAGS);
				for (int y = -2; y <= 0; y++) {
					level.setBlock(o.offset(x, y, z), riva || d < 10.5 - y ? (y == 0 && d < 7.5 ? Blocks.GRASS_BLOCK : Blocks.SAND).defaultBlockState() : acqua, FLAGS);
				}
			}
		}
		for (int y = 1; y <= 5; y++) {
			level.setBlock(o.offset(-5, y, 3), ModMare.TRONCO_DI_PALMA.defaultBlockState(), FLAGS);
		}
		level.setBlock(o.offset(-5, 6, 3), ModMare.CIMA_DI_PALMA.defaultBlockState(), FLAGS);
		level.setBlock(o.offset(-1, 1, 2), Blocks.CAMPFIRE.defaultBlockState(), FLAGS);
	}
}
