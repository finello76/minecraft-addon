package com.persiane.test;

import com.persiane.Persiane;
import com.persiane.PersianaBlock;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FaceAttachedHorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Test automatici in un server Minecraft vero. In tutti c'e' un muro di pietra lungo z = 3 e chi mette le persiane
 * sta a nord (z piccolo), quindi il davanti delle persiane guarda a nord e la "sinistra" di chi le guarda e' l'est.
 */
public class PersianeGameTests {
	private static final Block VERDE = Persiane.PERSIANA_VERDE;

	@GameTest
	public void appesaAlVetro(GameTestHelper h) {
		muro(h);
		finestra(h, 3, Blocks.GLASS_PANE);
		Player giocatore = h.makeMockPlayer(GameType.SURVIVAL);

		// clic sul vetro, un po' a sinistra: cardini a sinistra (est)
		piazza(h, giocatore, VERDE, new BlockPos(3, 1, 3), Direction.NORTH, new Vec3(0.25, 0, 0));
		controlla(h, new BlockPos(3, 1, 2), Direction.NORTH, DoorHingeSide.LEFT, false, false);
		h.assertValueEqual(giocatore.getMainHandItem().getCount(), 0, "persiane rimaste in mano");

		// si apre: va piatta sul muro a est della finestra
		h.useBlock(new BlockPos(3, 1, 2), giocatore);
		vuoto(h, new BlockPos(3, 1, 2));
		controlla(h, new BlockPos(4, 1, 2), Direction.NORTH, DoorHingeSide.LEFT, true, false);

		// si chiude anche cliccando la meta' di sopra
		h.useBlock(new BlockPos(4, 2, 2), giocatore);
		vuoto(h, new BlockPos(4, 1, 2));
		controlla(h, new BlockPos(3, 1, 2), Direction.NORTH, DoorHingeSide.LEFT, false, false);

		// se c'e' qualcosa nel posto dove andrebbe, resta chiusa
		h.setBlock(new BlockPos(4, 2, 2), Blocks.OAK_PLANKS);
		h.useBlock(new BlockPos(3, 1, 2), giocatore);
		controlla(h, new BlockPos(3, 1, 2), Direction.NORTH, DoorHingeSide.LEFT, false, false);
		h.assertBlockPresent(Blocks.OAK_PLANKS, new BlockPos(4, 2, 2));

		// rompendola (anche dalla meta' di sopra) lascia una persiana sola
		h.getLevel().destroyBlock(h.absolutePos(new BlockPos(3, 2, 2)), true, giocatore);
		vuoto(h, new BlockPos(3, 1, 2));
		h.assertItemEntityCountIs(VERDE.asItem(), new BlockPos(3, 1, 2), 3.0, 1);
		h.succeed();
	}

	@GameTest
	public void dueAnte(GameTestHelper h) {
		muro(h);
		finestra(h, 3, Blocks.GLASS_PANE);
		finestra(h, 4, Blocks.GLASS_PANE);
		Player giocatore = h.makeMockPlayer(GameType.SURVIVAL);

		// la prima prende i cardini verso il muro (ovest), la seconda si accoppia dall'altra parte (est)
		piazza(h, giocatore, VERDE, new BlockPos(3, 1, 3), Direction.NORTH, Vec3.ZERO);
		piazza(h, giocatore, VERDE, new BlockPos(4, 1, 3), Direction.NORTH, Vec3.ZERO);
		controlla(h, new BlockPos(3, 1, 2), Direction.NORTH, DoorHingeSide.RIGHT, false, false);
		controlla(h, new BlockPos(4, 1, 2), Direction.NORTH, DoorHingeSide.LEFT, false, false);

		// un clic le apre tutte e due
		h.useBlock(new BlockPos(3, 2, 2), giocatore);
		vuoto(h, new BlockPos(3, 1, 2));
		vuoto(h, new BlockPos(4, 1, 2));
		controlla(h, new BlockPos(2, 1, 2), Direction.NORTH, DoorHingeSide.RIGHT, true, false);
		controlla(h, new BlockPos(5, 1, 2), Direction.NORTH, DoorHingeSide.LEFT, true, false);

		// e un clic sull'altra le richiude tutte e due
		h.useBlock(new BlockPos(5, 1, 2), giocatore);
		vuoto(h, new BlockPos(2, 1, 2));
		vuoto(h, new BlockPos(5, 1, 2));
		controlla(h, new BlockPos(3, 1, 2), Direction.NORTH, DoorHingeSide.RIGHT, false, false);
		controlla(h, new BlockPos(4, 1, 2), Direction.NORTH, DoorHingeSide.LEFT, false, false);

		// accovacciati se ne apre una sola
		giocatore.setShiftKeyDown(true);
		h.useBlock(new BlockPos(4, 1, 2), giocatore);
		giocatore.setShiftKeyDown(false);
		controlla(h, new BlockPos(3, 1, 2), Direction.NORTH, DoorHingeSide.RIGHT, false, false);
		controlla(h, new BlockPos(5, 1, 2), Direction.NORTH, DoorHingeSide.LEFT, true, false);

		// quella aperta da sola, cliccata, si richiude da sola (l'altra e' chiusa, non e' "in coppia")
		h.useBlock(new BlockPos(5, 1, 2), giocatore);
		controlla(h, new BlockPos(3, 1, 2), Direction.NORTH, DoorHingeSide.RIGHT, false, false);
		controlla(h, new BlockPos(4, 1, 2), Direction.NORTH, DoorHingeSide.LEFT, false, false);
		h.succeed();
	}

	@GameTest
	public void appesaAlMuroAccantoAllaFinestra(GameTestHelper h) {
		muro(h);
		finestra(h, 3, Blocks.GLASS_PANE);
		Player giocatore = h.makeMockPlayer(GameType.SURVIVAL);

		// clic sul muro a ovest della finestra: e' una persiana gia' aperta, che chiudendosi va sulla finestra
		piazza(h, giocatore, VERDE, new BlockPos(2, 1, 3), Direction.NORTH, Vec3.ZERO);
		controlla(h, new BlockPos(2, 1, 2), Direction.NORTH, DoorHingeSide.RIGHT, true, false);

		h.useBlock(new BlockPos(2, 1, 2), giocatore);
		vuoto(h, new BlockPos(2, 1, 2));
		controlla(h, new BlockPos(3, 1, 2), Direction.NORTH, DoorHingeSide.RIGHT, false, false);
		h.succeed();
	}

	@GameTest
	public void incassataNelBuco(GameTestHelper h) {
		muro(h);
		finestra(h, 3, Blocks.AIR);
		Player giocatore = h.makeMockPlayer(GameType.SURVIVAL);
		giocatore.setYRot(0); // guarda a sud, verso il muro

		// clic sul fondo del buco: la persiana si incastra a filo del muro, dalla parte di chi la mette
		piazza(h, giocatore, VERDE, new BlockPos(3, 0, 3), Direction.UP, Vec3.ZERO);
		controlla(h, new BlockPos(3, 1, 3), Direction.NORTH, DoorHingeSide.RIGHT, false, true);

		// aprendosi finisce piatta sul muro, davanti al pezzo di muro a ovest
		h.useBlock(new BlockPos(3, 1, 3), giocatore);
		vuoto(h, new BlockPos(3, 1, 3));
		controlla(h, new BlockPos(2, 1, 2), Direction.NORTH, DoorHingeSide.RIGHT, true, true);

		h.useBlock(new BlockPos(2, 2, 2), giocatore);
		vuoto(h, new BlockPos(2, 1, 2));
		controlla(h, new BlockPos(3, 1, 3), Direction.NORTH, DoorHingeSide.RIGHT, false, true);
		h.succeed();
	}

	@GameTest
	public void nonSiMetteDoveNonSiAprirebbe(GameTestHelper h) {
		muro(h);
		finestra(h, 3, Blocks.AIR);
		// davanti al muro, accanto al buco, ci sono altri blocchi: la persiana non avrebbe dove aprirsi
		for (int y = 1; y <= 2; y++) {
			h.setBlock(new BlockPos(2, y, 2), Blocks.OAK_PLANKS);
			h.setBlock(new BlockPos(4, y, 2), Blocks.OAK_PLANKS);
		}
		Player giocatore = h.makeMockPlayer(GameType.SURVIVAL);
		giocatore.setYRot(0);

		piazza(h, giocatore, VERDE, new BlockPos(3, 0, 3), Direction.UP, Vec3.ZERO);
		vuoto(h, new BlockPos(3, 1, 3));
		h.assertValueEqual(giocatore.getMainHandItem().getCount(), 1, "la persiana deve restare in mano");
		h.succeed();
	}

	@GameTest
	public void colpitaDalPistone(GameTestHelper h) {
		muro(h);
		finestra(h, 3, Blocks.GLASS_PANE);
		Player giocatore = h.makeMockPlayer(GameType.SURVIVAL);
		piazza(h, giocatore, VERDE, new BlockPos(3, 1, 3), Direction.NORTH, Vec3.ZERO);
		// un pistone a ovest spinge verso est la persiana: si stacca e cade come oggetto, una volta sola
		h.setBlock(new BlockPos(2, 1, 2), Blocks.PISTON.defaultBlockState().setValue(net.minecraft.world.level.block.piston.PistonBaseBlock.FACING, Direction.EAST));
		h.setBlock(new BlockPos(1, 1, 2), Blocks.REDSTONE_BLOCK);
		h.succeedWhen(() -> {
			vuoto(h, new BlockPos(3, 2, 2));
			h.assertItemEntityCountIs(VERDE.asItem(), new BlockPos(3, 1, 2), 3.0, 1);
		});
	}

	@GameTest(maxTicks = 200)
	public void pulsanteDentroCasa(GameTestHelper h) {
		muro(h);
		finestra(h, 3, Blocks.GLASS_PANE);
		Player giocatore = h.makeMockPlayer(GameType.SURVIVAL);
		piazza(h, giocatore, VERDE, new BlockPos(3, 1, 3), Direction.NORTH, new Vec3(0.25, 0, 0));
		// il pulsante e' dentro casa (a sud del muro), sul pezzo di muro dove la persiana va ad aprirsi
		BlockPos pulsante = new BlockPos(4, 1, 4);
		h.setBlock(pulsante, attaccato(Blocks.STONE_BUTTON, Direction.SOUTH));

		h.startSequence()
			.thenIdle(5)
			.thenExecute(() -> h.pressButton(pulsante))
			.thenIdle(10)
			.thenExecute(() -> controlla(h, new BlockPos(4, 1, 2), Direction.NORTH, DoorHingeSide.LEFT, true, false))
			// il pulsante si spegne da solo, ma la persiana resta aperta
			.thenIdle(40)
			.thenExecute(() -> {
				controlla(h, new BlockPos(4, 1, 2), Direction.NORTH, DoorHingeSide.LEFT, true, false);
				h.pressButton(pulsante);
			})
			// premuto di nuovo: si richiude
			.thenIdle(10)
			.thenExecute(() -> controlla(h, new BlockPos(3, 1, 2), Direction.NORTH, DoorHingeSide.LEFT, false, false))
			.thenIdle(40)
			.thenExecute(() -> controlla(h, new BlockPos(3, 1, 2), Direction.NORTH, DoorHingeSide.LEFT, false, false))
			.thenSucceed();
	}

	@GameTest(maxTicks = 300)
	public void levaDueAnte(GameTestHelper h) {
		muro(h);
		finestra(h, 3, Blocks.GLASS_PANE);
		finestra(h, 4, Blocks.GLASS_PANE);
		Player giocatore = h.makeMockPlayer(GameType.SURVIVAL);
		piazza(h, giocatore, VERDE, new BlockPos(3, 1, 3), Direction.NORTH, Vec3.ZERO);
		piazza(h, giocatore, VERDE, new BlockPos(4, 1, 3), Direction.NORTH, Vec3.ZERO);
		// una leva dentro casa, sul muro a ovest della finestra
		BlockPos leva = new BlockPos(2, 2, 4);
		h.setBlock(leva, attaccato(Blocks.LEVER, Direction.SOUTH));

		h.startSequence()
			.thenIdle(5)
			.thenExecute(() -> h.pullLever(leva))
			.thenIdle(10)
			// leva accesa: si aprono tutte e due le ante...
			.thenExecute(() -> {
				controlla(h, new BlockPos(2, 1, 2), Direction.NORTH, DoorHingeSide.RIGHT, true, false);
				controlla(h, new BlockPos(5, 1, 2), Direction.NORTH, DoorHingeSide.LEFT, true, false);
			})
			// ...e restano aperte finche' la leva e' accesa
			.thenIdle(60)
			.thenExecute(() -> {
				controlla(h, new BlockPos(2, 1, 2), Direction.NORTH, DoorHingeSide.RIGHT, true, false);
				controlla(h, new BlockPos(5, 1, 2), Direction.NORTH, DoorHingeSide.LEFT, true, false);
				h.pullLever(leva);
			})
			// leva spenta: si richiudono
			.thenIdle(10)
			.thenExecute(() -> {
				controlla(h, new BlockPos(3, 1, 2), Direction.NORTH, DoorHingeSide.RIGHT, false, false);
				controlla(h, new BlockPos(4, 1, 2), Direction.NORTH, DoorHingeSide.LEFT, false, false);
			})
			.thenSucceed();
	}

	// ------------------------------------------------------------ attrezzi

	/** Un pulsante o una leva attaccati al muro, che sporgono verso {@code verso}. */
	private static BlockState attaccato(Block block, Direction verso) {
		return block.defaultBlockState()
			.setValue(FaceAttachedHorizontalDirectionalBlock.FACE, AttachFace.WALL)
			.setValue(FaceAttachedHorizontalDirectionalBlock.FACING, verso);
	}

	/** Pavimento di pietra e un muro di pietra lungo z = 3, alto 4. */
	private static void muro(GameTestHelper h) {
		for (int x = 0; x < 8; x++) {
			for (int z = 0; z < 8; z++) {
				h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
			}
			for (int y = 1; y <= 4; y++) {
				h.setBlock(new BlockPos(x, y, 3), Blocks.STONE);
			}
		}
	}

	/** Una finestra alta 2 nel muro alla colonna {@code x}, con dentro {@code vetro} (o aria per un buco). */
	private static void finestra(GameTestHelper h, int x, Block vetro) {
		h.setBlock(new BlockPos(x, 1, 3), vetro);
		h.setBlock(new BlockPos(x, 2, 3), vetro);
	}

	/** Usa una persiana come farebbe un giocatore, cliccando la faccia {@code faccia} del blocco {@code cliccato}. */
	private static void piazza(GameTestHelper h, Player giocatore, Block persiana, BlockPos cliccato, Direction faccia, Vec3 spostamento) {
		BlockPos assoluto = h.absolutePos(cliccato);
		Vec3 punto = Vec3.atCenterOf(assoluto).add(faccia.getUnitVec3().scale(0.5)).add(spostamento);
		ItemStack stack = new ItemStack(persiana);
		giocatore.setItemInHand(InteractionHand.MAIN_HAND, stack);
		stack.useOn(new UseOnContext(giocatore, InteractionHand.MAIN_HAND, new BlockHitResult(punto, faccia, assoluto, false)));
	}

	private static void controlla(GameTestHelper h, BlockPos basso, Direction davanti, DoorHingeSide cardini, boolean aperta, boolean incassata) {
		BlockState sotto = h.getBlockState(basso);
		BlockState sopra = h.getBlockState(basso.above());
		String dove = " in " + basso + ": " + sotto + " / " + sopra;
		h.assertTrue(sotto.getBlock() instanceof PersianaBlock && sotto.getValue(PersianaBlock.HALF) == DoubleBlockHalf.LOWER, "manca la meta' bassa" + dove);
		h.assertTrue(sopra.getBlock() == sotto.getBlock() && sopra.getValue(PersianaBlock.HALF) == DoubleBlockHalf.UPPER, "manca la meta' alta" + dove);
		for (BlockState s : new BlockState[] {sotto, sopra}) {
			h.assertTrue(s.getValue(PersianaBlock.FACING) == davanti, "davanti sbagliato" + dove);
			h.assertTrue(s.getValue(PersianaBlock.HINGE) == cardini, "cardini sbagliati" + dove);
			h.assertTrue(s.getValue(PersianaBlock.OPEN) == aperta, (aperta ? "doveva essere aperta" : "doveva essere chiusa") + dove);
			h.assertTrue(s.getValue(PersianaBlock.INCASSATA) == incassata, (incassata ? "doveva essere incassata" : "non doveva essere incassata") + dove);
		}
	}

	private static void vuoto(GameTestHelper h, BlockPos basso) {
		h.assertTrue(h.getBlockState(basso).isAir() && h.getBlockState(basso.above()).isAir(),
			"in " + basso + " doveva essere vuoto, invece " + h.getBlockState(basso) + " / " + h.getBlockState(basso.above()));
	}
}
