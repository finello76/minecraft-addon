package it.finello76.minecraft.addon.test;

import it.finello76.minecraft.addon.ModBlocks;
import it.finello76.minecraft.addon.block.LongPistonArmBlock;
import it.finello76.minecraft.addon.block.LongPistonArmBlock.Part;
import it.finello76.minecraft.addon.block.LongPistonBlock;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;

/** Test del pistone appiccicoso 1-2-3-4: base in (3, 2, 1), braccio verso sud, leva dietro. */
public class PistoneLungoGameTests {
	private static final BlockPos BASE = new BlockPos(3, 2, 1);
	private static final BlockPos LEVER = BASE.north();
	private static final int TRAVEL = 20;

	private static BlockState piston(Direction front, int length) {
		return ModBlocks.PISTONE_LUNGO.defaultBlockState().setValue(LongPistonBlock.FACING, front).setValue(LongPistonBlock.LENGTH, length);
	}

	private static BlockState lever(Direction outward) {
		BlockState state = Blocks.LEVER.defaultBlockState();
		return switch (outward) {
			case UP -> state.setValue(LeverBlock.FACE, AttachFace.FLOOR);
			case DOWN -> state.setValue(LeverBlock.FACE, AttachFace.CEILING);
			default -> state.setValue(LeverBlock.FACE, AttachFace.WALL).setValue(LeverBlock.FACING, outward);
		};
	}

	/** Aperto di {@code out} blocchi: aste, testa in fondo, e la base sempre al suo posto. */
	private static void assertOut(GameTestHelper h, BlockPos base, Direction front, int out) {
		h.assertBlockPresent(ModBlocks.PISTONE_LUNGO, base);
		h.assertBlockProperty(base, LongPistonBlock.OUT, out);
		h.assertBlockProperty(base, LongPistonBlock.EXTENDED, out > 0);
		for (int i = 1; i <= out; i++) {
			h.assertBlockPresent(ModBlocks.BRACCIO_PISTONE_LUNGO, base.relative(front, i));
			h.assertBlockProperty(base.relative(front, i), LongPistonArmBlock.PART, i == out ? Part.HEAD : Part.ARM);
		}
	}

	/** Leva accesa: spinge l'oro di {@code length} blocchi. Leva spenta: rientra e se lo riporta indietro. */
	private static void cycle(GameTestHelper h, Direction front, int length, BlockPos base) {
		BlockPos lever = base.relative(front.getOpposite());
		h.setBlock(base, piston(front, length));
		h.setBlock(lever, lever(front.getOpposite()));
		h.setBlock(base.relative(front), Blocks.GOLD_BLOCK);
		h.startSequence()
			.thenExecuteAfter(2, () -> h.useBlock(lever))
			.thenIdle(TRAVEL)
			.thenExecute(() -> {
				assertOut(h, base, front, length);
				h.assertBlockPresent(Blocks.GOLD_BLOCK, base.relative(front, length + 1));
				h.useBlock(lever);
			})
			.thenIdle(TRAVEL)
			.thenExecute(() -> {
				assertOut(h, base, front, 0);
				h.assertBlockPresent(Blocks.GOLD_BLOCK, base.relative(front));
				for (int i = 2; i <= length + 1; i++) {
					h.assertBlockPresent(Blocks.AIR, base.relative(front, i));
				}
				h.assertBlockPresent(Blocks.LEVER, lever);
				h.assertEntityNotPresent(EntityTypes.ITEM);
			})
			.thenSucceed();
	}

	@GameTest(maxTicks = 80)
	public void uno(GameTestHelper h) {
		cycle(h, Direction.SOUTH, 1, BASE);
	}

	@GameTest(maxTicks = 80)
	public void due(GameTestHelper h) {
		cycle(h, Direction.SOUTH, 2, BASE);
	}

	@GameTest(maxTicks = 80)
	public void tre(GameTestHelper h) {
		cycle(h, Direction.SOUTH, 3, BASE);
	}

	@GameTest(maxTicks = 80)
	public void quattro(GameTestHelper h) {
		cycle(h, Direction.SOUTH, 4, BASE);
	}

	@GameTest(maxTicks = 80)
	public void inAlto(GameTestHelper h) {
		cycle(h, Direction.UP, 4, new BlockPos(3, 1, 3));
	}

	@GameTest(maxTicks = 80)
	public void inBasso(GameTestHelper h) {
		cycle(h, Direction.DOWN, 4, new BlockPos(3, 6, 3));
	}

	/** Leve su tutti i lati liberi: nessuna si stacca mentre il pistone si apre e si chiude. */
	@GameTest(maxTicks = 80)
	public void leveSuiLati(GameTestHelper h) {
		h.setBlock(BASE, piston(Direction.SOUTH, 4));
		Direction[] sides = {Direction.UP, Direction.DOWN, Direction.EAST, Direction.WEST, Direction.NORTH};
		for (Direction side : sides) {
			h.setBlock(BASE.relative(side), lever(side));
		}
		h.startSequence()
			.thenExecuteAfter(2, () -> h.useBlock(BASE.east()))
			.thenIdle(TRAVEL)
			.thenExecute(() -> {
				assertOut(h, BASE, Direction.SOUTH, 4);
				h.useBlock(BASE.east());
			})
			.thenIdle(TRAVEL)
			.thenExecute(() -> {
				assertOut(h, BASE, Direction.SOUTH, 0);
				for (Direction side : sides) {
					h.assertBlockPresent(Blocks.LEVER, BASE.relative(side));
				}
			})
			.thenSucceed();
	}

	/** Contro l'ossidiana si ferma a meta'; tolta l'ossidiana finisce di allungarsi da solo. */
	@GameTest(maxTicks = 100)
	public void bloccatoEPoiLibero(GameTestHelper h) {
		h.setBlock(BASE, piston(Direction.SOUTH, 4));
		h.setBlock(LEVER, lever(Direction.NORTH));
		h.setBlock(BASE.south(3), Blocks.OBSIDIAN);
		h.startSequence()
			.thenExecuteAfter(2, () -> h.useBlock(LEVER))
			.thenIdle(TRAVEL)
			.thenExecute(() -> {
				assertOut(h, BASE, Direction.SOUTH, 2);
				h.setBlock(BASE.south(3), Blocks.AIR);
			})
			.thenIdle(TRAVEL)
			.thenExecute(() -> assertOut(h, BASE, Direction.SOUTH, 4))
			.thenSucceed();
	}

	/** Leva accesa e spenta subito, a braccio in movimento: torna chiuso senza perdere pezzi. */
	@GameTest(maxTicks = 80)
	public void impulsoBreve(GameTestHelper h) {
		h.setBlock(BASE, piston(Direction.SOUTH, 4));
		h.setBlock(LEVER, lever(Direction.NORTH));
		h.setBlock(BASE.south(), Blocks.GOLD_BLOCK);
		h.startSequence()
			.thenExecuteAfter(2, () -> h.useBlock(LEVER))
			.thenExecuteAfter(6, () -> h.useBlock(LEVER))
			.thenIdle(TRAVEL)
			.thenExecute(() -> {
				assertOut(h, BASE, Direction.SOUTH, 0);
				h.assertBlockPresent(Blocks.GOLD_BLOCK, BASE.south());
				h.assertBlockPresent(Blocks.AIR, BASE.south(2));
			})
			.thenSucceed();
	}

	/** Clic a mani vuote: 1, 2, 3, 4 e di nuovo 1; con una leva in mano invece la si attacca. */
	@GameTest(maxTicks = 80)
	public void clicCambiaLunghezza(GameTestHelper h) {
		h.setBlock(BASE, piston(Direction.SOUTH, 1));
		Player player = h.makeMockPlayer(GameType.CREATIVE);
		for (int expected : new int[] {2, 3, 4, 1, 2, 3}) {
			h.useBlock(BASE, player);
			h.assertBlockProperty(BASE, LongPistonBlock.LENGTH, expected);
		}
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.LEVER));
		h.useBlock(BASE, player);
		h.assertBlockProperty(BASE, LongPistonBlock.LENGTH, 3);
		h.assertBlockPresent(Blocks.LEVER, LEVER);
		// da acceso la lunghezza cambia subito: da 3 a 4, poi da 4 a 1
		player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		h.useBlock(LEVER);
		h.startSequence()
			.thenIdle(TRAVEL)
			.thenExecute(() -> {
				assertOut(h, BASE, Direction.SOUTH, 3);
				h.useBlock(BASE, player);
			})
			.thenIdle(TRAVEL)
			.thenExecute(() -> {
				assertOut(h, BASE, Direction.SOUTH, 4);
				h.useBlock(BASE, player);
			})
			.thenIdle(TRAVEL)
			.thenExecute(() -> assertOut(h, BASE, Direction.SOUTH, 1))
			.thenSucceed();
	}

	/** Rompere un pezzo del braccio rompe tutto e lascia un solo pistone; lo stesso rompendo la base. */
	@GameTest(maxTicks = 80)
	public void siRompeTuttoInsieme(GameTestHelper h) {
		BlockPos other = BASE.above(3);
		for (BlockPos base : new BlockPos[] {BASE, other}) {
			h.setBlock(base, piston(Direction.SOUTH, 4));
			h.setBlock(base.north(), Blocks.REDSTONE_BLOCK);
		}
		h.startSequence()
			.thenIdle(TRAVEL)
			.thenExecute(() -> {
				assertOut(h, BASE, Direction.SOUTH, 4);
				assertOut(h, other, Direction.SOUTH, 4);
				h.getLevel().destroyBlock(h.absolutePos(BASE.south(2)), true);
				h.getLevel().destroyBlock(h.absolutePos(other), true);
			})
			.thenIdle(5)
			.thenExecute(() -> {
				for (int i = 0; i <= 4; i++) {
					h.assertBlockPresent(Blocks.AIR, BASE.south(i));
					h.assertBlockPresent(Blocks.AIR, other.south(i));
				}
				h.assertItemEntityCountIs(ModBlocks.PISTONE_LUNGO.asItem(), BASE.south(2), 8.0, 2);
			})
			.thenSucceed();
	}

	/** Con lo slime sulla testa tira anche i blocchi attaccati allo slime. */
	@GameTest(maxTicks = 80)
	public void conLoSlime(GameTestHelper h) {
		h.setBlock(BASE, piston(Direction.SOUTH, 3));
		h.setBlock(LEVER, lever(Direction.NORTH));
		h.setBlock(BASE.south(), Blocks.SLIME_BLOCK);
		h.setBlock(BASE.south().above(), Blocks.GOLD_BLOCK);
		h.startSequence()
			.thenExecuteAfter(2, () -> h.useBlock(LEVER))
			.thenIdle(TRAVEL)
			.thenExecute(() -> {
				assertOut(h, BASE, Direction.SOUTH, 3);
				h.assertBlockPresent(Blocks.GOLD_BLOCK, BASE.south(4).above());
				h.useBlock(LEVER);
			})
			.thenIdle(TRAVEL)
			.thenExecute(() -> {
				assertOut(h, BASE, Direction.SOUTH, 0);
				h.assertBlockPresent(Blocks.SLIME_BLOCK, BASE.south());
				h.assertBlockPresent(Blocks.GOLD_BLOCK, BASE.south().above());
			})
			.thenSucceed();
	}
}
