package it.finello76.minecraft.addon.test;

import it.finello76.minecraft.addon.ModBlocks;
import it.finello76.minecraft.addon.block.GentlePistonBlock;
import it.finello76.minecraft.addon.block.MultiArmPistonBlock;
import it.finello76.minecraft.addon.block.SuperPistonBaseBlock;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.WallTorchBlock;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;

/**
 * Test automatici: ogni test costruisce un piccolo circuito in un'area 8x8x8 vuota,
 * accende/spegne il pistone e controlla dove sono finiti i blocchi.
 * Il pistone multi-lato e' rivolto a nord: avanti = nord, sinistra = est, destra = ovest.
 */
public class SuperPistoniGameTests {
	private static final int SETTLE = 6;

	private static BlockState multi(Block block, Direction facing) {
		return block.defaultBlockState().setValue(MultiArmPistonBlock.FACING, facing);
	}

	@GameTest(maxTicks = 100)
	public void treLatiSpingeETira(GameTestHelper h) {
		BlockPos p = new BlockPos(4, 2, 4);
		BlockPos front = p.north();
		BlockPos left = p.east();
		BlockPos right = p.west();
		BlockPos power = p.south();
		h.setBlock(p, multi(ModBlocks.PISTONE_TRE_LATI, Direction.NORTH));
		h.setBlock(front, Blocks.STONE);
		h.setBlock(left, Blocks.GOLD_BLOCK);
		h.setBlock(right, Blocks.DIAMOND_BLOCK);

		h.startSequence()
			.thenExecute(() -> h.setBlock(power, Blocks.REDSTONE_BLOCK))
			.thenIdle(SETTLE)
			.thenExecute(() -> {
				h.assertBlockProperty(p, SuperPistonBaseBlock.EXTENDED, true);
				h.assertBlockPresent(Blocks.STONE, front.north());
				h.assertBlockPresent(Blocks.GOLD_BLOCK, left.east());
				h.assertBlockPresent(Blocks.DIAMOND_BLOCK, right.west());
				h.assertBlockPresent(ModBlocks.TESTA_PISTONE, front);
				h.assertBlockPresent(ModBlocks.TESTA_PISTONE, left);
				h.assertBlockPresent(ModBlocks.TESTA_PISTONE, right);
			})
			.thenExecute(() -> h.setBlock(power, Blocks.AIR))
			.thenIdle(SETTLE)
			.thenExecute(() -> {
				h.assertBlockProperty(p, SuperPistonBaseBlock.EXTENDED, false);
				h.assertBlockPresent(Blocks.STONE, front);
				h.assertBlockPresent(Blocks.GOLD_BLOCK, left);
				h.assertBlockPresent(Blocks.DIAMOND_BLOCK, right);
				h.assertBlockPresent(Blocks.AIR, front.north());
				h.assertBlockPresent(Blocks.AIR, left.east());
				h.assertBlockPresent(Blocks.AIR, right.west());
			})
			.thenSucceed();
	}

	@GameTest(maxTicks = 100)
	public void dueLatiSoloSinistraEDestra(GameTestHelper h) {
		BlockPos p = new BlockPos(4, 2, 4);
		BlockPos front = p.north();
		BlockPos left = p.east();
		BlockPos right = p.west();
		BlockPos power = p.south();
		h.setBlock(p, multi(ModBlocks.PISTONE_DUE_LATI, Direction.NORTH));
		h.setBlock(front, Blocks.STONE);
		h.setBlock(left, Blocks.GOLD_BLOCK);
		h.setBlock(right, Blocks.DIAMOND_BLOCK);

		h.startSequence()
			.thenExecute(() -> h.setBlock(power, Blocks.REDSTONE_BLOCK))
			.thenIdle(SETTLE)
			.thenExecute(() -> {
				h.assertBlockPresent(Blocks.STONE, front);
				h.assertBlockPresent(Blocks.GOLD_BLOCK, left.east());
				h.assertBlockPresent(Blocks.DIAMOND_BLOCK, right.west());
			})
			.thenExecute(() -> h.setBlock(power, Blocks.AIR))
			.thenIdle(SETTLE)
			.thenExecute(() -> {
				h.assertBlockPresent(Blocks.STONE, front);
				h.assertBlockPresent(Blocks.GOLD_BLOCK, left);
				h.assertBlockPresent(Blocks.DIAMOND_BLOCK, right);
				h.assertBlockProperty(p, SuperPistonBaseBlock.EXTENDED, false);
			})
			.thenSucceed();
	}

	@GameTest(maxTicks = 100)
	public void angoloAvantiESinistra(GameTestHelper h) {
		BlockPos p = new BlockPos(4, 2, 4);
		BlockPos front = p.north();
		BlockPos left = p.east();
		BlockPos right = p.west();
		BlockPos power = p.south();
		h.setBlock(p, multi(ModBlocks.PISTONE_ANGOLO, Direction.NORTH));
		h.setBlock(front, Blocks.STONE);
		h.setBlock(left, Blocks.GOLD_BLOCK);
		h.setBlock(right, Blocks.DIAMOND_BLOCK);

		h.startSequence()
			.thenExecute(() -> h.setBlock(power, Blocks.REDSTONE_BLOCK))
			.thenIdle(SETTLE)
			.thenExecute(() -> {
				h.assertBlockPresent(Blocks.STONE, front.north());
				h.assertBlockPresent(Blocks.GOLD_BLOCK, left.east());
				h.assertBlockPresent(Blocks.DIAMOND_BLOCK, right);
			})
			.thenExecute(() -> h.setBlock(power, Blocks.AIR))
			.thenIdle(SETTLE)
			.thenExecute(() -> {
				h.assertBlockPresent(Blocks.STONE, front);
				h.assertBlockPresent(Blocks.GOLD_BLOCK, left);
				h.assertBlockPresent(Blocks.DIAMOND_BLOCK, right);
			})
			.thenSucceed();
	}

	@GameTest(maxTicks = 100)
	public void unLatoBloccatoFermaTutto(GameTestHelper h) {
		BlockPos p = new BlockPos(4, 2, 4);
		h.setBlock(p, multi(ModBlocks.PISTONE_TRE_LATI, Direction.NORTH));
		h.setBlock(p.north(), Blocks.STONE);
		h.setBlock(p.east(), Blocks.GOLD_BLOCK);
		h.setBlock(p.west(), Blocks.OBSIDIAN);

		h.startSequence()
			.thenExecute(() -> h.setBlock(p.south(), Blocks.REDSTONE_BLOCK))
			.thenIdle(SETTLE)
			.thenExecute(() -> {
				h.assertBlockProperty(p, SuperPistonBaseBlock.EXTENDED, false);
				h.assertBlockPresent(Blocks.STONE, p.north());
				h.assertBlockPresent(Blocks.GOLD_BLOCK, p.east());
				h.assertBlockPresent(Blocks.OBSIDIAN, p.west());
			})
			.thenSucceed();
	}

	/** Muro 3x3 di colla + muro 3x3 di pietra = 18 blocchi: oltre il limite di 12, ma con la super colla si muove. */
	@GameTest(maxTicks = 100)
	public void superCollaConPistoneVanilla(GameTestHelper h) {
		BlockPos p = new BlockPos(1, 2, 4);
		h.setBlock(p, Blocks.STICKY_PISTON.defaultBlockState().setValue(PistonBaseBlock.FACING, Direction.EAST));
		buildWall(h, 2, ModBlocks.SUPER_COLLA, Blocks.STONE);

		h.startSequence()
			.thenExecute(() -> h.setBlock(p.west(), Blocks.REDSTONE_BLOCK))
			.thenIdle(SETTLE)
			.thenExecute(() -> {
				h.assertBlockProperty(p, PistonBaseBlock.EXTENDED, true);
				assertWall(h, 3, ModBlocks.SUPER_COLLA, Blocks.STONE);
			})
			.thenExecute(() -> h.setBlock(p.west(), Blocks.AIR))
			.thenIdle(SETTLE)
			.thenExecute(() -> assertWall(h, 2, ModBlocks.SUPER_COLLA, Blocks.STONE))
			.thenSucceed();
	}

	/** Stessa struttura ma con lo slime: 18 blocchi sono troppi e il pistone non si muove (comportamento vanilla). */
	@GameTest(maxTicks = 100)
	public void slimeNonBastaPer18Blocchi(GameTestHelper h) {
		BlockPos p = new BlockPos(1, 2, 4);
		h.setBlock(p, Blocks.STICKY_PISTON.defaultBlockState().setValue(PistonBaseBlock.FACING, Direction.EAST));
		buildWall(h, 2, Blocks.SLIME_BLOCK, Blocks.STONE);

		h.startSequence()
			.thenExecute(() -> h.setBlock(p.west(), Blocks.REDSTONE_BLOCK))
			.thenIdle(SETTLE)
			.thenExecute(() -> {
				h.assertBlockProperty(p, PistonBaseBlock.EXTENDED, false);
				assertWall(h, 2, Blocks.SLIME_BLOCK, Blocks.STONE);
			})
			.thenSucceed();
	}

	/** Il pistone a 2 lati con la super colla su un lato (18 blocchi) e un blocco semplice sull'altro. */
	@GameTest(maxTicks = 100)
	public void dueLatiConSuperColla(GameTestHelper h) {
		BlockPos p = new BlockPos(3, 2, 4);
		// rivolto a sud: sinistra = ovest, destra = est
		h.setBlock(p, multi(ModBlocks.PISTONE_DUE_LATI, Direction.SOUTH));
		for (int y = 2; y <= 3; y++) {
			for (int z = 3; z <= 5; z++) {
				h.setBlock(new BlockPos(4, y, z), ModBlocks.SUPER_COLLA);
				h.setBlock(new BlockPos(5, y, z), Blocks.STONE);
				h.setBlock(new BlockPos(6, y, z), Blocks.COBBLESTONE);
			}
		}
		h.setBlock(p.west(), Blocks.GOLD_BLOCK);

		h.startSequence()
			.thenExecute(() -> h.setBlock(p.below(), Blocks.REDSTONE_BLOCK))
			.thenIdle(SETTLE)
			.thenExecute(() -> {
				h.assertBlockProperty(p, SuperPistonBaseBlock.EXTENDED, true);
				h.assertBlockPresent(Blocks.GOLD_BLOCK, p.west(2));
				for (int y = 2; y <= 3; y++) {
					for (int z = 3; z <= 5; z++) {
						h.assertBlockPresent(ModBlocks.SUPER_COLLA, new BlockPos(5, y, z));
						h.assertBlockPresent(Blocks.STONE, new BlockPos(6, y, z));
						h.assertBlockPresent(Blocks.COBBLESTONE, new BlockPos(7, y, z));
					}
				}
			})
			.thenExecute(() -> h.setBlock(p.below(), Blocks.AIR))
			.thenIdle(SETTLE)
			.thenExecute(() -> {
				h.assertBlockPresent(Blocks.GOLD_BLOCK, p.west());
				for (int y = 2; y <= 3; y++) {
					for (int z = 3; z <= 5; z++) {
						// la colla torna indietro con la pietra incollata; il pietrisco (non incollato) resta li'
						h.assertBlockPresent(ModBlocks.SUPER_COLLA, new BlockPos(4, y, z));
						h.assertBlockPresent(Blocks.STONE, new BlockPos(5, y, z));
						h.assertBlockPresent(Blocks.COBBLESTONE, new BlockPos(7, y, z));
					}
				}
			})
			.thenSucceed();
	}

	/** Il pistone delicato si porta dietro torcia, torcia a muro, polvere di redstone e leva senza romperle. */
	@GameTest(maxTicks = 100)
	public void delicatoNonRompeGliOggetti(GameTestHelper h) {
		BlockPos p = new BlockPos(1, 1, 4);
		h.setBlock(p, ModBlocks.PISTONE_DELICATO.defaultBlockState().setValue(GentlePistonBlock.FACING, Direction.EAST));
		BlockPos stone1 = new BlockPos(2, 1, 4);
		BlockPos stone2 = new BlockPos(3, 1, 4);
		h.setBlock(stone1, Blocks.STONE);
		h.setBlock(stone2, Blocks.STONE);
		h.setBlock(stone1.above(), Blocks.TORCH);
		h.setBlock(stone1.south(), Blocks.WALL_TORCH.defaultBlockState().setValue(WallTorchBlock.FACING, Direction.SOUTH));
		h.setBlock(stone2.above(), Blocks.REDSTONE_WIRE);
		h.setBlock(stone2.north(), Blocks.LEVER.defaultBlockState().setValue(LeverBlock.FACE, AttachFace.WALL).setValue(LeverBlock.FACING, Direction.NORTH));

		h.startSequence()
			.thenExecute(() -> h.setBlock(p.west(), Blocks.REDSTONE_BLOCK))
			.thenIdle(SETTLE)
			.thenExecute(() -> {
				h.assertBlockProperty(p, SuperPistonBaseBlock.EXTENDED, true);
				h.assertBlockPresent(Blocks.STONE, stone1.east());
				h.assertBlockPresent(Blocks.STONE, stone2.east());
				h.assertBlockPresent(Blocks.TORCH, stone1.east().above());
				h.assertBlockPresent(Blocks.WALL_TORCH, stone1.east().south());
				h.assertBlockPresent(Blocks.REDSTONE_WIRE, stone2.east().above());
				h.assertBlockPresent(Blocks.LEVER, stone2.east().north());
				h.assertEntityNotPresent(EntityTypes.ITEM);
			})
			.thenExecute(() -> h.setBlock(p.west(), Blocks.AIR))
			.thenIdle(SETTLE)
			.thenExecute(() -> {
				h.assertBlockProperty(p, SuperPistonBaseBlock.EXTENDED, false);
				// il pistone appiccicoso riporta indietro solo il primo blocco (con la sua torcia e la torcia a muro)
				h.assertBlockPresent(Blocks.STONE, stone1);
				h.assertBlockPresent(Blocks.TORCH, stone1.above());
				h.assertBlockPresent(Blocks.WALL_TORCH, stone1.south());
				h.assertBlockPresent(Blocks.STONE, stone2.east());
				h.assertBlockPresent(Blocks.REDSTONE_WIRE, stone2.east().above());
				h.assertBlockPresent(Blocks.LEVER, stone2.east().north());
				h.assertEntityNotPresent(EntityTypes.ITEM);
			})
			.thenSucceed();
	}

	/** Controprova: il pistone appiccicoso normale invece rompe la torcia. */
	@GameTest(maxTicks = 100)
	public void pistoneNormaleRompeLaTorcia(GameTestHelper h) {
		BlockPos p = new BlockPos(1, 1, 4);
		h.setBlock(p, Blocks.STICKY_PISTON.defaultBlockState().setValue(PistonBaseBlock.FACING, Direction.EAST));
		BlockPos stone = new BlockPos(2, 1, 4);
		h.setBlock(stone, Blocks.STONE);
		h.setBlock(stone.above(), Blocks.TORCH);

		h.startSequence()
			.thenExecute(() -> h.setBlock(p.west(), Blocks.REDSTONE_BLOCK))
			.thenIdle(SETTLE)
			.thenExecute(() -> {
				h.assertBlockPresent(Blocks.STONE, stone.east());
				h.assertBlockPresent(Blocks.AIR, stone.east().above());
				h.assertEntityPresent(EntityTypes.ITEM);
			})
			.thenSucceed();
	}

	/** Un pistone vanilla puo' spingere un super pistone spento (come succede con i pistoni normali). */
	@GameTest(maxTicks = 100)
	public void pistoneVanillaSpingeSuperPistone(GameTestHelper h) {
		BlockPos p = new BlockPos(1, 2, 4);
		h.setBlock(p, Blocks.PISTON.defaultBlockState().setValue(PistonBaseBlock.FACING, Direction.EAST));
		h.setBlock(p.east(), multi(ModBlocks.PISTONE_TRE_LATI, Direction.NORTH));

		h.startSequence()
			.thenExecute(() -> h.setBlock(p.west(), Blocks.REDSTONE_BLOCK))
			.thenIdle(SETTLE)
			.thenExecute(() -> h.assertBlockPresent(ModBlocks.PISTONE_TRE_LATI, p.east(2)))
			.thenSucceed();
	}

	/** ...ma non se e' esteso (si staccherebbero le teste). */
	@GameTest(maxTicks = 100)
	public void superPistoneEstesoNonSiSposta(GameTestHelper h) {
		BlockPos vanilla = new BlockPos(1, 2, 4);
		BlockPos p = vanilla.east();
		h.setBlock(vanilla, Blocks.PISTON.defaultBlockState().setValue(PistonBaseBlock.FACING, Direction.EAST));
		// rivolto a est: i bracci escono a est, sud e nord; il retro (ovest) tocca il pistone vanilla
		h.setBlock(p, multi(ModBlocks.PISTONE_TRE_LATI, Direction.EAST));

		h.startSequence()
			.thenExecute(() -> h.setBlock(p.below(), Blocks.REDSTONE_BLOCK))
			.thenIdle(SETTLE)
			.thenExecute(() -> h.assertBlockProperty(p, SuperPistonBaseBlock.EXTENDED, true))
			.thenExecute(() -> h.setBlock(vanilla.west(), Blocks.REDSTONE_BLOCK))
			.thenIdle(SETTLE)
			.thenExecute(() -> {
				h.assertBlockProperty(vanilla, PistonBaseBlock.EXTENDED, false);
				h.assertBlockPresent(ModBlocks.PISTONE_TRE_LATI, p);
				h.assertBlockProperty(p, SuperPistonBaseBlock.EXTENDED, true);
			})
			.thenSucceed();
	}

	/** Rompendo una testa si rompe il pistone (che cade come oggetto) e spariscono anche le altre teste. */
	@GameTest(maxTicks = 100)
	public void testaRottaRompeIlPistone(GameTestHelper h) {
		BlockPos p = new BlockPos(4, 2, 4);
		h.setBlock(p, multi(ModBlocks.PISTONE_TRE_LATI, Direction.NORTH));

		h.startSequence()
			.thenExecute(() -> h.setBlock(p.south(), Blocks.REDSTONE_BLOCK))
			.thenIdle(SETTLE)
			.thenExecute(() -> h.assertBlockPresent(ModBlocks.TESTA_PISTONE, p.north()))
			.thenExecute(() -> h.getLevel().destroyBlock(h.absolutePos(p.north()), true))
			.thenIdle(3)
			.thenExecute(() -> {
				h.assertBlockPresent(Blocks.AIR, p);
				h.assertBlockPresent(Blocks.AIR, p.north());
				h.assertBlockPresent(Blocks.AIR, p.east());
				h.assertBlockPresent(Blocks.AIR, p.west());
				h.assertEntityPresent(EntityTypes.ITEM);
			})
			.thenSucceed();
	}

	/** Impulso di 1 tick: come il pistone appiccicoso vanilla, il blocco resta spinto ("sputato") e non si rompe niente. */
	@GameTest(maxTicks = 100)
	public void impulsoBrevissimo(GameTestHelper h) {
		BlockPos p = new BlockPos(4, 2, 4);
		h.setBlock(p, multi(ModBlocks.PISTONE_TRE_LATI, Direction.NORTH));
		h.setBlock(p.north(), Blocks.STONE);

		h.startSequence()
			.thenExecute(() -> h.setBlock(p.south(), Blocks.REDSTONE_BLOCK))
			.thenExecuteAfter(1, () -> h.setBlock(p.south(), Blocks.AIR))
			.thenIdle(SETTLE)
			.thenExecute(() -> {
				h.assertBlockProperty(p, SuperPistonBaseBlock.EXTENDED, false);
				h.assertBlockPresent(Blocks.STONE, p.north(2));
				h.assertBlockPresent(Blocks.AIR, p.north());
				h.assertBlockPresent(Blocks.AIR, p.east());
				h.assertBlockPresent(Blocks.AIR, p.west());
				h.assertEntityNotPresent(EntityTypes.ITEM);
			})
			.thenSucceed();
	}

	/** Pistone delicato verso l'alto: il blocco sale con la torcia sopra, e torna giu' con la torcia. */
	@GameTest(maxTicks = 100)
	public void delicatoVersoLAlto(GameTestHelper h) {
		BlockPos p = new BlockPos(4, 1, 4);
		h.setBlock(p, ModBlocks.PISTONE_DELICATO.defaultBlockState().setValue(GentlePistonBlock.FACING, Direction.UP));
		h.setBlock(p.above(), Blocks.STONE);
		h.setBlock(p.above(2), Blocks.REDSTONE_TORCH);

		h.startSequence()
			.thenExecute(() -> h.setBlock(p.below(), Blocks.REDSTONE_BLOCK))
			.thenIdle(SETTLE)
			.thenExecute(() -> {
				h.assertBlockPresent(Blocks.STONE, p.above(2));
				h.assertBlockPresent(Blocks.REDSTONE_TORCH, p.above(3));
			})
			.thenExecute(() -> h.setBlock(p.below(), Blocks.AIR))
			.thenIdle(SETTLE)
			.thenExecute(() -> {
				h.assertBlockPresent(Blocks.STONE, p.above());
				h.assertBlockPresent(Blocks.REDSTONE_TORCH, p.above(2));
				h.assertEntityNotPresent(EntityTypes.ITEM);
			})
			.thenSucceed();
	}

	/** Torcia di redstone appoggiata direttamente sopra il pistone delicato rivolto in alto: sale con la testa e torna giu'. */
	@GameTest(maxTicks = 100)
	public void delicatoTorciaSullaFacciaDelPistone(GameTestHelper h) {
		BlockPos p = new BlockPos(4, 1, 4);
		h.setBlock(p, ModBlocks.PISTONE_DELICATO.defaultBlockState().setValue(GentlePistonBlock.FACING, Direction.UP));
		h.setBlock(p.above(), Blocks.REDSTONE_TORCH);
		BlockPos lever = p.east();
		h.setBlock(lever.below(), Blocks.STONE);
		h.setBlock(lever, Blocks.LEVER.defaultBlockState().setValue(LeverBlock.FACE, AttachFace.FLOOR).setValue(LeverBlock.FACING, Direction.EAST));

		h.startSequence()
			.thenExecute(() -> h.pullLever(lever))
			.thenIdle(SETTLE)
			.thenExecute(() -> {
				h.assertBlockProperty(p, SuperPistonBaseBlock.EXTENDED, true);
				h.assertBlockPresent(ModBlocks.TESTA_PISTONE, p.above());
				h.assertBlockPresent(Blocks.REDSTONE_TORCH, p.above(2));
				h.assertEntityNotPresent(EntityTypes.ITEM);
			})
			.thenExecute(() -> h.pullLever(lever))
			.thenIdle(SETTLE)
			.thenExecute(() -> {
				h.assertBlockProperty(p, SuperPistonBaseBlock.EXTENDED, false);
				h.assertBlockPresent(Blocks.REDSTONE_TORCH, p.above());
				h.assertBlockPresent(Blocks.AIR, p.above(2));
				h.assertEntityNotPresent(EntityTypes.ITEM);
			})
			.thenSucceed();
	}

	/** Impulso di 1 tick con la torcia sopra il pistone delicato: la torcia resta sulla base e non sparisce. */
	@GameTest(maxTicks = 100)
	public void delicatoTorciaImpulsoBreve(GameTestHelper h) {
		BlockPos p = new BlockPos(4, 1, 4);
		h.setBlock(p, ModBlocks.PISTONE_DELICATO.defaultBlockState().setValue(GentlePistonBlock.FACING, Direction.UP));
		h.setBlock(p.above(), Blocks.REDSTONE_TORCH);

		h.startSequence()
			.thenExecute(() -> h.setBlock(p.west(), Blocks.REDSTONE_BLOCK))
			.thenExecuteAfter(1, () -> h.setBlock(p.west(), Blocks.AIR))
			.thenIdle(SETTLE)
			.thenExecute(() -> {
				h.assertBlockProperty(p, SuperPistonBaseBlock.EXTENDED, false);
				h.assertBlockPresent(Blocks.REDSTONE_TORCH, p.above());
				h.assertBlockPresent(Blocks.AIR, p.above(2));
				h.assertEntityNotPresent(EntityTypes.ITEM);
			})
			.thenSucceed();
	}

	/** Lo stesso in orizzontale: una torcia a muro attaccata alla faccia del pistone viaggia con la testa. */
	@GameTest(maxTicks = 100)
	public void delicatoTorciaAMuroSullaFaccia(GameTestHelper h) {
		BlockPos p = new BlockPos(2, 1, 4);
		h.setBlock(p, ModBlocks.PISTONE_DELICATO.defaultBlockState().setValue(GentlePistonBlock.FACING, Direction.EAST));
		h.setBlock(p.east(), Blocks.WALL_TORCH.defaultBlockState().setValue(WallTorchBlock.FACING, Direction.EAST));

		h.startSequence()
			.thenExecute(() -> h.setBlock(p.west(), Blocks.REDSTONE_BLOCK))
			.thenIdle(SETTLE)
			.thenExecute(() -> {
				h.assertBlockPresent(ModBlocks.TESTA_PISTONE, p.east());
				h.assertBlockPresent(Blocks.WALL_TORCH, p.east(2));
				h.assertEntityNotPresent(EntityTypes.ITEM);
			})
			.thenExecute(() -> h.setBlock(p.west(), Blocks.AIR))
			.thenIdle(SETTLE)
			.thenExecute(() -> {
				h.assertBlockPresent(Blocks.WALL_TORCH, p.east());
				h.assertEntityNotPresent(EntityTypes.ITEM);
			})
			.thenSucceed();
	}

	/** La super colla si attacca anche al miele (lo slime no). */
	@GameTest(maxTicks = 100)
	public void superCollaAttaccaIlMiele(GameTestHelper h) {
		BlockPos p = new BlockPos(1, 2, 4);
		h.setBlock(p, Blocks.STICKY_PISTON.defaultBlockState().setValue(PistonBaseBlock.FACING, Direction.EAST));
		h.setBlock(p.east(), ModBlocks.SUPER_COLLA);
		h.setBlock(p.east().above(), Blocks.HONEY_BLOCK);

		h.startSequence()
			.thenExecute(() -> h.setBlock(p.west(), Blocks.REDSTONE_BLOCK))
			.thenIdle(SETTLE)
			.thenExecute(() -> {
				h.assertBlockPresent(ModBlocks.SUPER_COLLA, p.east(2));
				h.assertBlockPresent(Blocks.HONEY_BLOCK, p.east(2).above());
			})
			.thenSucceed();
	}

	private static void buildWall(GameTestHelper h, int x, Block glue, Block stone) {
		for (int y = 1; y <= 3; y++) {
			for (int z = 3; z <= 5; z++) {
				h.setBlock(new BlockPos(x, y, z), glue);
				h.setBlock(new BlockPos(x + 1, y, z), stone);
			}
		}
	}

	private static void assertWall(GameTestHelper h, int x, Block glue, Block stone) {
		for (int y = 1; y <= 3; y++) {
			for (int z = 3; z <= 5; z++) {
				h.assertBlockPresent(glue, new BlockPos(x, y, z));
				h.assertBlockPresent(stone, new BlockPos(x + 1, y, z));
			}
		}
	}
}
