package it.finello76.minecraft.addon.client.mare;

import it.finello76.minecraft.addon.mare.ModMare;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;

/** Lato client della spiaggia: modelli e renderer degli animali di mare. */
public final class MareClient {
	private MareClient() {
	}

	public static void register() {
		ModelLayerRegistry.registerModelLayer(GranchioModel.LAYER, GranchioModel::createBodyLayer);
		ModelLayerRegistry.registerModelLayer(AragostaModel.LAYER, AragostaModel::createBodyLayer);
		ModelLayerRegistry.registerModelLayer(PaguroModel.LAYER, PaguroModel::createBodyLayer);
		ModelLayerRegistry.registerModelLayer(CavalluccioModel.LAYER, CavalluccioModel::createBodyLayer);
		EntityRendererRegistry.register(ModMare.PALMA_CHE_CADE, PalmaCheCadeRenderer::new);
		EntityRendererRegistry.register(ModMare.GRANCHIO,
			c -> new MareRenderer<>(c, new GranchioModel(c.bakeLayer(GranchioModel.LAYER)), 0.35F, 0.9F, false, "granchio"));
		EntityRendererRegistry.register(ModMare.ARAGOSTA,
			c -> new MareRenderer<>(c, new AragostaModel(c.bakeLayer(AragostaModel.LAYER)), 0.35F, 0.9F, false, "aragosta"));
		EntityRendererRegistry.register(ModMare.PAGURO,
			c -> new MareRenderer<>(c, new PaguroModel(c.bakeLayer(PaguroModel.LAYER)), 0.3F, 0.8F, false, "paguro"));
		EntityRendererRegistry.register(ModMare.CAVALLUCCIO_MARINO,
			c -> new MareRenderer<>(c, new CavalluccioModel(c.bakeLayer(CavalluccioModel.LAYER)), 0.2F, 0.7F, true,
				"cavalluccio_marino_0", "cavalluccio_marino_1", "cavalluccio_marino_2", "cavalluccio_marino_3"));
	}
}
