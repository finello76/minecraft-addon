package it.finello76.minecraft.addon.test;

import it.finello76.minecraft.addon.mare.AnimaleDiSpiaggia;
import it.finello76.minecraft.addon.mare.CavalluccioMarino;
import it.finello76.minecraft.addon.mare.CimaDiPalmaBlock;
import it.finello76.minecraft.addon.mare.ModMare;
import it.finello76.minecraft.addon.mare.Paguro;
import it.finello76.minecraft.addon.mare.PalmaCheCade;
import it.finello76.minecraft.addon.mare.TroncoDiPalmaBlock;
import it.finello76.minecraft.addon.nave.PezzoNaveBlock;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** La spiaggia: la palma che lascia cadere le noci di cocco e gli animali di mare. */
public class MareGameTests {
	private static final BlockPos BASE = new BlockPos(3, 1, 3);
	private static final BlockPos CIMA = BASE.above(3);

	private static void palma(GameTestHelper h) {
		for (int i = 0; i < 3; i++) {
			h.setBlock(BASE.above(i), ModMare.TRONCO_DI_PALMA);
		}
		h.setBlock(CIMA, ModMare.CIMA_DI_PALMA);
		for (Direction d : Direction.Plane.HORIZONTAL) {
			h.setBlock(CIMA.relative(d), ModMare.FOGLIA_DI_PALMA.defaultBlockState().setValue(PezzoNaveBlock.FACING, d));
		}
	}

	private static ServerPlayer giocatore(GameTestHelper h, ItemStack inMano) {
		ServerPlayer p = h.makeMockServerPlayerInLevel();
		p.setGameMode(GameType.SURVIVAL);
		Vec3 qui = Vec3.atBottomCenterOf(h.absolutePos(BASE.offset(2, 0, 0)));
		p.snapTo(qui.x, qui.y, qui.z);
		p.setItemInHand(InteractionHand.MAIN_HAND, inMano);
		return p;
	}

	/** Il clic destro vero di un giocatore, come arriva dal gioco. */
	private static InteractionResult clicca(GameTestHelper h, ServerPlayer p, BlockPos pos) {
		BlockPos abs = h.absolutePos(pos);
		return p.gameMode.useItemOn(p, h.getLevel(), p.getItemInHand(InteractionHand.MAIN_HAND), InteractionHand.MAIN_HAND,
			new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false));
	}

	private static List<ItemEntity> noci(GameTestHelper h) {
		return h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(BASE)).inflate(5), e -> e.getItem().is(ModMare.NOCE_DI_COCCO));
	}

	/** Due tocchi: niente. Al terzo cade una noce, e una delle tre appese sparisce. Vale toccando qualunque pezzo. */
	@GameTest(maxTicks = 100)
	public void alTerzoToccoCadeUnaNoce(GameTestHelper h) {
		palma(h);
		ServerPlayer p = giocatore(h, ItemStack.EMPTY);
		clicca(h, p, BASE);
		clicca(h, p, CIMA.east());
		h.assertTrue(noci(h).isEmpty(), "E' caduta troppo presto");
		clicca(h, p, CIMA);
		h.assertTrue(noci(h).size() == 1, "Noci cadute: " + noci(h).size());
		h.assertTrue(h.getBlockState(CIMA).getValue(CimaDiPalmaBlock.COCCHI) == 2, "Noci rimaste sbagliate");
		p.snapTo(p.position().add(0, 0, 30)); // cosi' non la raccoglie
		h.runAfterDelay(40, () -> {
			h.assertTrue(noci(h).size() == 1 && noci(h).getFirst().getY() < h.absolutePos(BASE).getY() + 0.5, "La noce non e' arrivata a terra");
			h.succeed();
		});
	}

	/** Anche i pugni (clic sinistro) contano come tocchi. */
	@GameTest
	public void anchePugni(GameTestHelper h) {
		palma(h);
		ServerPlayer p = giocatore(h, ItemStack.EMPTY);
		for (int i = 0; i < 3; i++) {
			h.getBlockState(BASE).attack(h.getLevel(), h.absolutePos(BASE), p);
		}
		h.assertTrue(noci(h).size() == 1, "Noci cadute: " + noci(h).size());
		h.succeed();
	}

	/** Dopo 9 tocchi le 3 noci sono finite e la palma e' ancora in piedi; il decimo la fa cadere, e i pezzi restano a terra. */
	@GameTest(maxTicks = 100)
	public void senzaNociCadeLaPalma(GameTestHelper h) {
		palma(h);
		ServerPlayer p = giocatore(h, ItemStack.EMPTY);
		for (int i = 0; i < 9; i++) {
			clicca(h, p, BASE);
		}
		h.assertTrue(noci(h).size() == 3, "Noci cadute: " + noci(h).size());
		h.assertBlockPresent(ModMare.TRONCO_DI_PALMA, BASE);
		h.assertTrue(h.getBlockState(CIMA).getValue(CimaDiPalmaBlock.COCCHI) == 0, "Doveva essere senza noci");
		clicca(h, p, BASE);
		for (BlockPos pos : new BlockPos[] { BASE, BASE.above(2), CIMA, CIMA.east(), CIMA.north() }) {
			h.assertBlockPresent(Blocks.AIR, pos);
		}
		p.snapTo(p.position().add(0, 0, 30)); // cosi' non raccoglie i pezzi
		h.runAfterDelay(PalmaCheCade.DURATA + 10, () -> {
			AABB zona = new AABB(h.absolutePos(BASE)).inflate(8);
			h.assertTrue(h.getLevel().getEntitiesOfClass(PalmaCheCade.class, zona).isEmpty(), "Sta ancora cadendo");
			Block[] blocchi = { ModMare.TRONCO_DI_PALMA, ModMare.CIMA_DI_PALMA, ModMare.FOGLIA_DI_PALMA };
			int[] quanti = { 3, 1, 4 };
			for (int i = 0; i < 3; i++) {
				Block b = blocchi[i];
				int n = h.getLevel().getEntitiesOfClass(ItemEntity.class, zona, e -> e.getItem().is(b.asItem())).stream().mapToInt(e -> e.getItem().getCount()).sum();
				h.assertTrue(n == quanti[i], "Pezzi a terra di " + b + ": " + n);
			}
			h.succeed();
		});
	}

	/** Due palme con le foglie che si toccano: cade solo quella toccata. I tronchi coricati li' accanto non si muovono. */
	@GameTest
	public void cadeSoloLaPalmaToccata(GameTestHelper h) {
		BlockPos a = new BlockPos(1, 1, 3);
		BlockPos b = new BlockPos(5, 1, 3);
		for (BlockPos base : new BlockPos[] { a, b }) {
			for (int i = 0; i < 3; i++) {
				h.setBlock(base.above(i), ModMare.TRONCO_DI_PALMA);
			}
			h.setBlock(base.above(3), ModMare.CIMA_DI_PALMA.defaultBlockState().setValue(CimaDiPalmaBlock.COCCHI, base == a ? 0 : 3));
		}
		h.setBlock(a.above(3).east(), ModMare.FOGLIA_DI_PALMA);
		h.setBlock(b.above(3).west(), ModMare.FOGLIA_DI_PALMA);
		h.setBlock(a.above(3).east(2), ModMare.FOGLIA_DI_PALMA);
		BlockPos trave = a.north();
		h.setBlock(trave, ModMare.TRONCO_DI_PALMA.defaultBlockState().setValue(TroncoDiPalmaBlock.AXIS, Direction.Axis.X));
		clicca(h, giocatore(h, ItemStack.EMPTY), a);
		h.assertBlockPresent(Blocks.AIR, a);
		h.assertBlockPresent(Blocks.AIR, a.above(3));
		h.assertBlockPresent(Blocks.AIR, a.above(3).east());
		h.assertBlockPresent(ModMare.TRONCO_DI_PALMA, trave);
		for (int i = 0; i < 3; i++) {
			h.assertBlockPresent(ModMare.TRONCO_DI_PALMA, b.above(i));
		}
		h.assertBlockPresent(ModMare.CIMA_DI_PALMA, b.above(3));
		h.assertBlockPresent(ModMare.FOGLIA_DI_PALMA, b.above(3).west());
		h.succeed();
	}

	/** Con un blocco in mano si costruisce, non si scuote; un tronco senza cima non fa niente. */
	@GameTest
	public void conUnBloccoInManoSiCostruisce(GameTestHelper h) {
		h.setBlock(BASE, ModMare.TRONCO_DI_PALMA);
		ServerPlayer p = giocatore(h, ItemStack.EMPTY);
		h.assertFalse(clicca(h, p, BASE).consumesAction(), "Il tronco da solo non deve fare niente");
		p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModMare.CIMA_DI_PALMA));
		clicca(h, p, BASE);
		h.assertBlockPresent(ModMare.CIMA_DI_PALMA, BASE.above());
		// la foglia si attacca al fianco della cima, rivolta in fuori
		p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModMare.FOGLIA_DI_PALMA));
		BlockPos cima = h.absolutePos(BASE.above());
		p.gameMode.useItemOn(p, h.getLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(cima), Direction.EAST, cima, false));
		h.assertTrue(h.getLevel().getBlockState(cima.east()).is(ModMare.FOGLIA_DI_PALMA)
			&& h.getLevel().getBlockState(cima.east()).getValue(PezzoNaveBlock.FACING) == Direction.EAST, "Foglia messa male");
		h.assertTrue(noci(h).isEmpty(), "Costruendo e' caduta una noce");
		h.succeed();
	}

	/** La noce di cocco si mangia e toglie la fame. */
	@GameTest
	public void laNoceSiMangia(GameTestHelper h) {
		ServerPlayer p = giocatore(h, new ItemStack(ModMare.NOCE_DI_COCCO, 2));
		p.getFoodData().setFoodLevel(10);
		h.assertTrue(p.getMainHandItem().use(h.getLevel(), p, InteractionHand.MAIN_HAND).consumesAction(), "Non si riesce a mangiare");
		ItemStack resto = p.getMainHandItem().finishUsingItem(h.getLevel(), p);
		h.assertTrue(p.getFoodData().getFoodLevel() == 14, "Fame: " + p.getFoodData().getFoodLevel());
		h.assertTrue(resto.getCount() == 1, "Ne deve restare una");
		h.succeed();
	}

	/** Rotti, i pezzi della palma tornano in mano. */
	@GameTest
	public void bottino(GameTestHelper h) {
		palma(h);
		for (BlockPos pos : new BlockPos[] { BASE, CIMA, CIMA.east() }) {
			h.getLevel().destroyBlock(h.absolutePos(pos), true);
		}
		for (Block b : new Block[] { ModMare.TRONCO_DI_PALMA, ModMare.CIMA_DI_PALMA, ModMare.FOGLIA_DI_PALMA }) {
			h.assertTrue(h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(CIMA)).inflate(5), e -> e.getItem().is(b.asItem())).size() == 1,
				"Bottino sbagliato: " + b);
		}
		h.succeed();
	}

	/** Granchio, aragosta e paguro camminano sul fondo dell'acqua senza annegare e senza venire a galla. */
	@GameTest(maxTicks = 500)
	public void camminanoSulFondo(GameTestHelper h) {
		vasca(h);
		List<AnimaleDiSpiaggia> animali = List.of(
			h.spawn(ModMare.GRANCHIO, new BlockPos(2, 2, 2)), h.spawn(ModMare.ARAGOSTA, new BlockPos(4, 2, 4)), h.spawn(ModMare.PAGURO, new BlockPos(2, 2, 5)));
		List<Vec3> prima = animali.stream().map(Entity::position).toList();
		double[] percorso = new double[3];
		h.onEachTick(() -> {
			for (int i = 0; i < 3; i++) {
				percorso[i] = Math.max(percorso[i], animali.get(i).position().subtract(prima.get(i)).horizontalDistance());
			}
		});
		h.runAfterDelay(450, () -> {
			for (int i = 0; i < 3; i++) {
				AnimaleDiSpiaggia a = animali.get(i);
				h.assertTrue(a.isAlive() && a.getHealth() == a.getMaxHealth(), "Sta male: " + a);
				h.assertTrue(a.getY() < h.absolutePos(new BlockPos(0, 2, 0)).getY() + 0.6, "E' venuto a galla: " + a);
				h.assertTrue(percorso[i] > 0.8, "Non si e' mosso: " + a + " " + percorso[i]);
			}
			h.succeed();
		});
	}

	/** Il cavalluccio nuota, resta in acqua e tiene il suo colore. */
	@GameTest(maxTicks = 1500)
	public void ilCavalluccioNuota(GameTestHelper h) {
		vasca(h);
		CavalluccioMarino c = h.spawn(ModMare.CAVALLUCCIO_MARINO, new BlockPos(3, 3, 3));
		c.setColore(2);
		Vec3 prima = c.position();
		double[] percorso = new double[1];
		h.onEachTick(() -> percorso[0] = Math.max(percorso[0], c.position().distanceTo(prima)));
		h.succeedWhen(() -> { // parte quando vuole lui: si aspetta che abbia fatto un po' di strada
			h.assertTrue(c.isAlive() && c.isInWater(), "Non e' piu' in acqua");
			h.assertTrue(percorso[0] > 0.8, "Non ha nuotato: " + percorso[0]);
			var out = net.minecraft.world.level.storage.TagValueOutput.createWithoutContext(net.minecraft.util.ProblemReporter.DISCARDING);
			c.saveWithoutId(out);
			h.assertTrue(out.buildResult().getIntOr("Colore", -1) == 2, "Colore non salvato");
		});
	}

	/** Toccato, il paguro si chiude nella conchiglia: resta fermo, i colpi fanno meno male, poi esce. */
	@GameTest(maxTicks = 120)
	public void ilPaguroSiChiude(GameTestHelper h) {
		h.setBlock(new BlockPos(3, 0, 3), Blocks.SAND);
		Paguro paguro = h.spawn(ModMare.PAGURO, new BlockPos(3, 1, 3));
		ServerPlayer p = giocatore(h, ItemStack.EMPTY);
		h.assertTrue(paguro.interact(p, InteractionHand.MAIN_HAND, Vec3.ZERO).consumesAction(), "Non reagisce al tocco");
		h.assertTrue(paguro.staFacendoIlGesto(), "Non si e' chiuso");
		paguro.hurtServer(h.getLevel(), h.getLevel().damageSources().generic(), 4.0F);
		h.assertTrue(paguro.getHealth() == paguro.getMaxHealth() - 1.0F, "Vita: " + paguro.getHealth());
		h.runAfterDelay(20, () -> h.assertTrue(paguro.gesto(1.0F) == 1.0F, "Non e' chiuso del tutto"));
		h.runAfterDelay(80, () -> {
			h.assertTrue(!paguro.staFacendoIlGesto() && paguro.gesto(1.0F) == 0.0F, "Non e' piu' uscito");
			h.succeed();
		});
	}

	/** Una vasca 7x7 di vetro col fondo di sabbia e 3 blocchi d'acqua. */
	private static void vasca(GameTestHelper h) {
		for (int x = 0; x < 8; x++) {
			for (int z = 0; z < 8; z++) {
				boolean bordo = x == 0 || z == 0 || x == 7 || z == 7;
				h.setBlock(new BlockPos(x, 1, z), Blocks.SAND);
				for (int y = 2; y < 5; y++) {
					h.setBlock(new BlockPos(x, y, z), bordo ? Blocks.GLASS : Blocks.WATER);
				}
			}
		}
	}
}
