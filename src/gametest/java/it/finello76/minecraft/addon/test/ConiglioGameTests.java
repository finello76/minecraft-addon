package it.finello76.minecraft.addon.test;

import it.finello76.minecraft.addon.coniglio.CappelloMagicoBlock;
import it.finello76.minecraft.addon.coniglio.ConiglioMagichino;
import it.finello76.minecraft.addon.coniglio.Magia;
import it.finello76.minecraft.addon.coniglio.ModConiglio;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Test automatici del Coniglio Magichino e del suo cappello magico. */
public class ConiglioGameTests {
	private static void check(GameTestHelper h, boolean condition, String message) {
		h.assertTrue(condition, Component.literal(message));
	}

	/** Un pavimento d'erba su tutta l'area del test, con l'aria sopra. */
	private static void prato(GameTestHelper h) {
		for (int x = 0; x < 8; x++) {
			for (int z = 0; z < 8; z++) {
				h.setBlock(new BlockPos(x, 0, z), Blocks.DIRT);
				h.setBlock(new BlockPos(x, 1, z), Blocks.GRASS_BLOCK);
			}
		}
	}

	private static ConiglioMagichino coniglioAmico(GameTestHelper h, Player player, BlockPos pos) {
		ConiglioMagichino coniglio = h.spawn(ModConiglio.CONIGLIO, pos);
		coniglio.tame(player);
		return coniglio;
	}

	/** Usa un oggetto su un blocco come farebbe il giocatore (clic destro sulla faccia di sopra). */
	private static void usaSu(GameTestHelper h, Player player, ItemStack stack, BlockPos terreno) {
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		BlockPos abs = h.absolutePos(terreno);
		BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(abs).add(0, 0.5, 0), Direction.UP, abs, false);
		stack.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
	}

	private static List<Entity> sorpreseVicino(GameTestHelper h, BlockPos pos) {
		return h.getLevel().getEntities((Entity) null, new AABB(h.absolutePos(pos)).inflate(6), Magia::eSorpresa);
	}

	@GameTest(maxTicks = 40)
	public void uovoFaNascereIlConiglioCheRegalaIlCappello(GameTestHelper h) {
		prato(h);
		Player player = h.makeMockPlayer(GameType.SURVIVAL);
		usaSu(h, player, new ItemStack(ModConiglio.UOVO_CONIGLIO), new BlockPos(4, 1, 4));

		List<ConiglioMagichino> conigli = h.getLevel().getEntitiesOfClass(ConiglioMagichino.class, new AABB(h.absolutePos(new BlockPos(4, 2, 4))).inflate(3));
		check(h, conigli.size() == 1, "doveva nascere un Coniglio Magichino, invece sono " + conigli.size());
		ConiglioMagichino coniglio = conigli.getFirst();
		check(h, coniglio.isTame() && coniglio.isOwnedBy(player), "il coniglio deve essere amico di chi ha usato l'uovo");
		check(h, coniglio.staParlando(), "appena nato deve salutare nel fumetto");
		check(h, player.getInventory().contains(s -> s.is(ModConiglio.CAPPELLO_MAGICO_ITEM)), "appena nato deve regalare il cappello magico");
		h.succeed();
	}

	@GameTest(maxTicks = 300)
	public void ilCappelloPerTerraFaUscireUnAnimale(GameTestHelper h) {
		prato(h);
		Player player = h.makeMockPlayer(GameType.SURVIVAL);
		ConiglioMagichino coniglio = coniglioAmico(h, player, new BlockPos(1, 2, 1));
		coniglio.prossimaSorpresa(Magia.Sorpresa.ANIMALE);

		BlockPos cappello = new BlockPos(5, 2, 5);
		usaSu(h, player, new ItemStack(ModConiglio.CAPPELLO_MAGICO_ITEM), cappello.below());
		h.assertBlockPresent(ModConiglio.CAPPELLO_MAGICO, cappello);
		check(h, coniglio.staFacendoMagia(), "appena il cappello tocca terra il coniglio deve correre a fare la magia");

		h.succeedWhen(() -> {
			check(h, coniglio.magieFatte() == 1, "il coniglio non ha ancora fatto la magia");
			List<Entity> animali = sorpreseVicino(h, cappello).stream().filter(e -> e instanceof Animal).toList();
			check(h, animali.size() == 1, "dal cappello doveva uscire un animale, invece sono " + animali.size());
			check(h, coniglio.distanceToSqr(Vec3.atCenterOf(h.absolutePos(cappello))) < 4.0 * 4.0, "per la magia doveva avvicinarsi al cappello");
			h.assertBlockPresent(ModConiglio.CAPPELLO_MAGICO, cappello);
		});
	}

	@GameTest(maxTicks = 300)
	public void unClicSulCappelloFaUnAltraMagia(GameTestHelper h) {
		prato(h);
		Player player = h.makeMockPlayer(GameType.SURVIVAL);
		ConiglioMagichino coniglio = coniglioAmico(h, player, new BlockPos(3, 2, 4));
		BlockPos cappello = new BlockPos(5, 2, 4);
		h.setBlock(cappello, ModConiglio.CAPPELLO_MAGICO);
		coniglio.prossimaSorpresa(Magia.Sorpresa.DOLCI);

		player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		BlockPos abs = h.absolutePos(cappello);
		h.getLevel().getBlockState(abs).useWithoutItem(h.getLevel(), player, new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false));
		check(h, coniglio.staFacendoMagia(), "con un clic sul cappello il coniglio deve fare un'altra magia");

		h.succeedWhen(() -> {
			check(h, coniglio.magieFatte() == 1, "il coniglio non ha ancora fatto la magia");
			check(h, !coniglio.staFacendoMagia(), "la magia non e' ancora finita");
			check(h, sorpreseVicino(h, cappello).stream().anyMatch(e -> e instanceof ItemEntity i && i.getItem().is(Items.COOKIE)), "dal cappello dovevano uscire i biscotti");
		});
	}

	@GameTest(maxTicks = 20)
	public void ogniSorpresaEsceDalCappello(GameTestHelper h) {
		prato(h);
		ServerLevel level = h.getLevel();
		BlockPos cappello = new BlockPos(4, 2, 4);
		h.setBlock(cappello, ModConiglio.CAPPELLO_MAGICO);
		BlockPos abs = h.absolutePos(cappello);

		for (Magia.Sorpresa sorpresa : Magia.Sorpresa.values()) {
			// via tutto quello che e' uscito prima
			sorpreseVicino(h, cappello).forEach(Entity::discard);
			for (BlockPos p : BlockPos.betweenClosed(abs.offset(-3, 0, -3), abs.offset(3, 0, 3))) {
				if (!p.equals(abs) && level.getBlockState(p).is(BlockTags.SMALL_FLOWERS)) {
					level.setBlockAndUpdate(p, Blocks.AIR.defaultBlockState());
				}
			}

			Magia.Risultato r = Magia.esegui(level, abs, sorpresa);
			check(h, r.sorpresa() == sorpresa, sorpresa + ": e' uscita invece " + r.sorpresa());
			List<Entity> uscite = sorpreseVicino(h, cappello);
			long fiori = BlockPos.betweenClosedStream(abs.offset(-3, 0, -3), abs.offset(3, 0, 3)).filter(p -> level.getBlockState(p).is(BlockTags.SMALL_FLOWERS)).count();
			switch (sorpresa) {
				case ANIMALE -> check(h, uscite.stream().anyMatch(e -> e instanceof Animal), "doveva uscire un animale");
				case FIORI -> check(h, uscite.size() >= 7 && uscite.stream().allMatch(e -> e instanceof ItemEntity), "dovevano uscire almeno 7 fiori");
				case GIARDINO -> check(h, fiori > 0, "intorno al cappello doveva spuntare un giardino");
				case DOLCI -> check(h, uscite.stream().anyMatch(e -> e instanceof ItemEntity i && i.getItem().is(Items.COOKIE)), "dovevano uscire i biscotti");
				case TESORO -> check(h, uscite.size() == 1, "doveva uscire un tesoro");
				case OPS -> check(h, uscite.isEmpty(), "con la magia sbagliata non deve uscire niente");
			}
		}
		h.assertBlockPresent(ModConiglio.CAPPELLO_MAGICO, cappello);
		h.succeed();
	}

	@GameTest(maxTicks = 100)
	public void ilCappelloInTestaNonFaNiente(GameTestHelper h) {
		prato(h);
		Player player = h.makeMockPlayer(GameType.SURVIVAL);
		player.snapTo(h.absoluteVec(new Vec3(4.5, 2, 4.5)));
		ConiglioMagichino coniglio = coniglioAmico(h, player, new BlockPos(2, 2, 2));

		// clic destro in aria con il cappello: va in testa
		ItemStack cappello = new ItemStack(ModConiglio.CAPPELLO_MAGICO_ITEM);
		player.setItemInHand(InteractionHand.MAIN_HAND, cappello);
		cappello.use(h.getLevel(), player, InteractionHand.MAIN_HAND);
		check(h, player.getItemBySlot(EquipmentSlot.HEAD).is(ModConiglio.CAPPELLO_MAGICO_ITEM), "il cappello si deve poter mettere in testa");

		h.runAfterDelay(80, () -> {
			check(h, !coniglio.staFacendoMagia() && coniglio.magieFatte() == 0, "con il cappello in testa non deve succedere niente");
			check(h, sorpreseVicino(h, new BlockPos(4, 2, 4)).isEmpty(), "con il cappello in testa non deve uscire niente");
			h.succeed();
		});
	}

	@GameTest(maxTicks = 60)
	public void seTogliIlCappelloLaMagiaSiFerma(GameTestHelper h) {
		prato(h);
		Player player = h.makeMockPlayer(GameType.SURVIVAL);
		ConiglioMagichino coniglio = coniglioAmico(h, player, new BlockPos(1, 2, 1));
		BlockPos cappello = new BlockPos(6, 2, 6);
		h.setBlock(cappello, ModConiglio.CAPPELLO_MAGICO);
		check(h, CappelloMagicoBlock.chiamaConiglio(h.getLevel(), h.absolutePos(cappello), player) == coniglio, "doveva arrivare il coniglio");

		h.runAfterDelay(5, () -> {
			h.setBlock(cappello, Blocks.AIR);
			h.runAfterDelay(5, () -> {
				check(h, !coniglio.staFacendoMagia() && coniglio.magieFatte() == 0, "senza cappello niente magia");
				check(h, CappelloMagicoBlock.chiamaConiglio(h.getLevel(), h.absolutePos(new BlockPos(3, 2, 3)), player) == coniglio, "poi deve essere di nuovo libero per un'altra magia");
				h.succeed();
			});
		});
	}

	@GameTest(maxTicks = 100)
	public void siTrasformaInUovo(GameTestHelper h) {
		prato(h);
		Player player = h.makeMockPlayer(GameType.SURVIVAL);
		ConiglioMagichino coniglio = coniglioAmico(h, player, new BlockPos(4, 2, 4));
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DYE.pink()));
		coniglio.mobInteract(player, InteractionHand.MAIN_HAND);
		check(h, coniglio.getColore() != null, "con la tintura deve cambiare colore");

		player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		player.setShiftKeyDown(true);
		coniglio.mobInteract(player, InteractionHand.MAIN_HAND);
		h.succeedWhen(() -> {
			h.assertEntityNotPresent(ModConiglio.CONIGLIO);
			List<ItemEntity> uova = h.getLevel().getEntitiesOfClass(
				ItemEntity.class, new AABB(h.absolutePos(new BlockPos(4, 2, 4))).inflate(3), e -> e.getItem().is(ModConiglio.UOVO_CONIGLIO)
			);
			check(h, uova.size() == 1, "deve restare il suo uovo");
		});
	}
	/** La maglietta: si mette, si salva col colore giusto e accovacciato a mani vuote torna al suo amico. */
	@GameTest
	public void magliettaSiMetteESiToglie(GameTestHelper h) {
		Player player = h.makeMockPlayer(GameType.SURVIVAL);
		ConiglioMagichino amico = h.spawn(ModConiglio.CONIGLIO, new BlockPos(2, 2, 2));
		amico.tame(player);
		ItemStack maglietta = new ItemStack(Items.LEATHER_CHESTPLATE);
		maglietta.set(net.minecraft.core.component.DataComponents.DYED_COLOR, new net.minecraft.world.item.component.DyedItemColor(0xD63030));
		h.assertTrue(!it.finello76.minecraft.addon.amico.Maglietta.eMaglietta(maglietta), Component.literal("una corazza di cuoio non e' una maglietta"));
		amico.setMaglietta(maglietta);
		h.assertTrue(amico.getMaglietta().is(Items.LEATHER_CHESTPLATE), Component.literal("la maglietta non e' addosso"));
		h.assertTrue(it.finello76.minecraft.addon.amico.Maglietta.colore(amico.getMaglietta()) == 0xFFD63030, Component.literal("colore della maglietta sbagliato"));
		player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		player.setShiftKeyDown(true);
		amico.mobInteract(player, InteractionHand.MAIN_HAND);
		h.assertTrue(amico.getMaglietta().isEmpty(), Component.literal("accovacciato a mani vuote doveva togliersi la maglietta"));
		h.assertTrue(player.getInventory().contains(s -> s.is(Items.LEATHER_CHESTPLATE)), Component.literal("la maglietta doveva tornare al suo amico"));
		h.assertTrue(amico.isAlive(), Component.literal("non doveva tornare nell'uovo"));
		h.succeed();
	}
}
