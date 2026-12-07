package it.finello76.minecraft.addon.test;

import it.finello76.minecraft.addon.ModBlocks;
import it.finello76.minecraft.addon.piston.Elevator;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.phys.Vec3;

/**
 * Foto di un ascensore "vero": cabina completa (piattaforma di super colla, colonne agli angoli, pareti di vetro,
 * pulsanti Su e Giu' dentro, tetto) in un vano panoramico di vetro con due piani e un balcone.
 * Le foto vanno in anteprime/ascensore_*.png.
 */
public class AscensoreClientTest implements FabricClientGameTest {
	/** Il secondo piano e' 7 blocchi sopra il piano terra. */
	private static final int PIANO2 = 7;

	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext sp = context.worldBuilder().create()) {
			sp.getConnection().waitForChunksRender();
			sp.getServer().runCommand("gamemode creative @p");
			sp.getServer().runCommand("time set 6000");
			sp.getServer().runCommand("weather clear");
			sp.getServer().runCommand("gamerule advance_time false");
			BlockPos feet = sp.getServer().computeOnServer(server -> server.getPlayerList().getPlayers().getFirst().blockPosition());
			// la cabina sta al livello del terreno: chi ci sale ha i piedi all'altezza del prato
			BlockPos cabina = feet.offset(0, -1, 12);
			sp.getServer().runOnServer(server -> costruisci(server.overworld(), cabina));
			context.waitTicks(10);
			context.runOnClient(client -> {
				if (!client.gui.hud.isHidden()) {
					client.gui.hud.toggle();
				}
			});

			Vec3 c = Vec3.atBottomCenterOf(cabina);
			camera(context, sp, c.add(9.5, 4.0, 4.5), c.add(0, 3.0, 0.5));
			foto(context, "ascensore_d_cabina_completa");
			camera(context, sp, c.add(0.8, 2.6, 5.2), c.add(0, 2.2, 0));
			foto(context, "ascensore_e_porta_aperta");
			camera(context, sp, c.add(0, 1.0 + 1.62, -0.2), c.add(-1.2, 1.1, 0.6));
			foto(context, "ascensore_f_dentro_pulsante_su");

			// chiamata dal secondo piano: la foto si scatta mentre la cabina sta salendo
			camera(context, sp, c.add(11, 6.5, 4), c.add(0, 5.5, 0.5));
			sp.getServer().runOnServer(server -> Elevator.call(server.overworld(), pianoPos(cabina, PIANO2)));
			context.waitTicks(11);
			foto(context, "ascensore_g_in_salita");
			context.waitTicks(40);
			int arrivata = sp.getServer().computeOnServer(server -> {
				for (int y = 0; y <= PIANO2 + 1; y++) {
					if (server.overworld().getBlockState(cabina.above(y)).is(ModBlocks.CABINA_ASCENSORE)) {
						return y;
					}
				}
				return -1;
			});
			if (arrivata != PIANO2) {
				throw new AssertionError("La cabina doveva arrivare al secondo piano (+" + PIANO2 + "), invece e' a +" + arrivata);
			}
			camera(context, sp, c.add(0.6, PIANO2 + 2.6, 5.0), c.add(0, PIANO2 + 2.2, 0));
			foto(context, "ascensore_h_secondo_piano");
			camera(context, sp, c.add(4, PIANO2 + 15, 7), c.add(0, PIANO2 + 3, 0));
			foto(context, "ascensore_i_dall_alto");

			// si sale in cabina e si preme Giu': la foto e' dal punto di vista di chi viaggia
			sp.getServer().runOnServer(server -> {
				ServerPlayer p = server.getPlayerList().getPlayers().getFirst();
				p.getAbilities().flying = false;
				p.onUpdateAbilities();
			});
			sp.getServer().runCommand(String.format(Locale.ROOT, "tp @p %.2f %d %.2f 0 8", c.x, cabina.getY() + PIANO2 + 1, c.z));
			context.waitTicks(15);
			sp.getConnection().waitForChunksRender();
			sp.getServer().runOnServer(server -> Elevator.pressDirectionButton(server.overworld(),
				cabina.offset(1, PIANO2 + 1, 0), Direction.DOWN));
			context.waitTicks(9);
			foto(context, "ascensore_j_in_discesa_da_dentro");
			context.waitTicks(40);
			boolean tornata = sp.getServer().computeOnServer(server -> server.overworld().getBlockState(cabina).is(ModBlocks.CABINA_ASCENSORE));
			if (!tornata) {
				throw new AssertionError("Con il pulsante Giu' la cabina doveva tornare al piano terra");
			}
			context.runOnClient(client -> client.gui.hud.toggle());
		}
	}

	/** Il blocco Piano di un piano: nella parete sud del vano, a destra della porta, all'altezza delle gambe. */
	private static BlockPos pianoPos(BlockPos cabina, int dy) {
		return cabina.offset(1, dy + 1, 2);
	}

	private static void costruisci(ServerLevel level, BlockPos c) {
		// --- vano panoramico 5x5: pilastri di mattoni agli angoli, pareti di vetro, porte a sud ai due piani
		for (int dx = -2; dx <= 2; dx++) {
			for (int dz = -2; dz <= 2; dz++) {
				if (Math.abs(dx) < 2 && Math.abs(dz) < 2) {
					continue;
				}
				boolean angolo = Math.abs(dx) == 2 && Math.abs(dz) == 2;
				for (int y = 0; y <= 13; y++) {
					BlockPos pos = c.offset(dx, y, dz);
					boolean porta = dx == 0 && dz == 2 && (y == 1 || y == 2 || y == PIANO2 + 1 || y == PIANO2 + 2);
					BlockState stato;
					if (porta) {
						stato = Blocks.AIR.defaultBlockState();
					} else if (angolo || y == 0 || y == 13 || y == PIANO2) {
						stato = Blocks.STONE_BRICKS.defaultBlockState();
					} else {
						stato = Blocks.GLASS.defaultBlockState();
					}
					level.setBlockAndUpdate(pos, stato);
				}
			}
		}
		level.setBlockAndUpdate(pianoPos(c, 0), ModBlocks.PIANO_ASCENSORE.defaultBlockState());
		level.setBlockAndUpdate(pianoPos(c, PIANO2), ModBlocks.PIANO_ASCENSORE.defaultBlockState());

		// --- vialetto davanti al piano terra
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = 3; dz <= 7; dz++) {
				level.setBlockAndUpdate(c.offset(dx, 0, dz), Blocks.POLISHED_ANDESITE.defaultBlockState());
			}
		}
		// --- balcone del secondo piano, retto da due tronchi, con la ringhiera
		for (int dx = -2; dx <= 2; dx++) {
			for (int dz = 3; dz <= 5; dz++) {
				level.setBlockAndUpdate(c.offset(dx, PIANO2, dz), Blocks.SPRUCE_PLANKS.defaultBlockState());
				boolean bordo = dz == 5 || Math.abs(dx) == 2;
				if (bordo) {
					level.setBlockAndUpdate(c.offset(dx, PIANO2 + 1, dz), Blocks.SPRUCE_FENCE.defaultBlockState());
				}
			}
		}
		for (int y = 1; y < PIANO2; y++) {
			level.setBlockAndUpdate(c.offset(-2, y, 5), Blocks.SPRUCE_LOG.defaultBlockState());
			level.setBlockAndUpdate(c.offset(2, y, 5), Blocks.SPRUCE_LOG.defaultBlockState());
		}

		// --- cabina: piattaforma 3x3 di super colla con la cabina al centro
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				level.setBlockAndUpdate(c.offset(dx, 0, dz), dx == 0 && dz == 0
					? ModBlocks.CABINA_ASCENSORE.defaultBlockState()
					: ModBlocks.SUPER_COLLA.defaultBlockState());
			}
		}
		// colonne di quarzo agli angoli (3 blocchi: chi sta in cabina ha 2 blocchi liberi sopra la testa)
		for (int y = 1; y <= 3; y++) {
			for (int[] a : new int[][] {{-1, -1}, {1, -1}, {-1, 1}, {1, 1}}) {
				level.setBlockAndUpdate(c.offset(a[0], y, a[1]), Blocks.QUARTZ_PILLAR.defaultBlockState());
			}
		}
		// pulsanti dentro la cabina, appoggiati sulla piattaforma ai due lati. Sopra di loro non ci va niente:
		// in viaggio i pulsanti vengono sollevati a parte, e un blocco sopra fermerebbe la cabina. Restano due finestre.
		level.setBlockAndUpdate(c.offset(-1, 1, 0), pulsante(ModBlocks.PULSANTE_SU));
		level.setBlockAndUpdate(c.offset(1, 1, 0), pulsante(ModBlocks.PULSANTE_GIU));
		// parete di fondo tutta di vetro; davanti (sud) la porta resta aperta
		for (int y = 1; y <= 3; y++) {
			level.setBlockAndUpdate(c.offset(0, y, -1), Blocks.GLASS_PANE.defaultBlockState());
		}
		// tetto di super colla: si regge sulle colonne e viaggia con la cabina
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				level.setBlockAndUpdate(c.offset(dx, 4, dz), ModBlocks.SUPER_COLLA.defaultBlockState());
			}
		}
		// vetri e ringhiera si collegano ai vicini
		for (int dx = -2; dx <= 2; dx++) {
			for (int dz = -1; dz <= 5; dz++) {
				for (int y = 1; y <= PIANO2 + 1; y++) {
					BlockPos pos = c.offset(dx, y, dz);
					BlockState s = level.getBlockState(pos);
					if (s.is(Blocks.GLASS_PANE) || s.is(Blocks.SPRUCE_FENCE)) {
						level.setBlock(pos, Block.updateFromNeighbourShapes(s, level, pos), 3);
					}
				}
			}
		}
	}

	private static BlockState pulsante(Block block) {
		return block.defaultBlockState().setValue(ButtonBlock.FACE, AttachFace.FLOOR).setValue(ButtonBlock.FACING, Direction.SOUTH);
	}

	private static void camera(ClientGameTestContext context, TestSingleplayerContext sp, Vec3 eye, Vec3 target) {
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
	}

	private static void foto(ClientGameTestContext context, String name) {
		Path foto = context.takeScreenshot(name);
		try {
			Path anteprime = Path.of("").toAbsolutePath().resolve("../../../anteprime").normalize();
			if (Files.isDirectory(anteprime)) {
				Files.copy(foto, anteprime.resolve(name + ".png"), StandardCopyOption.REPLACE_EXISTING);
			}
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}
}
