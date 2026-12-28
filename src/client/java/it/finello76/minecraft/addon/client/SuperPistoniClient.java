package it.finello76.minecraft.addon.client;

import it.finello76.minecraft.addon.amico.ModAmico;
import it.finello76.minecraft.addon.auto.ModAuto;
import it.finello76.minecraft.addon.client.auto.AutomobileRenderer;
import it.finello76.minecraft.addon.client.amico.RotellinoModel;
import it.finello76.minecraft.addon.client.amico.RotellinoRenderer;
import it.finello76.minecraft.addon.client.amico.VoloElica;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;

public class SuperPistoniClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ModelLayerRegistry.registerModelLayer(RotellinoModel.LAYER, RotellinoModel::createBodyLayer);
		EntityRendererRegistry.register(ModAmico.ROTELLINO, RotellinoRenderer::new);
		EntityRendererRegistry.register(ModAuto.AUTOMOBILE, AutomobileRenderer::new);
		ModelLayerRegistry.registerModelLayer(AutomobileRenderer.MASCHERA, AutomobileRenderer::createMaschera);
		EntityRendererRegistry.register(it.finello76.minecraft.addon.nave.ModNave.NAVE, AutomobileRenderer::new);
		it.finello76.minecraft.addon.client.nave.ScimmiaRenderer.register();
		it.finello76.minecraft.addon.client.mare.MareClient.register();
		EntityRendererRegistry.register(ModAuto.POSTO_SEDILE, net.minecraft.client.renderer.entity.NoopRenderer::new);
		VoloElica.register();
		it.finello76.minecraft.addon.client.casa.CasaClient.register();
		it.finello76.minecraft.addon.client.coniglio.ConiglioClient.register();
		it.finello76.minecraft.addon.client.persona.PersonaClient.register();
		EntityRendererRegistry.register(it.finello76.minecraft.addon.pirata.ModPirati.PIRATA, it.finello76.minecraft.addon.client.pirata.PirataRenderer::new);
		it.finello76.minecraft.addon.client.pirata.BauleDelTesoroRenderer.register();
		it.finello76.minecraft.addon.client.natale.NataleClient.register();
		it.finello76.minecraft.addon.client.mago.MagoClient.register();
		it.finello76.minecraft.addon.client.girevole.PistoneGirevoleRenderer.register();
	}
}
