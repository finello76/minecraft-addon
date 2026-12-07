package it.finello76.minecraft.addon.client.natale;

import it.finello76.minecraft.addon.natale.ModNatale;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;

/** Lato client di Natale: modelli e renderer di Babbo Natale, elfi, renne e slitta. */
public final class NataleClient {
	private NataleClient() {
	}

	public static void register() {
		ModelLayerRegistry.registerModelLayer(NataleModelli.BABBO, NataleModelli::babbo);
		ModelLayerRegistry.registerModelLayer(NataleModelli.ELFO, NataleModelli::elfo);
		ModelLayerRegistry.registerModelLayer(NataleModelli.RENNA, NataleModelli::renna);
		ModelLayerRegistry.registerModelLayer(NataleModelli.SLITTA, NataleModelli::slitta);
		EntityRendererRegistry.register(ModNatale.BABBO_NATALE, c -> new PersonaggioRenderer<>(c, NataleModelli.BABBO, "babbo_natale", 1.0F, 1.08F));
		EntityRendererRegistry.register(ModNatale.ELFO, c -> new PersonaggioRenderer<>(c, NataleModelli.ELFO, "elfo", 0.58F, 1.0F));
		EntityRendererRegistry.register(ModNatale.RENNA, RennaRenderer::new);
		EntityRendererRegistry.register(ModNatale.SLITTA, SlittaRenderer::new);
	}
}
