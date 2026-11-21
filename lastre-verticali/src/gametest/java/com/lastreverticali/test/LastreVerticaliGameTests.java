package com.lastreverticali.test;

import com.lastreverticali.LastraVerticaleBlock;
import com.lastreverticali.LastreVerticali;
import com.lastreverticali.Materiali;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;

/** Test automatici delle lastre verticali in un server Minecraft vero (./gradlew runGameTest). */
public class LastreVerticaliGameTests {
	private static Block quercia() {
		return BuiltInRegistries.BLOCK.getValue(LastreVerticali.id("lastra_verticale_oak"));
	}

	/** Tutti i materiali sono registrati, con il loro oggetto. */
	@GameTest
	public void tutteRegistrate(GameTestHelper h) {
		h.assertTrue(LastreVerticali.TUTTE.size() == Materiali.TUTTI.size() && LastreVerticali.TUTTE.size() > 90,
			"Lastre registrate: " + LastreVerticali.TUTTE.size());
		for (Block b : LastreVerticali.TUTTE) {
			h.assertTrue(b instanceof LastraVerticaleBlock, "Non e' una lastra verticale: " + b);
			h.assertTrue(b.asItem() != null && b.asItem() != net.minecraft.world.item.Items.AIR, "Manca l'oggetto di " + b);
		}
		h.succeed();
	}

	/** Cliccando il fianco di un muro la lastra si appoggia al muro; cliccando la sua faccia interna diventa blocco intero. */
	@GameTest
	public void controIlMuro(GameTestHelper h) {
		Player p = giocatore(h);
		BlockPos muro = new BlockPos(2, 1, 2);
		BlockPos lastra = muro.east();
		h.setBlock(muro, Blocks.STONE);

		clicca(h, p, muro, Direction.EAST, new Vec3(3.0, 1.5, 2.5));
		h.assertBlockPresent(quercia(), lastra);
		h.assertBlockProperty(lastra, LastraVerticaleBlock.FACING, Direction.WEST);
		h.assertBlockProperty(lastra, LastraVerticaleBlock.DOPPIA, false);
		// la forma e' mezzo blocco sul lato ovest (x da 0 a 0.5)
		BlockState stato = h.getBlockState(lastra);
		var forma = stato.getShape(h.getLevel(), h.absolutePos(lastra), CollisionContext.empty()).bounds();
		h.assertTrue(forma.minX == 0 && forma.maxX == 0.5 && forma.minZ == 0 && forma.maxZ == 1 && forma.maxY == 1, "Forma sbagliata: " + forma);

		// faccia interna (x = 3.5, guarda a est)
		clicca(h, p, lastra, Direction.EAST, new Vec3(3.5, 1.5, 2.5));
		h.assertBlockProperty(lastra, LastraVerticaleBlock.DOPPIA, true);
		h.assertTrue(h.getBlockState(lastra).getShape(h.getLevel(), h.absolutePos(lastra)).equals(Shapes.block()), "La doppia deve essere un blocco intero");
		h.succeed();
	}

	/** Cliccando sopra un blocco, la lastra va sul bordo piu' vicino al punto cliccato. */
	@GameTest
	public void daSopra(GameTestHelper h) {
		Player p = giocatore(h);
		BlockPos sotto = new BlockPos(4, 1, 4);
		BlockPos lastra = sotto.above();
		h.setBlock(sotto, Blocks.STONE);

		// vicino al bordo nord
		clicca(h, p, sotto, Direction.UP, new Vec3(4.5, 2.0, 4.1));
		h.assertBlockProperty(lastra, LastraVerticaleBlock.FACING, Direction.NORTH);
		h.assertBlockProperty(lastra, LastraVerticaleBlock.DOPPIA, false);

		// sopra la lastra, sulla meta' piena: ne nasce una nuova nel blocco sopra
		clicca(h, p, lastra, Direction.UP, new Vec3(4.5, 3.0, 4.2));
		h.assertBlockPresent(quercia(), lastra.above());
		h.assertBlockProperty(lastra, LastraVerticaleBlock.DOPPIA, false);

		// sopra la lastra, sulla meta' vuota: si riempie e diventa intera
		clicca(h, p, lastra, Direction.UP, new Vec3(4.5, 3.0, 4.8));
		h.assertBlockProperty(lastra, LastraVerticaleBlock.DOPPIA, true);

		// vicino al bordo est di un altro blocco
		BlockPos sotto2 = new BlockPos(1, 1, 5);
		h.setBlock(sotto2, Blocks.STONE);
		clicca(h, p, sotto2, Direction.UP, new Vec3(1.9, 2.0, 5.4));
		h.assertBlockProperty(sotto2.above(), LastraVerticaleBlock.FACING, Direction.EAST);
		h.succeed();
	}

	/** Una lastra rompendola ne lascia una, quella doppia due. */
	@GameTest
	public void bottino(GameTestHelper h) {
		BlockPos a = new BlockPos(1, 1, 1);
		BlockPos b = new BlockPos(5, 1, 5);
		h.setBlock(a, quercia().defaultBlockState());
		h.setBlock(b, quercia().defaultBlockState().setValue(LastraVerticaleBlock.DOPPIA, true));
		h.getLevel().destroyBlock(h.absolutePos(a), true);
		h.getLevel().destroyBlock(h.absolutePos(b), true);
		h.runAfterDelay(5, () -> {
			h.assertItemEntityCountIs(quercia().asItem(), a, 1.5, 1);
			h.assertItemEntityCountIs(quercia().asItem(), b, 1.5, 2);
			h.succeed();
		});
	}

	private static Player giocatore(GameTestHelper h) {
		Player p = h.makeMockPlayer(GameType.CREATIVE);
		p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(quercia(), 64));
		return p;
	}

	/** Clic destro con la lastra in mano sulla faccia {@code faccia} del blocco {@code pos}, nel punto {@code punto} (relativo al test). */
	private static void clicca(GameTestHelper h, Player p, BlockPos pos, Direction faccia, Vec3 punto) {
		BlockHitResult hit = new BlockHitResult(h.absoluteVec(punto), faccia, h.absolutePos(pos), false);
		p.getItemInHand(InteractionHand.MAIN_HAND).useOn(new UseOnContext(p, InteractionHand.MAIN_HAND, hit));
	}
}
