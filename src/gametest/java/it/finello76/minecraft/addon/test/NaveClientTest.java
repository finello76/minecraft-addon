package it.finello76.minecraft.addon.test;

import it.finello76.minecraft.addon.SuperPistoni;
import it.finello76.minecraft.addon.nave.ModNave;
import it.finello76.minecraft.addon.nave.Nave;
import it.finello76.minecraft.addon.nave.PezzoNaveBlock;
import it.finello76.minecraft.addon.nave.Scimmia;
import it.finello76.minecraft.addon.nave.Varo;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Test "visivo" delle navi: scava un lago, ci costruisce un galeone e una barchetta, sale al timone del galeone,
 * naviga, spara con i cannoni e ormeggia. Le foto vanno in anteprime/nave_*.png.
 */
public class NaveClientTest implements FabricClientGameTest {
	private static final int FLAGS = Block.UPDATE_CLIENTS;

	@Override
	public void runTest(final ClientGameTestContext context) {
		context.runOnClient(client -> {
			client.options.languageCode = "it_it";
			client.getLanguageManager().setSelected("it_it");
		});
		CompletableFuture<Void> reload = context.computeOnClient(Minecraft::reloadResourcePacks);
		context.waitFor(client -> reload.isDone(), 1200);

		try (TestSingleplayerContext sp = context.worldBuilder().create()) {
			sp.getConnection().waitForChunksRender();
			sp.getServer().runCommand("gamemode creative @p");
			sp.getServer().runCommand("time set noon");
			sp.getServer().runCommand("weather clear");
			sp.getServer().runCommand("gamerule advance_time false");

			BlockPos feet = sp.getServer().computeOnServer(server -> server.getPlayerList().getPlayers().getFirst().blockPosition());
			// il pelo dell'acqua del lago e' all'altezza del prato; il galeone guarda a sud (+z)
			BlockPos o = feet.offset(0, -1, 26);
			sp.getServer().runOnServer(server -> {
				lago(server.overworld(), o);
				galeone(server.overworld(), o);
				barchetta(server.overworld(), o.offset(-14, 0, -6));
				barcaConStiva(server.overworld(), o.offset(14, 0, -6));
			});
			context.waitTicks(20);
			context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));
			context.runOnClient(client -> {
				if (!client.gui.hud.isHidden()) {
					client.gui.hud.toggle();
				}
			});

			Vec3 c = Vec3.atBottomCenterOf(o);
			shot(context, sp, c.add(-14, 7, 16), c.add(0, 5, 0), "nave_a_galeone");
			shot(context, sp, c.add(18, 5, 1), c.add(0, 5, 0), "nave_b_fianco");
			shot(context, sp, c.add(-4.5, 6.5, -12), c.add(0, 4, -2), "nave_c_poppa");
			shot(context, sp, c.add(2.5, 5.2, -2.5), c.add(0, 3.5, 4), "nave_d_ponte");
			shot(context, sp, c.add(-8, 3.5, -14), c.add(-14, 1.5, -6), "nave_e_barchetta");

			// le scimmiette: una seduta sul pennone dell'albero maestro, una che si arrampica sul trinchetto
			sp.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				Scimmia suPennone = ModNave.SCIMMIA.create(level, EntitySpawnReason.COMMAND);
				suPennone.snapTo(c.x + 2.0, c.y + 14.0, c.z, 180.0F, 0.0F);
				suPennone.tame(player);
				suPennone.setOrderedToSit(true);
				suPennone.setInSittingPose(true);
				level.addFreshEntity(suPennone);
				Scimmia arrampicatrice = ModNave.SCIMMIA.create(level, EntitySpawnReason.COMMAND);
				arrampicatrice.snapTo(c.x, c.y + 3.0, c.z + 3.6, 0.0F, 0.0F);
				arrampicatrice.tame(player);
				level.addFreshEntity(arrampicatrice);
			});
			for (int i = 0; i < 14; i++) {
				sp.getServer().runOnServer(server -> {
					for (Scimmia s : server.overworld().getEntities(ModNave.SCIMMIA, s -> !s.isOrderedToSit())) {
						s.getMoveControl().setWantedPosition(c.x, c.y + 13.0, c.z + 5.0, 1.0);
					}
				});
				context.waitTicks(3);
			}
			double altezza = sp.getServer().computeOnServer(server -> server.overworld().getEntities(ModNave.SCIMMIA, s -> !s.isOrderedToSit()).stream().mapToDouble(s -> s.getY()).max().orElse(0));
			SuperPistoni.LOGGER.info("[TEST NAVE] la scimmia si e' arrampicata fino a {} blocchi sopra il mare", altezza - c.y);
			if (altezza - c.y < 5.0) {
				throw new AssertionError("La scimmia doveva arrampicarsi sull'albero, invece e' a " + (altezza - c.y));
			}
			shot(context, sp, c.add(3.0, altezza - c.y + 1.0, 1.5), c.add(0, altezza - c.y + 0.3, 4.5), "nave_j_scimmia_si_arrampica");
			shot(context, sp, c.add(3.8, 15.4, -2.2), c.add(2, 14.3, 0), "nave_k_scimmia_sul_pennone");
			sp.getServer().runOnServer(server -> server.overworld().getEntities(ModNave.SCIMMIA, s -> s.isOrderedToSit()).forEach(s -> s.discard()));

			// al timone (il timone e' a z=-4, il capitano dietro, a nord)
			sp.getServer().runOnServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				player.getAbilities().flying = false;
				player.onUpdateAbilities();
				player.snapTo(c.x, c.y + 3, c.z - 5, 0.0F, 10.0F);
				Varo.salpa(server.overworld(), o.offset(0, 3, -4), player);
			});
			context.waitTicks(10);
			boolean aBordo = sp.getServer().computeOnServer(server -> server.getPlayerList().getPlayers().getFirst().getVehicle() instanceof Nave);
			if (!aBordo) {
				throw new AssertionError("Il giocatore doveva essere al timone della nave");
			}
			long scimmieABordo = sp.getServer().computeOnServer(server -> server.overworld().getEntities(ModNave.SCIMMIA, s -> s.getVehicle() instanceof Nave).stream().count());
			if (scimmieABordo != 1) {
				throw new AssertionError("La scimmietta doveva salire a bordo, scimmie a bordo: " + scimmieABordo);
			}
			context.runOnClient(client -> client.player.setXRot(15.0F));
			context.waitTicks(5);
			foto(context, "nave_f_al_timone");

			// si naviga: W per 45 tick, poi W + A (la nave non deve arrivare fino alla riva)
			context.getInput().holdKey(options -> options.keyUp);
			context.waitTicks(45);
			context.getInput().holdKey(options -> options.keyLeft);
			context.waitTicks(25);
			context.runOnClient(client -> {
				client.player.setYRot(client.player.getVehicle().getYRot() + 85.0F);
				client.player.setXRot(28.0F);
			});
			context.waitTicks(2);
			foto(context, "nave_g_naviga");
			context.getInput().releaseKey(options -> options.keyLeft);
			context.getInput().releaseKey(options -> options.keyUp);
			context.waitTicks(20);
			context.getInput().pressKey(options -> options.keyJump); // BUM
			context.waitTicks(3);
			foto(context, "nave_h_cannoni");
			context.waitTicks(30);
			Vec3 dove = sp.getServer().computeOnServer(server -> server.getPlayerList().getPlayers().getFirst().getVehicle().position());
			SuperPistoni.LOGGER.info("[TEST NAVE] la nave e' arrivata in {} (partita da {})", dove, c);
			if (dove.distanceTo(c) < 6.0) {
				throw new AssertionError("La nave doveva andare avanti, invece e' in " + dove);
			}
			if (Math.abs(dove.y - c.y) > 0.01) {
				throw new AssertionError("La nave doveva restare a galla, invece e' a y=" + dove.y);
			}

			// si scende: la nave ormeggia
			context.getInput().holdKeyFor(options -> options.keyShift, 5);
			context.waitTicks(10);
			context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));
			int navi = sp.getServer().computeOnServer(server -> server.overworld().getEntities(ModNave.NAVE, e -> true).size());
			if (navi != 0) {
				throw new AssertionError("Scendendo la nave doveva ormeggiarsi, navi in viaggio: " + navi);
			}
			shot(context, sp, dove.add(-18, 10, -16), dove.add(0, 5, 0), "nave_i_ormeggiata");
			// la scimmietta e' rimasta sul suo trespolo in cima all'albero
			Vec3 scimmia = sp.getServer().computeOnServer(server -> server.overworld().getEntities(ModNave.SCIMMIA, s -> true).getFirst().position());
			SuperPistoni.LOGGER.info("[TEST NAVE] dopo l'ormeggio la scimmietta e' a {} blocchi sopra il mare", scimmia.y - c.y);
			if (scimmia.y - c.y < 8.0) {
				throw new AssertionError("Dopo l'ormeggio la scimmietta doveva essere in cima all'albero, invece e' a " + (scimmia.y - c.y));
			}
			shot(context, sp, scimmia.add(2.2, 1.3, 2.4), scimmia.add(0, 0.4, 0), "nave_l_scimmia_a_bordo");

			// la barca con la stiva sotto il pelo dell'acqua: navigando l'acqua non si deve vedere dentro
			BlockPos b = o.offset(14, 0, -6);
			sp.getServer().runOnServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				player.getAbilities().flying = false;
				player.onUpdateAbilities();
				player.snapTo(b.getX() + 0.5, b.getY() + 1.0, b.getZ() - 2.5, 0.0F, 10.0F);
				Varo.salpa(server.overworld(), b.offset(0, 1, -2), player);
			});
			context.waitTicks(5);
			context.getInput().holdKey(options -> options.keyUp);
			context.waitTicks(30);
			context.runOnClient(client -> {
				client.player.setYRot(client.player.getVehicle().getYRot());
				client.player.setXRot(55.0F);
			});
			context.waitTicks(3);
			foto(context, "nave_m_stiva_asciutta");
			context.getInput().releaseKey(options -> options.keyUp);
			Vec3 barca = sp.getServer().computeOnServer(server -> server.getPlayerList().getPlayers().getFirst().getVehicle().position());
			context.getInput().holdKeyFor(options -> options.keyShift, 5);
			context.waitTicks(10);
			// ormeggiata: la stiva (le 3 caselle davanti al timone, un piano sotto) e' asciutta
			String stiva = sp.getServer().computeOnServer(server -> {
				for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(barca).offset(-3, -1, -6), BlockPos.containing(barca).offset(3, 2, 6))) {
					if (server.overworld().getBlockState(pos).is(ModNave.TIMONE)) {
						StringBuilder s = new StringBuilder();
						for (int k = 1; k <= 3; k++) {
							s.append(server.overworld().getBlockState(pos.below().south(k)).isAir() ? "aria " : "BAGNATO ");
						}
						return s.toString();
					}
				}
				return "timone non trovato";
			});
			SuperPistoni.LOGGER.info("[TEST NAVE] barca con la stiva ormeggiata in {}: stiva {}", barca, stiva);
			if (!stiva.equals("aria aria aria ")) {
				throw new AssertionError("Ormeggiata, la stiva doveva essere asciutta: " + stiva);
			}

			// la barchetta con due cornici a destra, un quadro a sinistra e una persona sul ponte: viaggiano con lei
			BlockPos bb = o.offset(-14, 0, -6);
			sp.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				net.minecraft.world.entity.decoration.ItemFrame spada = new net.minecraft.world.entity.decoration.ItemFrame(level, bb.offset(2, 1, 0), Direction.EAST);
				spada.setItem(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND_SWORD));
				level.addFreshEntity(spada);
				net.minecraft.world.entity.decoration.GlowItemFrame torta = new net.minecraft.world.entity.decoration.GlowItemFrame(level, bb.offset(2, 1, 1), Direction.EAST);
				torta.setItem(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.CAKE));
				level.addFreshEntity(torta);
				var kebab = level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.PAINTING_VARIANT)
					.getOrThrow(net.minecraft.world.entity.decoration.painting.PaintingVariants.KEBAB);
				level.addFreshEntity(new net.minecraft.world.entity.decoration.painting.Painting(level, bb.offset(-2, 1, 0), Direction.WEST, kebab));
				it.finello76.minecraft.addon.persona.Persona persona = it.finello76.minecraft.addon.persona.ModPersona.PERSONA.create(level, EntitySpawnReason.COMMAND);
				persona.snapTo(bb.getX() + 0.5, bb.getY() + 1.0, bb.getZ() + 0.5, 180.0F, 0.0F);
				persona.setNoAi(true);
				level.addFreshEntity(persona);
			});
			context.waitTicks(5);
			sp.getServer().runOnServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				player.getAbilities().flying = false;
				player.onUpdateAbilities();
				player.snapTo(bb.getX() + 0.5, bb.getY() + 1.0, bb.getZ() - 1.5, 0.0F, 10.0F);
				Varo.salpa(server.overworld(), bb.offset(0, 1, -1), player);
			});
			context.waitTicks(5);
			String aBordoBarchetta = sp.getServer().computeOnServer(server -> {
				net.minecraft.world.entity.Entity nave = server.getPlayerList().getPlayers().getFirst().getVehicle();
				if (!(nave instanceof Nave n)) {
					return "il capitano non e' al timone";
				}
				long persone = n.getPassengers().stream().filter(e -> e instanceof it.finello76.minecraft.addon.persona.Persona).count();
				return "appesi " + n.appesi().size() + ", persone " + persone;
			});
			if (!aBordoBarchetta.equals("appesi 3, persone 1")) {
				throw new AssertionError("Sulla barchetta dovevano esserci 3 cose appese e una persona: " + aBordoBarchetta);
			}
			context.getInput().holdKey(options -> options.keyUp);
			context.waitTicks(40);
			context.getInput().releaseKey(options -> options.keyUp);
			context.runOnClient(client -> {
				client.player.setYRot(client.player.getVehicle().getYRot() + 55.0F);
				client.player.setXRot(40.0F);
			});
			context.waitTicks(3);
			foto(context, "nave_n_cornici_in_viaggio");
			context.runOnClient(client -> {
				client.player.setYRot(client.player.getVehicle().getYRot() - 50.0F);
				client.player.setXRot(38.0F);
			});
			context.waitTicks(3);
			foto(context, "nave_o_quadro_e_persona");
			context.getInput().holdKeyFor(options -> options.keyShift, 5);
			context.waitTicks(10);
			// ormeggiata: le cornici e il quadro sono di nuovo appesi, la persona e' in piedi sul ponte
			String ormeggiata = sp.getServer().computeOnServer(server -> {
				ServerLevel level = server.overworld();
				Vec3 qui = server.getPlayerList().getPlayers().getFirst().position();
				net.minecraft.world.phys.AABB zona = new net.minecraft.world.phys.AABB(qui, qui).inflate(8.0);
				long cornici = level.getEntitiesOfClass(net.minecraft.world.entity.decoration.HangingEntity.class, zona, e -> e.isAlive() && e.survives()).size();
				var persone = level.getEntitiesOfClass(it.finello76.minecraft.addon.persona.Persona.class, zona);
				String persona = persone.isEmpty() ? "nessuna persona" : persone.getFirst().isPassenger() ? "ancora seduta" : "y=" + Math.round((persone.getFirst().getY() - bb.getY()) * 100) / 100.0;
				return "appesi " + cornici + ", " + persona;
			});
			SuperPistoni.LOGGER.info("[TEST NAVE] barchetta ormeggiata: {}", ormeggiata);
			if (!ormeggiata.equals("appesi 3, y=1.0")) {
				throw new AssertionError("Ormeggiata, la barchetta doveva avere 3 cose appese e la persona in piedi sul ponte: " + ormeggiata);
			}

			// confronto: la stessa inquadratura dal ponte con la barchetta ormeggiata (cornici vere) e in viaggio (cornici
			// disegnate dalla nave); poi la vista da fuori, con la barchetta in viaggio girata un po'
			BlockPos timoneOrmeggiato = sp.getServer().computeOnServer(server -> {
				BlockPos qui = server.getPlayerList().getPlayers().getFirst().blockPosition();
				for (BlockPos pos : BlockPos.betweenClosed(qui.offset(-3, -2, -3), qui.offset(3, 2, 3))) {
					if (server.overworld().getBlockState(pos).is(ModNave.TIMONE)) {
						return pos.immutable();
					}
				}
				throw new AssertionError("Non trovo il timone della barchetta ormeggiata");
			});
			Vec3 occhio = Vec3.atCenterOf(timoneOrmeggiato).add(0.0, 1.5, -1.0);
			Vec3 guardo = Vec3.atCenterOf(timoneOrmeggiato).add(2.0, 0.0, 1.5);
			shot(context, sp, occhio, guardo, "nave_r_cornici_vere");
			sp.getServer().runOnServer(server -> Varo.vara(server.overworld(), timoneOrmeggiato, null));
			context.waitTicks(3);
			shot(context, sp, occhio, guardo, "nave_s_cornici_in_nave");
			Vec3 viaggio = sp.getServer().computeOnServer(server -> {
				Nave n = server.overworld().getEntities(ModNave.NAVE, e -> !e.appesi().isEmpty()).getFirst();
				n.setYRot(n.getYRot() + 30.0F);
				return n.position();
			});
			context.waitTicks(5);
			shot(context, sp, viaggio.add(6.0, 3.0, 2.0), viaggio.add(0.0, 1.0, 0.0), "nave_p_cornici_da_fuori");
			shot(context, sp, viaggio.add(-6.0, 3.0, -1.0), viaggio.add(0.0, 1.0, 0.0), "nave_q_quadro_da_fuori");
		}
	}

	/** Un lago 80x70 profondo 3, con il pelo dell'acqua a o.y; sopra tutto sgombro. */
	private static void lago(final ServerLevel level, final BlockPos o) {
		BlockState acqua = Blocks.WATER.defaultBlockState();
		BlockState aria = Blocks.AIR.defaultBlockState();
		BlockState sabbia = Blocks.SAND.defaultBlockState();
		for (int x = -40; x <= 40; x++) {
			for (int z = -30; z <= 40; z++) {
				boolean riva = Math.abs(x) == 40 || z == -30 || z == 40;
				level.setBlock(o.offset(x, -3, z), sabbia, FLAGS);
				for (int y = -2; y <= 0; y++) {
					level.setBlock(o.offset(x, y, z), riva ? sabbia : acqua, FLAGS);
				}
				for (int y = 1; y <= 26; y++) {
					level.setBlock(o.offset(x, y, z), aria, FLAGS);
				}
			}
		}
	}

	/** Mezza larghezza dello scafo a quell'altezza e a quella distanza da poppa (z) a prua: piu' stretto a prua. */
	private static int mezzo(final int y, final int z) {
		int prua = y == 0 ? 6 : 7;
		if (z > prua + 2) {
			return -1;
		}
		int largo = y == 0 ? 2 : 3;
		return z <= prua ? largo : Math.max(0, largo - (z - prua));
	}

	/** Un galeone lungo 21 (z da -10 a 10) e largo 7, che guarda a sud. */
	static void galeone(final ServerLevel level, final BlockPos o) {
		Block legno = ModNave.SCAFO.get(0);
		Block rosso = ModNave.SCAFO.get(3);
		Block blu = ModNave.SCAFO.get(6);
		Block nero = ModNave.SCAFO.get(12);
		// scafo: chiglia nera, fascia rossa con gli oblo', ponte di legno con il bordo blu
		for (int y = 0; y <= 2; y++) {
			for (int z = -10; z <= 10; z++) {
				int m = mezzo(y, z);
				for (int x = -m; x <= m; x++) {
					boolean bordo = Math.abs(x) == m || z == -10;
					Block b = y == 0 ? nero : y == 1 ? (bordo ? (z % 3 == 0 && Math.abs(x) == m ? ModNave.OBLO : rosso) : legno) : (bordo ? blu : legno);
					metti(level, o.offset(x, y, z), b.defaultBlockState());
				}
			}
		}
		// parapetto sul bordo del ponte (e i cannoni sui fianchi)
		for (int z = -5; z <= 9; z++) {
			int m = mezzo(2, z);
			for (int x = -m; x <= m; x++) {
				if (Math.abs(x) == m) {
					boolean cannone = Math.abs(x) == 3 && (z == -2 || z == 2 || z == 5);
					metti(level, o.offset(x, 3, z), cannone
						? ModNave.CANNONE.defaultBlockState().setValue(PezzoNaveBlock.FACING, x > 0 ? Direction.EAST : Direction.WEST)
						: ModNave.PARAPETTO.defaultBlockState());
				}
			}
		}
		// cassero di poppa (z da -10 a -6), due piani, con il parapetto sopra e le lanterne
		for (int y = 3; y <= 4; y++) {
			for (int z = -10; z <= -6; z++) {
				for (int x = -3; x <= 3; x++) {
					metti(level, o.offset(x, y, z), (Math.abs(x) == 3 || z == -10 ? rosso : legno).defaultBlockState());
				}
			}
		}
		for (int z = -10; z <= -6; z++) {
			for (int x = -3; x <= 3; x++) {
				if (Math.abs(x) == 3 || z == -10 || z == -6) {
					metti(level, o.offset(x, 5, z), ModNave.PARAPETTO.defaultBlockState());
				}
			}
		}
		metti(level, o.offset(-3, 6, -10), Blocks.LANTERN.defaultBlockState());
		metti(level, o.offset(3, 6, -10), Blocks.LANTERN.defaultBlockState());
		// castello di prua e bompresso
		for (int z = 7; z <= 8; z++) {
			int m = mezzo(2, z);
			for (int x = -m; x <= m; x++) {
				metti(level, o.offset(x, 3, z), (Math.abs(x) == m ? blu : legno).defaultBlockState());
			}
		}
		for (int z = 9; z <= 12; z++) {
			metti(level, o.offset(0, 3, z), ModNave.ALBERO.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z));
		}
		// timone: il capitano sta a nord (z=-5)
		metti(level, o.offset(0, 3, -4), ModNave.TIMONE.defaultBlockState().setValue(PezzoNaveBlock.FACING, Direction.NORTH));

		// alberi: maestro (z=0), trinchetto (z=5), mezzana (z=-8, sul cassero)
		albero(level, o, 0, 3, 15, ModNave.BANDIERA_PIRATA);
		albero(level, o, 5, 3, 13, ModNave.BANDIERA_ITALIANA);
		albero(level, o, -8, 5, 13, null);
		// pennoni e vele (davanti agli alberi)
		vela(level, o, 0, 13, 9, 4, ModNave.VELE.get(0));
		vela(level, o, 0, 8, 4, 4, ModNave.VELE.get(2));
		vela(level, o, 5, 11, 7, 3, ModNave.VELE.get(0));
		vela(level, o, 5, 6, 4, 3, ModNave.VELE.get(0));
		vela(level, o, -8, 12, 8, 2, ModNave.VELE.get(1));
		// sartiame dietro all'albero maestro, a triangolo
		for (int k = 1; k <= 3; k++) {
			for (int y = 3; y <= 9 - k * 2 + 2; y++) {
				for (int s = -1; s <= 1; s += 2) {
					metti(level, o.offset(s * k, y, -1), ModNave.SARTIAME.defaultBlockState().setValue(PezzoNaveBlock.FACING, Direction.SOUTH));
				}
			}
		}
		// ancore ai fianchi della prua
		metti(level, o.offset(4, 1, 6), ModNave.ANCORA.defaultBlockState().setValue(PezzoNaveBlock.FACING, Direction.EAST));
		metti(level, o.offset(-4, 1, 6), ModNave.ANCORA.defaultBlockState().setValue(PezzoNaveBlock.FACING, Direction.WEST));
		// i parapetti si collegano tra loro
		for (BlockPos pos : BlockPos.betweenClosed(o.offset(-4, 0, -11), o.offset(4, 16, 13))) {
			BlockState stato = level.getBlockState(pos);
			BlockState unito = Block.updateFromNeighbourShapes(stato, level, pos);
			if (unito != stato) {
				level.setBlock(pos, unito, FLAGS);
			}
		}
	}

	private static void albero(final ServerLevel level, final BlockPos o, final int z, final int da, final int a, final Block bandiera) {
		for (int y = da; y <= a; y++) {
			metti(level, o.offset(0, y, z), ModNave.ALBERO.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y));
		}
		if (bandiera != null) {
			metti(level, o.offset(0, a + 1, z), bandiera.defaultBlockState().setValue(PezzoNaveBlock.FACING, Direction.SOUTH));
		}
	}

	/** Pennone all'altezza {@code alto} e sotto la vela fino a {@code basso}, larga 2*mezza+1, davanti all'albero. */
	private static void vela(final ServerLevel level, final BlockPos o, final int z, final int alto, final int basso, final int mezza, final Block vela) {
		for (int x = -mezza; x <= mezza; x++) {
			if (x != 0) {
				metti(level, o.offset(x, alto, z), ModNave.ALBERO.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
			}
			for (int y = basso; y < alto; y++) {
				metti(level, o.offset(x, y, z + 1), vela.defaultBlockState().setValue(PezzoNaveBlock.FACING, Direction.SOUTH));
			}
		}
	}

	/** Una barca 3x5 con il fondo sotto il pelo dell'acqua, i fianchi al pelo e la stiva aperta (3 caselle), che guarda a sud. */
	private static void barcaConStiva(final ServerLevel level, final BlockPos o) {
		for (int x = -1; x <= 1; x++) {
			for (int z = -2; z <= 2; z++) {
				metti(level, o.offset(x, -1, z), ModNave.SCAFO.get(3).defaultBlockState());
				if (x != 0 || Math.abs(z) == 2) {
					metti(level, o.offset(x, 0, z), ModNave.SCAFO.get(0).defaultBlockState());
				}
			}
		}
		metti(level, o.offset(0, 1, -2), ModNave.TIMONE.defaultBlockState().setValue(PezzoNaveBlock.FACING, Direction.NORTH));
	}

	/** Una barchetta 3x5 con il timone e una vela. */
	private static void barchetta(final ServerLevel level, final BlockPos o) {
		for (int z = -2; z <= 2; z++) {
			int m = z == 2 ? 0 : 1;
			for (int x = -m; x <= m; x++) {
				metti(level, o.offset(x, 0, z), ModNave.SCAFO.get(9).defaultBlockState());
				if (Math.abs(x) == m && z != -1) {
					metti(level, o.offset(x, 1, z), ModNave.SCAFO.get(10).defaultBlockState());
				}
			}
		}
		metti(level, o.offset(0, 1, -1), ModNave.TIMONE.defaultBlockState().setValue(PezzoNaveBlock.FACING, Direction.NORTH));
		for (int y = 1; y <= 4; y++) {
			metti(level, o.offset(0, y, 1), ModNave.ALBERO.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y));
		}
		for (int y = 2; y <= 4; y++) {
			metti(level, o.offset(0, y, 0), ModNave.VELE.get(3).defaultBlockState().setValue(PezzoNaveBlock.FACING, Direction.SOUTH));
		}
		metti(level, o.offset(0, 5, 1), ModNave.BANDIERA_PIRATA.defaultBlockState().setValue(PezzoNaveBlock.FACING, Direction.SOUTH));
	}

	private static void metti(final ServerLevel level, final BlockPos pos, final BlockState stato) {
		level.setBlock(pos, stato, FLAGS);
	}

	static void shot(final ClientGameTestContext context, final TestSingleplayerContext sp, final Vec3 eye, final Vec3 target, final String name) {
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
		context.waitTicks(12);
		sp.getConnection().waitForChunksRender();
		foto(context, name);
	}

	/** Scatta e copia subito la foto in anteprime/ (la cartella degli screenshot si svuota a ogni giro di test). */
	static void foto(final ClientGameTestContext context, final String name) {
		java.nio.file.Path foto = context.takeScreenshot(name);
		try {
			java.nio.file.Path anteprime = java.nio.file.Path.of("").toAbsolutePath().resolve("../../../anteprime").normalize();
			if (java.nio.file.Files.isDirectory(anteprime)) {
				java.nio.file.Files.copy(foto, anteprime.resolve(name + ".png"), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
			}
		} catch (java.io.IOException e) {
			throw new java.io.UncheckedIOException(e);
		}
	}
}
