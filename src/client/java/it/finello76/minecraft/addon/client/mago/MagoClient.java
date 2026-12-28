package it.finello76.minecraft.addon.client.mago;

import it.finello76.minecraft.addon.mago.ModMago;
import net.fabricmc.fabric.api.client.rendering.v1.ArmorRenderer;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;

/** I disegni del mago: i cubi che fluttuano, il cappello con la barba e il vestito. */
public final class MagoClient {
	private MagoClient() {
	}

	public static void register() {
		BlockEntityRenderers.register(ModMago.CUBO_FLUTTUANTE_ENTITY, context -> new CuboFluttuanteRenderer());
		ModelLayerRegistry.registerModelLayer(CappelloMagoModel.LAYER, CappelloMagoModel::createLayer);
		ModelLayerRegistry.registerModelLayer(VestitoMagoModel.LAYER, VestitoMagoModel::createLayer);
		ArmorRenderer.register(context -> new AbitoMagoRenderer(new CappelloMagoModel(context.bakeLayer(CappelloMagoModel.LAYER)), "cappello_mago"), ModMago.CAPPELLO_MAGO);
		ArmorRenderer.register(context -> new AbitoMagoRenderer(new VestitoMagoModel(context.bakeLayer(VestitoMagoModel.LAYER)), "vestito_mago"), ModMago.VESTITO_MAGO);
	}
}
