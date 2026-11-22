package it.finello76.minecraft.addon.nuvole.test;

import it.finello76.minecraft.addon.nuvole.ColonnaBlock;
import it.finello76.minecraft.addon.nuvole.NuvolaItem;
import it.finello76.minecraft.addon.nuvole.Nuvole;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Test automatici delle nuvole e delle colonne in un server Minecraft vero (./gradlew runGameTest). */
public class NuvoleGameTests {
	/** Gli 8 blocchi esistono e hanno il loro oggetto; il marmo si rompe col piccone. Le nuvole compaiono nel vuoto. */
	@GameTest
	public void registrati(GameTestHelper h) {
		h.assertTrue(Nuvole.tutti().size() == 8, "Blocchi registrati: " + Nuvole.tutti().size());
		for (Block b : Nuvole.tutti()) {
			h.assertTrue(b.asItem() != Items.AIR, "Manca l'oggetto di " + b);
		}
		for (Block b : new Block[] { Nuvole.NUVOLA, Nuvole.LASTRA_DI_NUVOLA, Nuvole.SCALINI_DI_NUVOLA }) {
			h.assertTrue(b.asItem() instanceof NuvolaItem, "La nuvola deve comparire nel vuoto: " + b);
		}
		for (Block b : new Block[] { Nuvole.COLONNA_BASE, Nuvole.COLONNA_FUSTO, Nuvole.COLONNA_CAPITELLO, Nuvole.TRABEAZIONE, Nuvole.BLOCCO_DI_MARMO }) {
			h.assertTrue(b.defaultBlockState().is(BlockTags.MINEABLE_WITH_PICKAXE), "Non si rompe col piccone: " + b);
		}
		h.succeed();
	}

	/** Clic destro nel vuoto: la nuvola compare 3 blocchi davanti agli occhi e resta sospesa in aria. */
	@GameTest
	public void nuvolaCompareDavanti(GameTestHelper h) {
		Player p = h.makeMockPlayer(GameType.SURVIVAL);
		// a mezz'aria in mezzo alla zona del test, dritto davanti a se'
		// (qui si lavora con le coordinate assolute: relativePos/absolutePos non sono l'uno l'inverso dell'altro nei test ruotati)
		p.snapTo(h.absoluteVec(new Vec3(4.5, 2, 4.5)), 0, 0);
		p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Nuvole.NUVOLA, 5));
		BlockPos atteso = NuvolaItem.davanti(p);
		h.assertTrue(Vec3.atCenterOf(atteso).distanceTo(p.getEyePosition()) < 3.9, "Troppo lontano: " + atteso);

		InteractionResult r = p.getItemInHand(InteractionHand.MAIN_HAND).use(h.getLevel(), p, InteractionHand.MAIN_HAND);
		h.assertTrue(r.consumesAction(), "Il clic non ha fatto niente: " + r);
		h.assertTrue(h.getLevel().getBlockState(atteso).is(Nuvole.NUVOLA), "La nuvola non e' comparsa davanti");
		h.assertTrue(h.getLevel().getBlockState(atteso.below()).isAir(), "Sotto alla nuvola doveva esserci aria");
		h.assertTrue(p.getItemInHand(InteractionHand.MAIN_HAND).getCount() == 4, "Doveva usare una nuvola");

		// di nuovo nello stesso punto: c'e' gia' la nuvola, non succede niente
		InteractionResult r2 = p.getItemInHand(InteractionHand.MAIN_HAND).use(h.getLevel(), p, InteractionHand.MAIN_HAND);
		h.assertTrue(!r2.consumesAction(), "Non doveva piazzarne un'altra");
		h.assertTrue(p.getItemInHand(InteractionHand.MAIN_HAND).getCount() == 4, "Non doveva usare un'altra nuvola");

		// anche lastre e scalini compaiono nel vuoto
		p.snapTo(p.position().add(0, 2, 0), 0, 0);
		p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Nuvole.SCALINI_DI_NUVOLA, 1));
		BlockPos scalini = NuvolaItem.davanti(p);
		p.getItemInHand(InteractionHand.MAIN_HAND).use(h.getLevel(), p, InteractionHand.MAIN_HAND);
		h.assertTrue(h.getLevel().getBlockState(scalini).is(Nuvole.SCALINI_DI_NUVOLA), "Gli scalini non sono comparsi");
		h.succeed();
	}

	/** Atterrando dopo un volo di 10 blocchi su una nuvola (cubo, lastra, scalini) non ci si fa male; sulla pietra si'. */
	@GameTest
	public void atterraggioMorbido(GameTestHelper h) {
		Block[] blocchi = { Blocks.STONE, Nuvole.NUVOLA, Nuvole.LASTRA_DI_NUVOLA, Nuvole.SCALINI_DI_NUVOLA };
		for (int i = 0; i < blocchi.length; i++) {
			BlockPos pos = new BlockPos(1 + i * 2, 1, 1);
			h.setBlock(pos, blocchi[i]);
			Pig maiale = h.spawnWithNoFreeWill(EntityTypes.PIG, new Vec3(1.5 + i * 2, 2, 1.5));
			blocchi[i].fallOn(h.getLevel(), h.getBlockState(pos), h.absolutePos(pos), maiale, 10.0);
			boolean ferito = maiale.getHealth() < maiale.getMaxHealth();
			h.assertTrue(ferito == (i == 0), (ferito ? "Si e' fatto male su " : "Doveva farsi male su ") + blocchi[i]);
		}
		h.succeed();
	}

	/** I pezzi di colonna hanno la loro forma: fusto stretto, base e capitello larghi 16 in basso/in alto. */
	@GameTest
	public void formeColonna(GameTestHelper h) {
		var fusto = ColonnaBlock.forma(ColonnaBlock.Pezzo.FUSTO).bounds();
		h.assertTrue(fusto.minX == 2 / 16.0 && fusto.maxX == 14 / 16.0 && fusto.minY == 0 && fusto.maxY == 1, "Fusto: " + fusto);
		var base = ColonnaBlock.forma(ColonnaBlock.Pezzo.BASE);
		h.assertTrue(base.bounds().minX == 0 && base.bounds().maxY == 1, "Base: " + base.bounds());
		var capitello = ColonnaBlock.forma(ColonnaBlock.Pezzo.CAPITELLO);
		h.assertTrue(capitello.bounds().minX == 0 && capitello.bounds().maxZ == 1, "Capitello: " + capitello.bounds());

		// una colonna intera si costruisce impilando i pezzi
		BlockPos b = new BlockPos(2, 1, 2);
		h.setBlock(b, Nuvole.COLONNA_BASE);
		h.setBlock(b.above(), Nuvole.COLONNA_FUSTO);
		h.setBlock(b.above(2), Nuvole.COLONNA_CAPITELLO);
		h.setBlock(b.above(3), Nuvole.TRABEAZIONE);
		h.assertBlockPresent(Nuvole.TRABEAZIONE, b.above(3));
		h.succeed();
	}

	/** Rompendo un blocco cade il blocco stesso (il marmo col piccone); la lastra doppia ne lascia 2. */
	@GameTest
	public void bottino(GameTestHelper h) {
		BlockPos nuvola = new BlockPos(1, 1, 1);
		BlockPos fusto = new BlockPos(4, 1, 1);
		BlockPos lastra = new BlockPos(1, 1, 4);
		h.setBlock(nuvola, Nuvole.NUVOLA);
		h.setBlock(fusto, Nuvole.COLONNA_FUSTO);
		h.setBlock(lastra, Nuvole.LASTRA_DI_NUVOLA.defaultBlockState()
			.setValue(net.minecraft.world.level.block.SlabBlock.TYPE, net.minecraft.world.level.block.state.properties.SlabType.DOUBLE));
		Player p = h.makeMockPlayer(GameType.SURVIVAL);
		p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_PICKAXE));
		for (BlockPos pos : new BlockPos[] { nuvola, fusto, lastra }) {
			h.getLevel().destroyBlock(h.absolutePos(pos), true, p);
		}
		h.runAfterDelay(5, () -> {
			h.assertItemEntityCountIs(Nuvole.NUVOLA.asItem(), nuvola, 1.5, 1);
			h.assertItemEntityCountIs(Nuvole.COLONNA_FUSTO.asItem(), fusto, 1.5, 1);
			h.assertItemEntityCountIs(Nuvole.LASTRA_DI_NUVOLA.asItem(), lastra, 1.5, 2); // la lastra doppia ne lascia 2
			h.succeed();
		});
	}

	/** Le ricette sono caricate (banco da lavoro e tagliapietre). */
	@GameTest
	public void ricette(GameTestHelper h) {
		for (Block b : Nuvole.tutti()) {
			String nome = BuiltInRegistries.BLOCK.getKey(b).getPath();
			controllaRicetta(h, nome);
			if (b.defaultBlockState().is(BlockTags.MINEABLE_WITH_PICKAXE)) {
				controllaRicetta(h, nome + "_dal_tagliapietre");
			}
		}
		h.succeed();
	}

	private static void controllaRicetta(GameTestHelper h, String nome) {
		var chiave = ResourceKey.create(Registries.RECIPE, Nuvole.id(nome));
		h.assertTrue(h.getLevel().getServer().getRecipeManager().byKey(chiave).isPresent(), "Manca la ricetta " + nome);
	}
}
