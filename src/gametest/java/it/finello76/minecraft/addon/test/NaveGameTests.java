package it.finello76.minecraft.addon.test;

import it.finello76.minecraft.addon.nave.CannoneBlock;
import it.finello76.minecraft.addon.nave.GalleggianteItem;
import it.finello76.minecraft.addon.nave.ModNave;
import it.finello76.minecraft.addon.nave.Nave;
import it.finello76.minecraft.addon.nave.PezzoNaveBlock;
import it.finello76.minecraft.addon.nave.Scimmia;
import it.finello76.minecraft.addon.nave.Varo;
import it.finello76.minecraft.addon.persona.ModPersona;
import it.finello76.minecraft.addon.persona.Persona;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.decoration.painting.Painting;
import net.minecraft.world.entity.decoration.painting.PaintingVariants;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.phys.Vec3;

/**
 * Test delle navi: una vasca d'acqua 6x6 (pelo dell'acqua a y=2) con dentro una barchetta 2x4: scafo di cubi
 * galleggianti, timone, albero con la vela e un cannone. Il timone ha il capitano a nord, quindi la nave va verso sud.
 */
public class NaveGameTests {
	private static final BlockPos TIMONE = new BlockPos(3, 3, 3);

	/** Vasca di pietra: fondo a y=0, acqua a y=1 e y=2 da x/z 1 a 6, bordi di pietra. */
	private static void vasca(final GameTestHelper h) {
		for (int x = 0; x < 8; x++) {
			for (int z = 0; z < 8; z++) {
				h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
				boolean bordo = x == 0 || z == 0 || x == 7 || z == 7;
				for (int y = 1; y <= 2; y++) {
					h.setBlock(new BlockPos(x, y, z), bordo ? Blocks.STONE : Blocks.WATER);
				}
			}
		}
	}

	/** La barchetta: scafo 2x4 al pelo dell'acqua (y=2), timone, albero con vela, cannone che guarda a est. */
	private static void barchetta(final GameTestHelper h, final int y) {
		for (int x = 3; x <= 4; x++) {
			for (int z = 2; z <= 5; z++) {
				h.setBlock(new BlockPos(x, y, z), ModNave.CUBO_GALLEGGIANTE);
			}
		}
		h.setBlock(TIMONE.atY(y + 1), ModNave.TIMONE.defaultBlockState().setValue(PezzoNaveBlock.FACING, Direction.NORTH));
		h.setBlock(new BlockPos(4, y + 1, 4), ModNave.ALBERO.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y));
		h.setBlock(new BlockPos(4, y + 2, 4), ModNave.ALBERO.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y));
		h.setBlock(new BlockPos(4, y + 2, 3), ModNave.VELE.getFirst().defaultBlockState().setValue(PezzoNaveBlock.FACING, Direction.SOUTH));
		h.setBlock(new BlockPos(4, y + 1, 5), ModNave.CANNONE.defaultBlockState().setValue(PezzoNaveBlock.FACING, Direction.EAST));
	}

	private static int conta(final GameTestHelper h, final Block block) {
		int n = 0;
		for (int x = 0; x < 8; x++) {
			for (int y = 0; y < 7; y++) {
				for (int z = 0; z < 8; z++) {
					if (h.getBlockState(new BlockPos(x, y, z)).is(block)) {
						n++;
					}
				}
			}
		}
		return n;
	}

	/** Tutti i pezzi hanno l'oggetto e la ricetta; lo scafo si piazza sull'acqua; il legno si rompe con l'ascia. */
	@GameTest
	public void registrati(final GameTestHelper h) {
		h.assertTrue(ModNave.PEZZI.size() == 33, "pezzi: " + ModNave.PEZZI.size());
		for (Block b : ModNave.PEZZI) {
			h.assertTrue(b.asItem() != Items.AIR, "manca l'oggetto di " + b);
			String nome = BuiltInRegistries.BLOCK.getKey(b).getPath();
			var chiave = ResourceKey.create(Registries.RECIPE, it.finello76.minecraft.addon.SuperPistoni.id(nome));
			h.assertTrue(h.getLevel().getServer().getRecipeManager().byKey(chiave).isPresent(), "manca la ricetta " + nome);
		}
		for (Block b : ModNave.SCAFO) {
			h.assertTrue(b.asItem() instanceof GalleggianteItem, "lo scafo deve piazzarsi sull'acqua: " + b);
			h.assertTrue(b.defaultBlockState().is(BlockTags.MINEABLE_WITH_AXE), "non si rompe con l'ascia: " + b);
		}
		for (Block b : ModNave.VOLANTI) {
			h.assertTrue(b.asItem() instanceof it.finello76.minecraft.addon.nave.VolanteItem, "il cubo volante deve piazzarsi nel vuoto: " + b);
			h.assertTrue(b.defaultBlockState().is(BlockTags.MINEABLE_WITH_AXE), "non si rompe con l'ascia: " + b);
		}
		h.assertTrue(ModNave.SARTIAME.defaultBlockState().is(BlockTags.CLIMBABLE), "sul sartiame ci si deve arrampicare");
		h.assertTrue(ModNave.CANNONE.defaultBlockState().is(BlockTags.MINEABLE_WITH_PICKAXE), "il cannone si rompe col piccone");
		h.succeed();
	}

	/** Clic destro guardando il mare: il cubo galleggiante prende il posto dell'acqua della superficie. */
	@GameTest
	public void siPiazzaSullAcqua(final GameTestHelper h) {
		vasca(h);
		Player p = h.makeMockPlayer(GameType.SURVIVAL);
		p.snapTo(h.absoluteVec(new Vec3(2.5, 3.2, 2.5)), 0.0F, 90.0F); // guarda giu'
		p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModNave.CUBO_GALLEGGIANTE, 64));
		InteractionResult r = p.getItemInHand(InteractionHand.MAIN_HAND).use(h.getLevel(), p, InteractionHand.MAIN_HAND);
		h.assertTrue(r.consumesAction(), "il clic sull'acqua non ha fatto niente: " + r);
		h.assertBlockPresent(ModNave.CUBO_GALLEGGIANTE, new BlockPos(2, 2, 2));
		h.assertBlockPresent(Blocks.WATER, new BlockPos(2, 1, 2));
		h.succeed();
	}

	/** Clic destro nel vuoto: il cubo volante compare in aria davanti al giocatore, 3 blocchi dagli occhi. */
	@GameTest
	public void cuboVolanteSiPiazzaInAria(final GameTestHelper h) {
		Player p = h.makeMockPlayer(GameType.SURVIVAL);
		p.snapTo(h.absoluteVec(new Vec3(2.5, 2.0, 2.5)), 0.0F, 0.0F); // guarda a sud, dritto davanti a se'
		p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModNave.CUBO_VOLANTE, 64));
		InteractionResult r = p.getItemInHand(InteractionHand.MAIN_HAND).use(h.getLevel(), p, InteractionHand.MAIN_HAND);
		h.assertTrue(r.consumesAction(), "il clic nel vuoto non ha fatto niente: " + r);
		h.assertBlockPresent(ModNave.CUBO_VOLANTE, new BlockPos(2, 3, 5));
		h.succeed();
	}

	/**
	 * Il galeone volante: una barchetta di cubi volanti costruita in aria (niente acqua) salpa lo stesso, resta sospesa
	 * senza cadere, puo' salire ma non entrare nel pavimento; senza capitano si riormeggia in aria, dov'e' arrivata.
	 */
	@GameTest(maxTicks = 60)
	public void galeoneVolante(final GameTestHelper h) {
		for (int x = 0; x < 8; x++) {
			for (int z = 0; z < 8; z++) {
				h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
			}
		}
		for (int x = 3; x <= 4; x++) {
			for (int z = 2; z <= 5; z++) {
				h.setBlock(new BlockPos(x, 3, z), z == 2 ? ModNave.CUBO_GALLEGGIANTE : ModNave.CUBO_VOLANTE);
			}
		}
		h.setBlock(TIMONE.atY(4), ModNave.TIMONE.defaultBlockState().setValue(PezzoNaveBlock.FACING, Direction.NORTH));
		h.setBlock(new BlockPos(4, 4, 4), ModNave.ALBERO.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y));
		h.setBlock(new BlockPos(4, 5, 3), ModNave.VELE.getFirst().defaultBlockState().setValue(PezzoNaveBlock.FACING, Direction.SOUTH));
		h.setBlock(new BlockPos(4, 5, 4), ModNave.ALBERO.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y));
		h.setBlock(new BlockPos(4, 4, 5), ModNave.CANNONE.defaultBlockState().setValue(PezzoNaveBlock.FACING, Direction.EAST));

		Nave nave = Varo.vara(h.getLevel(), h.absolutePos(TIMONE.atY(4)), null);
		h.assertTrue(nave != null, "il galeone volante non e' salpato");
		h.assertTrue(nave.volante(), "doveva essere volante");
		h.assertTrue(nave.getCarrozzeria().pezzi().size() == 13, "pezzi: " + nave.getCarrozzeria().pezzi().size());
		h.assertTrue(Math.abs(nave.getY() - h.absolutePos(new BlockPos(0, 3, 0)).getY()) < 0.01, "y=" + nave.getY());
		h.assertBlockPresent(Blocks.AIR, new BlockPos(3, 3, 3)); // niente acqua al suo posto
		h.assertTrue(nave.puoAndare(new Vec3(0.0, 2.0, 0.0)), "in cielo doveva poter salire"); // (a y=8 c'e' il soffitto della prova)
		h.assertTrue(nave.puoAndare(new Vec3(0.0, -2.0, 1.0)), "doveva poter scendere fin sopra il pavimento");
		h.assertTrue(!nave.puoAndare(new Vec3(0.0, -3.0, 0.0)), "non doveva entrare nel pavimento");

		nave.setPos(nave.position().add(0.0, 2.0, 1.0));
		double y = nave.getY();
		h.runAfterDelay(1, () -> h.assertTrue(nave.isRemoved() || Math.abs(nave.getY() - y) < 1.0E-6, "il galeone doveva restare sospeso"));
		h.runAfterDelay(3, () -> {
			h.assertTrue(nave.isRemoved(), "senza capitano il galeone doveva ormeggiarsi");
			for (int x = 3; x <= 4; x++) {
				for (int z = 4; z <= 6; z++) {
					h.assertBlockPresent(ModNave.CUBO_VOLANTE, new BlockPos(x, 5, z));
				}
			}
			h.assertBlockPresent(ModNave.CUBO_GALLEGGIANTE, new BlockPos(3, 5, 3));
			h.assertBlockPresent(ModNave.TIMONE, new BlockPos(3, 6, 4));
			h.assertBlockPresent(ModNave.CANNONE, new BlockPos(4, 6, 6));
			h.assertEntityNotPresent(EntityTypes.ITEM);
			h.succeed();
		});
	}

	/**
	 * La barchetta salpa: diventa una nave che naviga, al suo posto torna l'acqua; va avanti nell'acqua ma non sulla
	 * pietra del bordo; senza capitano si riormeggia tutta intera, di nuovo al pelo dell'acqua.
	 */
	@GameTest(maxTicks = 60)
	public void salpaNavigaEOrmeggia(final GameTestHelper h) {
		vasca(h);
		barchetta(h, 2);
		Nave nave = Varo.vara(h.getLevel(), h.absolutePos(TIMONE), null);
		h.assertTrue(nave != null, "la nave non e' salpata");
		h.assertTrue(nave.getCarrozzeria().pezzi().size() == 13, "pezzi: " + nave.getCarrozzeria().pezzi().size());
		h.assertTrue(nave.vele() == 1, "vele: " + nave.vele());
		h.assertTrue(Math.abs(nave.getY() - h.absolutePos(new BlockPos(0, 2, 0)).getY()) < 0.01, "la nave doveva stare al pelo dell'acqua: y=" + nave.getY());
		h.assertBlockPresent(Blocks.AIR, TIMONE);
		h.assertTrue(h.getLevel().getFluidState(h.absolutePos(new BlockPos(3, 2, 2))).is(FluidTags.WATER), "dove c'era lo scafo doveva tornare l'acqua");
		h.assertBlockPresent(Blocks.STONE, new BlockPos(3, 0, 3)); // il fondo resta li'

		h.assertTrue(nave.asciutti(nave.position(), nave.getYRot()) == 0, "la nave doveva essere tutta in acqua");
		Vec3 sud = nave.ruota(0.0, 0.0, 1.0, nave.getYRot());
		h.assertTrue(sud.z > 0.99, "la nave doveva guardare a sud: " + sud);
		h.assertTrue(nave.puoAndare(new Vec3(0.0, 0.0, 1.0)), "un blocco avanti c'e' ancora acqua");
		h.assertTrue(!nave.puoAndare(new Vec3(0.0, 0.0, 2.0)), "due blocchi avanti c'e' il bordo di pietra");
		h.assertTrue(!nave.puoAndare(new Vec3(3.0, 0.0, 0.0)), "a est c'e' il bordo di pietra");

		nave.setPos(nave.position().add(0.0, 0.0, 1.0));
		h.runAfterDelay(3, () -> {
			h.assertTrue(nave.isRemoved(), "senza capitano la nave doveva ormeggiarsi");
			h.assertTrue(conta(h, ModNave.CUBO_GALLEGGIANTE) == 8, "scafo: " + conta(h, ModNave.CUBO_GALLEGGIANTE));
			for (int x = 3; x <= 4; x++) {
				for (int z = 3; z <= 6; z++) {
					h.assertBlockPresent(ModNave.CUBO_GALLEGGIANTE, new BlockPos(x, 2, z));
				}
			}
			h.assertBlockPresent(ModNave.TIMONE, TIMONE.south());
			h.assertBlockPresent(ModNave.CANNONE, new BlockPos(4, 3, 6));
			h.assertTrue(conta(h, ModNave.ALBERO) == 2 && conta(h, ModNave.VELE.getFirst()) == 1, "albero o vela persi");
			h.assertEntityNotPresent(EntityTypes.ITEM);
			h.succeed();
		});
	}

	/**
	 * Uno scafo vuoto con il fondo sotto il pelo dell'acqua: costruito in mare la stiva e' piena d'acqua, ma dopo
	 * aver salpato e ormeggiato la stiva e' asciutta (e in mare non restano buchi).
	 */
	@GameTest(maxTicks = 40)
	public void stivaAsciutta(final GameTestHelper h) {
		vasca(h);
		// fondo a y=1 (sott'acqua), fianchi a y=2 (al pelo dell'acqua) e un ponte di fianchi a y=3; dentro 2x3 vuoto
		for (int x = 2; x <= 5; x++) {
			for (int z = 1; z <= 5; z++) {
				boolean fianco = x == 2 || x == 5 || z == 1 || z == 5;
				h.setBlock(new BlockPos(x, 1, z), ModNave.CUBO_GALLEGGIANTE);
				if (fianco) {
					h.setBlock(new BlockPos(x, 2, z), ModNave.CUBO_GALLEGGIANTE);
				}
			}
		}
		BlockPos timone = new BlockPos(3, 3, 1);
		h.setBlock(timone, ModNave.TIMONE.defaultBlockState().setValue(PezzoNaveBlock.FACING, Direction.NORTH));
		h.assertBlockPresent(Blocks.WATER, new BlockPos(3, 2, 3)); // costruita in mare: la stiva e' allagata

		Nave nave = Varo.vara(h.getLevel(), h.absolutePos(timone), null);
		h.assertTrue(nave != null, "la nave non e' salpata");
		h.assertTrue(Math.abs(nave.getY() - h.absolutePos(new BlockPos(0, 1, 0)).getY()) < 0.01, "la chiglia doveva stare a y=1");
		h.assertBlockPresent(Blocks.WATER, new BlockPos(3, 2, 3)); // dove c'era la nave torna il mare
		h.assertBlockPresent(Blocks.WATER, new BlockPos(2, 1, 1));
		h.runAfterDelay(3, () -> {
			h.assertTrue(nave.isRemoved(), "senza capitano la nave doveva ormeggiarsi");
			for (int x = 3; x <= 4; x++) {
				for (int z = 2; z <= 4; z++) {
					h.assertBlockPresent(Blocks.AIR, new BlockPos(x, 2, z));
				}
			}
			h.assertBlockPresent(ModNave.CUBO_GALLEGGIANTE, new BlockPos(2, 2, 3));
			h.assertBlockPresent(ModNave.CUBO_GALLEGGIANTE, new BlockPos(3, 1, 3));
			h.assertBlockPresent(ModNave.TIMONE, timone);
			h.assertBlockPresent(Blocks.WATER, new BlockPos(6, 2, 3)); // fuori, il mare
			h.succeed();
		});
	}

	/**
	 * Una coffa di tronco d'abete in cima all'albero, con le botole intorno e la bandiera sopra: salpa con la nave (prima
	 * il tronco restava sospeso in aria, incastrato tra le botole, e la nave non si muoveva piu').
	 */
	@GameTest(maxTicks = 40)
	public void coffaDiTronco(final GameTestHelper h) {
		vasca(h);
		barchetta(h, 2);
		BlockPos coffa = new BlockPos(4, 5, 4);
		h.setBlock(coffa, Blocks.SPRUCE_LOG);
		h.setBlock(coffa.above(), ModNave.BANDIERA_PIRATA.defaultBlockState().setValue(PezzoNaveBlock.FACING, Direction.EAST));
		h.setBlock(coffa.south(), Blocks.SPRUCE_TRAPDOOR.defaultBlockState()
			.setValue(net.minecraft.world.level.block.TrapDoorBlock.OPEN, true).setValue(net.minecraft.world.level.block.TrapDoorBlock.FACING, Direction.SOUTH));
		Nave nave = Varo.vara(h.getLevel(), h.absolutePos(TIMONE), null);
		h.assertTrue(nave != null, "la nave non e' salpata");
		h.assertTrue(nave.getCarrozzeria().pezzi().size() == 16, "pezzi: " + nave.getCarrozzeria().pezzi().size());
		h.assertBlockPresent(Blocks.AIR, coffa);
		h.assertBlockPresent(Blocks.AIR, coffa.above());
		h.assertTrue(nave.puoAndare(new Vec3(0.0, 0.0, 0.5)), "la nave doveva poter andare avanti");
		nave.discard();
		h.succeed();
	}

	/**
	 * Un'asse sul ponte con una cornice (con dentro un diamante) a ovest e un quadro a nord: salpano con la nave (non
	 * cadono in acqua), e quando la nave ormeggia un blocco piu' in la' si riappendono al loro posto, e ci restano.
	 */
	@GameTest(maxTicks = 200)
	public void corniciEQuadriViaggiano(final GameTestHelper h) {
		vasca(h);
		barchetta(h, 2);
		appendiCorniceEQuadro(h);
		Nave nave = Varo.vara(h.getLevel(), h.absolutePos(TIMONE), null);
		h.assertTrue(nave != null, "la nave non e' salpata");
		h.assertTrue(nave.appesi().size() == 2, "appesi alla nave: " + nave.appesi().size());
		h.assertEntityNotPresent(EntityTypes.ITEM_FRAME);
		h.assertEntityNotPresent(EntityTypes.PAINTING);
		h.assertEntityNotPresent(EntityTypes.ITEM);

		nave.setPos(nave.position().add(0.0, 0.0, 1.0));
		h.runAfterDelay(3, () -> {
			h.assertTrue(nave.isRemoved(), "senza capitano la nave doveva ormeggiarsi");
			h.assertBlockPresent(Blocks.OAK_PLANKS, new BlockPos(3, 3, 6));
			ItemFrame cornice = h.getLevel().getEntitiesOfClass(ItemFrame.class, new net.minecraft.world.phys.AABB(h.absolutePos(new BlockPos(2, 3, 6)))).stream().findFirst().orElse(null);
			h.assertTrue(cornice != null, "la cornice non e' tornata al suo posto");
			h.assertTrue(cornice.getDirection() == Direction.WEST, "cornice girata: " + cornice.getDirection());
			h.assertTrue(cornice.getItem().is(Items.DIAMOND), "nella cornice doveva esserci il diamante: " + cornice.getItem());
			Painting quadro = h.getLevel().getEntitiesOfClass(Painting.class, new net.minecraft.world.phys.AABB(h.absolutePos(new BlockPos(3, 3, 5)))).stream().findFirst().orElse(null);
			h.assertTrue(quadro != null, "il quadro non e' tornato al suo posto");
			h.assertTrue(quadro.getDirection() == Direction.NORTH, "quadro girato: " + quadro.getDirection());
			// dopo un po' Minecraft controlla che siano ben appesi: devono restare li'
			h.runAfterDelay(110, () -> {
				h.assertTrue(cornice.isAlive() && quadro.isAlive(), "la cornice o il quadro sono caduti");
				h.assertEntityNotPresent(EntityTypes.ITEM);
				h.succeed();
			});
		});
	}

	/** La nave ormeggia girata di un quarto: la cornice e il quadro si riappendono girati anche loro, sempre all'asse. */
	@GameTest(maxTicks = 40)
	public void corniciGiranoConLaNave(final GameTestHelper h) {
		vasca(h);
		barchetta(h, 2);
		appendiCorniceEQuadro(h);
		Nave nave = Varo.vara(h.getLevel(), h.absolutePos(TIMONE), null);
		h.assertTrue(nave != null, "la nave non e' salpata");
		nave.setYRot(90.0F);
		h.runAfterDelay(3, () -> {
			h.assertTrue(nave.isRemoved(), "senza capitano la nave doveva ormeggiarsi");
			var area = new net.minecraft.world.phys.AABB(h.absolutePos(BlockPos.ZERO)).expandTowards(8.0, 7.0, 8.0);
			List<ItemFrame> cornici = h.getLevel().getEntitiesOfClass(ItemFrame.class, area);
			List<Painting> quadri = h.getLevel().getEntitiesOfClass(Painting.class, area);
			h.assertTrue(cornici.size() == 1 && quadri.size() == 1, "cornici " + cornici.size() + ", quadri " + quadri.size());
			h.assertTrue(cornici.getFirst().getDirection() == Direction.NORTH, "cornice: " + cornici.getFirst().getDirection());
			h.assertTrue(quadri.getFirst().getDirection() == Direction.EAST, "quadro: " + quadri.getFirst().getDirection());
			for (net.minecraft.world.entity.decoration.HangingEntity appeso : List.of(cornici.getFirst(), quadri.getFirst())) {
				h.assertTrue(appeso.survives(), "non e' appeso bene: " + appeso);
				BlockPos muro = appeso.getPos().relative(appeso.getDirection().getOpposite());
				h.assertTrue(h.getLevel().getBlockState(muro).is(Blocks.OAK_PLANKS), "doveva essere appeso all'asse: " + h.getLevel().getBlockState(muro));
			}
			h.assertTrue(cornici.getFirst().getItem().is(Items.DIAMOND), "il diamante e' sparito");
			h.succeed();
		});
	}

	/** Un'asse sul ponte della barchetta (3, 3, 5), con una cornice col diamante a ovest e un quadro 1x1 a nord. */
	private static void appendiCorniceEQuadro(final GameTestHelper h) {
		BlockPos asse = new BlockPos(3, 3, 5);
		h.setBlock(asse, Blocks.OAK_PLANKS);
		ItemFrame cornice = new ItemFrame(h.getLevel(), h.absolutePos(asse.west()), Direction.WEST);
		cornice.setItem(new ItemStack(Items.DIAMOND));
		h.getLevel().addFreshEntity(cornice);
		var variante = h.getLevel().registryAccess().lookupOrThrow(Registries.PAINTING_VARIANT).getOrThrow(PaintingVariants.KEBAB);
		h.getLevel().addFreshEntity(new Painting(h.getLevel(), h.absolutePos(asse.north()), Direction.NORTH, variante));
		h.assertTrue(cornice.survives(), "la cornice non sta appesa all'asse");
	}

	/** Un albero vero sulla riva, attaccato alla nave da una passerella: la passerella parte, l'albero resta piantato. */
	@GameTest(maxTicks = 40)
	public void alberoDellaRivaResta(final GameTestHelper h) {
		vasca(h);
		barchetta(h, 2);
		h.setBlock(new BlockPos(7, 2, 4), Blocks.DIRT);
		h.setBlock(new BlockPos(7, 3, 4), Blocks.OAK_LOG);
		h.setBlock(new BlockPos(7, 4, 4), Blocks.OAK_LOG);
		h.setBlock(new BlockPos(5, 3, 4), Blocks.OAK_PLANKS);
		h.setBlock(new BlockPos(6, 3, 4), Blocks.OAK_PLANKS);
		Nave nave = Varo.vara(h.getLevel(), h.absolutePos(TIMONE), null);
		h.assertTrue(nave != null, "la nave non e' salpata");
		h.assertBlockPresent(Blocks.AIR, new BlockPos(6, 3, 4));
		h.assertBlockPresent(Blocks.OAK_LOG, new BlockPos(7, 3, 4));
		h.assertBlockPresent(Blocks.OAK_LOG, new BlockPos(7, 4, 4));
		nave.discard();
		h.succeed();
	}

	/**
	 * Quando il capitano salpa, la scimmietta amica li' vicino sale a bordo in cima all'albero (quella seduta sul ponte
	 * resta seduta dov'e', e viaggia con la nave); quando il capitano scende e la nave ormeggia, la scimmietta si ritrova
	 * in cima all'albero.
	 */
	@GameTest(maxTicks = 40)
	public void scimmiaSaleABordo(final GameTestHelper h) {
		vasca(h);
		barchetta(h, 2);
		Player capitano = h.makeMockPlayer(GameType.SURVIVAL);
		capitano.snapTo(h.absoluteVec(new Vec3(3.5, 3.0, 2.5)), 0.0F, 0.0F);
		Scimmia amica = h.spawn(ModNave.SCIMMIA, new BlockPos(3, 3, 4));
		amica.tame(capitano);
		Scimmia seduta = h.spawn(ModNave.SCIMMIA, new BlockPos(3, 3, 5));
		seduta.tame(capitano);
		seduta.setOrderedToSit(true);

		Varo.salpa(h.getLevel(), h.absolutePos(TIMONE), capitano);
		h.assertTrue(capitano.getVehicle() instanceof Nave, "il capitano doveva essere al timone");
		Nave nave = (Nave) capitano.getVehicle();
		h.assertTrue(amica.getVehicle() == nave, "la scimmietta doveva salire a bordo");
		h.assertTrue(seduta.getVehicle() == nave && nave.alBordo(seduta) != null, "la scimmietta seduta sul ponte doveva viaggiare seduta al suo posto");
		h.assertTrue(nave.getControllingPassenger() == capitano, "a guidare dev'essere il capitano");
		// il trespolo e' la cima dell'albero: x=4, z=4, sopra al pezzo d'albero a y=4
		BlockPos cima = h.absolutePos(new BlockPos(4, 5, 4));
		h.runAfterDelay(2, () -> {
			h.assertTrue(amica.blockPosition().equals(cima), "a bordo la scimmietta doveva stare in cima all'albero, e' in "
				+ amica.blockPosition() + " invece di " + cima);
			capitano.stopRiding();
			h.runAfterDelay(3, () -> {
				h.assertTrue(nave.isRemoved(), "scendendo il capitano la nave doveva ormeggiare");
				h.assertTrue(amica.getVehicle() == null, "la scimmietta doveva scendere dalla nave");
				h.assertTrue(amica.blockPosition().equals(cima), "ormeggiata, la scimmietta doveva restare in cima all'albero: " + amica.blockPosition());
				h.assertBlockPresent(ModNave.ALBERO, new BlockPos(4, 4, 4));
				h.succeed();
			});
		});
	}

	/** Gli alberi si collegano in orizzontale: il pennone accanto all'albero maestro e i pennoni incrociati. */
	@GameTest
	public void alberiCollegati(final GameTestHelper h) {
		BlockPos maestro = new BlockPos(2, 1, 2);
		h.setBlock(maestro, ModNave.ALBERO.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y));
		h.setBlock(maestro.east(), ModNave.ALBERO.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
		h.setBlock(maestro.east().south(), ModNave.ALBERO.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z));
		h.assertTrue(h.getBlockState(maestro).getValue(it.finello76.minecraft.addon.nave.AlberoBlock.EAST), "l'albero maestro doveva collegarsi al pennone a est");
		h.assertTrue(!h.getBlockState(maestro).getValue(it.finello76.minecraft.addon.nave.AlberoBlock.WEST), "a ovest non c'e' niente");
		h.assertTrue(h.getBlockState(maestro.east()).getValue(it.finello76.minecraft.addon.nave.AlberoBlock.SOUTH), "il pennone doveva collegarsi al pennone incrociato a sud");
		// la forma del pennone arriva fino al bordo verso l'albero maestro
		var forma = h.getBlockState(maestro).getShape(h.getLevel(), h.absolutePos(maestro));
		h.assertTrue(forma.bounds().maxX == 1.0, "il braccio dell'albero maestro doveva arrivare al bordo: " + forma.bounds());
		h.succeed();
	}

	/** Una nave costruita all'asciutto non salpa (e non si porta via il pavimento). */
	@GameTest
	public void allAsciuttoNonSalpa(final GameTestHelper h) {
		for (int x = 0; x < 8; x++) {
			for (int z = 0; z < 8; z++) {
				h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
				h.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
			}
		}
		barchetta(h, 2);
		h.assertTrue(Varo.vara(h.getLevel(), h.absolutePos(TIMONE), null) == null, "sull'asciutto non doveva salpare");
		h.assertBlockPresent(ModNave.TIMONE, TIMONE);
		h.assertBlockPresent(ModNave.CUBO_GALLEGGIANTE, new BlockPos(3, 2, 2));
		h.succeed();
	}

	/** La scimmietta nata dall'uovo e' amica di chi l'ha fatta nascere e si arrampica su un muro di pietra. */
	@GameTest(maxTicks = 100)
	public void scimmiaSiArrampica(final GameTestHelper h) {
		for (int x = 0; x < 8; x++) {
			for (int z = 0; z < 8; z++) {
				h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
			}
		}
		for (int y = 1; y <= 5; y++) {
			h.setBlock(new BlockPos(4, y, 4), Blocks.STONE);
		}
		Player p = h.makeMockPlayer(GameType.SURVIVAL);
		p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModNave.UOVO_SCIMMIA));
		h.placeAt(p, p.getItemInHand(InteractionHand.MAIN_HAND), new BlockPos(4, 0, 2), Direction.UP);
		Scimmia s = h.findOneEntity(ModNave.SCIMMIA);
		h.assertTrue(s.isTame() && s.isOwnedBy(p), "la scimmia doveva nascere amica di chi ha usato l'uovo");
		double partenza = s.getY();
		Vec3 cima = h.absoluteVec(new Vec3(4.5, 6.0, 4.5));
		h.onEachTick(() -> s.getMoveControl().setWantedPosition(cima.x, cima.y, cima.z, 1.0));
		h.runAfterDelay(80, () -> {
			h.assertTrue(s.getY() > partenza + 2.5, "la scimmia doveva arrampicarsi, e' salita di " + (s.getY() - partenza));
			h.succeed();
		});
	}

	/**
	 * Il cannone spara una palla di cannone contro un muro di assi: la palla scoppia e ci fa un buco, ma la persona li'
	 * vicino non si fa niente.
	 */
	@GameTest(maxTicks = 60)
	public void cannoneSpara(final GameTestHelper h) {
		for (int x = 0; x < 8; x++) {
			for (int z = 0; z < 8; z++) {
				h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
			}
		}
		for (int y = 1; y <= 4; y++) {
			for (int z = 0; z < 8; z++) {
				h.setBlock(new BlockPos(6, y, z), Blocks.OAK_PLANKS);
			}
		}
		h.setBlock(new BlockPos(1, 1, 1), ModNave.CANNONE.defaultBlockState().setValue(PezzoNaveBlock.FACING, Direction.EAST));
		Persona persona = h.spawn(ModPersona.PERSONA, new Vec3(4.5, 1.0, 5.5));
		persona.setNoAi(true);
		CannoneBlock.spara(h.getLevel(), h.absoluteVec(new Vec3(2.1, 1.5, 1.5)), new Vec3(1.0, 0.0, 0.0), null);
		h.assertEntityPresent(EntityTypes.SNOWBALL);
		h.succeedWhen(() -> {
			int assi = 0;
			for (int y = 1; y <= 4; y++) {
				for (int z = 0; z < 8; z++) {
					assi += h.getBlockState(new BlockPos(6, y, z)).is(Blocks.OAK_PLANKS) ? 1 : 0;
				}
			}
			h.assertTrue(assi <= 28, "la palla doveva fare un buco nel muro: assi rimaste " + assi);
			h.assertTrue(persona.isAlive() && persona.getHealth() == persona.getMaxHealth(), "la persona si e' fatta male: " + persona.getHealth());
		});
	}

	/**
	 * Una persona e un maiale sul ponte della barchetta salpano con lei (invece di restare in acqua); quando il capitano
	 * scende e la nave ormeggia un blocco piu' in la', si ritrovano in piedi sul ponte, nello stesso punto.
	 */
	@GameTest(maxTicks = 40)
	public void personeSulPonteViaggiano(final GameTestHelper h) {
		vasca(h);
		barchetta(h, 2);
		Persona persona = h.spawn(ModPersona.PERSONA, new Vec3(3.5, 3.0, 4.5));
		persona.setNoAi(true);
		var maiale = h.spawn(EntityTypes.PIG, new Vec3(3.5, 3.0, 5.5));
		maiale.setNoAi(true);
		Player capitano = h.makeMockPlayer(GameType.CREATIVE);
		capitano.snapTo(h.absoluteVec(new Vec3(3.5, 3.0, 2.5)), 0.0F, 0.0F);
		Varo.salpa(h.getLevel(), h.absolutePos(TIMONE), capitano);
		h.assertTrue(capitano.getVehicle() instanceof Nave, "il capitano doveva essere al timone");
		Nave nave = (Nave) capitano.getVehicle();
		h.assertTrue(nave.getControllingPassenger() == capitano, "a guidare doveva essere il capitano");
		h.assertTrue(persona.getVehicle() == nave && maiale.getVehicle() == nave, "la persona e il maiale dovevano salire a bordo");
		h.assertTrue(persona.position().distanceTo(h.absoluteVec(new Vec3(3.5, 3.0, 4.5))) < 0.7, "la persona doveva restare al suo posto: " + h.relativeVec(persona.position()));

		nave.setPos(nave.position().add(0.0, 0.0, 1.0));
		capitano.stopRiding();
		h.runAfterDelay(2, () -> {
			h.assertTrue(nave.isRemoved(), "scendendo il capitano la nave doveva ormeggiarsi");
			h.assertTrue(!persona.isPassenger() && !maiale.isPassenger(), "persona e maiale dovevano scendere");
			Vec3 dove = h.relativeVec(persona.position());
			h.assertTrue(dove.distanceTo(new Vec3(3.5, 3.0, 5.5)) < 0.05, "la persona doveva ritrovarsi sul ponte, un blocco piu' in la': " + dove);
			h.assertTrue(h.relativeVec(maiale.position()).distanceTo(new Vec3(3.5, 3.0, 6.5)) < 0.05, "il maiale: " + h.relativeVec(maiale.position()));
			h.succeed();
		});
	}
}
