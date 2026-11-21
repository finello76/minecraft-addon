package com.cubodeltempo.client;

import com.cubodeltempo.NeveOvunque;
import com.cubodeltempo.NevePayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

public class CuboDelTempoClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		// il server dice se nevica ovunque: serve per disegnare i fiocchi invece della pioggia
		ClientPlayNetworking.registerGlobalReceiver(NevePayload.TYPE, (payload, context) -> NeveOvunque.imposta(payload.attiva()));
		// uscendo dal mondo si torna al tempo normale (un altro server potrebbe non avere il mod)
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> NeveOvunque.imposta(false));
	}
}
