package it.finello76.minecraft.addon.test;

import it.finello76.minecraft.addon.amico.ModAmico;
import it.finello76.minecraft.addon.amico.Rotellino;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Test automatici di Rotellino, il robottino amico. */
public class RotellinoGameTests {
	private static Rotellino robotAmico(GameTestHelper h, Player player, BlockPos pos) {
		h.setBlock(pos.below(), Blocks.STONE);
		Rotellino robot = h.spawn(ModAmico.ROTELLINO, pos);
		robot.tame(player);
		return robot;
	}

	private static void check(GameTestHelper h, boolean condition, String message) {
		h.assertTrue(condition, Component.literal(message));
	}

	@GameTest(maxTicks = 40)
	public void uovoFaNascereUnAmico(GameTestHelper h) {
		BlockPos floor = new BlockPos(4, 1, 4);
		h.setBlock(floor, Blocks.STONE);
		Player player = h.makeMockPlayer(GameType.SURVIVAL);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModAmico.UOVO_ROTELLINO));

		BlockPos abs = h.absolutePos(floor);
		BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(abs).add(0, 0.5, 0), Direction.UP, abs, false);
		ModAmico.UOVO_ROTELLINO.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));

		List<Rotellino> robots = h.getLevel().getEntitiesOfClass(Rotellino.class, new AABB(abs).inflate(3));
		check(h, robots.size() == 1, "doveva nascere un Rotellino, invece sono " + robots.size());
		Rotellino robot = robots.getFirst();
		check(h, robot.isTame() && robot.isOwnedBy(player), "il robottino deve essere amico di chi ha usato l'uovo");
		check(h, robot.staParlando(), "appena nato deve salutare nel fumetto");
		check(h, player.getMainHandItem().isEmpty(), "in sopravvivenza l'uovo si consuma");
		h.succeed();
	}

	@GameTest(maxTicks = 40)
	public void ilSuoAmicoNonGliFaMale(GameTestHelper h) {
		Player player = h.makeMockPlayer(GameType.SURVIVAL);
		Rotellino robot = robotAmico(h, player, new BlockPos(4, 2, 4));
		boolean hurt = robot.hurtServer(h.getLevel(), h.getLevel().damageSources().playerAttack(player), 6.0F);
		check(h, !hurt && robot.getHealth() == robot.getMaxHealth(), "un colpo del suo amico non deve fargli male");
		check(h, robot.staParlando(), "quando lo colpisci per sbaglio deve dirtelo");
		h.succeed();
	}

	@GameTest(maxTicks = 100)
	public void siColoraETornaNellUovo(GameTestHelper h) {
		Player player = h.makeMockPlayer(GameType.SURVIVAL);
		BlockPos pos = new BlockPos(4, 2, 4);
		Rotellino robot = robotAmico(h, player, pos);

		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DYE.red()));
		robot.mobInteract(player, InteractionHand.MAIN_HAND);
		check(h, robot.getColore() == DyeColor.RED, "con la tintura rossa deve diventare rosso");

		player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		player.setShiftKeyDown(true);
		robot.mobInteract(player, InteractionHand.MAIN_HAND);

		h.succeedWhen(() -> {
			h.assertEntityNotPresent(ModAmico.ROTELLINO);
			BlockPos abs = h.absolutePos(pos);
			List<ItemEntity> eggs = h.getLevel().getEntitiesOfClass(
				ItemEntity.class, new AABB(abs).inflate(3), e -> e.getItem().is(ModAmico.UOVO_ROTELLINO)
			);
			check(h, eggs.size() == 1, "deve restare il suo uovo");
			check(h, eggs.getFirst().getItem().get(DataComponents.BASE_COLOR) == DyeColor.RED, "l'uovo deve ricordarsi il colore");
		});
	}

	@GameTest(maxTicks = 40)
	public void ilCartellinoGliInsegnaIlTuoNome(GameTestHelper h) {
		Player player = h.makeMockPlayer(GameType.SURVIVAL);
		Rotellino robot = robotAmico(h, player, new BlockPos(4, 2, 4));
		Vec3 davanti = new Vec3(0, 0.6, 0.3);
		String nomeMinecraft = player.getName().getString();
		check(h, Rotellino.nomeDi(player).getString().equals(nomeMinecraft), "all'inizio ti chiama con il nome di Minecraft");

		ItemStack cartellino = new ItemStack(Items.NAME_TAG);
		cartellino.set(DataComponents.CUSTOM_NAME, Component.literal("Leo"));
		player.setItemInHand(InteractionHand.MAIN_HAND, cartellino);
		player.setShiftKeyDown(true);
		robot.interact(player, InteractionHand.MAIN_HAND, davanti);
		check(h, Rotellino.nomeDi(player).getString().equals("Leo"), "accovacciato col cartellino deve imparare a chiamarti Leo");
		check(h, !robot.hasCustomName(), "accovacciato il cartellino non deve rinominare Gattodoro");
		check(h, player.getMainHandItem().is(Items.NAME_TAG), "il cartellino non si deve consumare");
		check(h, robot.staParlando(), "quando impara il nome deve dirtelo");

		player.setShiftKeyDown(false);
		ItemStack perLui = new ItemStack(Items.NAME_TAG);
		perLui.set(DataComponents.CUSTOM_NAME, Component.literal("Micio"));
		player.setItemInHand(InteractionHand.MAIN_HAND, perLui);
		robot.interact(player, InteractionHand.MAIN_HAND, davanti);
		check(h, robot.hasCustomName() && robot.getCustomName().getString().equals("Micio"), "in piedi il cartellino rinomina Gattodoro come sempre");
		check(h, Rotellino.nomeDi(player).getString().equals("Leo"), "rinominare Gattodoro non deve cambiare il tuo nome");

		player.setShiftKeyDown(true);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.NAME_TAG));
		robot.interact(player, InteractionHand.MAIN_HAND, davanti);
		check(h, Rotellino.nomeDi(player).getString().equals(nomeMinecraft), "col cartellino vuoto torna al nome di Minecraft");
		h.succeed();
	}

	@GameTest(maxTicks = 40)
	public void siSiedeEPoiTiSegue(GameTestHelper h) {
		Player player = h.makeMockPlayer(GameType.SURVIVAL);
		Rotellino robot = robotAmico(h, player, new BlockPos(4, 2, 4));
		robot.mobInteract(player, InteractionHand.MAIN_HAND);
		check(h, robot.isOrderedToSit(), "con un clic si deve sedere");
		h.runAfterDelay(5, () -> {
			robot.mobInteract(player, InteractionHand.MAIN_HAND);
			check(h, !robot.isOrderedToSit(), "con un altro clic si deve rialzare");
			h.succeed();
		});
	}
	/** La maglietta: si mette, si salva col colore giusto e accovacciato a mani vuote torna al suo amico. */
	@GameTest
	public void magliettaSiMetteESiToglie(GameTestHelper h) {
		Player player = h.makeMockPlayer(GameType.SURVIVAL);
		Rotellino amico = h.spawn(ModAmico.ROTELLINO, new BlockPos(2, 2, 2));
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
