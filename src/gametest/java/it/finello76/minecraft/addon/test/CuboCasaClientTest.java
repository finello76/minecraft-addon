package it.finello76.minecraft.addon.test;

import it.finello76.minecraft.addon.casa.Cantiere;
import it.finello76.minecraft.addon.casa.TipoCasa;
import it.finello76.minecraft.addon.casa.TipoCastello;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Test "visivo" del Cubo Casa: costruisce una via con tutti i tipi di casa (porte verso la strada) e scatta le foto
 * (in build/run/clientGameTest/screenshots, prefisso cubocasa_): la via, ogni casa da vicino, qualche interno e la via di notte.
 */
public class CuboCasaClientTest implements FabricClientGameTest {
	private static final int PASSO = 13;

	@Override
	public void runTest(ClientGameTestContext context) {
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
			// il gradino della porta della prima casa; le altre seguono verso est
			BlockPos via = feet.offset(-(TipoCasa.values().length * PASSO) / 2, -1, 10);
			sp.getServer().runOnServer(server -> this.costruisciVia(server.overworld(), via));
			context.waitTicks(10);
			context.runOnClient(client -> {
				if (!client.gui.hud.isHidden()) {
					client.gui.hud.toggle();
				}
			});

			Vec3 inizio = Vec3.atBottomCenterOf(via.above());
			double lunghezza = (TipoCasa.values().length - 1) * PASSO;
			// 1) la via intera, dall'alto, e le due meta' piu' da vicino
			shot(context, sp, inizio.add(lunghezza / 2, 26, -30), inizio.add(lunghezza / 2, 3, 6), "cubocasa_a_via");
			shot(context, sp, inizio.add(PASSO, 9, -16), inizio.add(PASSO, 3, 5), "cubocasa_b_via_sinistra");
			shot(context, sp, inizio.add(lunghezza - PASSO, 9, -16), inizio.add(lunghezza - PASSO, 3, 5), "cubocasa_c_via_destra");

			// 2) ogni casa di tre quarti
			for (TipoCasa tipo : TipoCasa.values()) {
				int[] m = tipo.misure();
				Vec3 porta = inizio.add(tipo.ordinal() * PASSO, 0, 0);
				Vec3 centro = porta.add(m[0] / 2.0 - m[2] - 0.5, 3, 1 + m[1] / 2.0);
				shot(context, sp, centro.add(-9, 5, -13), centro, "cubocasa_d_" + tipo.id);
			}

			// 3) gli interni: dalla porta verso il fondo, e il primo piano delle case alte
			for (TipoCasa tipo : TipoCasa.values()) {
				int[] m = tipo.misure();
				Vec3 porta = inizio.add(tipo.ordinal() * PASSO, 0, 0);
				// l'angolo (0, 0, 0) della casa: da qui le coordinate sono quelle del progetto (y = 0 il pavimento)
				Vec3 origine = porta.add(-m[2] - 0.5, -1, 0.5);
				shot(context, sp, origine.add(m[2] + 0.5, 2.6, 1.5), origine.add(m[0] / 2.0, 1.3, m[1] - 1.5), "cubocasa_e_dentro_" + tipo.id);
				if (tipo != TipoCasa.BAITA && tipo != TipoCasa.CASALE) {
					shot(context, sp, origine.add(m[0] - 1.5, 6.6, 1.5), origine.add(1.5, 5.3, m[1] - 1.5), "cubocasa_f_sopra_" + tipo.id);
				}
			}

			// 4) la via di notte, con le finestre accese
			sp.getServer().runCommand("time set midnight");
			shot(context, sp, inizio.add(lunghezza / 2, 12, -22), inizio.add(lunghezza / 2, 3, 5), "cubocasa_g_notte");

			// 5) i castelli del Cubo Castello, in fila piu' in la', con l'ingresso verso nord
			sp.getServer().runCommand("time set noon");
			BlockPos castelli = via.offset(0, 0, 70);
			sp.getServer().runOnServer(server -> this.costruisciCastelli(server.overworld(), castelli));
			context.waitTicks(10);
			for (TipoCastello tipo : TipoCastello.values()) {
				int[] m = tipo.misure();
				Vec3 gradino = Vec3.atBottomCenterOf(castelli.offset(tipo.ordinal() * PASSO_CASTELLI, 1, 0));
				Vec3 centro = gradino.add(m[0] / 2.0 - m[2] - 0.5, 3, 1 + m[1] / 2.0);
				shot(context, sp, centro.add(-24, 26, -30), centro, "cubocastello_a_" + tipo.id);
				shot(context, sp, gradino.add(-7, 5, -16), centro.add(0, 4, -4), "cubocastello_b_" + tipo.id);
				shot(context, sp, gradino.add(0, 14, 4), centro.add(0, -2, 3), "cubocastello_c_" + tipo.id);
			}
			// le scale: la chiocciola dentro il mastio di Sirmione (vista dal basso) e la scala a gradini di Bodiam
			Vec3 sirmione = Vec3.atBottomCenterOf(castelli.offset(TipoCastello.SIRMIONE.ordinal() * PASSO_CASTELLI, 1, 0));
			int portaS = TipoCastello.SIRMIONE.misure()[2];
			shot(context, sp, sirmione.add(21 - portaS, 1.2, 18 + 1), sirmione.add(22.6 - portaS, 12, 19.6 + 1), "cubocastello_d_sirmione_chiocciola");
			Vec3 bodiam = Vec3.atBottomCenterOf(castelli.offset(TipoCastello.BODIAM.ordinal() * PASSO_CASTELLI, 1, 0));
			int portaB = TipoCastello.BODIAM.misure()[2];
			shot(context, sp, bodiam.add(9 - portaB, 2.2, 16 + 1), bodiam.add(7 - portaB, 2.5, 10 + 1), "cubocastello_d_bodiam_scala");
		}
	}

	private static final int PASSO_CASTELLI = 50;

	/** Un grande prato piatto e un castello di ogni tipo, tutti girati verso nord. */
	private void costruisciCastelli(ServerLevel level, BlockPos base) {
		int n = TipoCastello.values().length;
		for (int x = -30; x <= (n - 1) * PASSO_CASTELLI + 30; x++) {
			for (int z = -22; z <= 42; z++) {
				BlockPos p = base.offset(x, 0, z);
				for (int y = -3; y <= -1; y++) {
					level.setBlock(p.above(y), Blocks.DIRT.defaultBlockState(), Block.UPDATE_CLIENTS);
				}
				level.setBlock(p, Blocks.GRASS_BLOCK.defaultBlockState(), Block.UPDATE_CLIENTS);
				for (int y = 1; y <= 40; y++) {
					level.setBlock(p.above(y), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
				}
			}
		}
		ServerPlayer player = level.getServer().getPlayerList().getPlayers().getFirst();
		for (TipoCastello tipo : TipoCastello.values()) {
			Cantiere.costruisci(level, player, base.offset(tipo.ordinal() * PASSO_CASTELLI, 0, 0), Direction.SOUTH, tipo, true);
		}
	}

	/** Un prato piatto con una strada di terra battuta e, oltre la strada, una casa di ogni tipo con la porta verso nord. */
	private void costruisciVia(ServerLevel level, BlockPos via) {
		int lunghezza = TipoCasa.values().length * PASSO;
		BlockState erba = Blocks.GRASS_BLOCK.defaultBlockState();
		BlockState aria = Blocks.AIR.defaultBlockState();
		for (int x = -PASSO; x <= lunghezza + PASSO; x++) {
			for (int z = -36; z <= 14; z++) {
				BlockPos p = via.offset(x, 0, z);
				level.setBlock(p.below(), Blocks.DIRT.defaultBlockState(), Block.UPDATE_CLIENTS);
				level.setBlock(p, z >= -4 && z <= -2 ? Blocks.DIRT_PATH.defaultBlockState() : erba, Block.UPDATE_CLIENTS);
				for (int y = 1; y <= 30; y++) {
					level.setBlock(p.above(y), aria, Block.UPDATE_CLIENTS);
				}
			}
		}
		ServerPlayer player = level.getServer().getPlayerList().getPlayers().getFirst();
		for (TipoCasa tipo : TipoCasa.values()) {
			Cantiere.costruisci(level, player, via.offset(tipo.ordinal() * PASSO, 0, 0), Direction.SOUTH, tipo, true);
		}
	}

	/** Mette la telecamera in {@code eye} (in volo) puntata verso {@code target} e scatta. */
	private static void shot(ClientGameTestContext context, TestSingleplayerContext sp, Vec3 eye, Vec3 target, String name) {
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
		context.waitTicks(15);
		sp.getConnection().waitForChunksRender();
		Path foto = context.takeScreenshot(name);
		// copia subito in anteprime/ (la cartella degli screenshot si svuota ad ogni giro di test)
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
