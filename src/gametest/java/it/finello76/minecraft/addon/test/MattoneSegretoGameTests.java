package it.finello76.minecraft.addon.test;

import it.finello76.minecraft.addon.amico.ModAmico;
import it.finello76.minecraft.addon.amico.Rotellino;
import it.finello76.minecraft.addon.amico.gadget.MattoneSegretoBlock;
import it.finello76.minecraft.addon.amico.gadget.ModGadget;
import it.finello76.minecraft.addon.amico.gadget.ModMattoneSegreto;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Test automatici del Mattone segreto (gadget di Gattodoro), in un ambiente di test tutto suo. */
@SuppressWarnings("removal")
public class MattoneSegretoGameTests {
	private static final String AMBIENTE = "superpistoni-test:mattone_segreto";

	private static void check(GameTestHelper h, boolean condition, String message) {
		h.assertTrue(condition, Component.literal(message));
	}

	@GameTest(maxTicks = 20, environment = AMBIENTE)
	public void ilMattoneSegretoFaPassareSoloIGiocatori(GameTestHelper h) {
		ServerLevel level = h.getLevel();
		// una porta segreta alta due blocchi
		BlockPos porta = new BlockPos(2, 1, 2);
		h.setBlock(porta, ModMattoneSegreto.MATTONE_SEGRETO);
		h.setBlock(porta.above(), ModMattoneSegreto.MATTONE_SEGRETO);
		BlockPos p = h.absolutePos(porta);
		// lo spazio occupato da chi attraversa la porta (largo come un giocatore, alto quasi due blocchi)
		AABB dentro = new AABB(p.getX() + 0.2, p.getY(), p.getZ() + 0.2, p.getX() + 0.8, p.getY() + 1.8, p.getZ() + 0.8);

		ServerPlayer player = h.makeMockServerPlayerInLevel();
		player.snapTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
		check(h, level.noCollision(player, dentro), "il giocatore doveva passare attraverso il mattone segreto");
		check(h, !player.isInWall(), "dentro al mattone segreto il giocatore non deve soffocare");

		Zombie zombie = EntityTypes.ZOMBIE.create(level, EntitySpawnReason.COMMAND);
		zombie.snapTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
		check(h, !level.noCollision(zombie, dentro), "lo zombie non doveva passare");
		Rotellino gatto = ModAmico.ROTELLINO.create(level, EntitySpawnReason.COMMAND);
		gatto.snapTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
		check(h, !level.noCollision(gatto, dentro), "neanche Gattodoro doveva passare");
		ItemEntity oggetto = new ItemEntity(level, p.getX() + 0.5, p.getY(), p.getZ() + 0.5, new ItemStack(Blocks.DIRT));
		check(h, !level.noCollision(oggetto, dentro), "gli oggetti non dovevano passare");

		// il controllo anti-trucchi del server sui movimenti (quello che rimanda indietro chi passa nei muri) deve lasciarlo passare
		Vec3 davanti = new Vec3(p.getX() + 0.5, p.getY(), p.getZ() - 0.5);
		player.snapTo(davanti.x, davanti.y, davanti.z);
		check(h, !level.getPreMoveCollisions(player, dentro, davanti).iterator().hasNext(), "il server doveva lasciar entrare il giocatore nel mattone segreto");

		// non si piazza addosso ai mob (resterebbero incastrati), addosso ai giocatori si'
		BlockPos libero = h.absolutePos(new BlockPos(4, 1, 2));
		check(h, !MattoneSegretoBlock.ingombrato(level, libero), "il posto libero non doveva risultare occupato");
		player.snapTo(libero.getX() + 0.5, libero.getY(), libero.getZ() + 0.5);
		check(h, !MattoneSegretoBlock.ingombrato(level, libero), "un giocatore non deve impedire di piazzare il mattone segreto");
		h.spawnWithNoFreeWill(EntityTypes.ZOMBIE, new BlockPos(4, 1, 2));
		check(h, MattoneSegretoBlock.ingombrato(level, libero), "non si doveva poter piazzare il mattone segreto addosso a uno zombie");

		// sopra ci si sta in piedi; accovacciati si scende giu' attraverso
		player.snapTo(p.getX() + 0.5, p.getY() + 2.0, p.getZ() + 0.5);
		AABB sottoIPiedi = player.getBoundingBox().move(0.0, -0.1, 0.0);
		check(h, !level.noCollision(player, sottoIPiedi), "sopra il mattone segreto ci si doveva poter stare in piedi");
		player.setShiftKeyDown(true);
		check(h, level.noCollision(player, sottoIPiedi), "accovacciati si doveva scendere giu' attraverso il mattone");
		player.setShiftKeyDown(false);
		h.succeed();
	}

	@GameTest(maxTicks = 40, environment = AMBIENTE)
	public void gattodoroDaUnaManciataDiMattoniSegreti(GameTestHelper h) {
		ServerPlayer player = h.makeMockServerPlayerInLevel();
		BlockPos pos = new BlockPos(4, 1, 4);
		h.setBlock(pos.below(), Blocks.STONE);
		Rotellino robot = h.spawn(ModAmico.ROTELLINO, pos);
		robot.tame(player);
		robot.setYBodyRot(0.0F);
		player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		player.getInventory().clearContent();

		// clic sullo zainetto (il gatto guarda a sud, lo zaino e' verso nord) finche' non ha dato tutti i gadget
		Vec3 dietro = new Vec3(0.0, 0.6, -0.3);
		for (int i = 0; i < ModGadget.GADGET.size(); i++) {
			robot.interact(player, InteractionHand.MAIN_HAND, dietro);
		}
		int mattoni = player.getInventory().countItem(ModMattoneSegreto.MATTONE_SEGRETO_ITEM);
		check(h, mattoni == ModMattoneSegreto.DALLO_ZAINETTO, "dovevano esserci " + ModMattoneSegreto.DALLO_ZAINETTO + " mattoni segreti, invece sono " + mattoni);
		check(h, player.getInventory().countItem(ModGadget.CAPPELLO_ELICA) == 1, "gli altri gadget devono uscire uno alla volta");
		h.succeed();
	}
}
