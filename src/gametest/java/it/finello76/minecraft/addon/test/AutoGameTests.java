package it.finello76.minecraft.addon.test;

import it.finello76.minecraft.addon.auto.Automobile;
import it.finello76.minecraft.addon.auto.ModAuto;
import it.finello76.minecraft.addon.auto.Montaggio;
import it.finello76.minecraft.addon.auto.PezzoAutoBlock;
import it.finello76.minecraft.addon.auto.PezzoUnibileBlock;
import it.finello76.minecraft.addon.auto.PortabagagliBlockEntity;
import it.finello76.minecraft.addon.auto.PostoSedile;
import it.finello76.minecraft.addon.auto.SportelloBlock;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Test delle automobili: una macchinina 3x3 con 4 ruote, il volante in mezzo, il sedile di chi guida dietro al volante,
 * un portabagagli e uno sportello. Il volante guarda a nord (chi guida sta a nord), quindi la macchina va verso sud.
 */
public class AutoGameTests {
	private static final BlockPos VOLANTE = new BlockPos(3, 2, 3);
	private static final BlockPos SEDILE = new BlockPos(3, 2, 2);
	private static final BlockPos BAULE = new BlockPos(2, 2, 3);
	private static final BlockPos SPORTELLO = new BlockPos(4, 2, 3);

	/** Pavimento di pietra liscia e la macchinina sopra (ruote a y=1). */
	private static void costruisci(final GameTestHelper h) {
		for (int x = 0; x < 8; x++) {
			for (int z = 0; z < 8; z++) {
				h.setBlock(new BlockPos(x, 0, z), Blocks.SMOOTH_STONE);
			}
		}
		BlockState ruota = ModAuto.RUOTA.defaultBlockState();
		h.setBlock(new BlockPos(2, 1, 2), ruota.setValue(PezzoAutoBlock.FACING, Direction.WEST));
		h.setBlock(new BlockPos(4, 1, 2), ruota.setValue(PezzoAutoBlock.FACING, Direction.EAST));
		h.setBlock(new BlockPos(2, 1, 4), ruota.setValue(PezzoAutoBlock.FACING, Direction.WEST));
		h.setBlock(new BlockPos(4, 1, 4), ruota.setValue(PezzoAutoBlock.FACING, Direction.EAST));
		for (BlockPos pos : List.of(new BlockPos(3, 1, 2), new BlockPos(2, 1, 3), new BlockPos(3, 1, 3), new BlockPos(4, 1, 3), new BlockPos(3, 1, 4))) {
			h.setBlock(pos, Blocks.WOOL.red());
		}
		h.setBlock(VOLANTE, ModAuto.VOLANTE.defaultBlockState().setValue(PezzoAutoBlock.FACING, Direction.NORTH));
		h.setBlock(SEDILE, ModAuto.SEDILI.getFirst().defaultBlockState().setValue(PezzoUnibileBlock.FACING, Direction.SOUTH));
		h.setBlock(BAULE, ModAuto.PORTABAGAGLI.getFirst().defaultBlockState().setValue(PezzoUnibileBlock.FACING, Direction.WEST));
		h.setBlock(SPORTELLO, ModAuto.SPORTELLI.getFirst().defaultBlockState().setValue(PezzoUnibileBlock.FACING, Direction.EAST).setValue(SportelloBlock.APERTO, true));
	}

	/** Piazza un pezzo e lo unisce ai vicini, come quando lo piazza un giocatore. */
	private static void piazza(final GameTestHelper h, final BlockPos pos, final BlockState state) {
		h.setBlock(pos, state);
		BlockPos assoluta = h.absolutePos(pos);
		h.getLevel().setBlockAndUpdate(assoluta, Block.updateFromNeighbourShapes(state, h.getLevel(), assoluta));
	}

	private static int conta(final GameTestHelper h, final Block block) {
		int n = 0;
		for (int x = 0; x < 8; x++) {
			for (int y = 1; y < 6; y++) {
				for (int z = 0; z < 8; z++) {
					if (h.getBlockState(new BlockPos(x, y, z)).is(block)) {
						n++;
					}
				}
			}
		}
		return n;
	}

	/**
	 * La macchina diventa un'entita' (e non si porta via il terreno), va avanti, gira e si riparcheggia tutta intera:
	 * il portabagagli tiene il suo contenuto e lo sportello si chiude quando si parte.
	 */
	@GameTest(maxTicks = 60)
	public void montaGuidaEParcheggia(final GameTestHelper h) {
		costruisci(h);
		h.setBlock(new BlockPos(1, 1, 2), Blocks.DIRT); // terra attaccata alla ruota: deve restare li'
		h.setBlock(new BlockPos(3, 3, 3), Blocks.TORCH); // appoggiata sul volante: viaggia con la macchina
		if (h.getBlockEntity(BAULE, PortabagagliBlockEntity.class) instanceof PortabagagliBlockEntity baule) {
			baule.setItem(4, new ItemStack(Items.DIAMOND, 3));
		}

		Automobile auto = Montaggio.monta(h.getLevel(), h.absolutePos(VOLANTE), null);
		h.assertTrue(auto != null, "la macchina non si e' montata");
		h.assertBlockPresent(Blocks.AIR, VOLANTE);
		h.assertBlockPresent(Blocks.AIR, BAULE);
		h.assertBlockPresent(Blocks.AIR, new BlockPos(2, 1, 2));
		h.assertBlockPresent(Blocks.DIRT, new BlockPos(1, 1, 2));
		h.assertBlockPresent(Blocks.SMOOTH_STONE, new BlockPos(3, 0, 3));
		h.assertEntityNotPresent(EntityTypes.ITEM); // il contenuto del portabagagli non cade per terra
		h.assertTrue(auto.getCarrozzeria().pezzi().size() == 14, "pezzi: " + auto.getCarrozzeria().pezzi().size());
		h.assertTrue(Math.abs(auto.getYRot()) < 0.01, "la macchina doveva guardare a sud, yaw=" + auto.getYRot());
		h.assertTrue(auto.posti().size() == 1, "c'e' solo il posto di chi guida, invece posti=" + auto.posti().size());

		// avanti di un blocco e mezzo verso sud, poi una curva a destra di quasi 90 gradi
		auto.move(MoverType.SELF, new Vec3(0.0, 0.0, 1.5));
		h.assertTrue(Math.abs(auto.getZ() - h.absoluteVec(new Vec3(3.5, 1.0, 5.0)).z) < 0.01, "non e' andata avanti: z=" + auto.getZ());
		auto.setYRot(84.0F);

		// senza nessuno al volante si parcheggia da sola al tick dopo
		h.runAfterDelay(3, () -> {
			h.assertTrue(auto.isRemoved(), "la macchina in viaggio doveva parcheggiarsi e sparire");
			h.assertTrue(conta(h, ModAuto.RUOTA) == 4, "ruote: " + conta(h, ModAuto.RUOTA));
			h.assertTrue(conta(h, ModAuto.VOLANTE) == 1, "volanti: " + conta(h, ModAuto.VOLANTE));
			h.assertTrue(conta(h, Blocks.WOOL.red()) == 5, "lana: " + conta(h, Blocks.WOOL.red()));
			h.assertTrue(conta(h, Blocks.TORCH) == 1, "la torcia doveva viaggiare con la macchina");
			// girata verso ovest: il volante ora ha chi guida a est
			BlockPos volante = trova(h, ModAuto.VOLANTE);
			h.assertTrue(h.getBlockState(volante).getValue(PezzoAutoBlock.FACING) == Direction.EAST, "volante girato male");
			h.assertTrue(h.getBlockState(volante.above()).is(Blocks.TORCH), "la torcia doveva stare sopra il volante");
			h.assertTrue(h.getBlockState(volante.east()).is(ModAuto.SEDILI.getFirst()), "il sedile doveva stare dietro al volante");
			BlockPos sportello = trova(h, ModAuto.SPORTELLI.getFirst());
			h.assertTrue(!h.getBlockState(sportello).getValue(SportelloBlock.APERTO), "partendo lo sportello doveva chiudersi");
			BlockPos baule = trova(h, ModAuto.PORTABAGAGLI.getFirst());
			PortabagagliBlockEntity contenuto = h.getBlockEntity(baule, PortabagagliBlockEntity.class);
			h.assertTrue(contenuto.getItem(4).is(Items.DIAMOND) && contenuto.getItem(4).getCount() == 3, "il portabagagli ha perso i diamanti: " + contenuto.getItem(4));
			h.assertEntityNotPresent(EntityTypes.ITEM);
			h.succeed();
		});
	}

	/**
	 * Una macchina parcheggiata vicino a un muro non se lo porta via quando riparte; un blocco messo da un giocatore
	 * cliccando sulla macchina invece diventa un pezzo della macchina.
	 */
	@GameTest(maxTicks = 40)
	public void ripartendoNonPrendeIBlocchiCheLaToccano(final GameTestHelper h) {
		costruisci(h);
		Automobile auto = Montaggio.monta(h.getLevel(), h.absolutePos(VOLANTE), null);
		h.assertTrue(auto != null, "la macchina non si e' montata");
		int pezzi = auto.getCarrozzeria().pezzi().size();
		h.assertTrue(auto.parcheggia(null), "non si e' parcheggiata");
		h.assertBlockPresent(ModAuto.VOLANTE, VOLANTE);

		// un muro che tocca la macchina parcheggiata (ruota e sportello)
		for (int y = 1; y <= 3; y++) {
			h.setBlock(new BlockPos(5, y, 2), Blocks.STONE_BRICKS);
			h.setBlock(new BlockPos(5, y, 3), Blocks.STONE_BRICKS);
		}
		// un blocco d'oro messo dal giocatore sopra al sedile, cliccando sul sedile
		h.setBlock(new BlockPos(3, 3, 2), Blocks.GOLD_BLOCK);
		it.finello76.minecraft.addon.auto.AutoParcheggiate.di(h.getLevel()).bloccoMesso(h.absolutePos(new BlockPos(3, 3, 2)), h.absolutePos(SEDILE));

		Automobile ancora = Montaggio.monta(h.getLevel(), h.absolutePos(VOLANTE), null);
		h.assertTrue(ancora != null, "la macchina non e' ripartita");
		h.assertTrue(ancora.getCarrozzeria().pezzi().size() == pezzi + 1, "pezzi: " + ancora.getCarrozzeria().pezzi().size() + " invece di " + (pezzi + 1));
		for (int y = 1; y <= 3; y++) {
			h.assertBlockPresent(Blocks.STONE_BRICKS, new BlockPos(5, y, 2));
			h.assertBlockPresent(Blocks.STONE_BRICKS, new BlockPos(5, y, 3));
		}
		h.assertBlockPresent(Blocks.AIR, new BlockPos(3, 3, 2));
		ancora.discard();
		h.succeed();
	}

	/** Contro un gradino alto un blocco la macchina ci sale sopra; contro un muro alto si ferma. */
	@GameTest(maxTicks = 60)
	public void saleIlGradinoESiFermaAlMuro(final GameTestHelper h) {
		costruisci(h);
		for (int x = 0; x < 8; x++) {
			h.setBlock(new BlockPos(x, 1, 6), Blocks.STONE_BRICKS); // gradino
			h.setBlock(new BlockPos(x, 1, 7), Blocks.STONE_BRICKS);
			for (int y = 2; y <= 5; y++) {
				h.setBlock(new BlockPos(x, y, 7), Blocks.STONE_BRICKS); // muro
			}
		}
		Automobile auto = Montaggio.monta(h.getLevel(), h.absolutePos(VOLANTE), null);
		h.assertTrue(auto != null, "la macchina non si e' montata");
		double partenza = auto.getY();
		for (int i = 0; i < 10; i++) {
			auto.move(MoverType.SELF, new Vec3(0.0, -0.08, 0.4));
		}
		h.assertTrue(Math.abs(auto.getY() - (partenza + 1.0)) < 0.01, "doveva salire sul gradino: y=" + auto.getY() + " partenza=" + partenza);
		AABB scatola = auto.getBoundingBox();
		h.assertTrue(scatola.maxZ <= h.absoluteVec(new Vec3(0, 0, 7.0)).z + 0.05, "e' entrata nel muro: maxZ=" + scatola.maxZ);
		h.assertTrue(auto.horizontalCollision, "doveva sbattere contro il muro");
		h.assertTrue(auto.parcheggia(null), "non si e' parcheggiata");
		h.assertTrue(conta(h, ModAuto.RUOTA) == 4, "ruote: " + conta(h, ModAuto.RUOTA));
		h.assertTrue(trova(h, ModAuto.VOLANTE).getY() == 3, "il volante doveva essere un blocco piu' in alto");
		h.succeed();
	}

	/** Senza ruote o senza volante non parte, e non tocca niente. */
	@GameTest
	public void senzaRuoteNonParte(final GameTestHelper h) {
		h.setBlock(new BlockPos(3, 1, 3), Blocks.WOOL.red());
		h.setBlock(new BlockPos(3, 2, 3), ModAuto.VOLANTE);
		h.assertTrue(Montaggio.monta(h.getLevel(), h.absolutePos(new BlockPos(3, 2, 3)), null) == null, "senza ruote non doveva partire");
		h.assertBlockPresent(ModAuto.VOLANTE, new BlockPos(3, 2, 3));

		h.setBlock(new BlockPos(5, 1, 3), ModAuto.RUOTA);
		h.setBlock(new BlockPos(5, 2, 3), ModAuto.SEDILI.getFirst());
		h.assertTrue(Montaggio.monta(h.getLevel(), h.absolutePos(new BlockPos(5, 1, 3)), null) == null, "senza volante non doveva partire");
		h.assertBlockPresent(ModAuto.RUOTA, new BlockPos(5, 1, 3));
		h.succeed();
	}

	/** Due sportelli vicini diventano uno sportello doppio (cardini alle estremita') e si aprono insieme; anche vetri e bauli si uniscono. */
	@GameTest
	public void pezziVicinISiUniscono(final GameTestHelper h) {
		BlockState sportello = ModAuto.SPORTELLI.get(1).defaultBlockState().setValue(PezzoUnibileBlock.FACING, Direction.NORTH);
		piazza(h, new BlockPos(2, 1, 2), sportello);
		piazza(h, new BlockPos(3, 1, 2), sportello);
		BlockState sinistro = h.getBlockState(new BlockPos(2, 1, 2));
		BlockState destro = h.getBlockState(new BlockPos(3, 1, 2));
		h.assertTrue(sinistro.getValue(PezzoUnibileBlock.DESTRA) && !sinistro.getValue(PezzoUnibileBlock.SINISTRA), "lo sportello di sinistra doveva unirsi a destra");
		h.assertTrue(destro.getValue(PezzoUnibileBlock.SINISTRA) && !destro.getValue(PezzoUnibileBlock.DESTRA), "lo sportello di destra doveva unirsi a sinistra");
		h.assertTrue(sinistro.getValue(SportelloBlock.CERNIERA) == DoorHingeSide.LEFT && destro.getValue(SportelloBlock.CERNIERA) == DoorHingeSide.RIGHT, "i cardini dovevano stare alle estremita'");
		h.useBlock(new BlockPos(2, 1, 2));
		h.assertBlockProperty(new BlockPos(2, 1, 2), SportelloBlock.APERTO, true);
		h.assertBlockProperty(new BlockPos(3, 1, 2), SportelloBlock.APERTO, true);
		// uno sportello di un altro colore non si unisce
		piazza(h, new BlockPos(4, 1, 2), ModAuto.SPORTELLI.get(2).defaultBlockState().setValue(PezzoUnibileBlock.FACING, Direction.NORTH));
		h.assertBlockProperty(new BlockPos(3, 1, 2), PezzoUnibileBlock.DESTRA, false);

		BlockState vetro = ModAuto.VETRO.defaultBlockState().setValue(PezzoUnibileBlock.FACING, Direction.SOUTH);
		for (int x = 2; x <= 4; x++) {
			piazza(h, new BlockPos(x, 1, 5), vetro);
		}
		h.assertBlockProperty(new BlockPos(3, 1, 5), PezzoUnibileBlock.SINISTRA, true);
		h.assertBlockProperty(new BlockPos(3, 1, 5), PezzoUnibileBlock.DESTRA, true);

		BlockState baule = ModAuto.PORTABAGAGLI.getFirst().defaultBlockState().setValue(PezzoUnibileBlock.FACING, Direction.NORTH);
		piazza(h, new BlockPos(2, 1, 6), baule);
		piazza(h, new BlockPos(3, 1, 6), baule);
		h.assertBlockProperty(new BlockPos(2, 1, 6), PezzoUnibileBlock.DESTRA, true);
		h.assertBlockProperty(new BlockPos(3, 1, 6), PezzoUnibileBlock.SINISTRA, true);
		h.succeed();
	}

	/**
	 * Un maiale seduto su un sedile dietro parte con la macchina, sul suo sedile; quando scende chi guida (qui il maiale
	 * stesso, che e' l'unico a bordo) la macchina si parcheggia e lui si ritrova sul sedile.
	 */
	@GameTest(maxTicks = 40)
	public void chiESedutoParteConLaMacchina(final GameTestHelper h) {
		costruisci(h);
		BlockPos dietro = new BlockPos(3, 2, 4); // sopra la lana in fondo
		h.setBlock(dietro, ModAuto.SEDILI.get(1).defaultBlockState().setValue(PezzoUnibileBlock.FACING, Direction.SOUTH));
		Pig maiale = h.spawnWithNoFreeWill(EntityTypes.PIG, new Vec3(3.5, 3.0, 4.5));
		PostoSedile posto = new PostoSedile(ModAuto.POSTO_SEDILE, h.getLevel());
		BlockPos assoluta = h.absolutePos(dietro);
		posto.setPos(assoluta.getX() + 0.5, assoluta.getY() + 0.4375, assoluta.getZ() + 0.5);
		h.getLevel().addFreshEntity(posto);
		h.assertTrue(maiale.startRiding(posto, true, true), "il maiale non si e' seduto");

		Automobile auto = Montaggio.monta(h.getLevel(), h.absolutePos(VOLANTE), null);
		h.assertTrue(auto != null, "la macchina non si e' montata");
		h.assertTrue(auto.posti().size() == 2, "posti: " + auto.posti().size());
		h.assertTrue(posto.isRemoved(), "il posto sul sedile parcheggiato doveva sparire");
		// nessuno guida: il maiale sale direttamente dietro (come fa Montaggio.sali dopo chi guida)
		h.assertTrue(auto.faiSalire(maiale, 1), "il maiale non e' salito");
		h.assertTrue(auto.postoDi(maiale) == 1, "il maiale doveva stare sul sedile dietro, invece posto=" + auto.postoDi(maiale));

		h.runAfterDelay(2, () -> {
			maiale.stopRiding();
			h.assertTrue(auto.isRemoved(), "la macchina doveva parcheggiarsi");
			h.assertBlockPresent(ModAuto.SEDILI.get(1), dietro);
			double distanza = maiale.position().distanceTo(h.absoluteVec(new Vec3(3.5, 2.4375, 4.5)));
			h.assertTrue(distanza < 1.0, "il maiale doveva ritrovarsi sul suo sedile, invece e' a " + maiale.position());
			h.succeed();
		});
	}

	private static BlockPos trova(final GameTestHelper h, final Block block) {
		for (int x = 0; x < 8; x++) {
			for (int y = 1; y < 6; y++) {
				for (int z = 0; z < 8; z++) {
					BlockPos pos = new BlockPos(x, y, z);
					if (h.getBlockState(pos).is(block)) {
						return pos;
					}
				}
			}
		}
		throw new AssertionError("blocco non trovato: " + block);
	}
}
