package it.finello76.minecraft.addon.client.coniglio;

import java.util.List;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.util.FormattedCharSequence;

/** Quello che serve per disegnare il Coniglio Magichino in un fotogramma. */
public class ConiglioRenderState extends LivingEntityRenderState {
	public boolean seduto;
	public boolean parla;
	public boolean saluta;
	public boolean occhiChiusi;
	/** Sta agitando la bacchetta magica. */
	public boolean bacchetta;
	/** Colore (ARGB) della maglietta che indossa, 0 = nessuna. */
	public int maglietta;
	public boolean colorato;
	public int colorePelo = -1;
	/** Le righe del fumetto (vuoto = niente fumetto). */
	public List<FormattedCharSequence> fumetto = List.of();
	public float scalaFumetto;
}
