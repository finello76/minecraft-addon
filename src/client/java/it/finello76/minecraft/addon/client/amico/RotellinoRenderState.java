package it.finello76.minecraft.addon.client.amico;

import java.util.List;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.util.FormattedCharSequence;

/** Quello che serve per disegnare Rotellino in un fotogramma. */
public class RotellinoRenderState extends LivingEntityRenderState {
	public boolean seduto;
	public boolean parla;
	public boolean boccaAperta;
	public boolean saluta;
	public boolean occhiChiusi;
	/** Indossa il cappello a elica (perche' lo indossa il suo amico). */
	public boolean cappello;
	/** Sta volando dietro al suo amico. */
	public boolean vola;
	/** true se e' stato colorato con una tintura. */
	/** Colore (ARGB) della maglietta che indossa, 0 = nessuna. */
	public int maglietta;
	public boolean colorato;
	public int coloreGuscio = -1;
	/** Le righe del fumetto (vuoto = niente fumetto). */
	public List<FormattedCharSequence> fumetto = List.of();
	/** 0..1 (con un piccolo rimbalzo) per l'animazione del fumetto che compare. */
	public float scalaFumetto;
}
