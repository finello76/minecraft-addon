package com.superpistoni.client;

import com.superpistoni.amico.ModAmico;
import com.superpistoni.client.amico.RotellinoModel;
import com.superpistoni.client.amico.RotellinoRenderer;
import com.superpistoni.client.amico.VoloElica;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;

public class SuperPistoniClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ModelLayerRegistry.registerModelLayer(RotellinoModel.LAYER, RotellinoModel::createBodyLayer);
		EntityRendererRegistry.register(ModAmico.ROTELLINO, RotellinoRenderer::new);
		VoloElica.register();
	}
}
