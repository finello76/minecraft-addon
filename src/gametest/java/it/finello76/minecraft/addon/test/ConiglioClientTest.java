package it.finello76.minecraft.addon.test;

import it.finello76.minecraft.addon.coniglio.ConiglioMagichino;
import it.finello76.minecraft.addon.coniglio.FraseConiglio;
import it.finello76.minecraft.addon.coniglio.Magia;
import it.finello76.minecraft.addon.coniglio.ModConiglio;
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
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Test "visivo" del Coniglio Magichino: il coniglio, il cappello per terra, la magia e il cappello in testa.
 * Le foto finiscono in build/run/clientGameTest/screenshots e vengono copiate subito in anteprime/coniglio_*.png.
 */
public class ConiglioClientTest implements FabricClientGameTest {
	private ConiglioMagichino bianco;
	private ConiglioMagichino rosa;
	private ConiglioMagichino mago;
	private BlockPos cappello;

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

			BlockPos feet = sp.getServer().computeOnServer(server -> server.getPlayerList().getPlayers().getFirst().blockPosition());
			BlockPos o = feet.offset(0, 0, 8);
			sp.getServer().runOnServer(server -> this.showcase(server.overworld(), o));
			context.waitTicks(10);
			context.runOnClient(client -> {
				if (!client.gui.hud.isHidden()) {
					client.gui.hud.toggle();
				}
			});

			Vec3 center = Vec3.atBottomCenterOf(o);
			// 1) il gruppo: coniglio bianco che saluta, quello rosa seduto, il mago dietro al cappello
			camera(context, sp, center.add(1.0, 1.8, -4.8), center.add(1.0, 0.8, 0.5));
			say(sp, this.bianco, FraseConiglio.SALUTO);
			context.waitTicks(14);
			foto(context, "coniglio_a_gruppo");

			// 2) primo piano del muso mentre parla
			camera(context, sp, center.add(0.35, 1.0, -1.5), center.add(0, 0.78, 0));
			say(sp, this.bianco, FraseConiglio.CHIACCHIERA);
			context.waitTicks(14);
			foto(context, "coniglio_b_primo_piano");

			// 3) da dietro: codina e orecchie
			camera(context, sp, center.add(0.6, 1.5, 3.0), center.add(0, 0.7, 0));
			foto(context, "coniglio_c_dietro");

			// 3b) con le magliette: rossa a quello bianco, blu a quello rosa
			sp.getServer().runOnServer(server -> {
				this.bianco.setMaglietta(maglietta(0xD63030));
				this.rosa.setMaglietta(maglietta(0x345CD6));
			});
			camera(context, sp, center.add(-1.0, 1.5, -3.4), center.add(-1.0, 0.7, 0.5));
			foto(context, "coniglio_i_magliette");
			sp.getServer().runOnServer(server -> {
				this.bianco.setMaglietta(net.minecraft.world.item.ItemStack.EMPTY);
				this.rosa.setMaglietta(net.minecraft.world.item.ItemStack.EMPTY);
			});

			// 4) e 5) la magia: bacchetta, parole magiche... e l'animale che salta fuori dal cappello
			Vec3 hat = Vec3.atBottomCenterOf(this.cappello);
			camera(context, sp, hat.add(-1.2, 1.9, -3.6), hat.add(0, 0.7, 0.6));
			sp.getServer().runOnServer(server -> {
				this.mago.prossimaSorpresa(Magia.Sorpresa.ANIMALE);
				this.mago.vaiAlCappello(this.cappello);
			});
			context.waitTicks(24);
			foto(context, "coniglio_d_magia");
			context.waitTicks(28);
			foto(context, "coniglio_e_sorpresa");
			int animali = sp.getServer().computeOnServer(server -> server.overworld().getEntitiesOfClass(Animal.class, new AABB(this.cappello).inflate(6)).size());
			if (animali < 1) {
				throw new AssertionError("Dal cappello doveva uscire un animale");
			}

			// 6) il cappello per terra visto da vicino: dentro e' buio e pieno di stelline
			camera(context, sp, hat.add(0.0, 1.6, -1.3), hat.add(0, 0.3, 0));
			foto(context, "coniglio_f_cappello");

			// 7) il cappello in testa (non succede niente: e' solo elegante)
			sp.getServer().runCommand("item replace entity @p armor.head with superpistoni:cappello_magico");
			sp.getServer().runOnServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				player.getAbilities().flying = false;
				player.onUpdateAbilities();
			});
			sp.getServer().runCommand(String.format(Locale.ROOT, "tp @p %.2f %.2f %.2f 180 15", center.x - 1.5, center.y, center.z - 3.0));
			context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
			context.waitTicks(20);
			sp.getConnection().waitForChunksRender();
			foto(context, "coniglio_g_in_testa");
			context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));

			// 8) uovo e cappello nella barra
			sp.getServer().runCommand("item replace entity @p armor.head with air");
			sp.getServer().runCommand("item replace entity @p weapon.mainhand with superpistoni:uovo_coniglio_magichino");
			sp.getServer().runCommand("item replace entity @p hotbar.1 with superpistoni:cappello_magico");
			sp.getServer().runCommand("item replace entity @p hotbar.2 with superpistoni:uovo_rotellino");
			context.runOnClient(client -> client.gui.hud.toggle());
			camera(context, sp, center.add(-1.0, 1.7, -4.0), center.add(0.5, 0.6, 0));
			foto(context, "coniglio_h_inventario");
		}
	}

	private void showcase(ServerLevel level, BlockPos o) {
		ServerPlayer player = level.getServer().getPlayerList().getPlayers().getFirst();
		for (int x = -5; x <= 6; x++) {
			for (int z = -3; z <= 4; z++) {
				level.setBlockAndUpdate(o.offset(x, -1, z), Blocks.GRASS_BLOCK.defaultBlockState());
				for (int y = 0; y <= 4; y++) {
					level.setBlockAndUpdate(o.offset(x, y, z), Blocks.AIR.defaultBlockState());
				}
			}
		}
		level.setBlockAndUpdate(o.offset(-4, 0, 3), Blocks.POPPY.defaultBlockState());
		level.setBlockAndUpdate(o.offset(5, 0, 2), Blocks.DANDELION.defaultBlockState());

		this.cappello = o.offset(2, 0, 0);
		level.setBlockAndUpdate(this.cappello, ModConiglio.CAPPELLO_MAGICO.defaultBlockState());
		this.bianco = spawn(level, player, o, null, false, true);
		this.rosa = spawn(level, player, o.offset(-2, 0, 1), DyeColor.PINK, true, true);
		// il mago e' vivo (con l'IA) e sta dietro al cappello, girato verso la telecamera
		this.mago = spawn(level, player, this.cappello.offset(0, 0, 1), null, false, false);
		this.mago.snapTo(this.cappello.getX() + 0.5, this.cappello.getY(), this.cappello.getZ() + 1.9, 180.0F, 0.0F);
	}

	private static ConiglioMagichino spawn(ServerLevel level, ServerPlayer player, BlockPos pos, @Nullable DyeColor color, boolean seduto, boolean fermo) {
		ConiglioMagichino coniglio = ModConiglio.CONIGLIO.create(level, EntitySpawnReason.COMMAND);
		coniglio.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 180.0F, 0.0F);
		coniglio.setYHeadRot(180.0F);
		coniglio.setYBodyRot(180.0F);
		coniglio.tame(player);
		coniglio.setColore(color);
		coniglio.setNoAi(fermo);
		if (seduto) {
			coniglio.setOrderedToSit(true);
			coniglio.setInSittingPose(true);
		}
		level.addFreshEntity(coniglio);
		return coniglio;
	}

	/** Una "maglietta" di prova del colore dato (quelle vere sono nel mod Arredamento). */
	static net.minecraft.world.item.ItemStack maglietta(int rgb) {
		net.minecraft.world.item.ItemStack s = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.LEATHER_CHESTPLATE);
		s.set(net.minecraft.core.component.DataComponents.DYED_COLOR, new net.minecraft.world.item.component.DyedItemColor(rgb));
		return s;
	}

	private static void say(TestSingleplayerContext sp, ConiglioMagichino coniglio, FraseConiglio frase) {
		sp.getServer().runOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			if (frase == FraseConiglio.SALUTO) {
				coniglio.diciSalutando(frase, player.getName(), coniglio.getName());
			} else {
				coniglio.dici(frase, player.getName());
			}
		});
	}

	/** Mette la telecamera in {@code eye} (in volo) puntata verso {@code target}. */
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

	/** Scatta e copia subito in anteprime/ (la cartella degli screenshot si svuota a ogni giro di test). */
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
