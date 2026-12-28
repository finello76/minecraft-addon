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

	/** I cubi cavi: da fuori si puntano come un cubo intero (si impilano cliccando sopra), l'entrata guarda chi la piazza, e si rompono da oggetti. */
	@GameTest
	public void cubiCavi(GameTestHelper h) {
		h.assertTrue(LastreVerticali.CUBI_CAVI.size() == 8, "Cubi cavi: " + LastreVerticali.CUBI_CAVI.size());
		BlockPos sotto = h.absolutePos(new BlockPos(3, 1, 3));
		h.getLevel().setBlockAndUpdate(sotto, Blocks.STONE.defaultBlockState());
		for (Block cavo : LastreVerticali.CUBI_CAVI) {
			for (Direction verso : Direction.Plane.HORIZONTAL) {
				Player p = h.makeMockPlayer(GameType.CREATIVE);
				p.setPos(Vec3.atBottomCenterOf(sotto.relative(verso.getOpposite(), 3)));
				p.setYRot(verso.toYRot());
				p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(cavo, 64));
				for (int i = 0; i < 2; i++) {
				if (i == 1) {
					// il secondo piazzato guardando da un'altra parte: deve girarsi come quello sotto
					p.setYRot(verso.getClockWise().toYRot());
				}
				BlockPos su = sotto.above(i);
					p.getMainHandItem().useOn(new UseOnContext(p, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(su).add(0, 0.5, 0), Direction.UP, su, false)));
					BlockState stato = h.getLevel().getBlockState(su.above());
					h.assertTrue(stato.is(cavo), "Non impilato: " + cavo);
					h.assertTrue(stato.getShape(h.getLevel(), su.above(), CollisionContext.of(p)).equals(Shapes.block()), "Da fuori deve essere un cubo intero");
					var pareti = stato.getCollisionShape(h.getLevel(), su.above());
					var corpo = Shapes.create(new net.minecraft.world.phys.AABB(0.05, 0, 0.05, 0.95, 1, 0.95));
					h.assertTrue(!Shapes.joinIsNotEmpty(pareti, corpo, net.minecraft.world.phys.shapes.BooleanOp.AND), "Il giocatore non ci sta dentro");
					if (cavo instanceof com.lastreverticali.CuboCavoApertoBlock) {
						h.assertTrue(stato.getValue(com.lastreverticali.CuboCavoApertoBlock.FACING) == verso.getOpposite(), "L'entrata deve guardare il giocatore");
					}
				}
				h.getLevel().removeBlock(sotto.above(), false);
				h.getLevel().removeBlock(sotto.above(2), false);
			}
			var bottino = Block.getDrops(cavo.defaultBlockState(), h.getLevel(), sotto, null, null, new ItemStack(net.minecraft.world.item.Items.NETHERITE_PICKAXE));
			h.assertTrue(bottino.size() == 1 && bottino.getFirst().is(cavo.asItem()), "Bottino sbagliato di " + cavo + ": " + bottino);
		}
		for (String r : new String[] { "tronco_cavo_quercia", "tronco_cavo_quercia_aperto", "tronco_cavo_quercia_da_aperto", "cubo_cavo_mattoni", "cubo_cavo_mattoni_aperto", "cubo_cavo_mattoni_da_aperto",
			"cubo_cavo_lana_bianca", "cubo_cavo_lana_bianca_aperto", "cubo_cavo_lana_bianca_da_aperto", "cubo_cavo_lana_rossa", "cubo_cavo_lana_rossa_aperto", "cubo_cavo_lana_rossa_da_aperto" }) {
			h.assertTrue(h.getLevel().getServer().getRecipeManager().byKey(net.minecraft.resources.ResourceKey.create(
				net.minecraft.core.registries.Registries.RECIPE, LastreVerticali.id(r))).isPresent(), "Manca la ricetta " + r);
		}
		h.succeed();
	}

	/** Le porte di legno si attaccano al buco di due cubi con entrata, si aprono, e rompendo un cubo cade una porta sola. */
	@GameTest
	public void portaNelBuco(GameTestHelper h) {
		var PORTA = com.lastreverticali.CuboCavoApertoBlock.PORTA;
		var OPEN = com.lastreverticali.CuboCavoApertoBlock.OPEN;
		BlockPos sotto = h.absolutePos(new BlockPos(3, 1, 3));
		BlockPos sopra = sotto.above();
		var level = h.getLevel();
		BlockState cubo = LastreVerticali.CUBI_CAVI.get(1).defaultBlockState();
		int provate = 0;
		for (com.lastreverticali.TipoPorta tipo : com.lastreverticali.TipoPorta.values()) {
			if (tipo == com.lastreverticali.TipoPorta.NESSUNA) {
				continue;
			}
			Player p = h.makeMockPlayer(GameType.SURVIVAL);
			p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(tipo.porta(), 2));
			BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(sopra), Direction.NORTH, sopra, false);
			level.setBlockAndUpdate(sopra, cubo);
			// un cubo solo non basta
			level.getBlockState(sopra).useItemOn(p.getMainHandItem(), level, p, InteractionHand.MAIN_HAND, hit);
			h.assertTrue(p.getMainHandItem().getCount() == 2 && level.getBlockState(sopra).getValue(PORTA) == com.lastreverticali.TipoPorta.NESSUNA, "Con un cubo solo non si deve attaccare");
			level.setBlockAndUpdate(sotto, cubo);
			// cliccando il cubo di sopra
			level.getBlockState(sopra).useItemOn(p.getMainHandItem(), level, p, InteractionHand.MAIN_HAND, hit);
			h.assertTrue(p.getMainHandItem().getCount() == 1, "Porta non consumata: " + tipo);
			var buco = Shapes.create(new net.minecraft.world.phys.AABB(0.2, 0, 0, 0.8, 1, 0.8));
			for (boolean aperta : new boolean[] { false, true, false }) {
				for (BlockPos pos : new BlockPos[] { sotto, sopra }) {
					BlockState s = level.getBlockState(pos);
					h.assertTrue(s.getValue(PORTA) == tipo && s.getValue(OPEN) == aperta, "Porta " + tipo + " sbagliata: " + s);
					h.assertTrue(Shapes.joinIsNotEmpty(s.getCollisionShape(level, pos), buco, net.minecraft.world.phys.shapes.BooleanOp.AND) != aperta, "Passaggio sbagliato: " + s);
				}
				level.getBlockState(sotto).useWithoutItem(level, p, hit.withPosition(sotto));
			}
			provate++;
			if (tipo != com.lastreverticali.TipoPorta.POPLAR) {
				level.removeBlock(sotto, false);
				level.removeBlock(sopra, false);
			}
		}
		h.assertTrue(provate == 13, "Porte provate: " + provate);
		// l'ultima porta e' ancora attaccata: si rompe il cubo di sotto
		level.removeBlock(sotto, false);
		h.runAfterDelay(5, () -> {
			h.assertTrue(level.getBlockState(sopra).getValue(PORTA) == com.lastreverticali.TipoPorta.NESSUNA, "La mezza porta doveva sparire");
			h.assertItemEntityCountIs(net.minecraft.world.level.block.Blocks.POPLAR_DOOR.asItem(), new BlockPos(3, 1, 3), 3, 1);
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
