package com.asfalto.test;

import com.asfalto.Asfalto;
import com.asfalto.AsfaltoRigaBlock;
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
			Vec3 c = Vec3.atCenterOf(centro);
			shot(context, sp, c.add(-9, 9, -11), c, "a_incrocio");
			shot(context, sp, c.add(0, 3.5, -11), c.add(0, 0, 6), "b_al_volante");
			shot(context, sp, c.add(0.5, 26, 0.5), c.add(0.5, 0, 0.6), "c_dall_alto");
		}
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
