package it.finello76.minecraft.addon.test;

import it.finello76.minecraft.addon.ModBlocks;
import it.finello76.minecraft.addon.block.StickyCubeBlock;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Test del cubo appiccicoso. Parte da (3, 1, 1) e "avanti" e' il sud: si clicca sulla faccia nord, quella dietro. */
public class CuboAppiccicosoGameTests {
	private static final BlockPos START = new BlockPos(3, 1, 1);
	private static final int TRAVEL = 25;

	private static BlockState cube(Direction front) {
		return ModBlocks.CUBO_APPICCICOSO.defaultBlockState().setValue(StickyCubeBlock.FACING, front);
	}

	private static void floor(GameTestHelper h) {
		for (int x = 1; x <= 5; x++) {
			for (int z = 0; z <= 7; z++) {
				h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
			}
		}
	}

	/** Clicca il numero sulla faccia nord: chi la guarda ha l'ovest a destra. */
	private static void press(GameTestHelper h, BlockPos pos, int number, boolean sneaking) {
		Player player = h.makeMockPlayer(GameType.CREATIVE);
		player.setShiftKeyDown(sneaking);
		BlockPos abs = h.absolutePos(pos);
		Vec3 hit = Vec3.atCenterOf(abs).add(number % 2 == 1 ? 0.25 : -0.25, number <= 2 ? 0.25 : -0.25, -0.5);
		h.useBlock(pos, player, new BlockHitResult(hit, Direction.NORTH, abs, false));
	}

	private static void number(GameTestHelper h, int number) {
		floor(h);
		h.setBlock(START, cube(Direction.SOUTH));
		h.setBlock(START.west(), Blocks.COBBLESTONE);
		h.startSequence()
			.thenExecuteAfter(2, () -> press(h, START, number, false))
			.thenIdle(TRAVEL)
			.thenExecute(() -> {
				BlockPos arrived = START.south(number);
				h.assertBlockPresent(ModBlocks.CUBO_APPICCICOSO, arrived);
				h.assertBlockProperty(arrived, StickyCubeBlock.STEPS, number);
				h.assertBlockProperty(arrived, StickyCubeBlock.MOVING, false);
				h.assertBlockPresent(Blocks.AIR, START);
				// pavimento e pareti restano al loro posto
				h.assertBlockPresent(Blocks.STONE, START.below());
				h.assertBlockPresent(Blocks.COBBLESTONE, START.west());
			})
			.thenSucceed();
	}

	@GameTest(maxTicks = 60)
	public void uno(GameTestHelper h) {
		number(h, 1);
	}

	@GameTest(maxTicks = 60)
	public void due(GameTestHelper h) {
		number(h, 2);
	}

	@GameTest(maxTicks = 60)
	public void tre(GameTestHelper h) {
		number(h, 3);
	}

	@GameTest(maxTicks = 60)
	public void quattro(GameTestHelper h) {
		number(h, 4);
	}

	/** Spinge il blocco davanti e, accovacciati, se lo riporta indietro. */
	@GameTest(maxTicks = 100)
	public void spingeERiportaIndietro(GameTestHelper h) {
		floor(h);
		h.setBlock(START, cube(Direction.SOUTH));
		h.setBlock(START.south(), Blocks.GOLD_BLOCK);
		h.startSequence()
			.thenExecuteAfter(2, () -> press(h, START, 3, false))
			.thenIdle(TRAVEL)
			.thenExecute(() -> {
				h.assertBlockPresent(ModBlocks.CUBO_APPICCICOSO, START.south(3));
				h.assertBlockPresent(Blocks.GOLD_BLOCK, START.south(4));
				press(h, START.south(3), 3, true);
			})
			.thenIdle(TRAVEL)
			.thenExecute(() -> {
				h.assertBlockPresent(ModBlocks.CUBO_APPICCICOSO, START);
				h.assertBlockPresent(Blocks.GOLD_BLOCK, START.south());
				h.assertBlockPresent(Blocks.AIR, START.south(4));
			})
			.thenSucceed();
	}

	/** Contro l'ossidiana si ferma prima, senza restare "in viaggio". */
	@GameTest(maxTicks = 60)
	public void siFermaSeBloccato(GameTestHelper h) {
		floor(h);
		h.setBlock(START, cube(Direction.SOUTH));
		h.setBlock(START.south(3), Blocks.OBSIDIAN);
		h.startSequence()
			.thenExecuteAfter(2, () -> press(h, START, 4, false))
			.thenIdle(TRAVEL)
			.thenExecute(() -> {
				h.assertBlockPresent(ModBlocks.CUBO_APPICCICOSO, START.south(2));
				h.assertBlockProperty(START.south(2), StickyCubeBlock.MOVING, false);
				h.assertBlockPresent(Blocks.OBSIDIAN, START.south(3));
			})
			.thenSucceed();
	}

	/** Un pulsante appoggiato sul cubo lo fa partire, viaggia con lui, torna su e funziona anche la seconda volta. */
	@GameTest(maxTicks = 120)
	public void pulsanteCheViaggia(GameTestHelper h) {
		floor(h);
		h.setBlock(START, cube(Direction.SOUTH).setValue(StickyCubeBlock.STEPS, 2));
		h.setBlock(START.above(), Blocks.STONE_BUTTON.defaultBlockState().setValue(ButtonBlock.FACE, AttachFace.FLOOR));
		h.startSequence()
			.thenExecuteAfter(2, () -> h.pressButton(START.above()))
			.thenIdle(TRAVEL)
			.thenExecute(() -> {
				h.assertBlockPresent(ModBlocks.CUBO_APPICCICOSO, START.south(2));
				h.assertBlockProperty(START.south(2).above(), ButtonBlock.POWERED, false);
				h.pressButton(START.south(2).above());
			})
			.thenIdle(TRAVEL)
			.thenExecute(() -> {
				h.assertBlockPresent(ModBlocks.CUBO_APPICCICOSO, START.south(4));
				h.assertBlockPresent(Blocks.STONE_BUTTON, START.south(4).above());
				h.assertEntityNotPresent(EntityTypes.ITEM);
			})
			.thenSucceed();
	}

	/** Una leva accesa che viaggia col cubo lo fa partire una volta sola. */
	@GameTest(maxTicks = 100)
	public void levaUnaVoltaSola(GameTestHelper h) {
		floor(h);
		h.setBlock(START, cube(Direction.SOUTH));
		h.setBlock(START.above(), Blocks.LEVER.defaultBlockState().setValue(LeverBlock.FACE, AttachFace.FLOOR));
		h.startSequence()
			.thenExecuteAfter(2, () -> h.useBlock(START.above()))
			.thenIdle(TRAVEL * 2)
			.thenExecute(() -> {
				h.assertBlockPresent(ModBlocks.CUBO_APPICCICOSO, START.south());
				h.assertBlockProperty(START.south(), StickyCubeBlock.MOVING, false);
				h.assertBlockProperty(START.south().above(), LeverBlock.POWERED, true);
			})
			.thenSucceed();
	}

	/** Il pulsante sul blocco portato davanti alla faccia verde lo fa tornare indietro. */
	@GameTest(maxTicks = 60)
	public void pulsanteDavantiTornaIndietro(GameTestHelper h) {
		floor(h);
		BlockPos cube = START.south(3);
		h.setBlock(cube, cube(Direction.SOUTH).setValue(StickyCubeBlock.STEPS, 3));
		h.setBlock(cube.south(), Blocks.GOLD_BLOCK);
		h.setBlock(cube.south().above(), Blocks.STONE_BUTTON.defaultBlockState().setValue(ButtonBlock.FACE, AttachFace.FLOOR));
		h.startSequence()
			.thenExecuteAfter(2, () -> h.pressButton(cube.south().above()))
			.thenIdle(TRAVEL)
			.thenExecute(() -> {
				h.assertBlockPresent(ModBlocks.CUBO_APPICCICOSO, START);
				h.assertBlockPresent(Blocks.GOLD_BLOCK, START.south());
				h.assertBlockPresent(Blocks.STONE_BUTTON, START.south().above());
				h.assertBlockProperty(START.south().above(), ButtonBlock.POWERED, false);
			})
			.thenSucceed();
	}

	/** Lo slime attaccato di lato viene con lui, all'andata e al ritorno, e chi sta sopra viaggia. */
	@GameTest(maxTicks = 100)
	public void portaSlimeEMaiale(GameTestHelper h) {
		// niente pavimento sotto: lo slime si attaccherebbe
		h.setBlock(START, cube(Direction.SOUTH));
		h.setBlock(START.west(), Blocks.SLIME_BLOCK);
		h.setBlock(START.west(2), Blocks.GOLD_BLOCK);
		Pig pig = h.spawnWithNoFreeWill(EntityTypes.PIG, new Vec3(3.5, 2.0, 1.5));
		h.startSequence()
			.thenExecuteAfter(5, () -> press(h, START, 4, false))
			.thenIdle(TRAVEL)
			.thenExecute(() -> {
				h.assertBlockPresent(ModBlocks.CUBO_APPICCICOSO, START.south(4));
				h.assertBlockPresent(Blocks.SLIME_BLOCK, START.west().south(4));
				h.assertBlockPresent(Blocks.GOLD_BLOCK, START.west(2).south(4));
				double z = h.absolutePos(START.south(4)).getZ() + 0.5;
				h.assertTrue(Math.abs(pig.getZ() - z) < 0.4, "il maiale doveva viaggiare sul cubo (dz=" + (pig.getZ() - z) + ")");
				press(h, START.south(4), 4, true);
			})
			.thenIdle(TRAVEL)
			.thenExecute(() -> {
				h.assertBlockPresent(ModBlocks.CUBO_APPICCICOSO, START);
				h.assertBlockPresent(Blocks.SLIME_BLOCK, START.west());
				h.assertBlockPresent(Blocks.GOLD_BLOCK, START.west(2));
			})
			.thenSucceed();
	}

	/** Funziona anche in verticale. */
	@GameTest(maxTicks = 100)
	public void inVerticale(GameTestHelper h) {
		h.setBlock(START, cube(Direction.UP));
		h.startSequence()
			.thenExecuteAfter(2, () -> press(h, START, 3, false))
			.thenIdle(TRAVEL)
			.thenExecute(() -> {
				h.assertBlockPresent(ModBlocks.CUBO_APPICCICOSO, START.above(3));
				press(h, START.above(3), 2, true);
			})
			.thenIdle(TRAVEL)
			.thenExecute(() -> h.assertBlockPresent(ModBlocks.CUBO_APPICCICOSO, START.above()))
			.thenSucceed();
	}
}
