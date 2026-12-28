package it.finello76.minecraft.addon.test;

import it.finello76.minecraft.addon.auto.ModAuto;
import it.finello76.minecraft.addon.girevole.ModGirevole;
import it.finello76.minecraft.addon.girevole.PistoneGirevoleBlock;
import it.finello76.minecraft.addon.girevole.PistoneGirevoleBlock.Parte;
import it.finello76.minecraft.addon.girevole.PistoneGirevoleBlockEntity;
import it.finello76.minecraft.addon.girevole.PostoGirevole;
import it.finello76.minecraft.addon.girevole.Struttura;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Test del pistone girevole: la corrente e' un blocco di redstone dietro al pistone. */
public class PistoneGirevoleGameTests {
	private static final BlockPos BASE = new BlockPos(3, 4, 2);
	/** Alla velocita' 4: partenza lenta, un giro e frenata stanno larghi qui dentro. */
	private static final int UN_GIRO = 240;

	private static void vero(GameTestHelper h, boolean cosa, String messaggio) {
		h.assertTrue(cosa, Component.literal(messaggio));
	}

	private static BlockState pistone(Direction fronte, int velocita) {
		return ModGirevole.PISTONE_GIREVOLE.defaultBlockState().setValue(PistoneGirevoleBlock.FACING, fronte).setValue(PistoneGirevoleBlock.VELOCITA, velocita);
	}

	private static PistoneGirevoleBlockEntity motore(GameTestHelper h, BlockPos pos) {
		return h.getBlockEntity(pos, PistoneGirevoleBlockEntity.class);
	}

	private static Map<BlockPos, BlockState> foto(GameTestHelper h) {
		Map<BlockPos, BlockState> foto = new HashMap<>();
		BlockPos.betweenClosed(0, 1, 0, 7, 7, 7).forEach(p -> foto.put(p.immutable(), h.getBlockState(p)));
		return foto;
	}

	private static void uguale(GameTestHelper h, Map<BlockPos, BlockState> prima) {
		prima.forEach((pos, stato) -> h.assertBlockState(pos, stato));
	}

	/** Acceso gira e i blocchi non sono piu' nel mondo; spento finisce il giro e torna tutto uguale a prima. */
	private static void giro(GameTestHelper h, Direction fronte, BlockPos base, Runnable costruisci) {
		h.setBlock(base, pistone(fronte, 4));
		costruisci.run();
		Map<BlockPos, BlockState> prima = foto(h);
		BlockPos corrente = base.relative(fronte.getOpposite());
		h.startSequence()
			.thenExecuteAfter(3, () -> h.setBlock(corrente, Blocks.REDSTONE_BLOCK))
			.thenIdle(30)
			.thenExecute(() -> {
				vero(h, motore(h, base).gira(), "non gira");
				h.assertBlockProperty(base, PistoneGirevoleBlock.PARTE, Parte.BASE);
				h.assertBlockPresent(Blocks.AIR, base.relative(fronte));
				vero(h, Math.abs(motore(h, base).gradi(1.0F)) > 10.0, "e' ancora fermo");
				h.setBlock(corrente, Blocks.AIR);
			})
			.thenIdle(UN_GIRO)
			.thenExecute(() -> {
				vero(h, !motore(h, base).gira(), "gira ancora");
				uguale(h, prima);
				h.assertEntityNotPresent(EntityTypes.ITEM);
			})
			.thenSucceed();
	}

	/** Le pale: una croce, piu' una pala in diagonale (attaccata solo per gli spigoli) e una scala. */
	private static void pale(GameTestHelper h) {
		BlockPos perno = BASE.south();
		h.setBlock(perno, Blocks.OAK_LOG);
		for (int i = 1; i <= 2; i++) {
			h.setBlock(perno.above(i), Blocks.WOOL.white());
			h.setBlock(perno.below(i), Blocks.OAK_FENCE);
			h.setBlock(perno.offset(i, i, 0), Blocks.OAK_PLANKS);
		}
		h.setBlock(perno.west(), Blocks.OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.EAST));
	}

	@GameTest(maxTicks = 320)
	public void mulino(GameTestHelper h) {
		giro(h, Direction.SOUTH, BASE, () -> pale(h));
	}

	@GameTest(maxTicks = 320)
	public void giostraInAlto(GameTestHelper h) {
		BlockPos base = new BlockPos(3, 2, 3);
		giro(h, Direction.UP, base, () -> BlockPos.betweenClosed(1, 3, 1, 5, 3, 5).forEach(p -> h.setBlock(p, Blocks.OAK_PLANKS)));
	}

	@GameTest(maxTicks = 320)
	public void inBasso(GameTestHelper h) {
		giro(h, Direction.DOWN, new BlockPos(3, 6, 3), () -> h.setBlock(new BlockPos(3, 5, 3), Blocks.GOLD_BLOCK));
	}

	@GameTest(maxTicks = 320)
	public void aVuoto(GameTestHelper h) {
		giro(h, Direction.WEST, BASE, () -> { });
	}

	/** La torre dietro e di fianco al pistone non si muove, e nemmeno la terra davanti. */
	@GameTest(maxTicks = 60)
	public void laTorreRestaFerma(GameTestHelper h) {
		BlockPos.betweenClosed(2, 3, 2, 4, 5, 2).forEach(p -> h.setBlock(p, Blocks.COBBLESTONE));
		h.setBlock(BASE, pistone(Direction.SOUTH, 1));
		pale(h);
		h.setBlock(BASE.south().below(3), Blocks.DIRT);
		h.setBlock(BASE.north(), Blocks.REDSTONE_BLOCK);
		h.startSequence().thenIdle(10).thenExecute(() -> {
			vero(h, motore(h, BASE).struttura().pezzi().size() == 8, "pezzi: " + motore(h, BASE).struttura().pezzi().size());
			h.assertBlockPresent(Blocks.COBBLESTONE, BASE.above());
			h.assertBlockPresent(Blocks.DIRT, BASE.south().below(3));
		}).thenSucceed();
	}

	/** Un secondo pistone dall'altra parte fa da confine: il suo sostegno resta fermo. */
	@GameTest(maxTicks = 60)
	public void dueSostegni(GameTestHelper h) {
		h.setBlock(BASE, pistone(Direction.SOUTH, 1));
		h.setBlock(BASE.south(), Blocks.OAK_PLANKS);
		h.setBlock(BASE.south(2), Blocks.OAK_PLANKS);
		h.setBlock(BASE.south(3), pistone(Direction.NORTH, 1));
		h.setBlock(BASE.south(3).below(), Blocks.OAK_PLANKS);
		h.setBlock(BASE.north(), Blocks.REDSTONE_BLOCK);
		h.startSequence().thenIdle(10).thenExecute(() -> {
			vero(h, motore(h, BASE).struttura().pezzi().size() == 2, "pezzi: " + motore(h, BASE).struttura().pezzi().size());
			h.assertBlockPresent(Blocks.OAK_PLANKS, BASE.south(3).below());
			h.assertBlockPresent(ModGirevole.PISTONE_GIREVOLE, BASE.south(3));
		}).thenSucceed();
	}

	/** Le quattro velocita': gradi al tick, a regime. */
	@GameTest(maxTicks = 200)
	public void quattroVelocita(GameTestHelper h) {
		double[] prima = new double[4];
		for (int n = 1; n <= 4; n++) {
			h.setBlock(new BlockPos(n * 2 - 1, 2, 2), pistone(Direction.SOUTH, n));
			h.setBlock(new BlockPos(n * 2 - 1, 2, 1), Blocks.REDSTONE_BLOCK);
		}
		h.startSequence()
			.thenIdle(100)
			.thenExecute(() -> {
				for (int n = 1; n <= 4; n++) {
					prima[n - 1] = motore(h, new BlockPos(n * 2 - 1, 2, 2)).gradi(1.0F);
				}
			})
			.thenIdle(40)
			.thenExecute(() -> {
				for (int n = 1; n <= 4; n++) {
					double fatti = (prima[n - 1] - motore(h, new BlockPos(n * 2 - 1, 2, 2)).gradi(1.0F) + 720.0) % 360.0;
					double attesi = 40 * 360.0 / (640 >> n - 1);
					vero(h, Math.abs(fatti - attesi) < 0.01, "velocita' " + n + ": " + fatti + " gradi invece di " + attesi);
				}
			})
			.thenSucceed();
	}

	/** Clic: velocita' 1, 2, 3, 4, 1; accovacciato: cambia il verso; con una leva in mano la si attacca. */
	@GameTest
	public void clic(GameTestHelper h) {
		h.setBlock(BASE, pistone(Direction.SOUTH, 1));
		Player player = h.makeMockPlayer(GameType.CREATIVE);
		for (int attesa : new int[] {2, 3, 4, 1, 2}) {
			h.useBlock(BASE, player);
			h.assertBlockProperty(BASE, PistoneGirevoleBlock.VELOCITA, attesa);
		}
		player.setShiftKeyDown(true);
		h.useBlock(BASE, player);
		h.assertBlockProperty(BASE, PistoneGirevoleBlock.ORARIO, false);
		h.assertBlockProperty(BASE, PistoneGirevoleBlock.VELOCITA, 2);
		player.setShiftKeyDown(false);
		player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(Items.LEVER));
		h.useBlock(BASE, player);
		h.assertBlockProperty(BASE, PistoneGirevoleBlock.VELOCITA, 2);
		h.succeed();
	}

	/** Cambiare verso a meta' giro non fa saltare la ruota: riparte da dov'e', dall'altra parte. */
	@GameTest(maxTicks = 100)
	public void cambioDiVerso(GameTestHelper h) {
		h.setBlock(BASE, pistone(Direction.SOUTH, 3));
		h.setBlock(BASE.south(), Blocks.GOLD_BLOCK);
		h.setBlock(BASE.north(), Blocks.REDSTONE_BLOCK);
		double[] prima = new double[1];
		h.startSequence().thenIdle(50).thenExecute(() -> {
			prima[0] = motore(h, BASE).gradi(1.0F);
			h.getLevel().setBlock(h.absolutePos(BASE), h.getBlockState(BASE).setValue(PistoneGirevoleBlock.ORARIO, false), Block.UPDATE_CLIENTS);
		}).thenIdle(2).thenExecute(() -> {
			double salto = net.minecraft.util.Mth.wrapDegrees(motore(h, BASE).gradi(1.0F) - prima[0]);
			vero(h, salto > 0.0 && salto < 2.0, "salto di " + salto + " gradi");
		}).thenSucceed();
	}

	/** Cabina appesa a una catena e sedile attaccato alla ruota: restano dritti; il maialino in cabina viaggia e poi scende. */
	@GameTest(maxTicks = 420)
	public void cabina(GameTestHelper h) {
		BlockPos base = new BlockPos(1, 5, 1);
		h.setBlock(base, pistone(Direction.SOUTH, 4));
		h.setBlock(base.south(), Blocks.OAK_PLANKS);
		h.setBlock(base.south(2), Blocks.OAK_PLANKS);
		h.setBlock(base.south(3), Blocks.OAK_PLANKS);
		h.setBlock(base.south(3).below(), Blocks.IRON_CHAIN);
		BlockPos pavimento = base.south(3).below(2);
		h.setBlock(pavimento, Blocks.OAK_SLAB);
		h.setBlock(pavimento.east(), Blocks.OAK_PLANKS);
		h.setBlock(base.south().east(), ModAuto.SEDILI.getFirst());
		Map<BlockPos, BlockState> prima = foto(h);
		Pig maiale = h.spawnWithNoFreeWill(EntityTypes.PIG, Vec3.atBottomCenterOf(pavimento.east().above()));
		Vec3 partenza = maiale.position();
		h.startSequence()
			.thenExecuteAfter(5, () -> h.setBlock(base.north(), Blocks.REDSTONE_BLOCK))
			.thenIdle(20)
			.thenExecute(() -> {
				Struttura s = motore(h, base).struttura();
				vero(h, s.perni().size() == 2, "gruppi dritti: " + s.perni().size());
				for (Struttura.Pezzo pezzo : s.pezzi()) {
					boolean ruota = pezzo.stato().is(Blocks.OAK_PLANKS) && pezzo.off().getY() == 0;
					vero(h, ruota == (pezzo.gruppo() == 0), pezzo + " e' nel gruppo sbagliato");
				}
				vero(h, maiale.getVehicle() instanceof PostoGirevole, "il maiale non e' salito");
				vero(h, h.getLevel().getEntitiesOfClass(PostoGirevole.class, new AABB(h.absolutePos(base)).inflate(6)).size() == 2, "posti sbagliati");
				h.setBlock(base.north(), Blocks.AIR);
			})
			.thenIdle(UN_GIRO)
			.thenExecute(() -> {
				uguale(h, prima);
				vero(h, !maiale.isPassenger() && maiale.position().distanceTo(partenza) < 0.6, "il maiale e' in " + h.relativeVec(maiale.position()));
				vero(h, h.getLevel().getEntitiesOfClass(PostoGirevole.class, new AABB(h.absolutePos(base)).inflate(6)).isEmpty(), "posti rimasti");
			})
			.thenSucceed();
	}

	/** Rompere il pistone mentre gira: i blocchi tornano subito, col contenuto del baule, e cade un pistone solo. */
	@GameTest(maxTicks = 80)
	public void siRompeMentreGira(GameTestHelper h) {
		h.setBlock(BASE, pistone(Direction.SOUTH, 3));
		pale(h);
		h.setBlock(BASE.south().east(), Blocks.CHEST);
		h.getBlockEntity(BASE.south().east(), ChestBlockEntity.class).setItem(4, new ItemStack(Items.DIAMOND, 7));
		Map<BlockPos, BlockState> prima = foto(h);
		h.setBlock(BASE.north(), Blocks.REDSTONE_BLOCK);
		h.startSequence().thenIdle(25).thenExecute(() -> {
			h.assertBlockPresent(Blocks.AIR, BASE.south().east());
			// si salva e si ricarica senza perdere niente
			PistoneGirevoleBlockEntity motore = motore(h, BASE);
			PistoneGirevoleBlockEntity copia = new PistoneGirevoleBlockEntity(motore.getBlockPos(), motore.getBlockState());
			copia.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, h.getLevel().registryAccess(), motore.saveWithFullMetadata(h.getLevel().registryAccess())));
			vero(h, copia.gira() && copia.struttura().equals(motore.struttura()) && copia.gradi(1.0F) == motore.gradi(1.0F), "salvataggio diverso");
			h.getLevel().destroyBlock(h.absolutePos(BASE), true);
		}).thenIdle(3).thenExecute(() -> {
			prima.put(BASE, Blocks.AIR.defaultBlockState());
			prima.put(BASE.north(), Blocks.REDSTONE_BLOCK.defaultBlockState());
			uguale(h, prima);
			vero(h, h.getBlockEntity(BASE.south().east(), ChestBlockEntity.class).getItem(4).getCount() == 7, "il baule e' vuoto");
			h.assertItemEntityCountIs(ModGirevole.PISTONE_GIREVOLE.asItem(), BASE, 4.0, 1);
			h.assertItemEntityCountIs(Items.DIAMOND, BASE, 6.0, 0);
		}).thenSucceed();
	}
}
