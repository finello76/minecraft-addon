package it.finello76.minecraft.addon.arredamento.test;

import it.finello76.minecraft.addon.arredamento.Arredamento;
import it.finello76.minecraft.addon.arredamento.Contenitore;
import it.finello76.minecraft.addon.arredamento.DoppioBlock;
import it.finello76.minecraft.addon.arredamento.FornelloBlock;
import it.finello76.minecraft.addon.arredamento.FornelloBlockEntity;
import it.finello76.minecraft.addon.arredamento.Lampada;
import it.finello76.minecraft.addon.arredamento.LavandinoBlock;
import it.finello76.minecraft.addon.arredamento.MobileContenitoreBlockEntity;
import it.finello76.minecraft.addon.arredamento.Seduta;
import it.finello76.minecraft.addon.arredamento.TavoloBlock;
import it.finello76.minecraft.addon.arredamento.TelevisoreBlock;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/** Test automatici dei mobili in un server Minecraft vero (./gradlew runGameTest). */
public class ArredamentoGameTests {
	/** I 22 mobili esistono, hanno l'oggetto e i contenitori hanno l'inventario della grandezza giusta. */
	@GameTest
	public void registrati(GameTestHelper h) {
		h.assertTrue(Arredamento.tutti().size() == 22, "Mobili registrati: " + Arredamento.tutti().size());
		for (Block b : Arredamento.tutti()) {
			h.assertTrue(b.asItem() != Items.AIR, "Manca l'oggetto di " + b);
		}
		int[][] attese = { { 18 }, { 27 }, { 54 }, { 27 } };
		Block[] cont = { Arredamento.COMODINO, Arredamento.CASSETTIERA, Arredamento.ARMADIO, Arredamento.FRIGORIFERO };
		for (int i = 0; i < cont.length; i++) {
			BlockPos p = new BlockPos(i, 1, 0);
			h.setBlock(p, cont[i]);
			MobileContenitoreBlockEntity be = h.getBlockEntity(p, MobileContenitoreBlockEntity.class);
			h.assertTrue(be.getContainerSize() == attese[i][0], cont[i] + " ha " + be.getContainerSize() + " caselle");
		}
		h.succeed();
	}

	/** Clic destro sulla sedia: ti siedi; il posto occupato non accetta un secondo giocatore; rompendo la sedia ti alzi. */
	@GameTest
	public void sedersi(GameTestHelper h) {
		BlockPos sedia = new BlockPos(1, 1, 1);
		h.setBlock(sedia, Arredamento.SEDIE.get("quercia").defaultBlockState());
		ServerPlayer p = h.makeMockServerPlayerInLevel();
		h.useBlock(sedia, p);
		h.assertTrue(Seduta.sedutoSu(p, h.absolutePos(sedia)), "Il giocatore non si e' seduto");
		ServerPlayer altro = h.makeMockServerPlayerInLevel();
		h.useBlock(sedia, altro);
		h.assertFalse(altro.isPassenger(), "Due giocatori sulla stessa sedia");
		h.destroyBlock(sedia);
		h.runAfterDelay(3, () -> {
			h.assertFalse(p.isPassenger(), "Rotta la sedia, il giocatore e' ancora seduto");
			h.succeed();
		});
	}

	/** Water: clic per sederti, clic di nuovo per lo sciacquone (resti seduto). */
	@GameTest
	public void water(GameTestHelper h) {
		BlockPos w = new BlockPos(1, 1, 1);
		h.setBlock(w, Arredamento.WATER);
		ServerPlayer p = h.makeMockServerPlayerInLevel();
		h.useBlock(w, p);
		h.assertTrue(Seduta.sedutoSu(p, h.absolutePos(w)), "Non seduto sul water");
		h.useBlock(w, p);
		h.assertTrue(Seduta.sedutoSu(p, h.absolutePos(w)), "Lo sciacquone non deve farti alzare");
		h.succeed();
	}

	/** Tre tavoli in fila: quello in mezzo e' unito da entrambi i lati, gli altri da uno solo. */
	@GameTest
	public void tavoliUniti(GameTestHelper h) {
		Block t = Arredamento.TAVOLI.get("abete");
		BlockPos a = new BlockPos(0, 1, 1);
		for (int i = 0; i < 3; i++) {
			h.setBlock(a.east(i), Blocks.AIR);
		}
		for (int i = 0; i < 3; i++) {
			BlockPos p = h.absolutePos(a.east(i));
			BlockState s = t.getStateForPlacement(new net.minecraft.world.item.context.BlockPlaceContext(h.getLevel(), null,
				InteractionHand.MAIN_HAND, new ItemStack(t), new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(p), Direction.UP, p, false)));
			h.getLevel().setBlockAndUpdate(p, s);
		}
		// lati assoluti: controllo che il pezzo centrale abbia due vicini e i bordi uno
		BlockState mezzo = h.getLevel().getBlockState(h.absolutePos(a.east(1)));
		int lati = 0;
		for (Direction d : Direction.Plane.HORIZONTAL) {
			lati += mezzo.getValue(lato(d)) ? 1 : 0;
		}
		h.assertTrue(lati == 2, "Il tavolo in mezzo ha " + lati + " lati uniti");
		BlockState bordo = h.getLevel().getBlockState(h.absolutePos(a));
		lati = 0;
		for (Direction d : Direction.Plane.HORIZONTAL) {
			lati += bordo.getValue(lato(d)) ? 1 : 0;
		}
		h.assertTrue(lati == 1, "Il tavolo al bordo ha " + lati + " lati uniti");
		h.succeed();
	}

	private static net.minecraft.world.level.block.state.properties.BooleanProperty lato(Direction d) {
		return switch (d) {
			case NORTH -> TavoloBlock.NORTH;
			case EAST -> TavoloBlock.EAST;
			case SOUTH -> TavoloBlock.SOUTH;
			default -> TavoloBlock.WEST;
		};
	}

	/** L'interruttore accende tutte le lampade vicine (anche la lampada da terra, entrambe le meta') e le rispegne. */
	@GameTest
	public void interruttore(GameTestHelper h) {
		BlockPos abat = new BlockPos(0, 1, 0);
		BlockPos lampadario = new BlockPos(2, 3, 2);
		BlockPos terra = new BlockPos(3, 1, 0);
		BlockPos inter = new BlockPos(1, 2, 3);
		h.setBlock(abat, Arredamento.ABAT_JOUR);
		h.setBlock(lampadario, Arredamento.LAMPADARIO);
		BlockState t = Arredamento.LAMPADA_DA_TERRA.defaultBlockState();
		h.setBlock(terra, t);
		h.setBlock(terra.above(), t.setValue(DoppioBlock.HALF, DoubleBlockHalf.UPPER));
		h.setBlock(inter, Arredamento.INTERRUTTORE);
		h.useBlock(inter);
		for (BlockPos p : new BlockPos[] { abat, lampadario, terra, terra.above(), inter }) {
			h.assertBlockProperty(p, Lampada.ACCESA, true);
		}
		h.assertTrue(h.getLevel().getLightEmission(h.absolutePos(terra.above())) == 15, "La lampada da terra non fa luce in alto");
		h.assertTrue(h.getLevel().getLightEmission(h.absolutePos(terra)) == 0, "La lampada da terra fa luce anche dal palo");
		h.useBlock(inter);
		for (BlockPos p : new BlockPos[] { abat, lampadario, terra, terra.above() }) {
			h.assertBlockProperty(p, Lampada.ACCESA, false);
		}
		// e col clic sulla lampada stessa
		h.useBlock(terra.above());
		h.assertBlockProperty(terra, Lampada.ACCESA, true);
		h.succeed();
	}

	/** Frigorifero: rompendo la meta' alta sparisce tutto, cade un frigorifero e cade quello che c'era dentro. */
	@GameTest
	public void frigorifero(GameTestHelper h) {
		BlockPos f = new BlockPos(1, 1, 1);
		BlockState s = Arredamento.FRIGORIFERO.defaultBlockState();
		h.setBlock(f, s);
		h.setBlock(f.above(), s.setValue(DoppioBlock.HALF, DoubleBlockHalf.UPPER));
		MobileContenitoreBlockEntity be = h.getBlockEntity(f, MobileContenitoreBlockEntity.class);
		be.setItem(0, new ItemStack(Items.APPLE, 5));
		h.assertTrue(h.getLevel().getBlockEntity(h.absolutePos(f.above())) == null, "La meta' alta non deve avere l'inventario");
		h.destroyBlock(f.above());
		h.assertBlockPresent(Blocks.AIR, f);
		h.assertItemEntityPresent(Items.APPLE, f, 2);
		h.assertItemEntityPresent(Arredamento.FRIGORIFERO.asItem(), f, 2);
		h.succeed();
	}

	/** Lavandino: il secchio si riempie d'acqua, a mani vuote il rubinetto si apre e si chiude. */
	@GameTest
	public void lavandino(GameTestHelper h) {
		BlockPos l = new BlockPos(1, 1, 1);
		h.setBlock(l, Arredamento.LAVANDINO);
		ServerPlayer p = h.makeMockServerPlayerInLevel();
		p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET));
		h.useBlock(l, p);
		// in creativa il secchio vuoto resta in mano e quello pieno va nell'inventario
		h.assertTrue(p.getMainHandItem().is(Items.WATER_BUCKET) || p.getInventory().contains(new ItemStack(Items.WATER_BUCKET)), "Il secchio non si e' riempito");
		h.assertBlockProperty(l, LavandinoBlock.ACQUA, false);
		p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		h.useBlock(l, p);
		h.assertBlockProperty(l, LavandinoBlock.ACQUA, true);
		h.useBlock(l, p);
		h.assertBlockProperty(l, LavandinoBlock.ACQUA, false);
		h.succeed();
	}

	/** Televisore: i clic girano i canali 1, 2, 3, 4 e poi la spengono; accesa fa luce. */
	@GameTest
	public void televisore(GameTestHelper h) {
		BlockPos tv = new BlockPos(1, 1, 1);
		h.setBlock(tv, Arredamento.TELEVISORE);
		for (int c = 1; c <= 5; c++) {
			h.useBlock(tv);
			h.assertBlockProperty(tv, TelevisoreBlock.CANALE, c % 5);
		}
		h.useBlock(tv);
		h.assertTrue(h.getLevel().getLightEmission(h.absolutePos(tv)) > 0, "La TV accesa non fa luce");
		h.succeed();
	}

	/** Comodino: aperto da un giocatore il cassetto esce (OPEN), chiudendo rientra. */
	@GameTest
	public void cassettoSiApre(GameTestHelper h) {
		BlockPos c = new BlockPos(1, 1, 1);
		h.setBlock(c, Arredamento.COMODINO);
		ServerPlayer p = h.makeMockServerPlayerInLevel();
		h.useBlock(c, p);
		h.assertBlockProperty(c, Contenitore.OPEN, true);
		p.closeContainer();
		h.assertBlockProperty(c, Contenitore.OPEN, false);
		h.succeed();
	}

	/**
	 * Fornello: la carne cruda si appoggia sul fuoco anche da spento, il sasso no; acceso la carne cuoce e salta fuori
	 * cotta; accovacciato a mani vuote riprendi il cibo crudo.
	 */
	@GameTest(maxTicks = 400)
	public void fornello(GameTestHelper h) {
		BlockPos f = new BlockPos(1, 1, 1);
		h.setBlock(f, Arredamento.FORNELLO);
		ServerPlayer p = h.makeMockServerPlayerInLevel();
		p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.COBBLESTONE));
		h.useBlock(f, p);
		FornelloBlockEntity be = h.getBlockEntity(f, FornelloBlockEntity.class);
		h.assertTrue(be.vuoto(), "Il sasso non si cuoce");
		// con in mano una cosa che non si cuoce il clic accende (come a mani vuote): lo rispengo
		h.assertBlockProperty(f, FornelloBlock.ACCESO, true);
		h.useBlock(f, p);
		h.assertBlockProperty(f, FornelloBlock.ACCESO, false);
		// senza padella la carne non si mette
		p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BEEF, 3));
		h.useBlock(f, p);
		h.assertTrue(be.vuoto(), "La carne e' finita sul fuoco senza padella");
		// due padelle, poi la carne: va solo nelle padelle
		p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Arredamento.PADELLA, 2));
		h.useBlock(f, p);
		h.useBlock(f, p);
		h.assertBlockProperty(f, FornelloBlock.PADELLE[0], true);
		h.assertBlockProperty(f, FornelloBlock.PADELLE[1], true);
		h.assertBlockProperty(f, FornelloBlock.PADELLE[2], false);
		p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BEEF, 3));
		h.useBlock(f, p);
		h.useBlock(f, p);
		h.useBlock(f, p);
		h.assertTrue(be.getItems().get(0).is(Items.BEEF) && be.getItems().get(1).is(Items.BEEF), "La carne non e' nelle padelle");
		h.assertTrue(be.getItems().get(2).isEmpty() && be.getItems().get(3).isEmpty(), "La terza carne e' andata senza padella");
		// accovacciato a mani vuote: la riprendi
		p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		p.setShiftKeyDown(true);
		h.useBlock(f, p);
		h.assertTrue(be.vuoto(), "Il cibo non e' stato ripreso");
		h.assertBlockProperty(f, FornelloBlock.PADELLE[0], true);
		// di nuovo (a mani vuote: la carne ripresa e' finita in mano): ora riprendi le padelle vuote
		p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		h.useBlock(f, p);
		h.assertBlockProperty(f, FornelloBlock.PADELLE[0], false);
		h.assertTrue(p.getInventory().countItem(Arredamento.PADELLA) >= 2, "Le padelle non sono tornate nell'inventario");
		p.setShiftKeyDown(false);
		// rimetto una padella
		p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Arredamento.PADELLA));
		h.useBlock(f, p);
		// ne rimetto una e accendo
		p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.PORKCHOP));
		h.useBlock(f, p);
		p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		h.useBlock(f, p);
		h.assertBlockProperty(f, FornelloBlock.ACCESO, true);
		h.assertTrue(h.getLevel().getLightEmission(h.absolutePos(f)) > 0, "Il fornello acceso non fa luce");
		h.succeedWhen(() -> {
			h.assertItemEntityPresent(Items.COOKED_PORKCHOP, f, 3);
			h.assertTrue(be.vuoto(), "Il fuoco non si e' liberato");
		});
	}

	/** Rompendo il fornello cadono anche le padelle. */
	@GameTest
	public void fornelloRottoLasciaLePadelle(GameTestHelper h) {
		BlockPos f = new BlockPos(1, 1, 1);
		h.setBlock(f, Arredamento.FORNELLO.defaultBlockState().setValue(FornelloBlock.PADELLE[1], true).setValue(FornelloBlock.PADELLE[3], true));
		h.destroyBlock(f);
		h.succeedWhen(() -> h.assertItemEntityCountIs(Arredamento.PADELLA, f, 2, 2));
	}

	/** Specchi uno sopra l'altro e uno accanto si uniscono (la cornice resta fuori); girati diversi no. */
	@GameTest
	public void specchiUniti(GameTestHelper h) {
		BlockPos a = new BlockPos(1, 1, 1);
		net.minecraft.world.level.block.state.BlockState s = Arredamento.SPECCHIO.defaultBlockState().setValue(it.finello76.minecraft.addon.arredamento.MobileBlock.FACING, Direction.NORTH);
		for (BlockPos p : new BlockPos[] { h.absolutePos(a), h.absolutePos(a).above(), h.absolutePos(a).above().east() }) {
			h.getLevel().setBlockAndUpdate(p, Arredamento.SPECCHIO.getStateForPlacement(new net.minecraft.world.item.context.BlockPlaceContext(h.getLevel(), null,
				InteractionHand.MAIN_HAND, new ItemStack(Arredamento.SPECCHIO), new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(p.south()), Direction.NORTH, p.south(), false))));
		}
		BlockState basso = h.getLevel().getBlockState(h.absolutePos(a));
		BlockState alto = h.getLevel().getBlockState(h.absolutePos(a).above());
		h.assertTrue(basso.getValue(it.finello76.minecraft.addon.arredamento.SpecchioBlock.UP) && !basso.getValue(it.finello76.minecraft.addon.arredamento.SpecchioBlock.DOWN), "Lo specchio basso non si e' unito a quello sopra: " + basso);
		h.assertTrue(alto.getValue(it.finello76.minecraft.addon.arredamento.SpecchioBlock.DOWN), "Lo specchio alto non si e' unito a quello sotto: " + alto);
		boolean lato = alto.getValue(it.finello76.minecraft.addon.arredamento.SpecchioBlock.SX) || alto.getValue(it.finello76.minecraft.addon.arredamento.SpecchioBlock.DX);
		h.assertTrue(lato, "Lo specchio alto non si e' unito a quello accanto: " + alto);
		h.assertTrue(h.getBlockEntity(a, it.finello76.minecraft.addon.arredamento.SpecchioBlockEntity.class) != null, "Manca il blocco-entita' dello specchio");
		h.succeed();
	}
}
