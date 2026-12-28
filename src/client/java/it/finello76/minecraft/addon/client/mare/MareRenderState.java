package it.finello76.minecraft.addon.client.mare;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

/** Quello che serve per disegnare un animale di mare in un fotogramma. */
public class MareRenderState extends LivingEntityRenderState {
	/** Il gesto (chele alzate, coda che sbatte, chiuso nella conchiglia, giravolta), da 0 a 1. */
	public float gesto;
	/** Colore del cavalluccio marino. */
	public int colore;
}
