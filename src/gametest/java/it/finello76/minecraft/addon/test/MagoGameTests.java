package it.finello76.minecraft.addon.test;

import it.finello76.minecraft.addon.mago.CuboFluttuanteBlockEntity;
import it.finello76.minecraft.addon.mago.ModMago;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.WallTorchBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.AABB;

/** Test automatici del bastone magico, in un ambiente di test tutto suo (la cupola e' larga e toccherebbe gli altri test). */
@SuppressWarnings("removal")
public class MagoGameTests {
	private static final String AMBIENTE = "superpistoni-test:mago";
	/** Dove sta il mago: in mezzo al prato (l'erba e' a y=2). */
	private static final BlockPos MAGO = new BlockPos(4, 3, 4);

	private static void check(GameTestHelper h, boolean condition, String message) {
		h.assertTrue(condition, Component.literal(message));
	}

	/** Un praticello 8x8 con terra sotto e un muro di mattoni alto tre, con una torcia, davanti al mago. */
	private static void prato(GameTestHelper h) {
		for (int x = 0; x < 8; x++) {
			for (int z = 0; z < 8; z++) {
				h.setBlock(new BlockPos(x, 1, z), Blocks.DIRT);
				h.setBlock(new BlockPos(x, 2, z), Blocks.GRASS_BLOCK);
			}
		}
		for (int x = 2; x <= 6; x++) {
			for (int y = 3; y <= 5; y++) {
				h.setBlock(new BlockPos(x, y, 6), Blocks.BRICKS);
			}
		}
		h.setBlock(new BlockPos(6, 4, 5), Blocks.WALL_TORCH.defaultBlockState().setValue(WallTorchBlock.FACING, Direction.NORTH));
		h.setBlock(new BlockPos(1, 3, 3), Blocks.CHEST);
		h.setBlock(new BlockPos(3, 3, 1), Blocks.POPPY);
		h.setBlock(new BlockPos(5, 3, 1), Blocks.TALL_GRASS);
		h.setBlock(new BlockPos(5, 4, 1), Blocks.TALL_GRASS.defaultBlockState().setValue(DoublePlantBlock.HALF, DoubleBlockHalf.UPPER));
		h.setBlock(new BlockPos(1, 2, 5), Blocks.SAND);
		h.setBlock(new BlockPos(1, 3, 5), Blocks.SAND);
	}

	private static Map<BlockPos, BlockState> foto(GameTestHelper h) {
		Map<BlockPos, BlockState> foto = new HashMap<>();
		for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(0, 1, 0), new BlockPos(7, 7, 7))) {
			foto.put(pos.immutable(), h.getBlockState(pos));
		}
		return foto;
	}

	private static void uguale(GameTestHelper h, Map<BlockPos, BlockState> prima) {
		// (erba e terra si scambiano da sole, come sempre in Minecraft: l'erba al buio sotto al muro muore, la terra scoperta rinverdisce)
		foto(h).forEach((pos, stato) -> check(h, stato == prima.get(pos) || erbaOTerra(stato) && erbaOTerra(prima.get(pos)), "a " + pos.toShortString() + " doveva tornare " + prima.get(pos) + ", invece c'e' " + stato));
	}

	private static boolean erbaOTerra(BlockState stato) {
		return stato.is(Blocks.GRASS_BLOCK) || stato.is(Blocks.DIRT);
	}

	private static ServerPlayer mago(GameTestHelper h) {
		ServerPlayer player = h.makeMockServerPlayerInLevel();
		BlockPos p = h.absolutePos(MAGO);
		player.snapTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModMago.BASTONE_MAGICO));
		return player;
	}

	private static boolean inVolo(GameTestHelper h, int x, int y, int z) {
		return h.getBlockState(new BlockPos(x, y, z)).is(ModMago.CUBO_FLUTTUANTE);
	}

	@GameTest(maxTicks = 80, environment = AMBIENTE)
	public void iCubiSiAlzanoETornanoAlLoroPosto(GameTestHelper h) {
		prato(h);
		Map<BlockPos, BlockState> prima = foto(h);
		ServerPlayer player = mago(h);
		ServerLevel level = h.getLevel();
		h.runAfterDelay(6, () -> {
			check(h, inVolo(h, 4, 2, 1), "il terreno intorno doveva alzarsi");
			check(h, inVolo(h, 7, 2, 4), "anche il terreno di lato doveva alzarsi");
			check(h, h.getBlockState(new BlockPos(4, 2, 4)).is(Blocks.GRASS_BLOCK), "sotto i piedi il terreno doveva restare");
			check(h, h.getBlockState(new BlockPos(4, 1, 1)).is(Blocks.DIRT), "si doveva alzare solo lo strato di sopra");
			check(h, inVolo(h, 4, 3, 6) && inVolo(h, 3, 4, 6), "il muro doveva aprirsi");
			check(h, inVolo(h, 3, 3, 1) && inVolo(h, 3, 2, 1), "il fiore doveva volare col suo cubo");
			check(h, inVolo(h, 5, 3, 1) && inVolo(h, 5, 4, 1), "l'erba alta doveva volare tutta intera");
			// le cose delicate e quello che le regge
			check(h, h.getBlockState(new BlockPos(1, 3, 3)).is(Blocks.CHEST), "il baule non si doveva muovere");
			check(h, h.getBlockState(new BlockPos(1, 2, 3)).is(Blocks.GRASS_BLOCK), "il cubo sotto al baule doveva restare");
			check(h, h.getBlockState(new BlockPos(6, 4, 5)).is(Blocks.WALL_TORCH), "la torcia non si doveva muovere");
			check(h, h.getBlockState(new BlockPos(6, 4, 6)).is(Blocks.BRICKS), "il mattone con la torcia doveva restare");

			// si passa attraverso il muro aperto, ma sul terreno alzato si cammina lo stesso
			BlockPos muro = h.absolutePos(new BlockPos(4, 3, 6));
			AABB nelMuro = new AABB(muro.getX() + 0.2, muro.getY(), muro.getZ() + 0.2, muro.getX() + 0.8, muro.getY() + 1.8, muro.getZ() + 0.8);
			check(h, level.noCollision(player, nelMuro), "il mago doveva passare dove c'era il muro");
			check(h, !level.getPreMoveCollisions(player, nelMuro, player.position()).iterator().hasNext(), "il server doveva lasciarlo passare");
			BlockPos buca = h.absolutePos(new BlockPos(4, 2, 1));
			AABB sullaBuca = new AABB(buca.getX() + 0.2, buca.getY() + 0.9, buca.getZ() + 0.2, buca.getX() + 0.8, buca.getY() + 2.7, buca.getZ() + 0.8);
			check(h, !level.noCollision(player, sullaBuca), "sopra un cubo alzato si doveva poter camminare");

			player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		});
		h.runAfterDelay(30, () -> {
			uguale(h, prima);
			check(h, level.getEntitiesOfClass(ItemEntity.class, h.getBounds()).isEmpty(), "non doveva cadere nessun oggetto");
			h.succeed();
		});
	}

	@GameTest(maxTicks = 100, environment = AMBIENTE)
	public void iCubiNonMuranoNessunoENonSiPerdono(GameTestHelper h) {
		prato(h);
		Map<BlockPos, BlockState> prima = foto(h);
		ServerPlayer player = mago(h);
		BlockPos muro = new BlockPos(4, 3, 6);
		Zombie[] zombie = new Zombie[1];
		h.runAfterDelay(6, () -> {
			check(h, inVolo(h, 4, 3, 6), "il muro doveva aprirsi");
			zombie[0] = h.spawnWithNoFreeWill(EntityTypes.ZOMBIE, muro);
			zombie[0].setItemSlot(EquipmentSlot.HEAD, new ItemStack(ModMago.CAPPELLO_MAGO));

			// il cubo in volo si salva col mondo: se il gioco si chiude, si ritrova
			BlockEntity cubo = h.getLevel().getBlockEntity(h.absolutePos(muro));
			CompoundTag salvato = cubo.saveWithFullMetadata(h.getLevel().registryAccess());
			BlockEntity riletto = BlockEntity.loadStatic(cubo.getBlockPos(), cubo.getBlockState(), salvato, h.getLevel().registryAccess());
			check(h, riletto instanceof CuboFluttuanteBlockEntity c && c.blocco().is(Blocks.BRICKS), "il cubo in volo doveva essere salvato col mondo");

			// il mago va via lontano
			player.snapTo(player.getX(), player.getY() + 40.0, player.getZ());
		});
		h.runAfterDelay(35, () -> {
			check(h, inVolo(h, 4, 3, 6) && inVolo(h, 4, 4, 6), "il muro non doveva richiudersi sullo zombie");
			check(h, h.getBlockState(new BlockPos(2, 3, 6)).is(Blocks.BRICKS), "il resto del muro doveva tornare");
			zombie[0].discard();
		});
		h.runAfterDelay(45, () -> {
			uguale(h, prima);
			h.succeed();
		});
	}
}
