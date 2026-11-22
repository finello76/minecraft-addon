package it.finello76.minecraft.addon.arredamento.client;

import it.finello76.minecraft.addon.arredamento.Arredamento;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.renderer.entity.NoopRenderer;

public class ArredamentoClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		// la seduta e' invisibile: non si disegna niente
		EntityRendererRegistry.register(Arredamento.SEDUTA, NoopRenderer::new);
		// il cibo sui fuochi del fornello
		BlockEntityRenderers.register(Arredamento.FORNELLO_BE, FornelloRenderer::new);
		// chi sta davanti allo specchio, riflesso
		BlockEntityRenderers.register(Arredamento.SPECCHIO_BE, SpecchioRenderer::new);
	}
}
