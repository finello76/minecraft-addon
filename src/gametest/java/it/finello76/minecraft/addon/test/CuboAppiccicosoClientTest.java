package it.finello76.minecraft.addon.test;

import it.finello76.minecraft.addon.ModBlocks;
import it.finello76.minecraft.addon.block.StickyCubeBlock;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Foto del cubo appiccicoso, e un clic vero sui numeri disegnati (disegno e punto cliccato devono corrispondere). */
public class CuboAppiccicosoClientTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext sp = context.worldBuilder().create()) {
			sp.getConnection().waitForChunksRender();
			sp.getServer().runCommand("gamemode creative @p");
			sp.getServer().runCommand("time set noon");
			sp.getServer().runCommand("weather clear");
			BlockPos o = sp.getServer().computeOnServer(server -> server.getPlayerList().getPlayers().getFirst().blockPosition()).offset(0, 0, 8);

			// i sei versi, visti da davanti-sopra e da dietro-sopra
			sp.getServer().runOnServer(server -> {
				int i = 0;
				for (Direction front : Direction.values()) {
					server.overworld().setBlockAndUpdate(o.offset(i * 2 - 5, 0, 0), cube(front, i % 4 + 1));
					i++;
				}
			});
			Vec3 row = Vec3.atCenterOf(o);
			shot(context, sp, row.add(0, 3.5, -6), row, "a_versi_da_nord");
			shot(context, sp, row.add(0, 3.5, 6), row, "b_versi_da_sud");

			// clic veri: dall'alto in diagonale su ogni numero della faccia dietro e di quella sopra
			for (int number = 1; number <= 4; number++) {
				for (boolean top : new boolean[] {false, true}) {
					for (Direction front : new Direction[] {Direction.SOUTH, Direction.EAST}) {
						int n = number;
						BlockPos pos = o.offset(0, 0, 12);
						sp.getServer().runOnServer(server -> {
							clear(server.overworld(), pos);
							server.overworld().setBlockAndUpdate(pos, cube(front, 1));
						});
						Vec3 forward = Vec3.atLowerCornerOf(front.getUnitVec3i());
						Vec3 right = Vec3.atLowerCornerOf(front.getClockWise().getUnitVec3i());
						double side = number % 2 == 0 ? 0.25 : -0.25;
						double high = number <= 2 ? 0.25 : -0.25;
						Vec3 center = Vec3.atCenterOf(pos);
						Vec3 target = top
							? center.add(right.scale(side)).add(forward.scale(high)).add(0, 0.5, 0)
							: center.add(right.scale(side)).add(0, high, 0).subtract(forward.scale(0.5));
						look(context, sp, center.subtract(forward.scale(2.2)).add(0, 1.8, 0), target);
						if (number == 3) {
							context.takeScreenshot("cubo_c_clic_" + (top ? "sopra_" : "dietro_") + front.getName());
						}
						context.getInput().pressKey(options -> options.keyUse);
						context.waitTicks(18);
						boolean arrived = sp.getServer().computeOnServer(server -> {
							var state = server.overworld().getBlockState(pos.relative(front, n));
							return state.is(ModBlocks.CUBO_APPICCICOSO) && state.getValue(StickyCubeBlock.STEPS) == n;
						});
						if (!arrived) {
							throw new AssertionError("Clic sul numero " + number + " (sopra=" + top + ", avanti=" + front + "): il cubo non e' arrivato dove doveva");
						}
					}
				}
			}

			// il cubo che spinge un blocco d'oro, a meta' strada
			BlockPos push = o.offset(0, 0, 12);
			sp.getServer().runOnServer(server -> {
				clear(server.overworld(), push);
				server.overworld().setBlockAndUpdate(push, cube(Direction.EAST, 4));
				server.overworld().setBlockAndUpdate(push.east(), Blocks.GOLD_BLOCK.defaultBlockState());
			});
			Vec3 view = Vec3.atCenterOf(push).add(2, 0, 0);
			shot(context, sp, view.add(-2.5, 2.5, -4), view, "d_spinta_prima");
			sp.getServer().runOnServer(server -> StickyCubeBlock.start(server.overworld(), push, server.overworld().getBlockState(push), 4, false));
			context.waitTicks(18);
			context.takeScreenshot("cubo_e_spinta_dopo");
		}
	}

	private static net.minecraft.world.level.block.state.BlockState cube(Direction front, int steps) {
		return ModBlocks.CUBO_APPICCICOSO.defaultBlockState().setValue(StickyCubeBlock.FACING, front).setValue(StickyCubeBlock.STEPS, steps);
	}

	private static void clear(ServerLevel level, BlockPos center) {
		for (BlockPos pos : BlockPos.betweenClosed(center.offset(-6, 0, -6), center.offset(6, 3, 6))) {
			level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
		}
	}

	private static void shot(ClientGameTestContext context, TestSingleplayerContext sp, Vec3 eye, Vec3 target, String name) {
		look(context, sp, eye, target);
		sp.getConnection().waitForChunksRender();
		context.takeScreenshot("cubo_" + name);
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
		context.waitTicks(8);
	}
}
