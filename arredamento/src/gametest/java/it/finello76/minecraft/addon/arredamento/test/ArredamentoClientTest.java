package it.finello76.minecraft.addon.arredamento.test;

import it.finello76.minecraft.addon.arredamento.Arredamento;
import it.finello76.minecraft.addon.arredamento.Contenitore;
import it.finello76.minecraft.addon.arredamento.DoppioBlock;
import it.finello76.minecraft.addon.arredamento.FornelloBlock;
import it.finello76.minecraft.addon.arredamento.FornelloBlockEntity;
import it.finello76.minecraft.addon.arredamento.InterruttoreBlock;
import it.finello76.minecraft.addon.arredamento.LavandinoBlock;
import it.finello76.minecraft.addon.arredamento.LavatriceBlock;
import it.finello76.minecraft.addon.arredamento.Lampada;
import it.finello76.minecraft.addon.arredamento.MobileBlock;
import it.finello76.minecraft.addon.arredamento.Seduta;
import it.finello76.minecraft.addon.arredamento.SediaBlock;
import it.finello76.minecraft.addon.arredamento.TavoloBlock;
import it.finello76.minecraft.addon.arredamento.TelevisoreBlock;
import it.finello76.minecraft.addon.arredamento.TronoBlock;
import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.Vec3;

/**
 * Test "visivo": arreda una casa senza tetto sospesa in aria (cucina, sala da pranzo, soggiorno, camera, bagno), poi
 * scatta screenshot di giorno, di notte con le luci accese, da seduti e degli oggetti nella barra.
 * Gli screenshot finiscono in build/run/clientGameTest/screenshots.
 */
public class ArredamentoClientTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext sp = context.worldBuilder().create()) {
			sp.getConnection().waitForChunksRender();
			BlockPos feet = sp.getServer().computeOnServer(server -> server.getPlayerList().getPlayers().getFirst().blockPosition());
			sp.getServer().runCommand("gamemode creative @p");
			sp.getServer().runCommand("time set noon");
			sp.getServer().runCommand("weather clear");
			sp.getServer().runCommand("gamerule advance_time false");

			BlockPos b = feet.offset(0, 30, 10);
			sp.getServer().runOnServer(server -> casa(server.overworld(), b));
			context.waitTicks(5);

			Vec3 o = Vec3.atBottomCenterOf(b);
			shot(context, sp, o.add(2, 2.6, -2.5), o.add(2, 0.8, 5), "a_cucina");
			shot(context, sp, o.add(7.5, 2.4, -2), o.add(7.5, 0.8, 5), "b_soggiorno");
			shot(context, sp, o.add(12.5, 2.6, -2), o.add(12.5, 0.8, 5), "c_camera_bagno");
			shot(context, sp, o.add(7, 9, -9), o.add(7, 0, 3), "d_panoramica");
			// da vicino (attenzione: guardando a sud, x grande sta a sinistra)
			shot(context, sp, o.add(0.6, 1.7, 3.1), o.add(1.2, 0.7, 5), "i_frigo_lavandino");
			shot(context, sp, o.add(2, 2.1, 3.6), o.add(2, 1, 5), "m_fornello");
			shot(context, sp, o.add(15.1, 1.7, 3.1), o.add(15.6, 0.6, 5), "j_bagno");
			// davanti allo specchio, con un maialino accanto
			sp.getServer().runCommand(String.format(Locale.ROOT, "summon pig %.2f %d %.2f {NoAI:1b,Rotation:[0f,0f]}", b.getX() + 16.7, b.getY(), b.getZ() + 3.9));
			shot(context, sp, o.add(15, 1.62, 2.5), o.add(15.5, 1.5, 5), "n_specchio");
			shot(context, sp, o.add(13, 2.2, 2.4), o.add(15.6, 1.5, 5.5), "o_specchio_di_lato");
			sp.getServer().runCommand("kill @e[type=pig]");
			shot(context, sp, o.add(13, 1.8, 3.2), o.add(13.6, 0.9, 5), "k_armadio_comodino");
			shot(context, sp, o.add(2.5, 1.4, -0.8), o.add(2.5, 0.5, 2), "l_tavolo_sedie");

			// la lavanderia: lavatrice vuota, con i panni, accesa (vuota e piena), aperta coi panni e aperta vuota
			shot(context, sp, o.add(20.5, 1.9, 1.6), o.add(20.5, 0.6, 5), "p_lavanderia");
			shot(context, sp, o.add(19.2, 1.3, 3.4), o.add(20.3, 0.5, 5), "q_lavatrice_da_vicino");

			// i regali: pacchi delle 4 carte, giocattoli, adesivi, pacco di Natale e albero
			sp.getServer().runOnServer(server -> regali(server.overworld(), b.offset(26, 0, 0)));
			context.waitTicks(5);
			shot(context, sp, o.add(29.5, 2.6, -1.5), o.add(29.5, 0.6, 4), "t_regali");
			shot(context, sp, o.add(28.5, 1.6, 0.6), o.add(28.5, 0.4, 3.5), "u_giocattoli");
			shot(context, sp, o.add(33, 3.2, -2), o.add(33, 1.5, 4), "v_albero_e_pacco");
			// apro il pacco di Natale rompendolo: diventa un albero
			sp.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst().gameMode.destroyBlock(b.offset(34, 1, 4)));
			context.waitTicks(5);
			shot(context, sp, o.add(33, 3.2, -2), o.add(33, 1.5, 4), "w_due_alberi");
			sp.getServer().runCommand("time set midnight");
			context.waitTicks(5);
			shot(context, sp, o.add(33, 3.2, -2), o.add(33, 1.5, 4), "x_alberi_di_notte");
			sp.getServer().runCommand("time set noon");

			// il salotto del re: divani in fila che si uniscono e il trono; poi il re con la corona seduto sul trono
			BlockPos sala = b.offset(40, 0, 0);
			sp.getServer().runOnServer(server -> salotto(server.overworld(), sala));
			context.waitTicks(5);
			Vec3 os = Vec3.atBottomCenterOf(sala);
			shot(context, sp, os.add(4.5, 3.2, -3.5), os.add(4.5, 0.5, 4), "y_salotto");
			shot(context, sp, os.add(7, 2.2, 0.5), os.add(9, 1.2, 4.5), "y_trono");
			sp.getServer().runCommand(String.format(Locale.ROOT, "tp @p %.2f %.2f %.2f 180 10", os.x + 9, os.y + 1, os.z + 3.5));
			context.waitTicks(5);
			sp.getServer().runOnServer(server -> {
				ServerPlayer p = server.getPlayerList().getPlayers().getFirst();
				p.getAbilities().flying = false;
				p.onUpdateAbilities();
				p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new ItemStack(Arredamento.CORONA));
				BlockPos trono = sala.offset(9, 0, 4);
				Seduta.siedi(server.overworld(), trono, p, ((TronoBlock) Arredamento.TRONO).altezzaSeduta(), Direction.NORTH);
				TronoBlock.fanfara(server.overworld(), trono);
			});
			context.waitTicks(10);
			context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
			context.waitTicks(4);
			context.takeScreenshot("arredamento_y_re_sul_trono");
			context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));
			boolean sulTrono = sp.getServer().computeOnServer(server -> server.getPlayerList().getPlayers().getFirst().getVehicle() instanceof Seduta);
			if (!sulTrono) {
				throw new AssertionError("Il re non e' seduto sul trono");
			}
			sp.getServer().runOnServer(server -> {
				ServerPlayer p = server.getPlayerList().getPlayers().getFirst();
				p.stopRiding();
				p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, ItemStack.EMPTY);
			});

			// di notte con tutte le luci accese dall'interruttore
			sp.getServer().runCommand("time set midnight");
			sp.getServer().runOnServer(server -> InterruttoreBlock.accendiStanza(server.overworld(), b.offset(7, 1, 3), true));
			context.waitTicks(20);
			shot(context, sp, o.add(7, 7, -7), o.add(7, 0, 3), "e_notte");
			shot(context, sp, o.add(7.5, 2.4, -2), o.add(7.5, 0.8, 5), "f_soggiorno_notte");
			sp.getServer().runCommand("time set noon");

			// gli oggetti nella barra
			sp.getServer().runOnServer(server -> {
				ServerPlayer p = server.getPlayerList().getPlayers().getFirst();
				List<Block> tutti = Arredamento.tutti();
				net.minecraft.world.level.ItemLike[] scelti = { tutti.get(0), tutti.get(4), Arredamento.LAMPADA_DA_TERRA, Arredamento.PADELLA, Arredamento.ARMADIO,
					Arredamento.FRIGORIFERO, Arredamento.FORNELLO, Arredamento.SPECCHIO, Arredamento.TELEVISORE };
				for (int i = 0; i < 9; i++) {
					p.getInventory().setItem(i, new ItemStack(scelti[i]));
				}
			});
			shot(context, sp, o.add(7, 9, -9), o.add(7, 0, 3), "g_oggetti");

			// i vestiti addosso: maglietta rossa, pantaloni blu e calzini a righe, davanti alle lavatrici
			sp.getServer().runOnServer(server -> {
				ServerPlayer p = server.getPlayerList().getPlayers().getFirst();
				p.getAbilities().flying = false;
				p.onUpdateAbilities();
				p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, new ItemStack(Arredamento.VESTITI.get("maglietta_rossa")));
				p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.LEGS, new ItemStack(Arredamento.VESTITI.get("pantaloni_blu")));
				p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.FEET, new ItemStack(Arredamento.VESTITI.get("calzini_a_righe")));
				int i = 0;
				for (net.minecraft.world.item.Item v : Arredamento.VESTITI.values()) {
					if (i < 9) {
						p.getInventory().setItem(i++, new ItemStack(v));
					}
				}
			});
			sp.getServer().runCommand(String.format(Locale.ROOT, "tp @p %.2f %.2f %.2f 180 10", o.x + 20.5, o.y, o.z + 3.0));
			context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
			context.waitTicks(20);
			sp.getConnection().waitForChunksRender();
			context.takeScreenshot("arredamento_r_vestiti");
			context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_BACK));
			context.waitTicks(10);
			context.takeScreenshot("arredamento_s_vestiti_dietro");
			context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));
			sp.getServer().runOnServer(server -> {
				ServerPlayer p = server.getPlayerList().getPlayers().getFirst();
				for (net.minecraft.world.entity.EquipmentSlot slot : new net.minecraft.world.entity.EquipmentSlot[] {
					net.minecraft.world.entity.EquipmentSlot.CHEST, net.minecraft.world.entity.EquipmentSlot.LEGS, net.minecraft.world.entity.EquipmentSlot.FEET }) {
					p.setItemSlot(slot, ItemStack.EMPTY);
				}
			});

			// seduto sulla sedia, visto da dietro
			sp.getServer().runOnServer(server -> {
				ServerPlayer p = server.getPlayerList().getPlayers().getFirst();
				p.getAbilities().flying = false;
				p.onUpdateAbilities();
				BlockPos sedia = b.offset(2, 0, 1);
				p.teleportTo(sedia.getX() + 0.5, sedia.getY() + 1, sedia.getZ() - 0.5);
				Seduta.siedi(server.overworld(), sedia, p, ((SediaBlock) Arredamento.SEDIE.get("quercia")).altezzaSeduta(), Direction.SOUTH);
			});
			context.waitTicks(10);
			context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_BACK));
			context.waitTicks(10);
			context.takeScreenshot("arredamento_h_seduto");
			context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));
			boolean seduto = sp.getServer().computeOnServer(server -> server.getPlayerList().getPlayers().getFirst().getVehicle() instanceof Seduta);
			if (!seduto) {
				throw new AssertionError("Il giocatore non e' seduto sulla sedia");
			}
		}
	}

	private static BlockState girato(Block b, Direction d) {
		return b.defaultBlockState().setValue(MobileBlock.FACING, d);
	}

	private static void doppio(ServerLevel level, BlockPos p, BlockState s) {
		level.setBlockAndUpdate(p, s);
		level.setBlockAndUpdate(p.above(), s.setValue(DoppioBlock.HALF, DoubleBlockHalf.UPPER));
	}

	/**
	 * Il salotto del re: pavimento 12x7 col muro dietro (a sud); in fondo un divano rosso lungo 3, uno blu da solo, uno
	 * verde da 2 e il trono su un tappeto rosso; davanti un divano marrone da 2 girato di spalle.
	 */
	private static void salotto(ServerLevel level, BlockPos b) {
		for (int x = -1; x <= 11; x++) {
			for (int z = -1; z <= 6; z++) {
				level.setBlockAndUpdate(b.offset(x, -1, z), Blocks.POLISHED_DEEPSLATE.defaultBlockState());
			}
			for (int y = 0; y < 5; y++) {
				level.setBlockAndUpdate(b.offset(x, y, 6), Blocks.QUARTZ_BRICKS.defaultBlockState());
			}
		}
		for (int z = 0; z <= 5; z++) {
			level.setBlockAndUpdate(b.offset(9, -1, z), Blocks.WOOL.pick(net.minecraft.world.item.DyeColor.RED).defaultBlockState());
		}
		Direction n = Direction.NORTH;
		for (int x = 0; x <= 2; x++) {
			divano(level, b.offset(x, 0, 4), "rosso", n);
		}
		divano(level, b.offset(4, 0, 4), "blu", n);
		divano(level, b.offset(6, 0, 4), "verde", n);
		divano(level, b.offset(7, 0, 4), "verde", n);
		divano(level, b.offset(1, 0, 1), "marrone", Direction.SOUTH);
		divano(level, b.offset(2, 0, 1), "marrone", Direction.SOUTH);
		divano(level, b.offset(5, 0, 1), "grigio", Direction.EAST);
		doppio(level, b.offset(9, 0, 4), Arredamento.TRONO.defaultBlockState().setValue(DoppioBlock.FACING, n));
		level.setBlockAndUpdate(b.offset(8, 0, 5), Blocks.GOLD_BLOCK.defaultBlockState());
		level.setBlockAndUpdate(b.offset(10, 0, 5), Blocks.GOLD_BLOCK.defaultBlockState());
	}

	/** Mette un divano e lo unisce ai vicini come quando lo piazza un giocatore. */
	private static void divano(ServerLevel level, BlockPos p, String colore, Direction d) {
		level.setBlockAndUpdate(p, girato(Arredamento.DIVANI.get(colore), d));
		level.setBlockAndUpdate(p, Block.updateFromNeighbourShapes(level.getBlockState(p), level, p));
	}

	/** Angolo dei regali: pavimento 10x7 col muro dietro (a sud), adesivi su muro e pavimento, albero e pacco di Natale. */
	private static void regali(ServerLevel level, BlockPos b) {
		for (int x = -1; x <= 10; x++) {
			for (int z = -1; z <= 6; z++) {
				level.setBlockAndUpdate(b.offset(x, -1, z), Blocks.SPRUCE_PLANKS.defaultBlockState());
			}
			for (int y = 0; y < 5; y++) {
				level.setBlockAndUpdate(b.offset(x, y, 6), Blocks.BIRCH_PLANKS.defaultBlockState());
			}
		}
		Direction n = Direction.NORTH;
		for (int c = 0; c < 4; c++) {
			level.setBlockAndUpdate(b.offset(1 + c, 0, 4), girato(Arredamento.PACCO_REGALO, n).setValue(it.finello76.minecraft.addon.arredamento.RegaloBlock.CARTA, c));
		}
		// i mattoncini a sinistra, impilati a scaletta
		int[][] posti = { { -1, 0, 1 }, { 0, 0, 1 }, { -1, 1, 1 }, { -1, 0, 2 } };
		int x = 0;
		for (Block m : Arredamento.MATTONCINI.values()) {
			int[] q = posti[x++];
			level.setBlockAndUpdate(b.offset(q[0], q[1], q[2]), girato(m, n));
		}
		level.setBlockAndUpdate(b.offset(1, 0, 3), girato(Arredamento.ORSACCHIOTTO, n));
		level.setBlockAndUpdate(b.offset(3, 0, 3), girato(Arredamento.BAMBOLA, n));
		level.setBlockAndUpdate(b.offset(2, 0, 3), girato(Arredamento.PAPPAGALLO, n));
		level.setBlockAndUpdate(b.offset(0, 0, 3), girato(Arredamento.MATITE, n));
		level.setBlockAndUpdate(b.offset(5, 0, 2), girato(Arredamento.MACCHININA, Direction.WEST));
		// adesivi sul muro (che guardano a nord) e uno sul pavimento
		int i = 0;
		for (Block a : Arredamento.ADESIVI.values()) {
			level.setBlockAndUpdate(b.offset(i % 3 + 1, 1 + i / 3, 5), a.defaultBlockState().setValue(it.finello76.minecraft.addon.arredamento.AdesivoBlock.FACING, n));
			i++;
		}
		level.setBlockAndUpdate(b.offset(4, 0, 3), Arredamento.ADESIVI.get("stella").defaultBlockState().setValue(it.finello76.minecraft.addon.arredamento.AdesivoBlock.FACING, Direction.UP));
		it.finello76.minecraft.addon.arredamento.TriploBlock.costruisci(level, b.offset(6, 0, 4),
			Arredamento.ALBERO_DI_NATALE.defaultBlockState().setValue(it.finello76.minecraft.addon.arredamento.TriploBlock.FACING, n));
		it.finello76.minecraft.addon.arredamento.TriploBlock.costruisci(level, b.offset(8, 0, 4),
			Arredamento.PACCO_DI_NATALE.defaultBlockState().setValue(it.finello76.minecraft.addon.arredamento.TriploBlock.FACING, n));
	}

	/** La casa: pavimento 17x8, muro dietro (a sud) e a sinistra, mobili con il davanti verso nord (verso la telecamera). */
	private static void casa(ServerLevel level, BlockPos b) {
		for (int x = -1; x <= 16; x++) {
			for (int z = -1; z <= 6; z++) {
				level.setBlockAndUpdate(b.offset(x, -1, z), (x + z) % 2 == 0 ? Blocks.OAK_PLANKS.defaultBlockState() : Blocks.BIRCH_PLANKS.defaultBlockState());
			}
			for (int y = 0; y < 4; y++) {
				level.setBlockAndUpdate(b.offset(x, y, 6), Blocks.QUARTZ_BLOCK.defaultBlockState());
			}
		}
		for (int z = -1; z <= 6; z++) {
			for (int y = 0; y < 4; y++) {
				level.setBlockAndUpdate(b.offset(-1, y, z), Blocks.QUARTZ_BLOCK.defaultBlockState());
			}
		}
		// pareti divisorie fra cucina, soggiorno e camera/bagno (mezze, per vederci dentro)
		for (int z = 3; z <= 5; z++) {
			for (int y = 0; y < 3; y++) {
				level.setBlockAndUpdate(b.offset(5, y, z), Blocks.BOOKSHELF.defaultBlockState());
				level.setBlockAndUpdate(b.offset(12, y, z), Blocks.BOOKSHELF.defaultBlockState());
			}
		}

		Direction n = Direction.NORTH;
		// ---- cucina: frigo aperto, lavandino con l'acqua, cassettiera, frigo chiuso; tavolo con 4 sedie e lampadario
		doppio(level, b.offset(0, 0, 5), Arredamento.FRIGORIFERO.defaultBlockState().setValue(DoppioBlock.FACING, n).setValue(Contenitore.OPEN, true));
		level.setBlockAndUpdate(b.offset(1, 0, 5), girato(Arredamento.LAVANDINO, n).setValue(LavandinoBlock.ACQUA, true));
		BlockState fs = girato(Arredamento.FORNELLO, n).setValue(FornelloBlock.ACCESO, true);
		for (int i = 0; i < 4; i++) {
			fs = fs.setValue(FornelloBlock.PADELLE[i], true);
		}
		level.setBlockAndUpdate(b.offset(2, 0, 5), fs);
		if (level.getBlockEntity(b.offset(2, 0, 5)) instanceof FornelloBlockEntity fornello) {
			for (net.minecraft.world.item.Item cibo : new net.minecraft.world.item.Item[] { net.minecraft.world.item.Items.BEEF, net.minecraft.world.item.Items.SALMON, net.minecraft.world.item.Items.POTATO }) {
				for (int i = 0; i < 4; i++) {
					if (fornello.getItems().get(i).isEmpty()) {
						fornello.metti(level, null, new ItemStack(cibo), i);
						break;
					}
				}
			}
		}
		level.setBlockAndUpdate(b.offset(3, 0, 5), girato(Arredamento.CASSETTIERA, n));
		doppio(level, b.offset(4, 0, 5), Arredamento.FRIGORIFERO.defaultBlockState().setValue(DoppioBlock.FACING, n));
		Block tavolo = Arredamento.TAVOLI.get("quercia");
		level.setBlockAndUpdate(b.offset(2, 0, 2), tavolo.defaultBlockState().setValue(TavoloBlock.EAST, true));
		level.setBlockAndUpdate(b.offset(3, 0, 2), tavolo.defaultBlockState().setValue(TavoloBlock.WEST, true));
		level.setBlockAndUpdate(b.offset(2, 0, 1), girato(Arredamento.SEDIE.get("quercia"), Direction.SOUTH));
		level.setBlockAndUpdate(b.offset(3, 0, 1), girato(Arredamento.SEDIE.get("abete"), Direction.SOUTH));
		level.setBlockAndUpdate(b.offset(2, 0, 3), girato(Arredamento.SEDIE.get("betulla"), n));
		level.setBlockAndUpdate(b.offset(3, 0, 3), girato(Arredamento.SEDIE.get("quercia_scura"), n));
		level.setBlockAndUpdate(b.offset(1, 0, 2), girato(Arredamento.SEDIE.get("quercia"), Direction.EAST));
		level.setBlockAndUpdate(b.offset(2, 3, 2), Arredamento.LAMPADARIO.defaultBlockState());
		level.setBlockAndUpdate(b.offset(2, 4, 2), Blocks.OAK_PLANKS.defaultBlockState());

		// ---- soggiorno: TV sulla cassettiera, abat-jour sul comodino, lampada da terra, sedie davanti alla TV, tavolini
		level.setBlockAndUpdate(b.offset(7, 0, 5), girato(Arredamento.CASSETTIERA, n));
		level.setBlockAndUpdate(b.offset(7, 1, 5), girato(Arredamento.TELEVISORE, n).setValue(TelevisoreBlock.CANALE, 1));
		level.setBlockAndUpdate(b.offset(8, 0, 5), girato(Arredamento.CASSETTIERA, n));
		level.setBlockAndUpdate(b.offset(8, 1, 5), girato(Arredamento.TELEVISORE, n).setValue(TelevisoreBlock.CANALE, 3));
		level.setBlockAndUpdate(b.offset(6, 0, 5), girato(Arredamento.COMODINO, n));
		level.setBlockAndUpdate(b.offset(6, 1, 5), girato(Arredamento.ABAT_JOUR, n));
		doppio(level, b.offset(10, 0, 5), Arredamento.LAMPADA_DA_TERRA.defaultBlockState());
		level.setBlockAndUpdate(b.offset(7, 0, 2), girato(Arredamento.SEDIE.get("betulla"), Direction.SOUTH));
		level.setBlockAndUpdate(b.offset(8, 0, 2), girato(Arredamento.SEDIE.get("betulla"), Direction.SOUTH));
		level.setBlockAndUpdate(b.offset(9, 0, 5), girato(Arredamento.TELEVISORE, n).setValue(TelevisoreBlock.CANALE, 2));
		level.setBlockAndUpdate(b.offset(11, 0, 5), girato(Arredamento.TELEVISORE, n).setValue(TelevisoreBlock.CANALE, 4));
		level.setBlockAndUpdate(b.offset(11, 1, 6 - 1).above(), girato(Arredamento.INTERRUTTORE, n));

		// ---- camera e bagno: armadio aperto, comodino col cassetto aperto, armadio chiuso, water, lavandino del bagno
		doppio(level, b.offset(13, 0, 5), Arredamento.ARMADIO.defaultBlockState().setValue(DoppioBlock.FACING, n).setValue(Contenitore.OPEN, true));
		level.setBlockAndUpdate(b.offset(14, 0, 5), girato(Arredamento.COMODINO, n).setValue(Contenitore.OPEN, true));
		level.setBlockAndUpdate(b.offset(15, 0, 5), girato(Arredamento.WATER, n));
		level.setBlockAndUpdate(b.offset(16, 0, 5), girato(Arredamento.LAVANDINO_BAGNO, n).setValue(LavandinoBlock.ACQUA, true));
		// specchio 2x2 sopra water e lavandino
		BlockPos[] specchi = { b.offset(15, 1, 5), b.offset(16, 1, 5), b.offset(15, 2, 5), b.offset(16, 2, 5) };
		for (BlockPos p : specchi) {
			level.setBlockAndUpdate(p, girato(Arredamento.SPECCHIO, n));
		}
		for (BlockPos p : specchi) {
			level.setBlockAndUpdate(p, Block.updateFromNeighbourShapes(level.getBlockState(p), level, p));
		}
		doppio(level, b.offset(14, 0, 2), Arredamento.ARMADIO.defaultBlockState().setValue(DoppioBlock.FACING, Direction.WEST));
		level.setBlockAndUpdate(b.offset(16, 0, 3), girato(Arredamento.CASSETTIERA, Direction.WEST).setValue(Contenitore.OPEN, true));
		level.setBlockAndUpdate(b.offset(13, 2, 2), Arredamento.LAMPADARIO.defaultBlockState().setValue(Lampada.ACCESA, false));
		level.setBlockAndUpdate(b.offset(13, 3, 2), Blocks.OAK_PLANKS.defaultBlockState());

		// ---- lavanderia, a destra della casa: 6 lavatrici in tutti gli stati
		for (int x = 17; x <= 24; x++) {
			for (int z = -1; z <= 6; z++) {
				level.setBlockAndUpdate(b.offset(x, -1, z), Blocks.SMOOTH_STONE.defaultBlockState());
			}
			for (int y = 0; y < 4; y++) {
				level.setBlockAndUpdate(b.offset(x, y, 6), Blocks.QUARTZ_BLOCK.defaultBlockState());
			}
		}
		BlockState lav = girato(Arredamento.LAVATRICE, n);
		BlockState[] stati = {
			lav,
			lav.setValue(LavatriceBlock.PANNI, true),
			lav.setValue(LavatriceBlock.ACCESA, true),
			lav.setValue(LavatriceBlock.ACCESA, true).setValue(LavatriceBlock.PANNI, true),
			lav.setValue(LavatriceBlock.OPEN, true).setValue(LavatriceBlock.PANNI, true),
			lav.setValue(LavatriceBlock.OPEN, true) };
		for (int i = 0; i < stati.length; i++) {
			level.setBlockAndUpdate(b.offset(18 + i, 0, 5), stati[i]);
		}
	}

	private static void guarda(ClientGameTestContext context, TestSingleplayerContext sp, Vec3 eye, Vec3 target) {
		double dx = target.x - eye.x;
		double dy = target.y - eye.y;
		double dz = target.z - eye.z;
		float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
		float pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
		sp.getServer().runOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			player.getAbilities().flying = true;
			player.onUpdateAbilities();
		});
		sp.getServer().runCommand(String.format(Locale.ROOT, "tp @p %.2f %.2f %.2f %.1f %.1f", eye.x, eye.y - 1.62, eye.z, yaw, pitch));
		context.waitTicks(10);
		sp.getConnection().waitForChunksRender();
	}

	private static void shot(ClientGameTestContext context, TestSingleplayerContext sp, Vec3 eye, Vec3 target, String name) {
		guarda(context, sp, eye, target);
		context.takeScreenshot("arredamento_" + name);
	}
}
