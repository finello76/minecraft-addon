package it.finello76.minecraft.addon.arredamento.test;

import it.finello76.minecraft.addon.arredamento.Arredamento;
import it.finello76.minecraft.addon.arredamento.Contenitore;
import it.finello76.minecraft.addon.arredamento.DivanoBlock;
import it.finello76.minecraft.addon.arredamento.DoppioBlock;
import it.finello76.minecraft.addon.arredamento.FornelloBlock;
import it.finello76.minecraft.addon.arredamento.FornelloBlockEntity;
import it.finello76.minecraft.addon.arredamento.Lampada;
import it.finello76.minecraft.addon.arredamento.LavandinoBlock;
import it.finello76.minecraft.addon.arredamento.LavatriceBlock;
import it.finello76.minecraft.addon.arredamento.LavatriceBlockEntity;
import it.finello76.minecraft.addon.arredamento.MobileContenitoreBlockEntity;
import it.finello76.minecraft.addon.arredamento.Seduta;
import it.finello76.minecraft.addon.arredamento.TavoloBlock;
import it.finello76.minecraft.addon.arredamento.TelevisoreBlock;
import it.finello76.minecraft.addon.arredamento.TronoBlock;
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
	/** I 47 mobili esistono, hanno l'oggetto e i contenitori hanno l'inventario della grandezza giusta. */
	@GameTest
	public void registrati(GameTestHelper h) {
		h.assertTrue(Arredamento.tutti().size() == 47, "Mobili registrati: " + Arredamento.tutti().size());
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
		h.assertTrue(lucine(h, terra.above()) > 0, "La lampada da terra accesa non mette le lucine");
		// rompendo il palo sparisce anche il paralume acceso: via le lucine
		h.destroyBlock(terra);
		h.assertTrue(lucine(h, terra.above()) == 0, "Lucine rimaste dopo aver rotto la lampada da terra");
		h.succeed();
	}

	/** Lampadario acceso: mette intorno le lucine invisibili per piu' luce; spento o rotto le toglie; non passano i muri. */
	@GameTest
	public void luceDiffusa(GameTestHelper h) {
		BlockPos lampadario = new BlockPos(4, 5, 4);
		h.setBlock(lampadario, Arredamento.LAMPADARIO);
		h.useBlock(lampadario);
		int accese = lucine(h, lampadario);
		h.assertTrue(accese >= 6, "Lucine intorno al lampadario: " + accese);
		h.useBlock(lampadario);
		h.assertTrue(lucine(h, lampadario) == 0, "Lucine rimaste col lampadario spento");
		// un muro a 2 blocchi verso est: dietro non ci va nessuna lucina
		muro(h, Blocks.STONE.defaultBlockState());
		h.useBlock(lampadario);
		for (BlockPos p : BlockPos.betweenClosed(h.absolutePos(new BlockPos(7, -5, -6)), h.absolutePos(new BlockPos(14, 14, 14)))) {
			h.assertFalse(h.getLevel().getBlockState(p).is(Arredamento.LUCE_DIFFUSA), "Lucina dietro al muro");
		}
		h.assertTrue(lucine(h, lampadario) > 0, "Nessuna lucina col muro");
		h.destroyBlock(lampadario);
		h.assertTrue(lucine(h, lampadario) == 0, "Lucine rimaste col lampadario rotto");
		muro(h, Blocks.AIR.defaultBlockState());
		h.succeed();
	}

	/** Il muro del test sopra (esce dalla zona del test, quindi va anche tolto). */
	private static void muro(GameTestHelper h, BlockState s) {
		for (int y = 0; y <= 11; y++) {
			for (int z = -7; z <= 15; z++) {
				h.getLevel().setBlockAndUpdate(h.absolutePos(new BlockPos(6, y, z)), s);
			}
		}
	}

	private static int lucine(GameTestHelper h, BlockPos centro) {
		BlockPos c = h.absolutePos(centro);
		int n = 0;
		for (BlockPos p : BlockPos.betweenClosed(c.offset(-10, -10, -10), c.offset(10, 10, 10))) {
			if (h.getLevel().getBlockState(p).is(Arredamento.LUCE_DIFFUSA)) {
				n++;
			}
		}
		return n;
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
	/**
	 * Lavatrice: col vestito in mano lo sportello si apre e il vestito va dentro; a sportello aperto non parte; chiusa e
	 * accesa lo sportello resta bloccato; finito il lavaggio si spegne da sola; accovacciato a mani vuote riprendi i panni.
	 */
	@GameTest(maxTicks = 400)
	public void lavatrice(GameTestHelper h) {
		BlockPos l = new BlockPos(1, 1, 1);
		h.setBlock(l, Arredamento.LAVATRICE);
		LavatriceBlockEntity be = h.getBlockEntity(l, LavatriceBlockEntity.class);
		ServerPlayer p = h.makeMockServerPlayerInLevel();
		// un sasso non si lava: il clic apre solo lo sportello; lo richiudo
		p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.COBBLESTONE));
		h.useBlock(l, p);
		h.assertTrue(be.vuota(), "Il sasso e' finito in lavatrice");
		h.assertBlockProperty(l, LavatriceBlock.OPEN, true);
		h.useBlock(l, p);
		h.assertBlockProperty(l, LavatriceBlock.OPEN, false);
		// la maglietta si': lo sportello si apre da solo e si vedono i panni
		p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Arredamento.VESTITI.get("maglietta_rossa")));
		h.useBlock(l, p);
		h.assertBlockProperty(l, LavatriceBlock.OPEN, true);
		h.assertBlockProperty(l, LavatriceBlock.PANNI, true);
		h.assertTrue(be.getItems().get(0).is(Arredamento.VESTITI.get("maglietta_rossa")), "La maglietta non e' nel cestello");
		p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Arredamento.VESTITI.get("calzini_a_righe")));
		h.useBlock(l, p);
		h.assertTrue(be.getItems().get(1).is(Arredamento.VESTITI.get("calzini_a_righe")), "I calzini non sono nel cestello");
		// a sportello aperto non parte
		p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		pulsante(h, l, p);
		h.assertBlockProperty(l, LavatriceBlock.ACCESA, false);
		// chiudo (clic sull'oblo') e accendo (clic sul pannello in alto)
		h.useBlock(l, p);
		h.assertBlockProperty(l, LavatriceBlock.OPEN, false);
		pulsante(h, l, p);
		h.assertBlockProperty(l, LavatriceBlock.ACCESA, true);
		// mentre lava lo sportello e' bloccato
		h.useBlock(l, p);
		h.assertBlockProperty(l, LavatriceBlock.OPEN, false);
		h.assertBlockProperty(l, LavatriceBlock.ACCESA, true);
		// si puo' spegnere e riaccendere dal pannello
		pulsante(h, l, p);
		h.assertBlockProperty(l, LavatriceBlock.ACCESA, false);
		pulsante(h, l, p);
		h.assertBlockProperty(l, LavatriceBlock.ACCESA, true);
		h.runAfterDelay(LavatriceBlockEntity.DURATA + 5, () -> {
			h.assertBlockProperty(l, LavatriceBlock.ACCESA, false);
			h.assertBlockProperty(l, LavatriceBlock.PANNI, true);
			// apro e, accovacciato, riprendo i panni
			h.useBlock(l, p);
			h.assertBlockProperty(l, LavatriceBlock.OPEN, true);
			p.setShiftKeyDown(true);
			h.useBlock(l, p);
			h.assertTrue(be.vuota(), "I panni non sono stati ripresi");
			h.assertBlockProperty(l, LavatriceBlock.PANNI, false);
			h.assertTrue(p.getInventory().contains(new ItemStack(Arredamento.VESTITI.get("maglietta_rossa")))
				&& p.getInventory().contains(new ItemStack(Arredamento.VESTITI.get("calzini_a_righe"))), "I panni non sono tornati nell'inventario");
			h.succeed();
		});
	}

	/** Clic a mani vuote sul pannello dei comandi (la fascia in alto sul davanti). */
	private static void pulsante(GameTestHelper h, BlockPos pos, ServerPlayer p) {
		BlockPos abs = h.absolutePos(pos);
		BlockState s = h.getLevel().getBlockState(abs);
		s.useWithoutItem(h.getLevel(), p, new net.minecraft.world.phys.BlockHitResult(
			new net.minecraft.world.phys.Vec3(abs.getX() + 0.5, abs.getY() + 0.9, abs.getZ()), Direction.NORTH, abs, false));
	}

	/** Rompendo la lavatrice cadono i panni che c'erano dentro. */
	@GameTest
	public void lavatriceRottaLasciaIPanni(GameTestHelper h) {
		BlockPos l = new BlockPos(1, 1, 1);
		h.setBlock(l, Arredamento.LAVATRICE);
		ServerPlayer p = h.makeMockServerPlayerInLevel();
		p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Arredamento.VESTITI.get("pantaloni_blu")));
		h.useBlock(l, p);
		h.destroyBlock(l);
		h.succeedWhen(() -> h.assertItemEntityPresent(Arredamento.VESTITI.get("pantaloni_blu"), l, 2));
	}

	/** I 10 vestiti: ognuno va nel posto giusto (maglietta sul petto, pantaloni sulle gambe, calzini ai piedi) e si lava. */
	@GameTest
	public void vestiti(GameTestHelper h) {
		h.assertTrue(Arredamento.VESTITI.size() == 10, "Vestiti registrati: " + Arredamento.VESTITI.size());
		ServerPlayer p = h.makeMockServerPlayerInLevel();
		Arredamento.VESTITI.forEach((nome, oggetto) -> {
			ItemStack s = new ItemStack(oggetto);
			net.minecraft.world.entity.EquipmentSlot atteso = nome.startsWith("maglietta") ? net.minecraft.world.entity.EquipmentSlot.CHEST
				: nome.startsWith("pantaloni") ? net.minecraft.world.entity.EquipmentSlot.LEGS : net.minecraft.world.entity.EquipmentSlot.FEET;
			h.assertTrue(p.getEquipmentSlotForItem(s) == atteso, nome + " va su " + p.getEquipmentSlotForItem(s));
			h.assertTrue(LavatriceBlock.siLava(s), nome + " non si lava");
		});
		// clic destro in aria: la indossi
		p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Arredamento.VESTITI.get("maglietta_blu")));
		p.getMainHandItem().use(h.getLevel(), p, InteractionHand.MAIN_HAND);
		h.assertTrue(p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).is(Arredamento.VESTITI.get("maglietta_blu")), "La maglietta non e' stata indossata");
		h.succeed();
	}

	/** Il pacco regalo si apre: 0..2 diventa il giocattolo girato come il pacco, 3 lascia 3 adesivi per terra. */
	@GameTest
	public void regaliSiAprono(GameTestHelper h) {
		for (int quale = 0; quale < it.finello76.minecraft.addon.arredamento.RegaloBlock.REGALI; quale++) {
			BlockPos p = new BlockPos(quale, 1, 1);
			BlockState pacco = Arredamento.PACCO_REGALO.defaultBlockState().setValue(it.finello76.minecraft.addon.arredamento.MobileBlock.FACING, Direction.EAST);
			h.setBlock(p, pacco);
			it.finello76.minecraft.addon.arredamento.RegaloBlock.apri(h.getLevel(), h.absolutePos(p), pacco, quale);
			BlockState dopo = h.getBlockState(p);
			switch (quale) {
				case 0 -> h.assertTrue(Arredamento.MATTONCINI.containsValue(dopo.getBlock()), "Niente mattoncino: " + dopo);
				case 1 -> h.assertTrue(dopo.is(Arredamento.ORSACCHIOTTO), "Niente orsacchiotto: " + dopo);
				case 2 -> h.assertTrue(dopo.is(Arredamento.BAMBOLA), "Niente bambola: " + dopo);
				case 4 -> h.assertTrue(dopo.is(Arredamento.MACCHININA), "Niente macchinina: " + dopo);
				case 5 -> h.assertTrue(dopo.is(Arredamento.PAPPAGALLO), "Niente pappagallo: " + dopo);
				case 6 -> h.assertTrue(dopo.is(Arredamento.MATITE), "Niente matite: " + dopo);
				default -> h.assertTrue(dopo.isAir(), "Il pacco degli adesivi non e' sparito");
			}
			if (quale != 3) {
				h.assertTrue(dopo.getValue(it.finello76.minecraft.addon.arredamento.MobileBlock.FACING) == Direction.EAST, "Giocattolo girato male");
			}
		}
		h.assertTrue(h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, h.getBounds(),
			e -> e.getItem().getItem() instanceof net.minecraft.world.item.BlockItem bi && bi.getBlock() instanceof it.finello76.minecraft.addon.arredamento.AdesivoBlock)
			.stream().mapToInt(e -> e.getItem().getCount()).sum() == 3, "Non sono usciti 3 adesivi");
		// e col clic destro di un giocatore il pacco si apre davvero
		BlockPos q = new BlockPos(1, 1, 3);
		h.setBlock(q, Arredamento.PACCO_REGALO);
		h.useBlock(q, h.makeMockServerPlayerInLevel());
		h.assertFalse(h.getBlockState(q).is(Arredamento.PACCO_REGALO), "Il pacco non si e' aperto");
		h.succeed();
	}

	/** L'adesivo si attacca ovunque (muro, pavimento, soffitto) e cade se togli il blocco dietro. */
	@GameTest
	public void adesivi(GameTestHelper h) {
		Block adesivo = Arredamento.ADESIVI.get("gattino");
		BlockPos muro = new BlockPos(1, 2, 1);
		h.setBlock(muro, Blocks.GLASS);
		Direction[] lati = { Direction.NORTH, Direction.UP, Direction.DOWN, Direction.WEST };
		for (Direction d : lati) {
			BlockState s = adesivo.defaultBlockState().setValue(it.finello76.minecraft.addon.arredamento.AdesivoBlock.FACING, d);
			h.assertTrue(s.canSurvive(h.getLevel(), h.absolutePos(muro.relative(d))), "L'adesivo non si attacca verso " + d);
			h.setBlock(muro.relative(d), s);
		}
		h.assertFalse(adesivo.defaultBlockState().canSurvive(h.getLevel(), h.absolutePos(new BlockPos(3, 3, 3))), "Adesivo attaccato all'aria");
		h.setBlock(muro, Blocks.AIR);
		h.runAfterDelay(2, () -> {
			for (Direction d : lati) {
				h.assertTrue(h.getBlockState(muro.relative(d)).isAir(), "Adesivo verso " + d + " ancora attaccato al niente");
			}
			h.succeed();
		});
	}

	/** Il pacco di Natale si piazza alto 3; rompendolo (anche dal pezzo in alto) al suo posto c'e' l'albero addobbato. */
	@GameTest
	public void paccoDiNatale(GameTestHelper h) {
		ServerPlayer p = h.makeMockServerPlayerInLevel();
		for (int parte = 0; parte < 3; parte++) {
			BlockPos b = new BlockPos(parte * 2, 1, 1);
			BlockState pacco = Arredamento.PACCO_DI_NATALE.defaultBlockState().setValue(it.finello76.minecraft.addon.arredamento.TriploBlock.FACING, Direction.SOUTH);
			h.assertTrue(it.finello76.minecraft.addon.arredamento.TriploBlock.costruisci(h.getLevel(), h.absolutePos(b), pacco), "Pacco non costruito");
			for (int i = 0; i < 3; i++) {
				h.assertTrue(h.getBlockState(b.above(i)).is(Arredamento.PACCO_DI_NATALE), "Manca il pezzo " + i + " del pacco");
			}
			p.gameMode.destroyBlock(h.absolutePos(b.above(parte)));
			for (int i = 0; i < 3; i++) {
				BlockState s = h.getBlockState(b.above(i));
				h.assertTrue(s.is(Arredamento.ALBERO_DI_NATALE) && s.getValue(it.finello76.minecraft.addon.arredamento.TriploBlock.PARTE) == i,
					"Rompendo il pezzo " + parte + ", al posto " + i + " c'e' " + s);
			}
			h.assertTrue(h.getBlockState(b).getValue(it.finello76.minecraft.addon.arredamento.TriploBlock.FACING) == Direction.SOUTH, "Albero girato male");
		}
		// togliendo un pezzo dell'albero sparisce tutto
		h.setBlock(new BlockPos(0, 2, 1), Blocks.AIR);
		h.assertTrue(h.getBlockState(new BlockPos(0, 1, 1)).isAir() && h.getBlockState(new BlockPos(0, 3, 1)).isAir(), "L'albero e' rimasto a pezzi");
		h.succeed();
	}

	/** La macchinina: clic = va avanti di un blocco; contro un muro resta ferma; accovacciato si gira. */
	@GameTest
	public void macchinina(GameTestHelper h) {
		net.minecraft.server.level.ServerLevel l = h.getLevel();
		BlockPos a = h.absolutePos(new BlockPos(2, 1, 2));
		for (int i = -1; i <= 3; i++) {
			l.setBlockAndUpdate(a.east(i).below(), Blocks.STONE.defaultBlockState());
			l.setBlockAndUpdate(a.east(i), Blocks.AIR.defaultBlockState());
		}
		l.setBlockAndUpdate(a, Arredamento.MACCHININA.defaultBlockState().setValue(it.finello76.minecraft.addon.arredamento.MobileBlock.FACING, Direction.EAST));
		BlockPos b = it.finello76.minecraft.addon.arredamento.MacchininaBlock.avanti(l, a, l.getBlockState(a));
		h.assertTrue(b.equals(a.east()) && l.getBlockState(a).isAir() && l.getBlockState(b).is(Arredamento.MACCHININA), "La macchinina non e' andata avanti");
		l.setBlockAndUpdate(b.east(), Blocks.STONE.defaultBlockState());
		h.assertTrue(it.finello76.minecraft.addon.arredamento.MacchininaBlock.avanti(l, b, l.getBlockState(b)).equals(b), "La macchinina e' passata nel muro");
		// e col clic del giocatore va avanti davvero (verso dove guarda)
		l.setBlockAndUpdate(b, Blocks.AIR.defaultBlockState());
		l.setBlockAndUpdate(a, Arredamento.MACCHININA.defaultBlockState().setValue(it.finello76.minecraft.addon.arredamento.MobileBlock.FACING, Direction.EAST));
		h.useBlock(new BlockPos(2, 1, 2), h.makeMockServerPlayerInLevel());
		h.assertTrue(l.getBlockState(a).isAir() && l.getBlockState(a.east()).is(Arredamento.MACCHININA), "Col clic la macchinina non si e' mossa");
		h.succeed();
	}
	/** Piazza un mobile come lo piazzerebbe un giocatore (senza giocatore: guarda a sud). */
	private static void piazza(GameTestHelper h, BlockPos rel, Block b) {
		BlockPos p = h.absolutePos(rel);
		BlockState s = b.getStateForPlacement(new net.minecraft.world.item.context.BlockPlaceContext(h.getLevel(), null,
			InteractionHand.MAIN_HAND, new ItemStack(b), new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(p), Direction.UP, p, false)));
		h.getLevel().setBlockAndUpdate(p, s);
	}

	/** Tre divani in fila (anche di colori diversi) fanno un divano lungo; uno girato dall'altra parte non si unisce. */
	@GameTest
	public void divaniUniti(GameTestHelper h) {
		BlockPos a = new BlockPos(0, 1, 1);
		for (int i = 0; i < 4; i++) {
			h.setBlock(a.east(i), Blocks.AIR);
		}
		piazza(h, a, Arredamento.DIVANI.get("rosso"));
		piazza(h, a.east(1), Arredamento.DIVANI.get("blu"));
		piazza(h, a.east(2), Arredamento.DIVANI.get("rosso"));
		BlockState mezzo = h.getBlockState(a.east(1));
		h.assertTrue(mezzo.getValue(DivanoBlock.FACING) == Direction.SOUTH, "Il divano guarda a " + mezzo.getValue(DivanoBlock.FACING));
		h.assertTrue(mezzo.getValue(DivanoBlock.UNITO_SX) && mezzo.getValue(DivanoBlock.UNITO_DX), "Il divano in mezzo non e' unito ai due lati: " + mezzo);
		// guarda a sud: la sinistra di chi e' seduto e' a est
		BlockState ovest = h.getBlockState(a), est = h.getBlockState(a.east(2));
		h.assertTrue(ovest.getValue(DivanoBlock.UNITO_SX) && !ovest.getValue(DivanoBlock.UNITO_DX), "Punta a ovest sbagliata: " + ovest);
		h.assertTrue(!est.getValue(DivanoBlock.UNITO_SX) && est.getValue(DivanoBlock.UNITO_DX), "Punta a est sbagliata: " + est);
		// un quarto divano girato a nord accanto: nessuno dei due si unisce
		h.setBlock(a.east(3), Arredamento.DIVANI.get("verde").defaultBlockState().setValue(DivanoBlock.FACING, Direction.NORTH));
		h.assertFalse(h.getBlockState(a.east(2)).getValue(DivanoBlock.UNITO_SX), "Si e' unito a un divano girato al contrario");
		// tolto quello in mezzo, i due rimasti tornano col bracciolo
		h.setBlock(a.east(1), Blocks.AIR);
		h.assertFalse(h.getBlockState(a).getValue(DivanoBlock.UNITO_SX) || h.getBlockState(a.east(2)).getValue(DivanoBlock.UNITO_DX), "Il bracciolo non e' tornato");
		h.succeed();
	}

	/** Sul divano ci si siede e ci si rimbalza come sul letto. */
	@GameTest
	public void divanoSedersi(GameTestHelper h) {
		BlockPos d = new BlockPos(1, 1, 1);
		h.setBlock(d, Arredamento.DIVANI.get("grigio"));
		ServerPlayer p = h.makeMockServerPlayerInLevel();
		h.useBlock(d, p);
		h.assertTrue(Seduta.sedutoSu(p, h.absolutePos(d)), "Non seduto sul divano");
		h.assertTrue(Arredamento.DIVANI.get("grigio").getBounceRestitution() > 0.5F, "Il divano non rimbalza");
		h.succeed();
	}

	/** Trono: cliccando la meta' alta ti siedi su quella bassa e suona la fanfara, che poi torna in silenzio. */
	@GameTest(maxTicks = 100)
	public void trono(GameTestHelper h) {
		BlockPos basso = new BlockPos(1, 1, 1);
		BlockState s = Arredamento.TRONO.defaultBlockState().setValue(DoppioBlock.FACING, Direction.NORTH);
		h.setBlock(basso, s);
		h.setBlock(basso.above(), s.setValue(DoppioBlock.HALF, DoubleBlockHalf.UPPER));
		ServerPlayer re = h.makeMockServerPlayerInLevel();
		h.useBlock(basso.above(), re);
		h.assertTrue(Seduta.sedutoSu(re, h.absolutePos(basso)), "Il re non si e' seduto sul trono");
		h.assertTrue(h.getBlockState(basso).getValue(TronoBlock.SQUILLO) > 0, "Le trombe non suonano");
		h.assertTrue(h.getBlockState(basso.above()).getValue(TronoBlock.SQUILLO) > 0, "La meta' alta non segue la bassa");
		h.runAfterDelay(30, () -> {
			h.assertTrue(h.getBlockState(basso).getValue(TronoBlock.SQUILLO) == 0, "La fanfara non finisce mai");
			h.assertTrue(Seduta.sedutoSu(re, h.absolutePos(basso)), "La fanfara ha fatto alzare il re");
			// rompendo la meta' alta sparisce tutto il trono e il re si alza
			h.setBlock(basso.above(), Blocks.AIR);
			h.assertTrue(h.getBlockState(basso).isAir(), "La meta' bassa del trono e' rimasta");
			h.runAfterDelay(3, () -> {
				h.assertFalse(re.isPassenger(), "Rotto il trono, il re e' ancora seduto");
				h.succeed();
			});
		});
	}

	/** La corona si mette in testa. */
	@GameTest
	public void corona(GameTestHelper h) {
		net.minecraft.world.item.equipment.Equippable e = new ItemStack(Arredamento.CORONA).get(net.minecraft.core.component.DataComponents.EQUIPPABLE);
		h.assertTrue(e != null && e.slot() == net.minecraft.world.entity.EquipmentSlot.HEAD, "La corona non va in testa");
		h.succeed();
	}
}
