package it.finello76.minecraft.addon.test;

import it.finello76.minecraft.addon.ModBlocks;
import it.finello76.minecraft.addon.block.LongPistonBlock;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.phys.Vec3;

/** Foto del pistone appiccicoso 1-2-3-4 (chiuso, in movimento, aperto) e controllo che gioco e server vedano gli stessi blocchi. */
public class PistoneLungoClientTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext sp = context.worldBuilder().create()) {
			sp.getConnection().waitForChunksRender();
			sp.getServer().runCommand("gamemode creative @p");
			sp.getServer().runCommand("time set noon");
			sp.getServer().runCommand("weather clear");
			sp.getServer().runCommand("item replace entity @p hotbar.4 with superpistoni:pistone_lungo");
			BlockPos o = sp.getServer().computeOnServer(server -> server.getPlayerList().getPlayers().getFirst().blockPosition()).offset(0, 0, 8);

			// quattro pistoni affiancati, uno per lunghezza, che spingono verso est; la leva e' dietro
			sp.getServer().runOnServer(server -> {
				for (int n = 1; n <= 4; n++) {
					BlockPos base = o.offset(-3, 0, (4 - n) * 2);
					server.overworld().setBlockAndUpdate(base, piston(Direction.EAST, n));
					server.overworld().setBlockAndUpdate(base.east(), Blocks.GOLD_BLOCK.defaultBlockState());
					server.overworld().setBlockAndUpdate(base.west(), Blocks.LEVER.defaultBlockState().setValue(LeverBlock.FACE, AttachFace.WALL).setValue(LeverBlock.FACING, Direction.WEST));
				}
			});
			Vec3 view = Vec3.atCenterOf(o).add(-0.5, 0, 2);
			look(context, sp, view.add(-0.5, 3.5, -5), view);
			context.waitTicks(40);
			shot(context, sp, "a_spenti");
			levers(sp, o);
			context.waitTicks(4);
			context.takeScreenshot("lungo_b_escono");
			context.waitTicks(20);
			shot(context, sp, "c_accesi");
			compare(context, sp, o);
			levers(sp, o);
			for (int i = 1; i <= 6; i++) {
				context.waitTicks(2);
				context.takeScreenshot("lungo_d_rientrano_" + i);
			}
			context.waitTicks(16);
			shot(context, sp, "e_di_nuovo_spenti");
			compare(context, sp, o);

			// i sei versi, chiusi e aperti
			BlockPos far = o.offset(0, 4, 24);
			sp.getServer().runOnServer(server -> {
				int i = 0;
				for (Direction front : Direction.values()) {
					for (int open = 0; open <= 1; open++) {
						BlockPos base = far.offset(i * 4 - 10, open * 4 - 2, 0);
						server.overworld().setBlockAndUpdate(base, piston(front, open + 1));
						if (open == 1) {
							server.overworld().setBlockAndUpdate(base.relative(front.getOpposite()), Blocks.REDSTONE_BLOCK.defaultBlockState());
						}
					}
					i++;
				}
			});
			context.waitTicks(20);
			look(context, sp, Vec3.atCenterOf(far).add(0, 3, -13), Vec3.atCenterOf(far));
			shot(context, sp, "f_versi_da_nord");
			look(context, sp, Vec3.atCenterOf(far).add(0, -1, 13), Vec3.atCenterOf(far));
			shot(context, sp, "g_versi_da_sud");
		}
	}

	private static BlockState piston(Direction front, int length) {
		return ModBlocks.PISTONE_LUNGO.defaultBlockState().setValue(LongPistonBlock.FACING, front).setValue(LongPistonBlock.LENGTH, length);
	}

	private static void levers(TestSingleplayerContext sp, BlockPos o) {
		sp.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			for (int n = 1; n <= 4; n++) {
				BlockPos pos = o.offset(-4, 0, (4 - n) * 2);
				((LeverBlock) Blocks.LEVER).pull(level.getBlockState(pos), level, pos, null);
			}
		});
	}

	/** Il client rifa' da solo i movimenti: alla fine deve vedere gli stessi blocchi del server. */
	private static void compare(ClientGameTestContext context, TestSingleplayerContext sp, BlockPos o) {
		for (BlockPos p : BlockPos.betweenClosed(o.offset(-4, 0, 0), o.offset(4, 0, 6))) {
			BlockPos pos = p.immutable();
			BlockState server = sp.getServer().computeOnServer(s -> s.overworld().getBlockState(pos));
			BlockState client = context.computeOnClient(mc -> mc.level.getBlockState(pos));
			if (server != client) {
				throw new AssertionError("In " + pos.subtract(o) + " il server ha " + server + " ma il gioco vede " + client);
			}
		}
	}

	private static void shot(ClientGameTestContext context, TestSingleplayerContext sp, String name) {
		sp.getConnection().waitForChunksRender();
		context.takeScreenshot("lungo_" + name);
	}

	private static void look(ClientGameTestContext context, TestSingleplayerContext sp, Vec3 eye, Vec3 target) {
		Vec3 d = target.subtract(eye);
		float yaw = (float) Math.toDegrees(Math.atan2(-d.x, d.z));
		float pitch = (float) -Math.toDegrees(Math.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)));
		sp.getServer().runOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			player.getAbilities().flying = true;
			player.onUpdateAbilities();
		});
		sp.getServer().runCommand(String.format(java.util.Locale.ROOT, "tp @p %.3f %.3f %.3f %.2f %.2f", eye.x, eye.y - 1.62, eye.z, yaw, pitch));
		context.waitTicks(10);
	}
}
