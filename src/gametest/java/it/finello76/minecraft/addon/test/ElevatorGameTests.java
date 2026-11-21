package it.finello76.minecraft.addon.test;

import it.finello76.minecraft.addon.ModBlocks;
import it.finello76.minecraft.addon.block.ElevatorCabinBlock;
import it.finello76.minecraft.addon.block.ElevatorFloorBlock;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.phys.Vec3;

/**
 * Test dell'ascensore a piani. La cabina sta nella colonna x=2, z=2; i blocchi Piano sono a est (x=3),
 * un blocco sopra la cabina quando e' ferma a quel piano.
 */
public class ElevatorGameTests {
	private static final int TRAVEL = 45;

	/** Chiamata dal piano di sopra (con un segnale redstone): la cabina sale con il maiale e lascia stare le pareti. */
	@GameTest(maxTicks = 150)
	public void chiamataInSalita(GameTestHelper h) {
		BlockPos cabin = new BlockPos(2, 1, 2);
		BlockPos floor1 = new BlockPos(3, 2, 2);
		BlockPos floor2 = new BlockPos(3, 6, 2);
		h.setBlock(cabin, ModBlocks.CABINA_ASCENSORE);
		h.setBlock(floor1, ModBlocks.PIANO_ASCENSORE);
		h.setBlock(floor2, ModBlocks.PIANO_ASCENSORE);
		// "pareti" attaccate alla cabina: non devono essere trascinate
		h.setBlock(cabin.north(), Blocks.STONE);
		h.setBlock(cabin.west(), Blocks.STONE);
		Pig pig = h.spawnWithNoFreeWill(EntityTypes.PIG, new Vec3(2.5, 2.0, 2.5));

		h.startSequence()
			.thenExecuteAfter(5, () -> h.setBlock(floor2.east(), Blocks.REDSTONE_BLOCK))
			.thenExecute(() -> h.assertBlockProperty(floor2, ElevatorFloorBlock.CALLED, true))
			.thenIdle(TRAVEL)
			.thenExecute(() -> {
				h.assertBlockPresent(ModBlocks.CABINA_ASCENSORE, new BlockPos(2, 5, 2));
				h.assertBlockProperty(new BlockPos(2, 5, 2), ElevatorCabinBlock.MOTION, ElevatorCabinBlock.Motion.STOPPED);
				h.assertBlockProperty(floor2, ElevatorFloorBlock.CALLED, false);
				h.assertBlockPresent(Blocks.AIR, cabin);
				h.assertBlockPresent(Blocks.STONE, cabin.north());
				h.assertBlockPresent(Blocks.STONE, cabin.west());
				double expectedY = h.absolutePos(new BlockPos(2, 6, 2)).getY();
				h.assertTrue(Math.abs(pig.getY() - expectedY) < 0.1, "il maiale doveva salire con la cabina (y=" + pig.getY() + ")");
			})
			.thenSucceed();
	}

	/** Pulsante Giu' sulla piattaforma (incollata con la super colla): scende di 5 blocchi, il maiale non si fa male. */
	@GameTest(maxTicks = 150)
	public void pulsanteGiuConPiattaformaEMaiale(GameTestHelper h) {
		BlockPos cabin = new BlockPos(2, 5, 2);
		BlockPos glue = cabin.west();
		BlockPos button = glue.above();
		h.setBlock(cabin, ModBlocks.CABINA_ASCENSORE);
		h.setBlock(glue, ModBlocks.SUPER_COLLA);
		h.setBlock(button, ModBlocks.PULSANTE_GIU.defaultBlockState().setValue(ButtonBlock.FACE, AttachFace.FLOOR).setValue(ButtonBlock.FACING, Direction.NORTH));
		h.setBlock(new BlockPos(3, 6, 2), ModBlocks.PIANO_ASCENSORE);
		h.setBlock(new BlockPos(3, 1, 2), ModBlocks.PIANO_ASCENSORE);
		Pig pig = h.spawnWithNoFreeWill(EntityTypes.PIG, new Vec3(2.5, 6.0, 2.5));

		h.startSequence()
			.thenExecuteAfter(5, () -> h.pressButton(button))
			// durante tutta la discesa il maiale resta appoggiato: non "cade" mai, nemmeno di poco
			.thenExecuteFor(TRAVEL, () -> h.assertTrue(pig.fallDistance < 0.05, "il maiale sta cadendo (fallDistance=" + pig.fallDistance + ")"))
			.thenExecute(() -> {
				BlockPos arrived = new BlockPos(2, 0, 2);
				h.assertBlockPresent(ModBlocks.CABINA_ASCENSORE, arrived);
				h.assertBlockPresent(ModBlocks.SUPER_COLLA, arrived.west());
				h.assertBlockPresent(ModBlocks.PULSANTE_GIU, arrived.west().above());
				h.assertBlockProperty(arrived.west().above(), ButtonBlock.POWERED, false);
				h.assertBlockPresent(Blocks.AIR, cabin);
				h.assertEntityNotPresent(EntityTypes.ITEM);
				double expectedY = h.absolutePos(new BlockPos(2, 1, 2)).getY();
				h.assertTrue(Math.abs(pig.getY() - expectedY) < 0.1, "il maiale doveva scendere con la cabina (y=" + pig.getY() + ")");
				h.assertTrue(pig.getHealth() >= pig.getMaxHealth(), "il maiale si e' fatto male scendendo (vita " + pig.getHealth() + ")");
			})
			.thenSucceed();
	}

	/** La piattaforma di colla non si porta dietro il pavimento su cui appoggia ne' le pareti che tocca. */
	@GameTest(maxTicks = 150)
	public void piattaformaNonStaccaPavimentoEPareti(GameTestHelper h) {
		BlockPos cabin = new BlockPos(2, 1, 2);
		BlockPos floor2 = new BlockPos(2, 6, 1);
		h.setBlock(cabin, ModBlocks.CABINA_ASCENSORE);
		h.setBlock(cabin.west(), ModBlocks.SUPER_COLLA);
		h.setBlock(cabin.east(), ModBlocks.SUPER_COLLA);
		h.setBlock(cabin.west().below(), Blocks.GRASS_BLOCK);
		h.setBlock(cabin.east().below(), Blocks.GRASS_BLOCK);
		h.setBlock(cabin.west(2), Blocks.STONE_BRICKS);
		h.setBlock(new BlockPos(2, 2, 1), ModBlocks.PIANO_ASCENSORE);
		h.setBlock(floor2, ModBlocks.PIANO_ASCENSORE);

		h.startSequence()
			.thenExecuteAfter(5, () -> h.setBlock(floor2.north(), Blocks.REDSTONE_BLOCK))
			.thenIdle(TRAVEL)
			.thenExecute(() -> {
				BlockPos arrived = new BlockPos(2, 5, 2);
				h.assertBlockPresent(ModBlocks.CABINA_ASCENSORE, arrived);
				h.assertBlockPresent(ModBlocks.SUPER_COLLA, arrived.west());
				h.assertBlockPresent(ModBlocks.SUPER_COLLA, arrived.east());
				h.assertBlockPresent(Blocks.GRASS_BLOCK, cabin.west().below());
				h.assertBlockPresent(Blocks.GRASS_BLOCK, cabin.east().below());
				h.assertBlockPresent(Blocks.STONE_BRICKS, cabin.west(2));
				h.assertBlockPresent(Blocks.AIR, arrived.west().below());
			})
			.thenSucceed();
	}

	/**
	 * Segnalato dall'utente: colla - cabina - colla, con del legno appoggiato sopra la colla. Scendendo il legno
	 * restava in aria: ora tutto quello che e' appoggiato sopra la piattaforma (anche una colonna) scende con lei,
	 * mentre la parete che tocca il legno resta ferma.
	 */
	@GameTest(maxTicks = 150)
	public void caricoSullaCollaScende(GameTestHelper h) {
		BlockPos cabin = new BlockPos(2, 4, 2);
		h.setBlock(cabin, ModBlocks.CABINA_ASCENSORE);
		h.setBlock(cabin.west(), ModBlocks.SUPER_COLLA);
		h.setBlock(cabin.east(), ModBlocks.SUPER_COLLA);
		h.setBlock(cabin.west().above(), Blocks.OAK_PLANKS);
		h.setBlock(cabin.east().above(), Blocks.OAK_PLANKS);
		h.setBlock(cabin.east().above(2), Blocks.GLASS);
		h.setBlock(cabin.west(2).above(), Blocks.STONE_BRICKS);
		BlockPos floorDown = new BlockPos(2, 1, 1);
		h.setBlock(new BlockPos(2, 5, 1), ModBlocks.PIANO_ASCENSORE);
		h.setBlock(floorDown, ModBlocks.PIANO_ASCENSORE);

		h.startSequence()
			.thenExecuteAfter(5, () -> h.setBlock(floorDown.north(), Blocks.REDSTONE_BLOCK))
			.thenIdle(TRAVEL)
			.thenExecute(() -> {
				BlockPos arrived = new BlockPos(2, 0, 2);
				h.assertBlockPresent(ModBlocks.CABINA_ASCENSORE, arrived);
				h.assertBlockPresent(Blocks.OAK_PLANKS, arrived.west().above());
				h.assertBlockPresent(Blocks.OAK_PLANKS, arrived.east().above());
				h.assertBlockPresent(Blocks.GLASS, arrived.east().above(2));
				h.assertBlockPresent(Blocks.AIR, cabin.west().above());
				h.assertBlockPresent(Blocks.AIR, cabin.east().above());
				h.assertBlockPresent(Blocks.AIR, cabin.east().above(2));
				h.assertBlockPresent(Blocks.STONE_BRICKS, cabin.west(2).above());
			})
			.thenSucceed();
	}

	/** Come sopra ma in salita: il carico sulla colla non blocca piu' la cabina. */
	@GameTest(maxTicks = 150)
	public void caricoSullaCollaSale(GameTestHelper h) {
		BlockPos cabin = new BlockPos(2, 0, 2);
		h.setBlock(cabin, ModBlocks.CABINA_ASCENSORE);
		h.setBlock(cabin.west(), ModBlocks.SUPER_COLLA);
		h.setBlock(cabin.east(), ModBlocks.SUPER_COLLA);
		h.setBlock(cabin.west().above(), Blocks.OAK_PLANKS);
		h.setBlock(cabin.east().above(), Blocks.OAK_PLANKS);
		h.setBlock(cabin.east().above(2), Blocks.GLASS);
		BlockPos floorUp = new BlockPos(2, 4, 1);
		h.setBlock(new BlockPos(2, 1, 1), ModBlocks.PIANO_ASCENSORE);
		h.setBlock(floorUp, ModBlocks.PIANO_ASCENSORE);

		h.startSequence()
			.thenExecuteAfter(5, () -> h.setBlock(floorUp.north(), Blocks.REDSTONE_BLOCK))
			.thenIdle(TRAVEL)
			.thenExecute(() -> {
				BlockPos arrived = new BlockPos(2, 3, 2);
				h.assertBlockPresent(ModBlocks.CABINA_ASCENSORE, arrived);
				h.assertBlockProperty(floorUp, ElevatorFloorBlock.CALLED, false);
				h.assertBlockPresent(Blocks.OAK_PLANKS, arrived.west().above());
				h.assertBlockPresent(Blocks.OAK_PLANKS, arrived.east().above());
				h.assertBlockPresent(Blocks.GLASS, arrived.east().above(2));
				h.assertBlockPresent(Blocks.AIR, cabin.west().above());
				h.assertBlockPresent(Blocks.AIR, cabin.east().above());
			})
			.thenSucceed();
	}

	/** Il carico non tocca mai il soffitto: la cabina si ferma un blocco prima e il soffitto resta al suo posto. */
	@GameTest(maxTicks = 150)
	public void caricoSiFermaSottoIlSoffitto(GameTestHelper h) {
		BlockPos cabin = new BlockPos(2, 0, 2);
		BlockPos ceiling = new BlockPos(1, 4, 2);
		BlockPos floorUp = new BlockPos(2, 6, 1);
		h.setBlock(cabin, ModBlocks.CABINA_ASCENSORE);
		h.setBlock(cabin.west(), ModBlocks.SUPER_COLLA);
		h.setBlock(cabin.west().above(), Blocks.OAK_PLANKS);
		h.setBlock(ceiling, Blocks.STONE);
		h.setBlock(new BlockPos(2, 1, 1), ModBlocks.PIANO_ASCENSORE);
		h.setBlock(floorUp, ModBlocks.PIANO_ASCENSORE);

		h.startSequence()
			.thenExecuteAfter(5, () -> h.setBlock(floorUp.north(), Blocks.REDSTONE_BLOCK))
			.thenIdle(TRAVEL)
			.thenExecute(() -> {
				BlockPos stopped = new BlockPos(2, 1, 2);
				h.assertBlockPresent(ModBlocks.CABINA_ASCENSORE, stopped);
				h.assertBlockProperty(stopped, ElevatorCabinBlock.MOTION, ElevatorCabinBlock.Motion.STOPPED);
				h.assertBlockProperty(floorUp, ElevatorFloorBlock.CALLED, false);
				h.assertBlockPresent(Blocks.OAK_PLANKS, new BlockPos(1, 2, 2));
				h.assertBlockPresent(Blocks.STONE, ceiling);
			})
			.thenSucceed();
	}

	/** Pulsante Su: va al piano successivo e si ferma li', anche se ce n'e' un altro piu' in alto. */
	@GameTest(maxTicks = 150)
	public void pulsanteSuSiFermaAlPianoSuccessivo(GameTestHelper h) {
		BlockPos cabin = new BlockPos(2, 0, 2);
		h.setBlock(cabin, ModBlocks.CABINA_ASCENSORE);
		h.setBlock(new BlockPos(3, 1, 2), ModBlocks.PIANO_ASCENSORE);
		h.setBlock(new BlockPos(3, 3, 2), ModBlocks.PIANO_ASCENSORE);
		h.setBlock(new BlockPos(3, 6, 2), ModBlocks.PIANO_ASCENSORE);
		BlockPos button = new BlockPos(1, 1, 2);
		h.setBlock(button.below(), Blocks.STONE);
		h.setBlock(button, ModBlocks.PULSANTE_SU.defaultBlockState().setValue(ButtonBlock.FACE, AttachFace.FLOOR).setValue(ButtonBlock.FACING, Direction.NORTH));

		h.startSequence()
			.thenExecuteAfter(5, () -> h.pressButton(button))
			.thenIdle(TRAVEL)
			.thenExecute(() -> {
				h.assertBlockPresent(ModBlocks.CABINA_ASCENSORE, new BlockPos(2, 2, 2));
				h.assertBlockProperty(new BlockPos(2, 2, 2), ElevatorCabinBlock.MOTION, ElevatorCabinBlock.Motion.STOPPED);
			})
			.thenSucceed();
	}

	/** Segnalato dall'utente: pulsante appoggiato su un blocco di legno accanto alla cabina (invece che sulla colla). */
	@GameTest(maxTicks = 150)
	public void pulsanteSuBloccoDiLegno(GameTestHelper h) {
		BlockPos cabin = new BlockPos(2, 0, 2);
		BlockPos wood = cabin.west();
		BlockPos button = wood.above();
		h.setBlock(cabin, ModBlocks.CABINA_ASCENSORE);
		h.setBlock(wood, Blocks.OAK_PLANKS);
		h.setBlock(button, ModBlocks.PULSANTE_SU.defaultBlockState().setValue(ButtonBlock.FACE, AttachFace.FLOOR).setValue(ButtonBlock.FACING, Direction.NORTH));
		h.setBlock(new BlockPos(3, 1, 2), ModBlocks.PIANO_ASCENSORE);
		h.setBlock(new BlockPos(3, 4, 2), ModBlocks.PIANO_ASCENSORE);
		// una "parete" che tocca la cabina, con un pulsante attaccato di lato (non sopra): deve restare ferma
		BlockPos wall = cabin.north();
		h.setBlock(wall, Blocks.STONE_BRICKS);
		h.setBlock(wall.north(), ModBlocks.PULSANTE_GIU.defaultBlockState().setValue(ButtonBlock.FACE, AttachFace.WALL).setValue(ButtonBlock.FACING, Direction.NORTH));

		h.startSequence()
			.thenExecuteAfter(5, () -> h.pressButton(button))
			.thenIdle(TRAVEL)
			.thenExecute(() -> {
				BlockPos arrived = new BlockPos(2, 3, 2);
				h.assertBlockPresent(ModBlocks.CABINA_ASCENSORE, arrived);
				h.assertBlockPresent(Blocks.OAK_PLANKS, arrived.west());
				h.assertBlockPresent(ModBlocks.PULSANTE_SU, arrived.west().above());
				h.assertBlockPresent(Blocks.AIR, wood);
				h.assertBlockPresent(Blocks.STONE_BRICKS, wall);
				h.assertBlockPresent(ModBlocks.PULSANTE_GIU, wall.north());
				h.assertEntityNotPresent(EntityTypes.ITEM);
			})
			.thenSucceed();
	}

	/** Come sopra ma in discesa, con il Pulsante Giu' sul blocco di legno. */
	@GameTest(maxTicks = 150)
	public void pulsanteGiuBloccoDiLegno(GameTestHelper h) {
		BlockPos cabin = new BlockPos(2, 3, 2);
		BlockPos wood = cabin.west();
		BlockPos button = wood.above();
		h.setBlock(cabin, ModBlocks.CABINA_ASCENSORE);
		h.setBlock(wood, Blocks.OAK_PLANKS);
		h.setBlock(button, ModBlocks.PULSANTE_GIU.defaultBlockState().setValue(ButtonBlock.FACE, AttachFace.FLOOR).setValue(ButtonBlock.FACING, Direction.NORTH));
		h.setBlock(new BlockPos(3, 4, 2), ModBlocks.PIANO_ASCENSORE);
		h.setBlock(new BlockPos(3, 1, 2), ModBlocks.PIANO_ASCENSORE);

		h.startSequence()
			.thenExecuteAfter(5, () -> h.pressButton(button))
			.thenIdle(TRAVEL)
			.thenExecute(() -> {
				BlockPos arrived = new BlockPos(2, 0, 2);
				h.assertBlockPresent(ModBlocks.CABINA_ASCENSORE, arrived);
				h.assertBlockPresent(Blocks.OAK_PLANKS, arrived.west());
				h.assertBlockPresent(ModBlocks.PULSANTE_GIU, arrived.west().above());
				h.assertEntityNotPresent(EntityTypes.ITEM);
			})
			.thenSucceed();
	}

	/** Se qualcosa blocca il vano la cabina non sfonda niente, resta ferma e la chiamata si spegne. */
	@GameTest(maxTicks = 150)
	public void ostacoloNelVano(GameTestHelper h) {
		BlockPos cabin = new BlockPos(2, 1, 2);
		BlockPos floor2 = new BlockPos(3, 6, 2);
		h.setBlock(cabin, ModBlocks.CABINA_ASCENSORE);
		h.setBlock(new BlockPos(3, 2, 2), ModBlocks.PIANO_ASCENSORE);
		h.setBlock(floor2, ModBlocks.PIANO_ASCENSORE);
		h.setBlock(new BlockPos(2, 3, 2), Blocks.STONE);

		h.startSequence()
			.thenExecuteAfter(5, () -> h.setBlock(floor2.east(), Blocks.REDSTONE_BLOCK))
			.thenIdle(TRAVEL)
			.thenExecute(() -> {
				h.assertBlockPresent(Blocks.STONE, new BlockPos(2, 3, 2));
				h.assertBlockPresent(ModBlocks.CABINA_ASCENSORE, new BlockPos(2, 2, 2).below());
				h.assertBlockProperty(cabin, ElevatorCabinBlock.MOTION, ElevatorCabinBlock.Motion.STOPPED);
				h.assertBlockProperty(floor2, ElevatorFloorBlock.CALLED, false);
			})
			.thenSucceed();
	}
}
