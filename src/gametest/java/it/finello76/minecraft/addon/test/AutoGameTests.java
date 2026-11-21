package it.finello76.minecraft.addon.test;

import it.finello76.minecraft.addon.auto.Automobile;
import it.finello76.minecraft.addon.auto.ModAuto;
import it.finello76.minecraft.addon.auto.Montaggio;
import it.finello76.minecraft.addon.auto.PezzoAutoBlock;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Test delle automobili: una macchinina 3x3 con 4 ruote, il volante in mezzo e i due pulsanti.
 * Il volante guarda a nord (chi guida sta a nord), quindi la macchina va verso sud.
 */
public class AutoGameTests {
	private static final BlockPos VOLANTE = new BlockPos(3, 2, 3);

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
		h.setBlock(new BlockPos(2, 2, 3), ModAuto.PULSANTE_AVANTI.defaultBlockState().setValue(PezzoAutoBlock.FACING, Direction.SOUTH));
		h.setBlock(new BlockPos(4, 2, 3), ModAuto.PULSANTE_INDIETRO.defaultBlockState().setValue(PezzoAutoBlock.FACING, Direction.SOUTH));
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

	/** La macchina diventa un'entita' (e non si porta via il terreno), va avanti, gira e si riparcheggia tutta intera. */
	@GameTest(maxTicks = 60)
	public void montaGuidaEParcheggia(final GameTestHelper h) {
		costruisci(h);
		h.setBlock(new BlockPos(1, 1, 2), Blocks.DIRT); // terra attaccata alla ruota: deve restare li'
		h.setBlock(new BlockPos(3, 3, 3), Blocks.TORCH); // appoggiata sul volante: viaggia con la macchina

		Automobile auto = Montaggio.monta(h.getLevel(), h.absolutePos(VOLANTE), null);
		h.assertTrue(auto != null, "la macchina non si e' montata");
		h.assertBlockPresent(Blocks.AIR, VOLANTE);
		h.assertBlockPresent(Blocks.AIR, new BlockPos(2, 1, 2));
		h.assertBlockPresent(Blocks.DIRT, new BlockPos(1, 1, 2));
		h.assertBlockPresent(Blocks.SMOOTH_STONE, new BlockPos(3, 0, 3));
		h.assertTrue(auto.getCarrozzeria().pezzi().size() == 13, "pezzi: " + auto.getCarrozzeria().pezzi().size());
		h.assertTrue(Math.abs(auto.getYRot()) < 0.01, "la macchina doveva guardare a sud, yaw=" + auto.getYRot());

		// avanti di un blocco e mezzo verso sud, poi una curva a destra di quasi 90 gradi
		auto.move(MoverType.SELF, new Vec3(0.0, 0.0, 1.5));
		h.assertTrue(Math.abs(auto.getZ() - h.absoluteVec(new Vec3(3.5, 1.0, 5.0)).z) < 0.01, "non e' andata avanti: z=" + auto.getZ());
		auto.setYRot(84.0F);

		// senza nessuno al volante si parcheggia da sola al tick dopo
		h.runAfterDelay(3, () -> {
			h.assertTrue(auto.isRemoved(), "la macchina in viaggio doveva parcheggiarsi e sparire");
			h.assertTrue(conta(h, ModAuto.RUOTA) == 4, "ruote: " + conta(h, ModAuto.RUOTA));
			h.assertTrue(conta(h, ModAuto.VOLANTE) == 1, "volanti: " + conta(h, ModAuto.VOLANTE));
			h.assertTrue(conta(h, ModAuto.PULSANTE_AVANTI) == 1 && conta(h, ModAuto.PULSANTE_INDIETRO) == 1, "mancano i pulsanti");
			h.assertTrue(conta(h, Blocks.WOOL.red()) == 5, "lana: " + conta(h, Blocks.WOOL.red()));
			h.assertTrue(conta(h, Blocks.TORCH) == 1, "la torcia doveva viaggiare con la macchina");
			// girata verso ovest: il volante ora ha chi guida a est
			BlockPos volante = trova(h, ModAuto.VOLANTE);
			h.assertTrue(h.getBlockState(volante).getValue(PezzoAutoBlock.FACING) == Direction.EAST, "volante girato male");
			h.assertTrue(h.getBlockState(volante.above()).is(Blocks.TORCH), "la torcia doveva stare sopra il volante");
			h.assertEntityNotPresent(EntityTypes.ITEM);
			h.succeed();
		});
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
		h.setBlock(new BlockPos(5, 2, 3), ModAuto.PULSANTE_AVANTI);
		h.assertTrue(Montaggio.monta(h.getLevel(), h.absolutePos(new BlockPos(5, 2, 3)), null) == null, "senza volante non doveva partire");
		h.assertBlockPresent(ModAuto.RUOTA, new BlockPos(5, 1, 3));
		h.succeed();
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
