package it.finello76.minecraft.addon.test;

import it.finello76.minecraft.addon.casa.Cantiere;
import it.finello76.minecraft.addon.casa.CuboCasaItem;
import it.finello76.minecraft.addon.casa.CuboCasaLanciato;
import it.finello76.minecraft.addon.casa.ModCasa;
import it.finello76.minecraft.addon.casa.TipoCasa;
import it.finello76.minecraft.addon.casa.TipoCastello;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/**
 * Test del Cubo Casa. Le case sono grandi, quindi si costruiscono lontano dalle zone degli altri test,
 * su una piattaforma di pietra sospesa in cielo (con i chunk tenuti caricati durante il test).
 */
public class CuboCasaGameTests {
	private static final String AMBIENTE = "superpistoni-test:cubo_casa";
	private static final Direction[] VERSI = {Direction.SOUTH, Direction.WEST, Direction.NORTH, Direction.EAST};

	private static void check(GameTestHelper h, boolean condition, String message) {
		h.assertTrue(condition, Component.literal(message));
	}

	private static <T extends Comparable<T>> void stessa(GameTestHelper h, BlockState ora, BlockState voluto, net.minecraft.world.level.block.state.properties.Property<T> prop, String dove) {
		if (voluto.hasProperty(prop)) {
			check(h, ora.hasProperty(prop) && ora.getValue(prop) == voluto.getValue(prop), dove + ": " + prop.getName() + " sbagliato");
		}
	}

	/** Tiene caricati i chunk della zona e ci mette una piattaforma di pietra (alta 2) con aria sopra. */
	private static void piattaforma(ServerLevel level, BlockPos min, BlockPos max) {
		for (int cx = min.getX() >> 4; cx <= max.getX() >> 4; cx++) {
			for (int cz = min.getZ() >> 4; cz <= max.getZ() >> 4; cz++) {
				level.setChunkForced(cx, cz, true);
			}
		}
		for (int x = min.getX(); x <= max.getX(); x++) {
			for (int z = min.getZ(); z <= max.getZ(); z++) {
				for (int y = min.getY(); y <= max.getY(); y++) {
					BlockState s = y <= min.getY() + 1 ? Blocks.STONE.defaultBlockState() : Blocks.AIR.defaultBlockState();
					level.setBlock(new BlockPos(x, y, z), s, Block.UPDATE_CLIENTS);
				}
			}
		}
	}

	private static void liberaChunk(ServerLevel level, BlockPos min, BlockPos max) {
		for (int cx = min.getX() >> 4; cx <= max.getX() >> 4; cx++) {
			for (int cz = min.getZ() >> 4; cz <= max.getZ() >> 4; cz++) {
				level.setChunkForced(cx, cz, false);
			}
		}
	}

	/**
	 * Tutti i tipi di casa, girati nelle 4 direzioni: ogni blocco del progetto resta al suo posto (niente porte, letti,
	 * lanterne o scalette che si staccano), dentro c'e' luce dappertutto e, togliendo la casa, il posto torna com'era.
	 */
	@GameTest(maxTicks = 200, environment = AMBIENTE)
	public void ogniCasaInteraInOgniDirezione(GameTestHelper h) {
		ServerLevel level = h.getLevel();
		BlockPos min = new BlockPos(9000, 140, 9000);
		BlockPos max = min.offset(TipoCasa.values().length * 20, 30, VERSI.length * 20);
		piattaforma(level, min, max);

		Map<BlockPos, BlockState> prima = new HashMap<>();
		List<BlockPos> terreni = new ArrayList<>();
		List<String> nomi = new ArrayList<>();
		for (TipoCasa tipo : TipoCasa.values()) {
			for (int v = 0; v < VERSI.length; v++) {
				Direction verso = VERSI[v];
				BlockPos terreno = min.offset(10 + tipo.ordinal() * 20, 1, 10 + v * 20);
				// com'era prima intorno alla casa
				for (BlockPos p : BlockPos.betweenClosed(terreno.offset(-12, 0, -12), terreno.offset(12, 16, 12))) {
					prima.putIfAbsent(p.immutable(), level.getBlockState(p));
				}
				check(h, Cantiere.costruisci(level, null, terreno, verso, tipo, true), "la casa " + tipo.id + " non si e' costruita");
				Map<BlockPos, BlockState> progetto = Cantiere.progettoNelMondo(terreno, verso, tipo);
				for (Map.Entry<BlockPos, BlockState> e : progetto.entrySet()) {
					BlockState ora = level.getBlockState(e.getKey());
					BlockState voluto = e.getValue();
					String dove = tipo.id + " verso " + verso + " in " + e.getKey().subtract(terreno).toShortString();
					check(h, ora.getBlock() == voluto.getBlock(), dove + ": doveva esserci " + voluto.getBlock() + ", invece c'e' " + ora.getBlock());
					stessa(h, ora, voluto, BlockStateProperties.HORIZONTAL_FACING, dove);
					stessa(h, ora, voluto, BlockStateProperties.DOUBLE_BLOCK_HALF, dove);
					stessa(h, ora, voluto, BlockStateProperties.BED_PART, dove);
					stessa(h, ora, voluto, BlockStateProperties.HANGING, dove);
				}
				// la porta guarda verso chi ha lanciato il cubo: entrando si va nella direzione del lancio
				BlockState porta = level.getBlockState(terreno.above().relative(verso));
				check(h, porta.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF), tipo.id + " verso " + verso + ": dietro il gradino doveva esserci la porta");
				check(h, porta.getValue(BlockStateProperties.HORIZONTAL_FACING) == verso, tipo.id + ": la porta e' girata male");
				check(h, level.getBlockState(terreno.above()).isAir() && level.getBlockState(terreno.above(2)).isAir(), tipo.id + ": davanti alla porta deve essere libero");
				terreni.add(terreno);
				nomi.add(tipo.id + " verso " + verso);
			}
		}

		// dopo qualche tick la luce e' calcolata: in nessuna casella del pavimento deve essere buio
		h.runAfterDelay(20, () -> {
			int i = 0;
			for (TipoCasa tipo : TipoCasa.values()) {
				for (Direction verso : VERSI) {
					BlockPos terreno = terreni.get(i);
					for (BlockPos p : Cantiere.pavimentoLibero(terreno, verso, tipo)) {
						int luce = level.getBrightness(LightLayer.BLOCK, p);
						check(h, luce > 0, nomi.get(i) + ": buio in " + p.subtract(terreno).toShortString() + " (ci nascerebbero i mostri)");
					}
					i++;
				}
			}

			// si tolgono tutte (accovacciato + clic su un muro) e il posto torna com'era
			i = 0;
			for (TipoCasa tipo : TipoCasa.values()) {
				for (Direction verso : VERSI) {
					BlockPos terreno = terreni.get(i);
					BlockPos muro = terreno.above(3).relative(verso);
					check(h, Cantiere.demolisci(level, null, muro, true), nomi.get(i) + ": la casa non si toglie");
					i++;
				}
			}
			for (Map.Entry<BlockPos, BlockState> e : prima.entrySet()) {
				check(h, level.getBlockState(e.getKey()) == e.getValue(), "dopo aver tolto le case in " + e.getKey().toShortString() + " c'e' " + level.getBlockState(e.getKey()));
			}
			liberaChunk(level, min, max);
			h.succeed();
		});
	}

	/** Il cubo lanciato: cade sulla piattaforma e la casa cresce piano piano, con la porta verso chi l'ha lanciato. */
	@GameTest(maxTicks = 200, environment = AMBIENTE)
	public void ilCuboLanciatoCostruisceLaCasa(GameTestHelper h) {
		ServerLevel level = h.getLevel();
		BlockPos min = new BlockPos(9300, 140, 9000);
		BlockPos max = min.offset(40, 30, 40);
		piattaforma(level, min, max);

		BlockPos partenza = min.offset(20, 6, 10);
		CuboCasaLanciato cubo = new CuboCasaLanciato(ModCasa.CUBO_CASA_LANCIATO, level);
		cubo.setItem(CuboCasaItem.conTipo(TipoCasa.CILIEGIO));
		cubo.setPos(Vec3.atCenterOf(partenza));
		// vola verso est e cade
		cubo.setDeltaMovement(0.5, -0.2, 0.05);
		level.addFreshEntity(cubo);

		BlockPos[] porta = new BlockPos[1];
		h.succeedWhen(() -> {
			check(h, !cubo.isAlive(), "il cubo e' ancora in volo");
			check(h, Cantiere.cantieriAperti() == 0, "la casa sta ancora crescendo");
			if (porta[0] == null) {
				for (BlockPos p : BlockPos.betweenClosed(min.offset(0, 2, 0), max)) {
					if (level.getBlockState(p).is(Blocks.CHERRY_DOOR) && level.getBlockState(p).getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER) {
						porta[0] = p.immutable();
						break;
					}
				}
			}
			check(h, porta[0] != null, "non c'e' la porta di ciliegio della casa");
			BlockState stato = level.getBlockState(porta[0]);
			check(h, stato.getValue(BlockStateProperties.HORIZONTAL_FACING) == Direction.EAST, "la porta doveva guardare a est (il cubo volava verso est), invece " + stato.getValue(BlockStateProperties.HORIZONTAL_FACING));
			check(h, level.getBlockState(porta[0].east(3).above(2)).is(Blocks.LANTERN), "manca la lanterna appesa al piano terra");
			check(h, Cantiere.demolisci(level, null, porta[0], true), "la casa non si toglie");
			check(h, level.getBlockState(porta[0]).isAir(), "dopo averla tolta la porta non doveva esserci piu'");
			liberaChunk(level, min, max);
		});
	}

	/**
	 * I castelli del Cubo Castello, girati in due direzioni, su una piattaforma spessa (i fossati scendono sotto terra):
	 * ogni blocco del progetto resta al suo posto (anche l'acqua dei fossati) e, togliendoli, il posto torna com'era
	 * (se l'acqua fosse scappata dal fossato, qui ce ne accorgeremmo).
	 */
	@GameTest(maxTicks = 300, environment = AMBIENTE)
	public void ogniCastelloInteroEToglibile(GameTestHelper h) {
		ServerLevel level = h.getLevel();
		Direction[] versi = {Direction.SOUTH, Direction.WEST};
		BlockPos min = new BlockPos(9000, 120, 9400);
		BlockPos max = min.offset(TipoCastello.values().length * 60, 45, versi.length * 60);
		for (int cx = min.getX() >> 4; cx <= max.getX() >> 4; cx++) {
			for (int cz = min.getZ() >> 4; cz <= max.getZ() >> 4; cz++) {
				level.setChunkForced(cx, cz, true);
			}
		}
		for (BlockPos p : BlockPos.betweenClosed(min, max)) {
			level.setBlock(p, p.getY() <= min.getY() + 8 ? Blocks.STONE.defaultBlockState() : Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
		}

		Map<BlockPos, BlockState> prima = new HashMap<>();
		List<BlockPos> terreni = new ArrayList<>();
		for (TipoCastello tipo : TipoCastello.values()) {
			for (int v = 0; v < versi.length; v++) {
				Direction verso = versi[v];
				BlockPos terreno = min.offset(30 + tipo.ordinal() * 60, 8, 30 + v * 60);
				Map<BlockPos, BlockState> progetto = Cantiere.progettoNelMondo(terreno, verso, tipo);
				BoundingBox scatola = BoundingBox.encapsulatingPositions(progetto.keySet()).orElseThrow().inflatedBy(3);
				for (BlockPos p : BlockPos.betweenClosed(scatola.minX(), terreno.getY() - 14, scatola.minZ(), scatola.maxX(), scatola.maxY() + 12, scatola.maxZ())) {
					prima.putIfAbsent(p.immutable(), level.getBlockState(p));
				}
				check(h, Cantiere.costruisci(level, null, terreno, verso, tipo, true), "il castello " + tipo.id + " non si e' costruito");
				for (Map.Entry<BlockPos, BlockState> e : progetto.entrySet()) {
					BlockState ora = level.getBlockState(e.getKey());
					BlockState voluto = e.getValue();
					String dove = tipo.id + " verso " + verso + " in " + e.getKey().subtract(terreno).toShortString();
					check(h, ora.getBlock() == voluto.getBlock(), dove + ": doveva esserci " + voluto.getBlock() + ", invece c'e' " + ora.getBlock());
					stessa(h, ora, voluto, BlockStateProperties.HORIZONTAL_FACING, dove);
					stessa(h, ora, voluto, BlockStateProperties.DOUBLE_BLOCK_HALF, dove);
					stessa(h, ora, voluto, BlockStateProperties.BED_PART, dove);
					stessa(h, ora, voluto, BlockStateProperties.HANGING, dove);
				}
				terreni.add(terreno.relative(verso, 6).above(2));
			}
		}

		h.runAfterDelay(20, () -> {
			for (BlockPos dentro : terreni) {
				check(h, Cantiere.demolisci(level, null, dentro, true), "il castello in " + dentro.toShortString() + " non si toglie");
			}
			for (Map.Entry<BlockPos, BlockState> e : prima.entrySet()) {
				check(h, level.getBlockState(e.getKey()) == e.getValue(), "dopo aver tolto i castelli in " + e.getKey().toShortString() + " c'e' " + level.getBlockState(e.getKey()));
			}
			for (int cx = min.getX() >> 4; cx <= max.getX() >> 4; cx++) {
				for (int cz = min.getZ() >> 4; cz <= max.getZ() >> 4; cz++) {
					level.setChunkForced(cx, cz, false);
				}
			}
			h.succeed();
		});
	}
}
