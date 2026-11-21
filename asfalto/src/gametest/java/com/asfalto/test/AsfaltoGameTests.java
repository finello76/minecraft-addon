package com.asfalto.test;

import com.asfalto.Asfalto;
import com.asfalto.AsfaltoRigaBlock;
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
		h.assertTrue(Asfalto.tutti().size() == 3, "Servono 3 cubi");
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
		for (String nome : new String[] { "asfalto", "asfalto_riga_tratteggiata", "asfalto_riga_continua" }) {
			var chiave = ResourceKey.create(Registries.RECIPE, Asfalto.id(nome));
			h.assertTrue(h.getLevel().getServer().getRecipeManager().byKey(chiave).isPresent(), "Manca la ricetta " + nome);
		}
		h.succeed();
	}

	/** Clic destro col cubo in mano sulla faccia di sopra di {@code sotto}, guardando verso {@code yaw}. */
	private static void piazza(GameTestHelper h, Block blocco, float yaw, BlockPos sotto) {
		Player p = h.makeMockPlayer(GameType.CREATIVE);
		p.setYRot(yaw);
		p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(blocco, 64));
		Vec3 punto = Vec3.atCenterOf(sotto).add(0, 0.5, 0);
		BlockHitResult hit = new BlockHitResult(h.absoluteVec(punto), Direction.UP, h.absolutePos(sotto), false);
		p.getItemInHand(InteractionHand.MAIN_HAND).useOn(new UseOnContext(p, InteractionHand.MAIN_HAND, hit));
	}
}
