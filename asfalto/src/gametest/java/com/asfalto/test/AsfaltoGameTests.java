package com.asfalto.test;

import com.asfalto.Asfalto;
import com.asfalto.AsfaltoRigaBlock;
import com.asfalto.CartelloBlock;
import com.asfalto.JerseyBlock;
import com.asfalto.LampioneBlock;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Test automatici dei cubi di asfalto in un server Minecraft vero (./gradlew runGameTest). */
public class AsfaltoGameTests {
	/** I 3 cubi esistono, hanno il loro oggetto e si rompono con il piccone. */
	@GameTest
	public void registrati(GameTestHelper h) {
		h.assertTrue(Asfalto.tutti().size() == 11, "Blocchi registrati: " + Asfalto.tutti().size());
		for (Block b : Asfalto.tutti()) {
			h.assertTrue(b.asItem() != Items.AIR, "Manca l'oggetto di " + b);
			h.assertTrue(b.defaultBlockState().is(BlockTags.MINEABLE_WITH_PICKAXE), "Non si rompe col piccone: " + b);
		}
		h.assertTrue(Asfalto.RIGA_CONTINUA instanceof AsfaltoRigaBlock && Asfalto.RIGA_TRATTEGGIATA instanceof AsfaltoRigaBlock,
			"Le righe devono potersi orientare");
		h.succeed();
	}

	/** La riga segue la direzione in cui guarda il giocatore quando piazza il cubo. */
	@GameTest
	public void rigaNellaDirezioneDelGiocatore(GameTestHelper h) {
		for (Block riga : new Block[] { Asfalto.RIGA_CONTINUA, Asfalto.RIGA_TRATTEGGIATA }) {
			BlockPos sotto = new BlockPos(riga == Asfalto.RIGA_CONTINUA ? 1 : 4, 1, 2);
			h.setBlock(sotto, Blocks.STONE);
			h.setBlock(sotto.east(), Blocks.STONE);

			// guarda a sud (yaw 0): riga da nord a sud
			piazza(h, riga, 0, sotto);
			h.assertBlockPresent(riga, sotto.above());
			h.assertBlockProperty(sotto.above(), AsfaltoRigaBlock.AXIS, Direction.Axis.Z);

			// guarda a est (yaw -90): riga da est a ovest
			piazza(h, riga, -90, sotto.east());
			h.assertBlockPresent(riga, sotto.east().above());
			h.assertBlockProperty(sotto.east().above(), AsfaltoRigaBlock.AXIS, Direction.Axis.X);
		}

		// anche l'asfalto semplice si piazza
		BlockPos s = new BlockPos(1, 1, 5);
		h.setBlock(s, Blocks.STONE);
		piazza(h, Asfalto.ASFALTO, 0, s);
		h.assertBlockPresent(Asfalto.ASFALTO, s.above());
		h.succeed();
	}

	/** Ruotando una costruzione (es. con le strutture) la riga gira con lei. */
	@GameTest
	public void rotazione(GameTestHelper h) {
		var z = Asfalto.RIGA_CONTINUA.defaultBlockState().setValue(AsfaltoRigaBlock.AXIS, Direction.Axis.Z);
		h.assertTrue(z.rotate(Rotation.CLOCKWISE_90).getValue(AsfaltoRigaBlock.AXIS) == Direction.Axis.X, "90 gradi: deve diventare X");
		h.assertTrue(z.rotate(Rotation.CLOCKWISE_180).getValue(AsfaltoRigaBlock.AXIS) == Direction.Axis.Z, "180 gradi: resta Z");
		h.succeed();
	}

	/** Rompendo un cubo cade il cubo stesso. */
	@GameTest
	public void bottino(GameTestHelper h) {
		BlockPos[] pos = { new BlockPos(1, 1, 1), new BlockPos(4, 1, 1), new BlockPos(1, 1, 4) };
		for (int i = 0; i < 3; i++) {
			h.setBlock(pos[i], Asfalto.tutti().get(i));
			h.getLevel().destroyBlock(h.absolutePos(pos[i]), true);
		}
		h.runAfterDelay(5, () -> {
			for (int i = 0; i < 3; i++) {
				h.assertItemEntityCountIs(Asfalto.tutti().get(i).asItem(), pos[i], 1.5, 1);
			}
			h.succeed();
		});
	}

	/** Le 3 ricette sono caricate. */
	@GameTest
	public void ricette(GameTestHelper h) {
		for (Block b : Asfalto.tutti()) {
			String nome = BuiltInRegistries.BLOCK.getKey(b).getPath();
			var chiave = ResourceKey.create(Registries.RECIPE, Asfalto.id(nome));
			h.assertTrue(h.getLevel().getServer().getRecipeManager().byKey(chiave).isPresent(), "Manca la ricetta " + nome);
		}
		h.succeed();
	}

	/** Il cartello e' alto 2, guarda verso chi lo piazza; rompendo la parte alta sparisce tutto e cade un cartello. */
	@GameTest
	public void cartelli(GameTestHelper h) {
		Block[] cartelli = { Asfalto.CARTELLO_CURVA, Asfalto.CARTELLO_PARCHEGGIO, Asfalto.CARTELLO_DIVIETO, Asfalto.CARTELLO_SENSO_UNICO };
		for (int i = 0; i < cartelli.length; i++) {
			BlockPos sotto = new BlockPos(1 + i * 2, 0, 1);
			piazza(h, cartelli[i], 0, sotto); // guarda a sud: il disegno guarda a nord, verso di lui
			BlockPos basso = sotto.above();
			h.assertBlockPresent(cartelli[i], basso);
			h.assertBlockPresent(cartelli[i], basso.above());
			h.assertBlockProperty(basso, CartelloBlock.HALF, DoubleBlockHalf.LOWER);
			h.assertBlockProperty(basso.above(), CartelloBlock.HALF, DoubleBlockHalf.UPPER);
			h.assertBlockProperty(basso.above(), CartelloBlock.FACING, Direction.NORTH);
		}

		// curva e senso unico si girano col clic; parcheggio no
		BlockPos curva = new BlockPos(1, 2, 1);
		Player p = h.makeMockPlayer(GameType.CREATIVE);
		h.getBlockState(curva).useWithoutItem(h.getLevel(), p, new BlockHitResult(h.absoluteVec(Vec3.atCenterOf(curva)), Direction.NORTH, h.absolutePos(curva), false));
		h.assertBlockProperty(curva, CartelloBlock.SPECCHIO, true);
		h.assertBlockProperty(curva.below(), CartelloBlock.SPECCHIO, true);
		BlockPos parcheggio = new BlockPos(3, 2, 1);
		h.getBlockState(parcheggio).useWithoutItem(h.getLevel(), p, new BlockHitResult(h.absoluteVec(Vec3.atCenterOf(parcheggio)), Direction.NORTH, h.absolutePos(parcheggio), false));
		h.assertBlockProperty(parcheggio, CartelloBlock.SPECCHIO, false);

		// si rompe la parte alta: sparisce anche il palo e cade un solo cartello
		BlockPos divieto = new BlockPos(5, 2, 1);
		h.getLevel().destroyBlock(h.absolutePos(divieto), true);
		h.runAfterDelay(5, () -> {
			h.assertBlockNotPresent(Asfalto.CARTELLO_DIVIETO, divieto.below());
			h.assertItemEntityCountIs(Asfalto.CARTELLO_DIVIETO.asItem(), divieto, 3, 1);
			h.succeed();
		});
	}

	/** Il jersey si allunga nella direzione in cui guardi. */
	@GameTest
	public void jersey(GameTestHelper h) {
		BlockPos s = new BlockPos(2, 0, 2);
		piazza(h, Asfalto.JERSEY, -90, s);
		h.assertBlockPresent(Asfalto.JERSEY, s.above());
		h.assertBlockProperty(s.above(), JerseyBlock.AXIS, Direction.Axis.X);
		var forma = h.getBlockState(s.above()).getShape(h.getLevel(), h.absolutePos(s.above())).bounds();
		h.assertTrue(forma.maxY < 0.9 && forma.minX == 0 && forma.maxX == 1 && forma.minZ > 0, "Forma sbagliata: " + forma);
		h.succeed();
	}

	/** Il lampione si costruisce alto 4; rompendo la testa sparisce tutto e cade un solo lampione. */
	@GameTest
	public void lampione(GameTestHelper h) {
		BlockPos s = new BlockPos(2, 0, 2);
		piazza(h, Asfalto.LAMPIONE, 0, s);
		BlockPos base = s.above();
		h.assertBlockProperty(base, LampioneBlock.PEZZO, LampioneBlock.Pezzo.BASE);
		h.assertBlockProperty(base.above(), LampioneBlock.PEZZO, LampioneBlock.Pezzo.PALO);
		h.assertBlockProperty(base.above(2), LampioneBlock.PEZZO, LampioneBlock.Pezzo.PALO);
		h.assertBlockProperty(base.above(3), LampioneBlock.PEZZO, LampioneBlock.Pezzo.TESTA);
		h.assertBlockProperty(base.above(3), LampioneBlock.FACING, Direction.NORTH);

		h.getLevel().destroyBlock(h.absolutePos(base.above(3)), true);
		h.runAfterDelay(5, () -> {
			for (int i = 0; i < 4; i++) {
				h.assertBlockNotPresent(Asfalto.LAMPIONE, base.above(i));
			}
			h.assertItemEntityCountIs(Asfalto.LAMPIONE.asItem(), base, 5, 1);
			h.succeed();
		});
	}

	/** Lampione acceso: lucine invisibili intorno e piu' in basso; rompendo la base (la testa sparisce dopo) vanno via. */
	@GameTest
	public void lampioneFaPiuLuce(GameTestHelper h) {
		BlockPos s = new BlockPos(4, 0, 4);
		piazza(h, Asfalto.LAMPIONE, 0, s);
		BlockPos testa = s.above(4);
		h.setBlock(testa, h.getBlockState(testa).setValue(LampioneBlock.ACCESO, true));
		int accese = lucine(h, testa);
		h.assertTrue(accese >= 6, "Lucine intorno al lampione: " + accese);
		h.getLevel().destroyBlock(h.absolutePos(s.above()), true);
		h.assertTrue(lucine(h, testa) == 0, "Lucine rimaste col lampione rotto");
		h.succeed();
	}

	private static int lucine(GameTestHelper h, BlockPos centro) {
		BlockPos c = h.absolutePos(centro);
		int n = 0;
		for (BlockPos p : BlockPos.betweenClosed(c.offset(-10, -10, -10), c.offset(10, 10, 10))) {
			if (h.getLevel().getBlockState(p).is(Asfalto.LUCE_DIFFUSA)) {
				n++;
			}
		}
		return n;
	}

	/** La testa del lampione e' accesa quando fuori e' buio e spenta quando e' chiaro (controllo ogni 2 secondi). */
	@GameTest(maxTicks = 200)
	public void lampioneSiAccendeColBuio(GameTestHelper h) {
		BlockPos s = new BlockPos(2, 0, 2);
		piazza(h, Asfalto.LAMPIONE, 0, s);
		BlockPos testa = s.above(4);
		// lo spegniamo/accendiamo "al contrario": il controllo lo deve rimettere giusto
		boolean buio = h.getLevel().isDarkOutside();
		h.setBlock(testa, h.getBlockState(testa).setValue(LampioneBlock.ACCESO, !buio));
		h.runAfterDelay(60, () -> {
			boolean ora = h.getLevel().isDarkOutside();
			h.assertBlockProperty(testa, LampioneBlock.ACCESO, ora);
			h.assertTrue(h.getBlockState(testa).getLightEmission() == (ora ? 15 : 0), "Luce sbagliata");
			h.succeed();
		});
	}

	/** Clic destro col cubo in mano sulla faccia di sopra di {@code sotto}, guardando verso {@code yaw}. */
	private static void piazza(GameTestHelper h, Block blocco, float yaw, BlockPos sotto) {
		h.setBlock(sotto, Blocks.STONE);
		Player p = h.makeMockPlayer(GameType.CREATIVE);
		p.setYRot(yaw);
		p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(blocco, 64));
		Vec3 punto = Vec3.atCenterOf(sotto).add(0, 0.5, 0);
		BlockHitResult hit = new BlockHitResult(h.absoluteVec(punto), Direction.UP, h.absolutePos(sotto), false);
		p.getItemInHand(InteractionHand.MAIN_HAND).useOn(new UseOnContext(p, InteractionHand.MAIN_HAND, hit));
	}
}
