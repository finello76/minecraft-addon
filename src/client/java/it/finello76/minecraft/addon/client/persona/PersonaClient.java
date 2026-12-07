package it.finello76.minecraft.addon.client.persona;

import it.finello76.minecraft.addon.persona.ModPersona;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.player.PlayerModel;

/** Lato client delle persone: i 4 modelli (largo/sottile, grande/bambino) e il renderer. */
public final class PersonaClient {
	private PersonaClient() {
	}

	public static void register() {
		ModelLayerRegistry.registerModelLayer(PersonaRenderer.LARGO, () -> modello(false, false));
		ModelLayerRegistry.registerModelLayer(PersonaRenderer.SOTTILE, () -> modello(true, false));
		ModelLayerRegistry.registerModelLayer(PersonaRenderer.LARGO_BAMBINO, () -> modello(false, true));
		ModelLayerRegistry.registerModelLayer(PersonaRenderer.SOTTILE_BAMBINO, () -> modello(true, true));
		EntityRendererRegistry.register(ModPersona.PERSONA, PersonaRenderer::new);
	}

	private static LayerDefinition modello(final boolean sottile, final boolean bambino) {
		LayerDefinition l = LayerDefinition.create(PlayerModel.createMesh(CubeDeformation.NONE, sottile), 64, 64);
		return bambino ? l.apply(HumanoidModel.BABY_TRANSFORMER) : l;
	}
}
