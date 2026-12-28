package it.finello76.minecraft.addon.test;

import it.finello76.minecraft.addon.SuperPistoni;
import it.finello76.minecraft.addon.nave.PezzoNaveBlock;
import it.finello76.minecraft.addon.pirata.BauleDelTesoroBlockEntity;
import it.finello76.minecraft.addon.pirata.CasaPirati;
import it.finello76.minecraft.addon.pirata.ModPirati;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * Test "visivo" del tesoro: il baule chiuso, di fianco e aperto con le monete; i pirati che lo trovano e costruiscono; una
 * tenda, una casetta e la casa grande finite. Foto in anteprime/tesoro_*.png.
 */
public class TesoroClientTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		try (TestSingleplayerContext sp = context.worldBuilder().create()) {
			sp.getConnection().waitForChunksRender();
			for (String c : new String[] {"gamemode creative @p", "time set noon", "weather clear", "gamerule advance_time false", "gamerule spawn_mobs false"}) {
				sp.getServer().runCommand(c);
			}
			BlockPos feet = sp.getServer().computeOnServer(server -> server.getPlayerList().getPlayers().getFirst().blockPosition());
			BlockPos o = feet.offset(0, 0, 8);
			sp.getServer().runOnServer(server -> {
				for (int i = 0; i < 4; i++) {
					server.overworld().setBlockAndUpdate(o.offset(i * 2 - 3, 0, 0), ModPirati.BAULE_DEL_TESORO.defaultBlockState()
						.setValue(PezzoNaveBlock.FACING, new Direction[] {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST}[i]));
				}
			});
			context.waitTicks(5);
			context.runOnClient(client -> {
				if (!client.gui.hud.isHidden()) {
					client.gui.hud.toggle();
				}
			});
			Vec3 c = Vec3.atBottomCenterOf(o);
			NaveClientTest.shot(context, sp, c.add(-4.4, 1.5, -1.9), c.add(-3, 0.45, 0), "tesoro_a_chiuso");
			NaveClientTest.shot(context, sp, c.add(0, 2.4, -3.8), c.add(0, 0.3, 0), "tesoro_b_quattro_versi");
			sp.getServer().runOnServer(server -> {
				for (int i = 0; i < 4; i++) {
					BauleDelTesoroBlockEntity baule = (BauleDelTesoroBlockEntity) server.overworld().getBlockEntity(o.offset(i * 2 - 3, 0, 0));
					if (i != 1) {
						baule.setItem(0, new ItemStack(ModPirati.MONETA_D_ORO, 40));
					}
					baule.startOpen(server.getPlayerList().getPlayers().getFirst());
				}
			});
			context.waitTicks(15);
			NaveClientTest.shot(context, sp, c.add(0, 2.6, -3.6), c.add(0, 0.4, 0), "tesoro_c_aperti");
			NaveClientTest.shot(context, sp, c.add(-3.9, 2.0, -1.8), c.add(-3, 0.5, 0), "tesoro_d_aperto");
			sp.getServer().runOnServer(server -> {
				for (int i = 0; i < 4; i++) {
					server.overworld().setBlockAndUpdate(o.offset(i * 2 - 3, 0, 0), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
				}
			});

			// i pirati costruiscono una taverna a due piani: si fotografano i lavori
			BlockPos t = o.offset(0, 0, 20);
			casa(context, sp, t, 75, 5, "TAVERNA");
			context.waitTicks(300);
			CasaPirati.Pianta pianta = sp.getServer().computeOnServer(server -> ((BauleDelTesoroBlockEntity) server.overworld().getBlockEntity(t)).pianta());
			Vec3 v = new Vec3((pianta.scatola().minX() + pianta.scatola().maxX() + 1) / 2.0, t.getY(), (pianta.scatola().minZ() + pianta.scatola().maxZ() + 1) / 2.0);
			NaveClientTest.shot(context, sp, v.add(-12, 9, -10), v.add(0, 1, 0), "tesoro_e_lavori_a");
			avanti(context, sp, t, 0.45);
			context.waitTicks(200);
			NaveClientTest.shot(context, sp, v.add(-13, 13, -11), v.add(0, 4, 0), "tesoro_e_lavori_b");
			avanti(context, sp, t, 0.75);
			context.waitTicks(200);
			NaveClientTest.shot(context, sp, v.add(-13, 16, -11), v.add(0, 7, 0), "tesoro_e_lavori_c");
			finita(context, sp, t, "tesoro_f_taverna", 13);

			Object[][] case_ = { { 2, "TENDA", "tesoro_h_tenda", 7 }, { 6, "TETTOIA", "tesoro_i_tettoia", 8 }, { 12, "TAVERNA", "tesoro_j_casetta", 9 }, { 40, "TORRE", "tesoro_k_torre", 17 },
				{ 62, "NAVE", "tesoro_l_nave", 17 }, { 120, "NAVE", "tesoro_m_nave_grande", 21 }, { 190, "TAVERNA", "tesoro_n_taverna_grande", 23 } };
			for (int i = 0; i < case_.length; i++) {
				BlockPos qui = o.offset(80 + i % 3 * 70, 0, 20 + i / 3 * 70);
				casa(context, sp, qui, (Integer) case_[i][0], 0, (String) case_[i][1]);
				finita(context, sp, qui, (String) case_[i][2], (Integer) case_[i][3]);
			}
		}
	}

	/** Mette i cubi (tutti insieme, per fare presto) fino a questa parte della casa. */
	private static void avanti(final ClientGameTestContext context, final TestSingleplayerContext sp, final BlockPos t, final double quanto) {
		sp.getServer().runOnServer(server -> {
			BauleDelTesoroBlockEntity baule = (BauleDelTesoroBlockEntity) server.overworld().getBlockEntity(t);
			for (int n = 0; n < 6000 && baule.casa() != null && baule.casa().mancano() > baule.casa().totale() * (1.0 - quanto); n++) {
				baule.costruisci(server.overworld(), baule.casa().daMettere().get(n % baule.casa().daMettere().size()));
			}
		});
		context.waitTicks(10);
	}

	/** Finisce la casa e la fotografa da fuori e da dentro, al piano terra e a quello di sopra. */
	private static void finita(final ClientGameTestContext context, final TestSingleplayerContext sp, final BlockPos t, final String nome, final int lontano) {
		sp.getServer().runOnServer(server -> server.overworld().getEntities(ModPirati.PIRATA, p -> true).forEach(p -> p.discard()));
		avanti(context, sp, t, 1.0);
		CasaPirati.Pianta pianta = sp.getServer().computeOnServer(server -> {
			BauleDelTesoroBlockEntity baule = (BauleDelTesoroBlockEntity) server.overworld().getBlockEntity(t);
			SuperPistoni.LOGGER.info("[TEST TESORO] {}: mancano {}, avanzano {} monete", nome, baule.casa() == null ? 0 : baule.casa().mancano(), baule.monete());
			return baule.casa() == null ? baule.pianta() : null;
		});
		if (pianta == null) {
			throw new AssertionError("La casa dei pirati non e' finita: " + nome);
		}
		context.waitTicks(20);
		Direction fuori = pianta.davanti();
		Direction lato = fuori.getClockWise();
		Vec3 porta = Vec3.atBottomCenterOf(pianta.porta());
		Vec3 centro = new Vec3((pianta.scatola().minX() + pianta.scatola().maxX() + 1) / 2.0, porta.y + (pianta.scatola().maxY() - porta.y) * 0.4, (pianta.scatola().minZ() + pianta.scatola().maxZ() + 1) / 2.0);
		NaveClientTest.shot(context, sp, centro.add(fuori.getStepX() * lontano + lato.getStepX() * lontano * 0.7, lontano * 0.35, fuori.getStepZ() * lontano + lato.getStepZ() * lontano * 0.7), centro, nome);
		if (pianta.piani() == 0) {
			return;
		}
		Vec3 dentro = porta.add(-fuori.getStepX() * 1.8, 1.9, -fuori.getStepZ() * 1.8);
		NaveClientTest.shot(context, sp, dentro, dentro.add(-fuori.getStepX() * 5, -1.0, -fuori.getStepZ() * 5), nome + "_dentro");
		if (pianta.piani() > 1) {
			NaveClientTest.shot(context, sp, dentro.add(0, 4.2, 0), dentro.add(-fuori.getStepX() * 5, 3.0, -fuori.getStepZ() * 5), nome + "_sopra");
		}
	}

	/** Mette il baule con le monete, la casa da fare di quel tipo e i pirati li' accanto. */
	private static void casa(final ClientGameTestContext context, final TestSingleplayerContext sp, final BlockPos t, final int monete, final int pirati, final String tipo) {
		sp.getServer().runCommand("tp @p " + (t.getX() - 14) + " " + (t.getY() + 12) + " " + (t.getZ() - 14));
		context.waitTicks(20);
		sp.getServer().runOnServer(server -> {
			var level = server.overworld();
			level.getEntities(ModPirati.PIRATA, p -> true).forEach(p -> p.discard());
			level.setBlockAndUpdate(t, ModPirati.BAULE_DEL_TESORO.defaultBlockState());
			BauleDelTesoroBlockEntity baule = (BauleDelTesoroBlockEntity) level.getBlockEntity(t);
			for (int n = monete, i = 0; n > 0; n -= 64, i++) {
				baule.setItem(i, new ItemStack(ModPirati.MONETA_D_ORO, Math.min(64, n)));
			}
			if (!baule.progetta(level, tipo) || !baule.casa().tipo().equals(tipo)) {
				throw new AssertionError("Doveva essere " + tipo);
			}
			for (int i = 0; i < pirati; i++) {
				ModPirati.PIRATA.spawn(level, t.offset(i - 2, 0, -3), EntitySpawnReason.SPAWN_ITEM_USE);
			}
		});
		context.waitTicks(5);
	}
}
