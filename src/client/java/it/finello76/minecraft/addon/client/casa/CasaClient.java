package it.finello76.minecraft.addon.client.casa;

import it.finello76.minecraft.addon.casa.ModCasa;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;

/** Il Cubo Casa in volo si disegna come l'oggetto (come le palle di neve). */
public final class CasaClient {
	private CasaClient() {
	}

	public static void register() {
		EntityRendererRegistry.register(ModCasa.CUBO_CASA_LANCIATO, ThrownItemRenderer::new);
	}
}
