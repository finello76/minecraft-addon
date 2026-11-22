package it.finello76.minecraft.addon.client.coniglio;

import it.finello76.minecraft.addon.coniglio.ModConiglio;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;

/** Lato client del Coniglio Magichino: modello e renderer. */
public final class ConiglioClient {
	private ConiglioClient() {
	}

	public static void register() {
		ModelLayerRegistry.registerModelLayer(ConiglioModel.LAYER, ConiglioModel::createBodyLayer);
		EntityRendererRegistry.register(ModConiglio.CONIGLIO, ConiglioRenderer::new);
	}
}
