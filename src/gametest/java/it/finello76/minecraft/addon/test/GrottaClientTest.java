package it.finello76.minecraft.addon.test;

import it.finello76.minecraft.addon.SuperPistoni;
import it.finello76.minecraft.addon.pirata.BauleDelTesoroBlockEntity;
import it.finello76.minecraft.addon.pirata.Grotta;
import it.finello76.minecraft.addon.pirata.ModPirati;
import it.finello76.minecraft.addon.pirata.Valuta;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Foto della grotta sul mare con la nave, del nascondiglio e del passaggio segreto, in anteprime/grotta_*.png. */
public class GrottaClientTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		try (TestSingleplayerContext sp = context.worldBuilder().create()) {
			sp.getConnection().waitForChunksRender();
			for (String c : new String[] {"gamemode creative @p", "time set noon", "weather clear", "gamerule advance_time false", "gamerule spawn_mobs false", "gamerule random_tick_speed 0"}) {
				sp.getServer().runCommand(c);
			}
			BlockPos o = sp.getServer().computeOnServer(server -> server.getPlayerList().getPlayers().getFirst().blockPosition().offset(0, 14, 0));
			sp.getServer().runCommand("tp @p " + o.getX() + " " + (o.getY() + 20) + " " + (o.getZ() + 20));
			context.waitTicks(20);
			BlockPos dove = o.offset(0, 1, 20);
			List<String> fatti = sp.getServer().computeOnServer(server -> costruisci(server.overworld(), o, dove, false));
			SuperPistoni.LOGGER.info("[TEST GROTTA] foto: {}", fatti);
			context.waitTicks(20);
			context.runOnClient(client -> {
				if (!client.gui.hud.isHidden()) {
					client.gui.hud.toggle();
				}
			});
			Grotta g = sp.getServer().computeOnServer(server -> ((BauleDelTesoroBlockEntity) server.overworld().getBlockEntity(dove)).grotta());
			Vec3 bocca = punto(g, g.canale() / 2.0 + 1.0, 4.0, 0.0);
			NaveClientTest.shot(context, sp, punto(g, g.canale() / 2.0 - 9.0, 13.0, -24.0), bocca, "grotta_a_dal_mare");
			NaveClientTest.shot(context, sp, punto(g, g.canale() + 2.0, 4.2, g.lunga() - 2.0), punto(g, g.canale() / 2.0, 3.0, 3.0), "grotta_b_dentro");
			NaveClientTest.shot(context, sp, punto(g, g.canale() / 2.0 + 1.0, 3.4, g.lunga() - 6.0), punto(g, g.canale() / 2.0 + 2.0, 1.5, g.lunga()), "grotta_c_fondo");
			NaveClientTest.shot(context, sp, punto(g, (g.canale() + 3) / 2.0, 2.4, g.lunga() + 1.3), punto(g, (g.canale() + 3) / 2.0, 1.2, g.lunga() + 3.0), "grotta_d_nascondiglio");
			NaveClientTest.shot(context, sp, Vec3.atCenterOf(dove).add(-34, 34, 24), Vec3.atCenterOf(o).add(2, 2, 6), "grotta_e_dall_alto");
			Vec3[] cunicolo = sp.getServer().computeOnServer(server -> {
				List<BlockPos> torce = new ArrayList<>();
				for (BlockPos pos : BlockPos.betweenClosed(o.offset(-60, -9, -30), o.offset(60, -2, 60))) {
					if (server.overworld().getBlockState(pos).is(Blocks.WALL_TORCH)) {
						torce.add(pos.immutable());
					}
				}
				return torce.stream().map(Vec3::atBottomCenterOf).toArray(Vec3[]::new);
			});
			if (cunicolo.length > 1) {
				NaveClientTest.shot(context, sp, cunicolo[0].add(0, 0.6, 0), cunicolo[1], "grotta_f_cunicolo");
			}
			// i blocchi di monete, in fila sul prato
			sp.getServer().runOnServer(server -> {
				for (int i = 0; i < 9; i++) {
					server.overworld().setBlockAndUpdate(o.offset(30 + i, 1, 40), ModPirati.BLOCCHI_DI_MONETE.get(i).defaultBlockState());
				}
			});
			NaveClientTest.shot(context, sp, Vec3.atBottomCenterOf(o).add(34, 4.2, 35), Vec3.atBottomCenterOf(o).add(34, 1.2, 40), "monete_blocchi");

			// dentro una collina che c'e' gia'
			BlockPos o2 = o.offset(300, 0, 0);
			BlockPos dove2 = o2.offset(30, 1, 20);
			sp.getServer().runCommand("tp @p " + o2.getX() + " " + (o2.getY() + 40) + " " + (o2.getZ() + 10));
			context.waitTicks(60);
			List<String> scavati = sp.getServer().computeOnServer(server -> costruisci(server.overworld(), o2, dove2, true));
			SuperPistoni.LOGGER.info("[TEST GROTTA] foto collina: {}", scavati);
			context.waitTicks(20);
			Grotta g2 = sp.getServer().computeOnServer(server -> ((BauleDelTesoroBlockEntity) server.overworld().getBlockEntity(dove2)).grotta());
			NaveClientTest.shot(context, sp, punto(g2, g2.canale() / 2.0 - 12.0, 15.0, -28.0), punto(g2, g2.canale() / 2.0 + 1.0, 6.0, 2.0), "grotta_g_collina");
			NaveClientTest.shot(context, sp, punto(g2, g2.canale() + 2.0, 4.2, g2.lunga() - 2.0), punto(g2, g2.canale() / 2.0, 3.0, 3.0), "grotta_h_collina_dentro");
		}
	}

	/** Un punto della grotta (nel suo sistema) nel mondo. */
	private static Vec3 punto(final Grotta g, final double x, final double y, final double z) {
		Vec3 a = Vec3.atCenterOf(g.nelMondo(BlockPos.ZERO));
		Vec3 ex = Vec3.atCenterOf(g.nelMondo(new BlockPos(1, 0, 0))).subtract(a);
		Vec3 ez = Vec3.atCenterOf(g.nelMondo(new BlockPos(0, 0, 1))).subtract(a);
		return a.add(ex.scale(x)).add(ez.scale(z)).add(0.0, y - 0.5, 0.0);
	}

	private static List<String> costruisci(final ServerLevel level, final BlockPos o, final BlockPos dove, final boolean collina) {
		for (int x = -75; x <= 75; x++) {
			for (int z = -75; z <= 60; z++) {
				boolean terra = z >= 6 + (int) (Math.sin(x * 0.15) * 2.5);
				for (int y = -10; y <= 0; y++) {
					level.setBlock(o.offset(x, y, z), (y < -3 ? Blocks.STONE : terra ? (y == 0 && z > 10 ? Blocks.GRASS_BLOCK : Blocks.SAND) : y == -3 ? Blocks.SAND : Blocks.WATER).defaultBlockState(), Block.UPDATE_CLIENTS);
				}
			}
		}
		if (collina) {
			// una collina che c'e' gia', a picco sul mare
			for (int x = -40; x <= 20; x++) {
				for (int z = 4; z <= 55; z++) {
					int alta = (int) Math.min(24, 33 - Math.sqrt((x + 12) * (x + 12) * 0.8 + (z - 24) * (z - 24)) * 1.25 + Math.sin(x * 0.5) * 1.5 + Math.cos(z * 0.6) * 1.2);
					for (int y = 1; y <= alta; y++) {
						level.setBlock(o.offset(x, y, z), (y == alta ? Blocks.GRASS_BLOCK : y > alta - 4 ? Blocks.DIRT : Blocks.STONE).defaultBlockState(), Block.UPDATE_CLIENTS);
					}
				}
			}
		}
		level.setBlockAndUpdate(dove, ModPirati.BAULE_DEL_TESORO.defaultBlockState());
		BauleDelTesoroBlockEntity baule = (BauleDelTesoroBlockEntity) level.getBlockEntity(dove);
		int[] quante = collina ? new int[] {0, 60, 30} : new int[] {45, 230, 45};
		int posto = 0;
		for (Valuta v : Valuta.values()) {
			for (int n = quante[v.ordinal()]; n > 0; n -= 64) {
				baule.setItem(posto++, new ItemStack(v.moneta(), Math.min(64, n)));
			}
		}
		List<String> fatti = new ArrayList<>();
		for (int n = 0; n < 8 && baule.progetta(level); n++) {
			String tipo = baule.casa().tipo() + ":" + baule.casa().totale();
			for (int k = 0; k < 20000 && baule.casa() != null; k++) {
				baule.costruisci(level, baule.casa().daMettere().getFirst());
			}
			fatti.add(tipo);
		}
		return fatti;
	}
}
