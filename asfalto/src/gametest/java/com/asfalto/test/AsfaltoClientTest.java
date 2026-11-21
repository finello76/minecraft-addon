package com.asfalto.test;

import com.asfalto.Asfalto;
import com.asfalto.AsfaltoRigaBlock;
import com.asfalto.CartelloBlock;
import com.asfalto.LampioneBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import java.util.Locale;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Test "visivo": costruisce un incrocio di due strade a due corsie (riga tratteggiata in mezzo, riga continua ai bordi,
 * asfalto nell'incrocio) e scatta screenshot in build/run/clientGameTest/screenshots.
 */
public class AsfaltoClientTest implements FabricClientGameTest {
	private static final int MEZZA = 12;

	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext sp = context.worldBuilder().create()) {
			sp.getConnection().waitForChunksRender();
			BlockPos feet = sp.getServer().computeOnServer(server -> server.getPlayerList().getPlayers().getFirst().blockPosition());
			sp.getServer().runCommand("gamemode creative @p");
			sp.getServer().runCommand("time set noon");
			sp.getServer().runCommand("weather clear");
			sp.getServer().runCommand("gamerule advance_time false");

			// incrocio 14 blocchi davanti (a sud); strada larga 5: continua | asfalto | tratteggiata | asfalto | continua
			BlockPos centro = feet.offset(0, -1, 14);
			sp.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				for (int a = -MEZZA; a <= MEZZA; a++) {
					for (int b = -2; b <= 2; b++) {
						// strada nord-sud (riga lungo z) e strada est-ovest (riga lungo x)
						level.setBlockAndUpdate(centro.offset(b, 0, a), pezzo(b, Direction.Axis.Z));
						level.setBlockAndUpdate(centro.offset(a, 0, b), pezzo(b, Direction.Axis.X));
					}
				}
				// in mezzo all'incrocio solo asfalto
				for (int x = -2; x <= 2; x++) {
					for (int z = -2; z <= 2; z++) {
						level.setBlockAndUpdate(centro.offset(x, 0, z), Asfalto.ASFALTO.defaultBlockState());
					}
				}
				// toglie erba alta e fiori sopra la strada
				for (int x = -MEZZA; x <= MEZZA; x++) {
					for (int z = -MEZZA; z <= MEZZA; z++) {
						if (Math.abs(x) <= 2 || Math.abs(z) <= 2) {
							for (int y = 1; y <= 4; y++) {
								level.setBlockAndUpdate(centro.offset(x, y, z), Blocks.AIR.defaultBlockState());
							}
						}
					}
				}
			});
			// arredo stradale: lampioni sui bordi con il braccio sopra la strada, cartelli, jersey
			sp.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				BlockPos s = centro.above();
				// lampioni lungo la strada nord-sud, a ovest (braccio verso est) e a est (braccio verso ovest)
				for (int z : new int[] { -10, -5, 5, 10 }) {
					lampione(level, s.offset(-3, 0, z), Direction.EAST);
					lampione(level, s.offset(3, 0, z + 2), Direction.WEST);
				}
				// cartelli girati verso chi arriva da nord (guardano a nord)
				cartello(level, s.offset(4, 0, -9), Asfalto.CARTELLO_CURVA, Direction.NORTH, false);
				cartello(level, s.offset(-4, 0, -7), Asfalto.CARTELLO_PARCHEGGIO, Direction.NORTH, false);
				cartello(level, s.offset(4, 0, -4), Asfalto.CARTELLO_DIVIETO, Direction.NORTH, false);
				cartello(level, s.offset(-4, 0, -3), Asfalto.CARTELLO_SENSO_UNICO, Direction.NORTH, false);
				cartello(level, s.offset(-6, 0, -3), Asfalto.CARTELLO_SENSO_UNICO, Direction.NORTH, true);
				cartello(level, s.offset(6, 0, -9), Asfalto.CARTELLO_CURVA, Direction.NORTH, true);
				// jersey: grigio sul bordo della strada est-ovest, rossi e bianchi alternati sull'altro lato
				for (int x = 4; x <= MEZZA; x++) {
					level.setBlockAndUpdate(s.offset(x, 0, -3), Asfalto.JERSEY.defaultBlockState().setValue(AsfaltoRigaBlock.AXIS, Direction.Axis.X));
					level.setBlockAndUpdate(s.offset(-x, 0, 3), ((x % 2 == 0) ? Asfalto.JERSEY_ROSSO : Asfalto.JERSEY_BIANCO).defaultBlockState()
						.setValue(AsfaltoRigaBlock.AXIS, Direction.Axis.X));
				}
			});

			Vec3 c = Vec3.atCenterOf(centro);
			shot(context, sp, c.add(-9, 9, -11), c, "a_incrocio");
			shot(context, sp, c.add(0, 3.5, -11), c.add(0, 0, 6), "b_al_volante");
			shot(context, sp, c.add(0.5, 26, 0.5), c.add(0.5, 0, 0.6), "c_dall_alto");
			shot(context, sp, c.add(1, 2.6, -14), c.add(2, 1.8, -7), "d_cartelli");
			shot(context, sp, c.add(-10, 3, -6), c.add(-6, 1, 2), "e_jersey");

			// di notte i lampioni si accendono (controllano ogni 2 secondi)
			sp.getServer().runCommand("time set midnight");
			context.waitTicks(60);
			shot(context, sp, c.add(0, 3.5, -16), c.add(0, 0, 4), "f_notte");
			shot(context, sp, c.add(-9, 9, -11), c, "g_notte_dall_alto");
		}
	}

	private static void lampione(ServerLevel level, BlockPos base, Direction braccio) {
		BlockState s = Asfalto.LAMPIONE.defaultBlockState().setValue(LampioneBlock.FACING, braccio);
		level.setBlockAndUpdate(base, s);
		for (int i = 1; i < LampioneBlock.ALTEZZA - 1; i++) {
			level.setBlockAndUpdate(base.above(i), s.setValue(LampioneBlock.PEZZO, LampioneBlock.Pezzo.PALO));
		}
		level.setBlockAndUpdate(base.above(LampioneBlock.ALTEZZA - 1), s.setValue(LampioneBlock.PEZZO, LampioneBlock.Pezzo.TESTA));
	}

	private static void cartello(ServerLevel level, BlockPos pos, Block cartello, Direction verso, boolean specchio) {
		BlockState s = cartello.defaultBlockState().setValue(CartelloBlock.FACING, verso).setValue(CartelloBlock.SPECCHIO, specchio);
		level.setBlockAndUpdate(pos, s);
		level.setBlockAndUpdate(pos.above(), s.setValue(CartelloBlock.HALF, DoubleBlockHalf.UPPER));
	}

	/** b = posizione di traverso alla strada (-2..2): righe continue ai bordi, tratteggiata in mezzo. */
	private static BlockState pezzo(int b, Direction.Axis asse) {
		if (b == 0) {
			return Asfalto.RIGA_TRATTEGGIATA.defaultBlockState().setValue(AsfaltoRigaBlock.AXIS, asse);
		}
		if (Math.abs(b) == 2) {
			return Asfalto.RIGA_CONTINUA.defaultBlockState().setValue(AsfaltoRigaBlock.AXIS, asse);
		}
		return Asfalto.ASFALTO.defaultBlockState();
	}

	/** Mette la telecamera in {@code eye} (in volo) puntata verso {@code target} e scatta. */
	private static void shot(ClientGameTestContext context, TestSingleplayerContext sp, Vec3 eye, Vec3 target, String name) {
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
		sp.getConnection().waitForChunksRender();
		context.takeScreenshot("asfalto_" + name);
	}
}
