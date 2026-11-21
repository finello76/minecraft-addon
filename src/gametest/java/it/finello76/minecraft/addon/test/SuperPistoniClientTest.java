package it.finello76.minecraft.addon.test;

import it.finello76.minecraft.addon.ModBlocks;
import it.finello76.minecraft.addon.SuperPistoni;
import it.finello76.minecraft.addon.block.GentlePistonBlock;
import it.finello76.minecraft.addon.block.MultiArmPistonBlock;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import it.finello76.minecraft.addon.piston.Elevator;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Test "visivo": apre il gioco, costruisce una vetrina con tutti i blocchi del mod e scatta degli screenshot
 * (in build/run/clientGameTest/screenshots) da spenti e da accesi, per controllare modelli e texture.
 */
public class SuperPistoniClientTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext sp = context.worldBuilder().create()) {
			sp.getConnection().waitForChunksRender();

			BlockPos feet = sp.getServer().computeOnServer(server -> server.getPlayerList().getPlayers().getFirst().blockPosition());
			BlockPos origin = feet.offset(0, 0, 10);

			sp.getServer().runCommand("gamemode creative @p");
			sp.getServer().runCommand("time set noon");
			sp.getServer().runCommand("weather clear");
			String[] items = {"superpistoni:pistone_tre_lati", "superpistoni:pistone_due_lati", "superpistoni:pistone_angolo",
				"superpistoni:pistone_delicato", "superpistoni:super_colla", "minecraft:sticky_piston"};
			for (int i = 0; i < items.length; i++) {
				sp.getServer().runCommand("item replace entity @p hotbar." + i + " with " + items[i]);
			}
			sp.getServer().runOnServer(server -> buildShowcase(server.overworld(), origin));
			context.waitTicks(10);

			Vec3 center = Vec3.atBottomCenterOf(origin).add(1, 0.5, 0);
			shot(context, sp, center.add(0, 7, -11), center, "a_vetrina_spenti");
			shot(context, sp, at(origin, -9).add(3.5, 3, -4), at(origin, -9), "b_tre_lati_spento");
			shot(context, sp, at(origin, 8).add(-2.5, 2.5, -3.5), at(origin, 8), "c_delicato_spento");

			sp.getServer().runOnServer(server -> power(server.overworld(), origin));
			context.waitTicks(20);

			shot(context, sp, center.add(0, 7, -11), center, "d_vetrina_accesi");
			shot(context, sp, at(origin, -9).add(3.5, 3, -4), at(origin, -9), "e_tre_lati_acceso");
			shot(context, sp, at(origin, -3).add(3.5, 3, -4), at(origin, -3), "f_due_lati_acceso");
			shot(context, sp, at(origin, 3).add(3.5, 3, -4), at(origin, 3), "g_angolo_acceso");
			shot(context, sp, at(origin, 8).add(-2.5, 2.5, -3.5), at(origin, 8).add(0, 0, -1), "h_delicato_acceso");
			shot(context, sp, at(origin, 12).add(-3, 3, -4), at(origin, 12).add(0, 0, -1), "i_colla_acceso");

			// ascensore: cabina con piattaforma incollata, pulsanti Su e Giu', due piani
			BlockPos cabin = origin.offset(0, 0, 8);
			sp.getServer().runOnServer(server -> buildElevator(server.overworld(), cabin));
			context.waitTicks(5);
			Vec3 elevatorView = Vec3.atCenterOf(cabin).add(0, 2, 0);
			shot(context, sp, elevatorView.add(4.5, 2.5, 5), elevatorView, "j_ascensore_piano1");
			sp.getServer().runOnServer(server -> Elevator.call(server.overworld(), cabin.north().above(5)));
			context.waitTicks(2);
			context.takeScreenshot("superpistoni_k_ascensore_chiamato");
			context.waitTicks(40);
			sp.getConnection().waitForChunksRender();
			context.takeScreenshot("superpistoni_l_ascensore_piano2");

			int dropped = sp.getServer().computeOnServer(server -> server.overworld()
				.getEntitiesOfClass(ItemEntity.class, new AABB(origin).inflate(20)).size());
			SuperPistoni.LOGGER.info("[TEST VISIVO] oggetti caduti a terra vicino alla vetrina: {}", dropped);
			if (dropped > 0) {
				throw new AssertionError("Sono caduti " + dropped + " oggetti: qualcosa si e' rotto");
			}
		}
	}

	private static Vec3 at(BlockPos origin, int dx) {
		return Vec3.atCenterOf(origin.offset(dx, 0, 0));
	}

	/** Mette la telecamera in {@code eye} (in volo, senza cadere) puntata verso {@code target} e scatta. */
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
		sp.getServer().runCommand(String.format(java.util.Locale.ROOT, "tp @p %.2f %.2f %.2f %.1f %.1f", eye.x, eye.y - 1.62, eye.z, yaw, pitch));
		context.waitTicks(10);
		sp.getConnection().waitForChunksRender();
		context.takeScreenshot("superpistoni_" + name);
	}

	private static BlockState multi(Block block) {
		return block.defaultBlockState().setValue(MultiArmPistonBlock.FACING, Direction.NORTH);
	}

	/** Pistoni rivolti verso la telecamera (nord): sinistra = est, destra = ovest. */
	private static void buildShowcase(ServerLevel level, BlockPos o) {
		BlockPos tre = o.offset(-9, 0, 0);
		level.setBlockAndUpdate(tre, multi(ModBlocks.PISTONE_TRE_LATI));
		level.setBlockAndUpdate(tre.north(), Blocks.STONE.defaultBlockState());
		level.setBlockAndUpdate(tre.east(), Blocks.GOLD_BLOCK.defaultBlockState());
		level.setBlockAndUpdate(tre.west(), Blocks.DIAMOND_BLOCK.defaultBlockState());

		BlockPos due = o.offset(-3, 0, 0);
		level.setBlockAndUpdate(due, multi(ModBlocks.PISTONE_DUE_LATI));
		level.setBlockAndUpdate(due.east(), Blocks.GOLD_BLOCK.defaultBlockState());
		level.setBlockAndUpdate(due.west(), Blocks.DIAMOND_BLOCK.defaultBlockState());

		BlockPos angolo = o.offset(3, 0, 0);
		level.setBlockAndUpdate(angolo, multi(ModBlocks.PISTONE_ANGOLO));
		level.setBlockAndUpdate(angolo.north(), Blocks.STONE.defaultBlockState());
		level.setBlockAndUpdate(angolo.east(), Blocks.GOLD_BLOCK.defaultBlockState());

		BlockPos delicato = o.offset(8, 0, 0);
		level.setBlockAndUpdate(delicato, ModBlocks.PISTONE_DELICATO.defaultBlockState().setValue(GentlePistonBlock.FACING, Direction.NORTH));
		level.setBlockAndUpdate(delicato.north(), Blocks.STONE.defaultBlockState());
		level.setBlockAndUpdate(delicato.north().above(), Blocks.REDSTONE_TORCH.defaultBlockState());

		// pistone appiccicoso vanilla con la super colla che si porta dietro un blocco di miele
		BlockPos vanilla = o.offset(12, 0, 0);
		level.setBlockAndUpdate(vanilla, Blocks.STICKY_PISTON.defaultBlockState().setValue(PistonBaseBlock.FACING, Direction.NORTH));
		level.setBlockAndUpdate(vanilla.north(), ModBlocks.SUPER_COLLA.defaultBlockState());
		level.setBlockAndUpdate(vanilla.north().above(), Blocks.HONEY_BLOCK.defaultBlockState());
	}

	private static void buildElevator(ServerLevel level, BlockPos cabin) {
		level.setBlockAndUpdate(cabin, ModBlocks.CABINA_ASCENSORE.defaultBlockState());
		level.setBlockAndUpdate(cabin.west(), ModBlocks.SUPER_COLLA.defaultBlockState());
		level.setBlockAndUpdate(cabin.east(), ModBlocks.SUPER_COLLA.defaultBlockState());
		level.setBlockAndUpdate(cabin.west().above(), floorButton(ModBlocks.PULSANTE_SU));
		level.setBlockAndUpdate(cabin.east().above(), floorButton(ModBlocks.PULSANTE_GIU));
		// pianti nella "parete" a nord: piano terra e 4 blocchi piu' su, con una colonna di mattoni a reggerli
		for (int y = 1; y <= 6; y++) {
			BlockPos wall = cabin.north().above(y);
			level.setBlockAndUpdate(wall, (y == 1 || y == 5) ? ModBlocks.PIANO_ASCENSORE.defaultBlockState() : Blocks.STONE_BRICKS.defaultBlockState());
		}
	}

	private static BlockState floorButton(Block button) {
		return button.defaultBlockState().setValue(ButtonBlock.FACE, AttachFace.FLOOR).setValue(ButtonBlock.FACING, Direction.SOUTH);
	}

	private static void power(ServerLevel level, BlockPos o) {
		for (int dx : new int[] {-9, -3, 3, 8, 12}) {
			level.setBlockAndUpdate(o.offset(dx, 0, 1), Blocks.REDSTONE_BLOCK.defaultBlockState());
		}
	}
}
