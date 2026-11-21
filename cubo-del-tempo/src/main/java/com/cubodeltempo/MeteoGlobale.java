package com.cubodeltempo;

import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.WeatherData;

/**
 * Il tempo atmosferico del mondo visto dal Cubo del Tempo.
 * <p>
 * In Minecraft il tempo e' uno solo per tutto il mondo (sereno, pioggia o temporale) e la neve cade solo nei biomi
 * freddi. Il cubo aggiunge la "neve ovunque": pioggia normale, ma con {@link NeveOvunque} acceso, cosi' nevica
 * anche in pianura. Quando smette di nevicare la neve posata nei biomi caldi si scioglie al sole.
 */
public final class MeteoGlobale {
	/** Salvato col mondo, cosi' se esci mentre nevica, quando rientri nevica ancora. */
	private static final AttachmentType<Boolean> NEVE_SALVATA = AttachmentRegistry.create(
		CuboDelTempo.id("neve_ovunque"),
		builder -> builder.persistent(Codec.BOOL).initializer(() -> false)
	);

	private MeteoGlobale() {
	}

	public static void init() {
		PayloadTypeRegistry.clientboundPlay().register(NevePayload.TYPE, NevePayload.CODEC);

		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			boolean salvata = server.overworld().getAttachedOrElse(NEVE_SALVATA, false);
			NeveOvunque.imposta(salvata && server.getWeatherData().isRaining());
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> NeveOvunque.imposta(false));

		// chi entra nel mondo deve sapere subito se sta nevicando ovunque
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
			if (ServerPlayNetworking.canSend(handler.getPlayer(), NevePayload.TYPE)) {
				sender.sendPacket(new NevePayload(NeveOvunque.attiva()));
			}
		});

		ServerTickEvents.END_SERVER_TICK.register(MeteoGlobale::controllaFineNevicata);
	}

	/** Il tempo che fa adesso, come lo deve mostrare il cubo. */
	public static Meteo attuale(Level level) {
		boolean pioggia;
		boolean temporale;
		MinecraftServer server = level.getServer();
		if (server != null) {
			WeatherData dati = server.getWeatherData();
			pioggia = dati.isRaining();
			temporale = dati.isThundering();
		} else {
			pioggia = level.isRaining();
			temporale = level.isThundering();
		}

		if (pioggia) {
			if (NeveOvunque.attiva()) {
				return Meteo.NEVE;
			}
			return temporale ? Meteo.TEMPORALE : Meteo.PIOGGIA;
		}
		return level.isDarkOutside() ? Meteo.LUNA : Meteo.SOLE;
	}

	/** Cambia il tempo del mondo, con una durata a caso come il comando /weather (poi il tempo cambia da solo). */
	public static void imposta(ServerLevel level, Meteo meteo) {
		MinecraftServer server = level.getServer();
		RandomSource random = level.getRandom();
		switch (meteo) {
			case SOLE, LUNA -> server.setWeatherParameters(ServerLevel.RAIN_DELAY.sample(random), 0, false, false);
			case PIOGGIA, NEVE -> server.setWeatherParameters(0, ServerLevel.RAIN_DURATION.sample(random), true, false);
			case TEMPORALE -> server.setWeatherParameters(0, ServerLevel.THUNDER_DURATION.sample(random), true, true);
		}

		if (meteo == Meteo.NEVE) {
			impostaNeve(server, true);
		} else if (!meteo.sereno()) {
			impostaNeve(server, false);
		}
		// col sereno la neve smette piano piano e l'interruttore si spegne da solo in controllaFineNevicata
	}

	/** Quando la nevicata e' finita del tutto (non cade piu' niente), spegne la neve ovunque. */
	private static void controllaFineNevicata(MinecraftServer server) {
		if (NeveOvunque.attiva() && !server.getWeatherData().isRaining() && server.overworld().getRainLevel(1.0F) <= 0.0F) {
			impostaNeve(server, false);
		}
	}

	private static void impostaNeve(MinecraftServer server, boolean attiva) {
		server.overworld().setAttached(NEVE_SALVATA, attiva);
		if (NeveOvunque.attiva() == attiva) {
			return;
		}

		NeveOvunque.imposta(attiva);
		NevePayload payload = new NevePayload(attiva);
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			if (ServerPlayNetworking.canSend(player, NevePayload.TYPE)) {
				ServerPlayNetworking.send(player, payload);
			}
		}
		CuboDelTempo.LOGGER.info("Neve ovunque {}", attiva ? "accesa" : "spenta");
	}

	/**
	 * Chiamato quando uno strato di neve riceve un "tick casuale": nei biomi caldi, se non sta nevicando, di giorno
	 * e all'aperto, la neve si scioglie uno strato alla volta. Nei biomi freddi e sotto un tetto resta come sempre.
	 */
	public static void forseSciogliNeve(ServerLevel level, BlockPos pos) {
		if (NeveOvunque.attiva()) {
			return;
		}

		BlockState state = level.getBlockState(pos);
		if (!state.is(Blocks.SNOW) || !level.isBrightOutside() || !level.canSeeSky(pos.above())) {
			return;
		}

		Biome biome = level.getBiome(pos).value();
		if (!biome.warmEnoughToRain(pos, level.getSeaLevel())) {
			return;
		}

		int strati = state.getValue(SnowLayerBlock.LAYERS);
		if (strati > 1) {
			level.setBlockAndUpdate(pos, state.setValue(SnowLayerBlock.LAYERS, strati - 1));
		} else {
			level.removeBlock(pos, false);
		}
	}
}
