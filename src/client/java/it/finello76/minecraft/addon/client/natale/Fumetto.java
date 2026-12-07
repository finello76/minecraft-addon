package it.finello76.minecraft.addon.client.natale;

import com.mojang.blaze3d.vertex.PoseStack;
import it.finello76.minecraft.addon.natale.PersonaggioNatale;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;

/** Il fumetto bianco sopra la testa di Babbo Natale e degli elfi (come quello di Gattodoro). */
final class Fumetto {
	private static final int LARGHEZZA_MAX = 118;
	private static final int RIGA = 10;
	private static final int MARGINE_X = 4;
	private static final int MARGINE_Y = 3;
	private static final int CODA = 4;
	private static final float PIXEL = 0.02F;
	private static final int BIANCO = 0xFFFFFFFF;
	private static final int BORDO = 0xFF3A3A46;
	private static final int TESTO = 0xFF26262E;

	List<FormattedCharSequence> righe = List.of();
	float scala;

	private Fumetto() {
	}

	static Fumetto di(final PersonaggioNatale entity, final Font font, final float partialTicks) {
		Fumetto f = new Fumetto();
		Component frase = entity.getFrase();
		float eta = entity.etaFrase(partialTicks);
		if (!frase.getString().isEmpty() && eta < PersonaggioNatale.DURATA_FRASE) {
			f.righe = font.split(frase, LARGHEZZA_MAX);
			float entrata = Mth.clamp(eta / 4.0F, 0.0F, 1.0F);
			float uscita = Mth.clamp((PersonaggioNatale.DURATA_FRASE - eta) / 4.0F, 0.0F, 1.0F);
			f.scala = rimbalzo(entrata) * uscita;
		}
		return f;
	}

	private static float rimbalzo(final float t) {
		float c1 = 1.70158F;
		float c3 = c1 + 1.0F;
		float u = t - 1.0F;
		return 1.0F + c3 * u * u * u + c1 * u * u;
	}

	void disegna(final Font font, final float altezza, final PoseStack poseStack, final SubmitNodeCollector collector, final CameraRenderState camera) {
		if (this.righe.isEmpty() || this.scala < 0.01F) {
			return;
		}
		int larghezzaTesto = 0;
		for (FormattedCharSequence riga : this.righe) {
			larghezzaTesto = Math.max(larghezzaTesto, font.width(riga));
		}
		float mezzo = Mth.ceil(larghezzaTesto / 2.0F) + MARGINE_X;
		float fondo = -CODA;
		float cima = fondo - (this.righe.size() * RIGA - 1 + MARGINE_Y * 2);
		int luce = LightCoordsUtil.FULL_BRIGHT;

		poseStack.pushPose();
		poseStack.translate(0.0F, altezza, 0.0F);
		poseStack.rotate(camera.orientation);
		float k = PIXEL * this.scala;
		poseStack.scale(k, -k, k);

		rettangolo(collector, poseStack, -mezzo + 1, cima, mezzo - 1, fondo, BIANCO, luce);
		rettangolo(collector, poseStack, -mezzo, cima + 1, mezzo, fondo - 1, BIANCO, luce);
		rettangolo(collector, poseStack, -3, fondo, 3, fondo + 1, BIANCO, luce);
		rettangolo(collector, poseStack, -2, fondo + 1, 2, fondo + 2, BIANCO, luce);
		rettangolo(collector, poseStack, -1, fondo + 2, 1, fondo + 3, BIANCO, luce);

		poseStack.pushPose();
		poseStack.translate(0.0F, 0.0F, -0.8F);
		rettangolo(collector, poseStack, -mezzo, cima - 1, mezzo, fondo + 1, BORDO, luce);
		rettangolo(collector, poseStack, -mezzo - 1, cima, mezzo + 1, fondo, BORDO, luce);
		rettangolo(collector, poseStack, -4, fondo, 4, fondo + 1, BORDO, luce);
		rettangolo(collector, poseStack, -3, fondo + 1, 3, fondo + 2, BORDO, luce);
		rettangolo(collector, poseStack, -2, fondo + 2, 2, fondo + 3, BORDO, luce);
		rettangolo(collector, poseStack, -1, fondo + 3, 1, fondo + 4, BORDO, luce);
		poseStack.popPose();

		float y = cima + MARGINE_Y;
		for (FormattedCharSequence riga : this.righe) {
			collector.submitText(poseStack, -font.width(riga) / 2.0F, y, riga, false, Font.DisplayMode.NORMAL, luce, TESTO, 0, 0);
			y += RIGA;
		}
		poseStack.popPose();
	}

	private static void rettangolo(
		final SubmitNodeCollector collector, final PoseStack poseStack, final float x0, final float y0, final float x1, final float y1, final int colore, final int luce
	) {
		collector.submitTextBackground(poseStack, x0, y0, x1, y1, colore, Font.DisplayMode.NORMAL, luce);
	}
}
