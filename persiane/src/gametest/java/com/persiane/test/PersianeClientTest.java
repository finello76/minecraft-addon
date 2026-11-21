package com.persiane.test;

import com.persiane.Persiane;
import com.persiane.PersianaBlock;
import java.util.Locale;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.Vec3;

/**
 * Test "visivo": costruisce una facciata con sei finestre e le persiane nei vari stati, scatta degli screenshot
 * (in build/run/clientGameTest/screenshots) e poi apre davvero una persiana col tasto destro.
 */
public class PersianeClientTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext sp = context.worldBuilder().create()) {
			sp.getConnection().waitForChunksRender();

			BlockPos feet = sp.getServer().computeOnServer(server -> server.getPlayerList().getPlayers().getFirst().blockPosition());
			sp.getServer().runCommand("gamemode creative @p");
			sp.getServer().runCommand("time set noon");
			sp.getServer().runCommand("weather clear");
			sp.getServer().runCommand("gamerule advance_time false");

			// il muro sta a sud del giocatore (z piu' grande), le persiane guardano a nord verso di lui
			BlockPos o = feet.offset(-8, 0, 10);
			int w = o.getZ();
			int y = o.getY() + 2;
			sp.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				riempi(level, o.offset(-4, 0, -16), o.offset(22, 8, 4), Blocks.AIR.defaultBlockState());
				riempi(level, o.offset(-4, -1, -16), o.offset(22, -1, 4), Blocks.GRASS_BLOCK.defaultBlockState());
				riempi(level, o, o.offset(18, 5, 0), Blocks.SMOOTH_SANDSTONE.defaultBlockState());
				// davanzali sotto le finestre
				for (int x : new int[] {1, 2, 5, 6, 9, 12, 14, 17}) {
					level.setBlockAndUpdate(new BlockPos(o.getX() + x, y - 1, w), Blocks.STONE_BRICKS.defaultBlockState());
				}
				// A e B: finestre larghe due con vetri; C e D: strette con vetro; E e F: buchi senza vetro
				for (int x : new int[] {1, 2, 5, 6, 9, 12}) {
					riempi(level, new BlockPos(o.getX() + x, y, w), new BlockPos(o.getX() + x, y + 1, w), Blocks.GLASS_PANE.defaultBlockState());
				}
				for (int x : new int[] {14, 17}) {
					riempi(level, new BlockPos(o.getX() + x, y, w), new BlockPos(o.getX() + x, y + 1, w), Blocks.AIR.defaultBlockState());
				}
				// A: due ante verdi chiuse
				metti(level, at(o, 1, y, w - 1), Persiane.PERSIANA_VERDE, DoorHingeSide.RIGHT, false, false);
				metti(level, at(o, 2, y, w - 1), Persiane.PERSIANA_VERDE, DoorHingeSide.LEFT, false, false);
				// B: due ante verdi aperte, piatte sul muro ai lati
				metti(level, at(o, 4, y, w - 1), Persiane.PERSIANA_VERDE, DoorHingeSide.RIGHT, true, false);
				metti(level, at(o, 7, y, w - 1), Persiane.PERSIANA_VERDE, DoorHingeSide.LEFT, true, false);
				// C: marrone chiusa; D: marrone aperta
				metti(level, at(o, 9, y, w - 1), Persiane.PERSIANA_MARRONE, DoorHingeSide.LEFT, false, false);
				metti(level, at(o, 11, y, w - 1), Persiane.PERSIANA_MARRONE, DoorHingeSide.RIGHT, true, false);
				// E: bianca incassata nel buco, chiusa; F: bianca incassata, aperta sul muro
				metti(level, new BlockPos(o.getX() + 14, y, w), Persiane.PERSIANA_BIANCA, DoorHingeSide.LEFT, false, true);
				metti(level, at(o, 16, y, w - 1), Persiane.PERSIANA_BIANCA, DoorHingeSide.RIGHT, true, true);

				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				player.getInventory().setItem(0, new ItemStack(Persiane.PERSIANA_VERDE));
				player.getInventory().setItem(1, new ItemStack(Persiane.PERSIANA_MARRONE));
				player.getInventory().setItem(2, new ItemStack(Persiane.PERSIANA_BIANCA));
				player.getInventory().setSelectedSlot(3);
			});
			context.waitTicks(5);

			Vec3 centro = new Vec3(o.getX() + 9.5, y + 1, w);
			shot(context, sp, centro.add(0, 1.5, -17), centro, "a_facciata");
			shot(context, sp, new Vec3(o.getX() - 3, y + 2.5, w - 7), new Vec3(o.getX() + 5, y + 1, w), "b_di_lato");
			Vec3 finestraA = new Vec3(o.getX() + 2, y + 1, w);
			shot(context, sp, finestraA.add(-1.2, 0.6, -2.8), finestraA, "c_vicino_chiuse");
			Vec3 finestraB = new Vec3(o.getX() + 6, y + 1, w);
			shot(context, sp, finestraB.add(1.6, 0.4, -3.2), finestraB, "d_vicino_aperte");
			// da dietro il muro (da "dentro casa") attraverso i vetri
			shot(context, sp, finestraA.add(0.5, 0.2, 3.5), finestraA, "e_da_dentro");
			Vec3 incassate = new Vec3(o.getX() + 15.5, y + 1, w);
			shot(context, sp, incassate.add(-2.5, 0.8, -4), incassate, "f_incassate");

			// clic veri col tasto destro sulla persiana marrone chiusa (C): si apre verso est...
			BlockPos c = at(o, 9, y, w - 1);
			Vec3 occhi = new Vec3(o.getX() + 9.5, y + 0.4, w - 3.5);
			clickDestro(context, sp, occhi, Vec3.atCenterOf(c.above()));
			context.waitTicks(5);
			controlla(sp, at(o, 10, y, w - 1), Persiane.PERSIANA_MARRONE, true);
			controllaVuoto(sp, c);
			shot(context, sp, new Vec3(o.getX() + 10, y + 1.5, w - 6), new Vec3(o.getX() + 10, y + 1, w), "g_dopo_il_clic");
			// ...e cliccandola di nuovo, ora che e' sul muro, torna sulla finestra
			clickDestro(context, sp, occhi, Vec3.atCenterOf(at(o, 10, y, w - 1)).add(0, 0.5, 0.3));
			context.waitTicks(5);
			controlla(sp, c, Persiane.PERSIANA_MARRONE, false);

			// un clic su un'anta della finestra A le apre tutte e due
			Vec3 occhiA = new Vec3(o.getX() + 2, y + 0.4, w - 3.5);
			clickDestro(context, sp, occhiA, Vec3.atCenterOf(at(o, 1, y, w - 1).above()));
			context.waitTicks(5);
			controlla(sp, at(o, 0, y, w - 1), Persiane.PERSIANA_VERDE, true);
			controlla(sp, at(o, 3, y, w - 1), Persiane.PERSIANA_VERDE, true);
			shot(context, sp, centro.add(0, 1.5, -17), centro, "h_facciata_dopo");
		}
	}

	private static BlockPos at(BlockPos o, int x, int y, int z) {
		return new BlockPos(o.getX() + x, y, z);
	}

	private static void metti(ServerLevel level, BlockPos basso, Block persiana, DoorHingeSide cardini, boolean aperta, boolean incassata) {
		BlockState s = persiana.defaultBlockState()
			.setValue(PersianaBlock.FACING, Direction.NORTH)
			.setValue(PersianaBlock.HINGE, cardini)
			.setValue(PersianaBlock.OPEN, aperta)
			.setValue(PersianaBlock.INCASSATA, incassata);
		level.setBlockAndUpdate(basso, s.setValue(PersianaBlock.HALF, DoubleBlockHalf.LOWER));
		level.setBlockAndUpdate(basso.above(), s.setValue(PersianaBlock.HALF, DoubleBlockHalf.UPPER));
	}

	private static void riempi(ServerLevel level, BlockPos da, BlockPos a, BlockState stato) {
		for (BlockPos p : BlockPos.betweenClosed(da, a)) {
			level.setBlock(p, stato, 2);
		}
	}

	private static void controlla(TestSingleplayerContext sp, BlockPos basso, Block persiana, boolean aperta) {
		String errore = sp.getServer().computeOnServer(server -> {
			BlockState s = server.overworld().getBlockState(basso);
			BlockState sopra = server.overworld().getBlockState(basso.above());
			if (!s.is(persiana) || !sopra.is(persiana) || s.getValue(PersianaBlock.OPEN) != aperta) {
				return s + " / " + sopra;
			}
			return null;
		});
		check(errore == null, "In " + basso + " doveva esserci la persiana " + (aperta ? "aperta" : "chiusa") + ", invece " + errore);
		Persiane.LOGGER.info("[TEST VISIVO] persiana {} in {}", aperta ? "aperta" : "chiusa", basso);
	}

	private static void controllaVuoto(TestSingleplayerContext sp, BlockPos basso) {
		boolean vuoto = sp.getServer().computeOnServer(server -> server.overworld().getBlockState(basso).isAir() && server.overworld().getBlockState(basso.above()).isAir());
		check(vuoto, "In " + basso + " doveva essere vuoto");
	}

	private static void check(boolean condizione, String messaggio) {
		if (!condizione) {
			throw new AssertionError(messaggio);
		}
	}

	/** Mette il giocatore fermo in {@code occhi}, lo fa guardare il bersaglio e preme il tasto destro del mouse. */
	private static void clickDestro(ClientGameTestContext context, TestSingleplayerContext sp, Vec3 occhi, Vec3 bersaglio) {
		teleport(context, sp, occhi, bersaglio);
		context.getInput().pressKey(options -> options.keyUse);
	}

	/** Mette la telecamera in {@code eye} (in volo, senza cadere) puntata verso {@code target} e scatta. */
	private static void shot(ClientGameTestContext context, TestSingleplayerContext sp, Vec3 eye, Vec3 target, String name) {
		teleport(context, sp, eye, target);
		sp.getConnection().waitForChunksRender();
		context.takeScreenshot("persiane_" + name);
	}

	private static void teleport(ClientGameTestContext context, TestSingleplayerContext sp, Vec3 eye, Vec3 target) {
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
		context.waitTicks(10);
	}
}
