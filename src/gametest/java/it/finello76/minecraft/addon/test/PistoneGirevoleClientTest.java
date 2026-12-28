package it.finello76.minecraft.addon.test;

import it.finello76.minecraft.addon.auto.ModAuto;
import it.finello76.minecraft.addon.auto.PezzoAutoBlock;
import it.finello76.minecraft.addon.girevole.ModGirevole;
import it.finello76.minecraft.addon.girevole.PistoneGirevoleBlock;
import it.finello76.minecraft.addon.girevole.PistoneGirevoleBlockEntity;
import it.finello76.minecraft.addon.girevole.PostoGirevole;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicReference;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Mulino a vento, ruota panoramica con 8 cabine e giostra: foto da fermi e in moto, un giro in cabina e i fotogrammi al secondo. */
public class PistoneGirevoleClientTest implements FabricClientGameTest {
	private static final int RAGGIO = 9;

	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext sp = context.worldBuilder().create()) {
			sp.getConnection().waitForChunksRender();
			for (String comando : new String[] {"gamemode creative @p", "time set noon", "weather clear", "gamerule advance_time false", "difficulty peaceful"}) {
				sp.getServer().runCommand(comando);
			}
			context.runOnClient(client -> client.gui.hud.toggle());
			BlockPos o = sp.getServer().computeOnServer(server -> server.getPlayerList().getPlayers().getFirst().blockPosition());
			BlockPos mulino = o.offset(-14, 9, 22);
			BlockPos ruota = o.offset(8, 15, 22);
			BlockPos giostra = o.offset(-2, 0, 14);
			sp.getServer().runOnServer(server -> {
				mulino(server.overworld(), mulino);
				ruota(server.overworld(), ruota);
				giostra(server.overworld(), giostra);
			});
			Vec3 tutto = Vec3.atCenterOf(o).add(-2, 9, 22);
			guarda(context, sp, tutto.add(0, 3, -34), tutto);
			context.waitTicks(40);
			foto(context, sp, "a_fermi");

			for (BlockPos base : new BlockPos[] {mulino, ruota, giostra}) {
				leva(sp, base);
			}
			context.waitTicks(5);
			for (int i = 1; i <= 4; i++) {
				context.waitTicks(21);
				foto(context, sp, "b_girano_" + i);
			}
			context.waitTicks(60);
			System.out.println("[girevole] fps con tutto che gira: " + context.computeOnClient(client -> client.getFps()));
			guarda(context, sp, Vec3.atCenterOf(ruota).add(-7, 2, -19), Vec3.atCenterOf(ruota));
			foto(context, sp, "c_ruota_vicino");
			guarda(context, sp, Vec3.atCenterOf(mulino).add(3, -3, -9), Vec3.atCenterOf(mulino));
			foto(context, sp, "d_mulino_vicino");
			guarda(context, sp, Vec3.atCenterOf(giostra).add(4, 5, -6), Vec3.atCenterOf(giostra));
			foto(context, sp, "e_giostra_vicino");

			// tutto spento: finiscono il giro e tornano blocchi uguali per server e gioco
			for (BlockPos base : new BlockPos[] {mulino, ruota, giostra}) {
				leva(sp, base);
			}
			aspettaFermo(context, ruota);
			aspettaFermo(context, mulino);
			aspettaFermo(context, giostra);
			context.waitTicks(20);
			guarda(context, sp, tutto.add(0, 3, -34), tutto);
			foto(context, sp, "f_di_nuovo_fermi");
			for (BlockPos p : BlockPos.betweenClosed(ruota.offset(-12, -15, 0), ruota.offset(12, 12, 8))) {
				BlockPos pos = p.immutable();
				BlockState server = sp.getServer().computeOnServer(s -> s.overworld().getBlockState(pos));
				BlockState client = context.computeOnClient(mc -> mc.level.getBlockState(pos));
				if (server != client) {
					throw new AssertionError("In " + pos.subtract(ruota) + " il server ha " + server + " ma il gioco vede " + client);
				}
			}

			// i pistoni da vicino: le 4 velocita' (sopra) e altri 4 versi (sotto), fermi e in moto
			BlockPos fila = o.offset(20, 1, -6);
			Direction[] versi = {Direction.EAST, Direction.WEST, Direction.DOWN, Direction.SOUTH};
			for (boolean acceso : new boolean[] {false, true}) {
				sp.getServer().runOnServer(server -> {
					for (int n = 1; n <= 4; n++) {
						BlockPos alto = fila.offset(n * 2, 3, 0);
						BlockPos basso = fila.offset(n * 2, 0, 0);
						metti(server.overworld(), alto, pistone(n % 2 == 0 ? Direction.UP : Direction.NORTH, n));
						metti(server.overworld(), basso, pistone(versi[n - 1], n));
						if (acceso) {
							metti(server.overworld(), alto.south(), Blocks.REDSTONE_BLOCK);
							metti(server.overworld(), basso.above(), Blocks.REDSTONE_BLOCK);
						}
					}
				});
				Vec3 centro = Vec3.atCenterOf(fila).add(5, 1.5, 0);
				guarda(context, sp, centro.add(1.5, 2.5, -6), centro);
				context.waitTicks(30);
				foto(context, sp, acceso ? "j_pistoni_accesi" : "i_pistoni_spenti");
			}

			// un giro in cabina: seduto sul sedile della cabina in basso
			BlockPos sedile = ruota.offset(0, -RAGGIO - 4, 4);
			sp.getServer().runOnServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				player.getAbilities().flying = false;
				player.onUpdateAbilities();
				player.teleportTo(sedile.getX() + 0.5, sedile.getY() + 0.5, sedile.getZ() + 0.5);
				server.overworld().getBlockState(sedile).useWithoutItem(server.overworld(), player, new BlockHitResult(Vec3.atCenterOf(sedile), Direction.UP, sedile, false));
			});
			context.waitTicks(10);
			leva(sp, ruota);
			context.waitTicks(20);
			AtomicReference<Double> peggio = new AtomicReference<>(0.0);
			for (int i = 1; i <= 160; i++) {
				context.waitTick();
				double errore = context.computeOnClient(client -> {
					if (!(client.player.getVehicle() instanceof PostoGirevole posto)) {
						throw new AssertionError("Il giocatore non e' in cabina: " + client.player.getVehicle());
					}
					PistoneGirevoleBlockEntity motore = (PistoneGirevoleBlockEntity) client.level.getBlockEntity(ruota);
					double meno = Double.MAX_VALUE;
					for (var sede : motore.struttura().sedi()) {
						Vec3 giusto = Vec3.atCenterOf(ruota).add(motore.struttura().posizione(sede.punto(), sede.gruppo(), motore.fronte(), motore.gradi(1.0F)));
						meno = Math.min(meno, giusto.distanceTo(posto.position()));
					}
					return meno;
				});
				peggio.set(Math.max(peggio.get(), errore));
				if (i == 80) {
					guardaDalPosto(context, 150.0F, 20.0F);
					foto(context, sp, "g_dalla_cabina");
					context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_BACK));
					foto(context, sp, "h_seduto_in_cabina");
					context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));
				}
			}
			System.out.println("[girevole] distanza massima tra posto e cabina disegnata: " + peggio.get());
			if (peggio.get() > 0.05) {
				throw new AssertionError("Il posto non sta a tempo con la cabina: " + peggio.get());
			}
			leva(sp, ruota);
			aspettaFermo(context, ruota);
			context.waitTicks(10);
			boolean seduto = sp.getServer().computeOnServer(server -> server.getPlayerList().getPlayers().getFirst().getVehicle() instanceof it.finello76.minecraft.addon.auto.PostoSedile);
			if (!seduto) {
				throw new AssertionError("Finito il giro il giocatore non e' piu' sul sedile");
			}
		}
	}

	// ---------------------------------------------------------------- costruzioni

	/** Torre con quattro pale; il pistone guarda a nord e la leva e' sul lato di sopra. */
	private static void mulino(ServerLevel level, BlockPos perno) {
		BlockPos.betweenClosed(perno.offset(-2, -9, 0), perno.offset(2, 2, 4)).forEach(p -> metti(level, p, Blocks.STONE_BRICKS));
		BlockPos.betweenClosed(perno.offset(-3, 3, 0), perno.offset(3, 3, 5)).forEach(p -> metti(level, p, Blocks.DARK_OAK_PLANKS));
		metti(level, perno, pistone(Direction.NORTH, 3));
		metti(level, perno.above(), Blocks.AIR);
		leva(level, perno);
		BlockPos davanti = perno.north();
		metti(level, davanti, Blocks.OAK_PLANKS);
		for (int i = 1; i <= 7; i++) {
			int[][] bracci = {{0, i, 1, i}, {i, 0, i, -1}, {0, -i, -1, -i}, {-i, 0, -i, 1}};
			for (int[] b : bracci) {
				metti(level, davanti.offset(b[0], b[1], 0), Blocks.OAK_PLANKS);
				if (i > 1) {
					metti(level, davanti.offset(b[2], b[3], 0), Blocks.WOOL.white());
				}
			}
		}
	}

	/** Due cerchi con le traverse, un sostegno per parte e 8 cabine appese alle catene. */
	private static void ruota(ServerLevel level, BlockPos perno) {
		for (int z : new int[] {0, 8}) {
			BlockPos.betweenClosed(perno.offset(0, -15, z), perno.offset(0, -1, z)).forEach(p -> metti(level, p, Blocks.SPRUCE_PLANKS));
		}
		metti(level, perno, pistone(Direction.SOUTH, 2));
		metti(level, perno.south(8), pistone(Direction.NORTH, 2));
		leva(level, perno);
		for (int z = 1; z <= 7; z++) {
			metti(level, perno.south(z), Blocks.IRON_BLOCK);
		}
		for (int z : new int[] {1, 7}) {
			for (int g = 0; g < 360; g += 2) {
				metti(level, punto(perno.south(z), RAGGIO, g), Blocks.CONCRETE.red());
			}
			for (int g = 0; g < 360; g += 45) {
				for (int r = 1; r < RAGGIO; r++) {
					metti(level, punto(perno.south(z), r, g), Blocks.CONCRETE.white());
				}
			}
		}
		Block[] colori = {Blocks.WOOL.yellow(), Blocks.WOOL.lime(), Blocks.WOOL.lightBlue(), Blocks.WOOL.magenta(), Blocks.WOOL.orange(), Blocks.WOOL.cyan(), Blocks.WOOL.pink(), Blocks.WOOL.purple()};
		for (int i = 0; i < 8; i++) {
			BlockPos traversa = punto(perno, RAGGIO, i * 45);
			for (int z = 1; z <= 7; z++) {
				metti(level, traversa.south(z), Blocks.IRON_BLOCK);
			}
			BlockPos gancio = traversa.south(4);
			metti(level, gancio.below(), Blocks.IRON_CHAIN);
			int colore = i;
			BlockPos.betweenClosed(gancio.offset(-1, -2, -1), gancio.offset(1, -2, 1)).forEach(p -> metti(level, p, colori[colore]));
			BlockPos.betweenClosed(gancio.offset(-1, -5, -1), gancio.offset(1, -5, 1)).forEach(p -> metti(level, p, colori[colore]));
			for (int x : new int[] {-1, 1}) {
				for (int z : new int[] {-1, 1}) {
					metti(level, gancio.offset(x, -3, z), Blocks.OAK_FENCE);
					metti(level, gancio.offset(x, -4, z), Blocks.OAK_FENCE);
				}
			}
			metti(level, gancio.below(4), ModAuto.SEDILI.getFirst().defaultBlockState().setValue(PezzoAutoBlock.FACING, Direction.NORTH));
		}
	}

	/** Un disco che gira per terra, coi sedili intorno. */
	private static void giostra(ServerLevel level, BlockPos perno) {
		metti(level, perno, pistone(Direction.UP, 1));
		metti(level, perno.north(), Blocks.LEVER.defaultBlockState().setValue(LeverBlock.FACE, AttachFace.WALL).setValue(LeverBlock.FACING, Direction.NORTH));
		BlockPos.betweenClosed(perno.offset(-3, 1, -3), perno.offset(3, 1, 3)).forEach(p -> {
			if (p.distSqr(perno.above()) <= 11) {
				metti(level, p, (p.getX() + p.getZ() & 1) == 0 ? Blocks.WOOL.red() : Blocks.WOOL.white());
			}
		});
		metti(level, perno.above(2), Blocks.OAK_FENCE);
		metti(level, perno.above(3), Blocks.LANTERN);
		for (Direction lato : Direction.Plane.HORIZONTAL) {
			metti(level, perno.above(2).relative(lato, 2), ModAuto.SEDILI.getLast().defaultBlockState().setValue(PezzoAutoBlock.FACING, lato));
		}
	}

	private static BlockPos punto(BlockPos centro, double raggio, int gradi) {
		double a = Math.toRadians(gradi);
		return centro.offset((int) Math.round(Math.cos(a) * raggio), (int) Math.round(Math.sin(a) * raggio), 0);
	}

	private static BlockState pistone(Direction fronte, int velocita) {
		return ModGirevole.PISTONE_GIREVOLE.defaultBlockState().setValue(PistoneGirevoleBlock.FACING, fronte).setValue(PistoneGirevoleBlock.VELOCITA, velocita);
	}

	private static void metti(ServerLevel level, BlockPos pos, Block block) {
		metti(level, pos, Block.updateFromNeighbourShapes(block.defaultBlockState(), level, pos));
	}

	private static void metti(ServerLevel level, BlockPos pos, BlockState state) {
		level.setBlockAndUpdate(pos, state);
	}

	private static void leva(ServerLevel level, BlockPos perno) {
		metti(level, perno.above(), Blocks.LEVER.defaultBlockState().setValue(LeverBlock.FACE, AttachFace.FLOOR));
	}

	private static void leva(TestSingleplayerContext sp, BlockPos perno) {
		sp.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			BlockPos pos = level.getBlockState(perno.above()).is(Blocks.LEVER) ? perno.above() : perno.north();
			((LeverBlock) Blocks.LEVER).pull(level.getBlockState(pos), level, pos, null);
		});
	}

	// ---------------------------------------------------------------- foto

	private static void aspettaFermo(ClientGameTestContext context, BlockPos perno) {
		context.waitFor(client -> client.level.getBlockEntity(perno) instanceof PistoneGirevoleBlockEntity motore && !motore.gira(), 700);
	}

	private static void foto(ClientGameTestContext context, TestSingleplayerContext sp, String nome) {
		context.waitTicks(1);
		context.takeScreenshot("girevole_" + nome);
	}

	private static void guardaDalPosto(ClientGameTestContext context, float yaw, float pitch) {
		context.runOnClient(client -> {
			client.player.setYRot(yaw);
			client.player.setXRot(pitch);
		});
		context.waitTicks(2);
	}

	private static void guarda(ClientGameTestContext context, TestSingleplayerContext sp, Vec3 occhio, Vec3 dove) {
		Vec3 d = dove.subtract(occhio);
		float yaw = (float) Math.toDegrees(Math.atan2(-d.x, d.z));
		float pitch = (float) -Math.toDegrees(Math.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)));
		sp.getServer().runOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			player.getAbilities().flying = true;
			player.onUpdateAbilities();
		});
		sp.getServer().runCommand(String.format(Locale.ROOT, "tp @p %.3f %.3f %.3f %.2f %.2f", occhio.x, occhio.y - 1.62, occhio.z, yaw, pitch));
		context.waitTicks(10);
	}
}
