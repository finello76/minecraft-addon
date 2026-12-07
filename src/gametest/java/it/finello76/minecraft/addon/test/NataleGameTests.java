package it.finello76.minecraft.addon.test;

import it.finello76.minecraft.addon.natale.BabboNatale;
import it.finello76.minecraft.addon.natale.ModNatale;
import it.finello76.minecraft.addon.natale.Renna;
import it.finello76.minecraft.addon.natale.Slitta;
import it.finello76.minecraft.addon.persona.ModPersona;
import it.finello76.minecraft.addon.persona.Persona;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Natale: i bambini vanno davvero a dormire, le renne si legano tra loro e alla slitta, e Babbo Natale di notte porta
 * il regalo solo al bambino che dorme. Gira nel suo ambiente perche' cambia l'ora (notte).
 */
public class NataleGameTests {
	private static final String NOTTE = "superpistoni-test:notte";
	private static final String NOTTE_REGALI = "superpistoni-test:notte_regali";

	/** Un bambino con un letto vicino, di notte, va a letto e dorme (come i bambini dei villici). */
	@GameTest(maxTicks = 1500, environment = NOTTE)
	public void iBambiniVannoADormire(GameTestHelper h) {
		BlockPos letto = letto(h, new BlockPos(4, 1, 4));
		Persona bimbo = bambino(h, new BlockPos(1, 1, 1));
		h.setTime(13000);
		h.succeedWhen(() -> {
			h.assertTrue(bimbo.isSleeping(), "Il bambino non dorme");
			h.assertTrue(bimbo.getSleepingPos().get().equals(h.absolutePos(letto)), "Dorme nel posto sbagliato");
			h.setTime(1000);
		});
	}

	/** Col guinzaglio: renna legata a renna, renna legata alla slitta; si mettono in fila davanti alla slitta. */
	@GameTest(maxTicks = 100)
	public void renneAttaccateAllaSlitta(GameTestHelper h) {
		ServerPlayer p = h.makeMockServerPlayerInLevel();
		Slitta slitta = slitta(h, new BlockPos(4, 1, 2));
		Renna a = renna(h, new BlockPos(2, 1, 6));
		Renna b = renna(h, new BlockPos(5, 1, 6));
		Renna c = renna(h, new BlockPos(7, 1, 6));

		// A alla slitta: si tiene A al guinzaglio e si fa sneak + click sulla slitta
		a.setLeashedTo(p, true);
		p.setShiftKeyDown(true);
		slitta.interact(p, InteractionHand.MAIN_HAND, Vec3.ZERO);
		h.assertTrue(a.getLeashHolder() == slitta, "La renna A non e' legata alla slitta");
		// B e C ad A: sneak + click su A (come per i cavalli in vanilla)
		b.setLeashedTo(p, true);
		c.setLeashedTo(p, true);
		a.interact(p, InteractionHand.MAIN_HAND, a.position());
		h.assertTrue(b.getLeashHolder() == a && c.getLeashHolder() == a, "Le renne B e C non sono legate alla renna A");
		p.setShiftKeyDown(false);

		h.runAfterDelay(5, () -> {
			List<Renna> squadra = slitta.squadra();
			h.assertTrue(squadra.size() == 3 && squadra.getFirst() == a, "Squadra sbagliata: " + squadra.size());
			Vec3 avanti = Slitta.locale(0, 0, 1, slitta.getYRot());
			for (Renna r : squadra) {
				double quanto = r.position().subtract(slitta.position()).dot(avanti);
				h.assertTrue(quanto > 2.0, "Una renna non e' davanti alla slitta: " + quanto);
				h.assertTrue(r.attaccataAllaSlitta(), "Renna non attaccata");
			}
			h.succeed();
		});
	}

	/**
	 * Di notte Babbo Natale sale sulla slitta, vola dal bambino che dorme e gli lascia il regalo, ma non a quello
	 * sveglio; poi torna a casa e scende.
	 */
	@GameTest(maxTicks = 3000, environment = NOTTE_REGALI)
	public void giroDeiRegali(GameTestHelper h) {
		BlockPos letto = letto(h, new BlockPos(6, 1, 6));
		Persona dorme = bambino(h, new BlockPos(5, 1, 3));
		Persona sveglio = bambino(h, new BlockPos(1, 1, 7));
		sveglio.setNoAi(true); // senza letto e senza cervello: resta sveglio

		Slitta slitta = slitta(h, new BlockPos(2, 1, 1));
		Renna r = renna(h, new BlockPos(2, 1, 4));
		r.setLeashedTo(slitta, true);
		slitta.getRegali().addItem(new ItemStack(Items.CAKE, 1));
		slitta.getRegali().addItem(new ItemStack(Items.COOKIE, 2));
		BabboNatale babbo = h.spawn(ModNatale.BABBO_NATALE, new BlockPos(1, 1, 1));
		Vec3 partenza = slitta.position();
		h.setTime(13000);

		boolean[] volato = new boolean[1];
		h.onEachTick(() -> {
			if (babbo.isPassenger() && slitta.getY() > partenza.y + 2.0) {
				volato[0] = true;
			}
		});
		h.succeedWhen(() -> {
			h.assertTrue(dorme.isSleeping(), "Il bambino non dorme ancora");
			h.assertTrue(volato[0], "La slitta non ha volato");
			ServerLevel level = h.getLevel();
			BlockPos testa = h.absolutePos(letto);
			boolean torta = false;
			for (BlockPos q : BlockPos.betweenClosed(testa.offset(-2, -1, -2), testa.offset(2, 1, 2))) {
				BlockState s = level.getBlockState(q);
				torta |= s.is(Blocks.CAKE);
			}
			h.assertTrue(torta, "Nessun regalo accanto al letto");
			h.assertTrue(level.getEntitiesOfClass(ItemEntity.class, new AABB(sveglio.blockPosition()).inflate(3)).isEmpty(), "Regalo al bambino sveglio");
			h.assertFalse(babbo.isPassenger(), "Babbo Natale e' ancora sulla slitta");
			h.assertTrue(slitta.position().distanceTo(partenza) < 1.5, "La slitta non e' tornata a casa: " + slitta.position().distanceTo(partenza));
			h.assertTrue(slitta.getRegali().countItem(Items.CAKE) == 0, "La torta e' ancora nella slitta");
			h.setTime(1000);
		});
	}

	/** Di giorno l'elfo va alla slitta, martella e mette un giocattolo nuovo nel cassone. */
	@GameTest(maxTicks = 1600)
	public void lElfoFaUnGiocattolo(GameTestHelper h) {
		Slitta slitta = slitta(h, new BlockPos(5, 1, 5));
		h.spawn(ModNatale.ELFO, new BlockPos(1, 1, 1));
		h.succeedWhen(() -> h.assertFalse(slitta.getRegali().isEmpty(), "L'elfo non ha messo giocattoli nella slitta"));
	}

	// ================================================================ aiuti

	/** Un letto (testa in {@code testa}, piedi verso nord) su un pavimento di pietra. Restituisce la testa. */
	private static BlockPos letto(GameTestHelper h, BlockPos testa) {
		for (int x = 0; x < 8; x++) {
			for (int z = 0; z < 8; z++) {
				h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
			}
		}
		BlockState b = Blocks.BED.pick(net.minecraft.world.item.DyeColor.RED).defaultBlockState().setValue(BedBlock.FACING, Direction.SOUTH);
		h.setBlock(testa.north(), b.setValue(BedBlock.PART, BedPart.FOOT));
		h.setBlock(testa, b.setValue(BedBlock.PART, BedPart.HEAD));
		return testa;
	}

	private static Persona bambino(GameTestHelper h, BlockPos pos) {
		Persona p = ModPersona.PERSONA.create(h.getLevel(), EntitySpawnReason.SPAWN_ITEM_USE);
		BlockPos a = h.absolutePos(pos);
		p.snapTo(a.getX() + 0.5, a.getY(), a.getZ() + 0.5, 0.0F, 0.0F);
		p.diventaBambino();
		h.getLevel().addFreshEntity(p);
		return p;
	}

	private static Slitta slitta(GameTestHelper h, BlockPos pos) {
		Slitta s = ModNatale.SLITTA.create(h.getLevel(), EntitySpawnReason.COMMAND);
		BlockPos a = h.absolutePos(pos);
		s.snapTo(a.getX() + 0.5, a.getY(), a.getZ() + 0.5, 0.0F, 0.0F);
		h.getLevel().addFreshEntity(s);
		return s;
	}

	private static Renna renna(GameTestHelper h, BlockPos pos) {
		return h.spawn(ModNatale.RENNA, pos);
	}
}
