package it.finello76.minecraft.addon.client.amico;

import com.mojang.blaze3d.vertex.PoseStack;
import it.finello76.minecraft.addon.SuperPistoni;
import it.finello76.minecraft.addon.amico.Maglietta;
import it.finello76.minecraft.addon.amico.Rotellino;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;

/** Disegna Rotellino: espressioni (occhi che sbattono, bocca che parla), colore, occhi luminosi e il fumetto. */
public class RotellinoRenderer extends MobRenderer<Rotellino, RotellinoRenderState, RotellinoModel> {
	private static final Identifier NORMALE = texture("rotellino");
	private static final Identifier OCCHI_CHIUSI = texture("rotellino_blink");
	private static final Identifier PARLA = texture("rotellino_talk");
	private static final RenderType GUSCIO = RenderTypes.entityCutout(texture("rotellino_shell"));
	private static final RenderType LUCE_NORMALE = RenderTypes.eyes(texture("rotellino_glow"));
	private static final RenderType LUCE_OCCHI_CHIUSI = RenderTypes.eyes(texture("rotellino_glow_blink"));
	private static final RenderType LUCE_PARLA = RenderTypes.eyes(texture("rotellino_glow_talk"));

	private static final RenderType MAGLIETTA = RenderTypes.entityCutout(SuperPistoni.id("textures/entity/maglietta_amici.png"));

	/** Rotellino e' un po' piu' piccolo dei pixel "normali": arriva al petto del giocatore. */
	private static final float SCALA = 0.75F;

	// fumetto (misure in pixel del font)
	private static final int LARGHEZZA_MAX = 118;
	private static final int RIGA = 10;
	private static final int MARGINE_X = 4;
	private static final int MARGINE_Y = 3;
	private static final int CODA = 4;
	private static final float PIXEL = 0.02F;
	private static final int BIANCO = 0xFFFFFFFF;
	private static final int BORDO = 0xFF3A3A46;
	private static final int TESTO = 0xFF26262E;

	public RotellinoRenderer(final EntityRendererProvider.Context context) {
		super(context, new RotellinoModel(context.bakeLayer(RotellinoModel.LAYER)), 0.35F);
		this.addLayer(new StratoGuscio(this));
		this.addLayer(new StratoLuce(this));
		this.addLayer(new StratoMaglietta(this));
	}

	private static Identifier texture(final String name) {
		return SuperPistoni.id("textures/entity/rotellino/" + name + ".png");
	}

	@Override
	public RotellinoRenderState createRenderState() {
		return new RotellinoRenderState();
	}

	@Override
	public void extractRenderState(final Rotellino entity, final RotellinoRenderState state, final float partialTicks) {
		super.extractRenderState(entity, state, partialTicks);
		state.seduto = entity.isInSittingPose();
		state.cappello = entity.haCappello();
		state.vola = entity.staVolando();
		ItemStack maglietta = entity.getMaglietta();
		state.maglietta = maglietta.isEmpty() ? 0 : Maglietta.colore(maglietta);
		DyeColor colore = entity.getColore();
		state.colorato = colore != null;
		state.coloreGuscio = colore != null ? colore.getTextureDiffuseColor() : -1;

		Component frase = entity.getFrase();
		String testo = frase.getString();
		float eta = entity.etaFrase(partialTicks);
		if (!testo.isEmpty() && eta < Rotellino.DURATA_FRASE) {
			state.fumetto = this.getFont().split(frase, LARGHEZZA_MAX);
			float entrata = Mth.clamp(eta / 4.0F, 0.0F, 1.0F);
			float uscita = Mth.clamp((Rotellino.DURATA_FRASE - eta) / 4.0F, 0.0F, 1.0F);
			state.scalaFumetto = rimbalzo(entrata) * uscita;
			state.parla = eta < Math.min(Rotellino.DURATA_FRASE - 20, 14 + testo.length() * 1.3F);
			state.saluta = entity.getGesto() == Rotellino.GESTO_SALUTA && eta < 60.0F;
		} else {
			state.fumetto = List.of();
			state.scalaFumetto = 0.0F;
			state.parla = false;
			state.saluta = false;
		}

		state.boccaAperta = state.parla && ((int) (eta / 3.0F)) % 2 == 0;
		state.occhiChiusi = !state.parla && (entity.tickCount + entity.getId() * 37) % 90 < 4;
	}

	/** Da 0 a 1 superando un pochino 1: il fumetto "salta fuori". */
	private static float rimbalzo(final float t) {
		float c1 = 1.70158F;
		float c3 = c1 + 1.0F;
		float u = t - 1.0F;
		return 1.0F + c3 * u * u * u + c1 * u * u;
	}

	@Override
	public Identifier getTextureLocation(final RotellinoRenderState state) {
		if (state.occhiChiusi) {
			return OCCHI_CHIUSI;
		}
		return state.boccaAperta ? PARLA : NORMALE;
	}

	@Override
	protected void scale(final RotellinoRenderState state, final PoseStack poseStack) {
		poseStack.scale(SCALA, SCALA, SCALA);
	}

	@Override
	public void submit(final RotellinoRenderState state, final PoseStack poseStack, final SubmitNodeCollector collector, final CameraRenderState camera) {
		super.submit(state, poseStack, collector, camera);
		if (!state.fumetto.isEmpty() && state.scalaFumetto > 0.01F && !state.isInvisible && state.distanceToCameraSq < 40.0 * 40.0) {
			this.disegnaFumetto(state, poseStack, collector, camera);
		}
	}

	/**
	 * Fumetto bianco con il bordo scuro e gli angoli arrotondati, sempre rivolto verso chi guarda.
	 * L'origine (0, 0) e' la punta della codina; y cresce verso il basso come nel testo.
	 */
	private void disegnaFumetto(final RotellinoRenderState state, final PoseStack poseStack, final SubmitNodeCollector collector, final CameraRenderState camera) {
		Font font = this.getFont();
		int larghezzaTesto = 0;
		for (FormattedCharSequence riga : state.fumetto) {
			larghezzaTesto = Math.max(larghezzaTesto, font.width(riga));
		}

		float mezzo = Mth.ceil(larghezzaTesto / 2.0F) + MARGINE_X;
		float fondo = -CODA;
		float cima = fondo - (state.fumetto.size() * RIGA - 1 + MARGINE_Y * 2);
		float altezza = state.boundingBoxHeight + (state.seduto ? 0.12F : 0.25F) + (state.nameTag != null ? 0.4F : 0.0F);
		int luce = LightCoordsUtil.FULL_BRIGHT;

		poseStack.pushPose();
		poseStack.translate(0.0F, altezza, 0.0F);
		poseStack.rotate(camera.orientation);
		float k = PIXEL * state.scalaFumetto;
		poseStack.scale(k, -k, k);

		// sfondo bianco (davanti al bordo)
		rettangolo(collector, poseStack, -mezzo + 1, cima, mezzo - 1, fondo, BIANCO, luce);
		rettangolo(collector, poseStack, -mezzo, cima + 1, mezzo, fondo - 1, BIANCO, luce);
		rettangolo(collector, poseStack, -3, fondo, 3, fondo + 1, BIANCO, luce);
		rettangolo(collector, poseStack, -2, fondo + 1, 2, fondo + 2, BIANCO, luce);
		rettangolo(collector, poseStack, -1, fondo + 2, 1, fondo + 3, BIANCO, luce);

		// bordo scuro, un filo piu' indietro
		poseStack.pushPose();
		poseStack.translate(0.0F, 0.0F, -0.8F);
		rettangolo(collector, poseStack, -mezzo, cima - 1, mezzo, fondo + 1, BORDO, luce);
		rettangolo(collector, poseStack, -mezzo - 1, cima, mezzo + 1, fondo, BORDO, luce);
		rettangolo(collector, poseStack, -4, fondo, 4, fondo + 1, BORDO, luce);
		rettangolo(collector, poseStack, -3, fondo + 1, 3, fondo + 2, BORDO, luce);
		rettangolo(collector, poseStack, -2, fondo + 2, 2, fondo + 3, BORDO, luce);
		rettangolo(collector, poseStack, -1, fondo + 3, 1, fondo + 4, BORDO, luce);
		poseStack.popPose();

		// testo, riga per riga, centrato
		float y = cima + MARGINE_Y;
		for (FormattedCharSequence riga : state.fumetto) {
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

	/** Il guscio colorato con la tintura scelta (disegnato sopra quello arancione). */
	private static final class StratoGuscio extends RenderLayer<RotellinoRenderState, RotellinoModel> {
		StratoGuscio(final RenderLayerParent<RotellinoRenderState, RotellinoModel> parent) {
			super(parent);
		}

		@Override
		public void submit(
			final PoseStack poseStack, final SubmitNodeCollector collector, final int lightCoords, final RotellinoRenderState state, final float yRot, final float xRot
		) {
			if (!state.colorato || state.isInvisible) {
				return;
			}

			collector.order(1)
				.submitModel(
					this.getParentModel(),
					state,
					poseStack,
					GUSCIO,
					lightCoords,
					LivingEntityRenderer.getOverlayCoords(state, 0.0F),
					state.coloreGuscio,
					null,
					state.outlineColor
				);
		}
	}

	/** Gli occhi da gatto che di notte brillano. */
	private static final class StratoLuce extends RenderLayer<RotellinoRenderState, RotellinoModel> {
		StratoLuce(final RenderLayerParent<RotellinoRenderState, RotellinoModel> parent) {
			super(parent);
		}

		@Override
		public void submit(
			final PoseStack poseStack, final SubmitNodeCollector collector, final int lightCoords, final RotellinoRenderState state, final float yRot, final float xRot
		) {
			if (state.isInvisible) {
				return;
			}

			RenderType tipo = state.occhiChiusi ? LUCE_OCCHI_CHIUSI : state.boccaAperta ? LUCE_PARLA : LUCE_NORMALE;
			collector.order(2).submitModel(this.getParentModel(), state, poseStack, tipo, lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
		}
	}
	/** La maglietta: busto e maniche corte ridisegnati sopra al pelo, del colore della maglietta. */
	private static final class StratoMaglietta extends RenderLayer<RotellinoRenderState, RotellinoModel> {
		StratoMaglietta(final RenderLayerParent<RotellinoRenderState, RotellinoModel> parent) {
			super(parent);
		}

		@Override
		public void submit(
			final PoseStack poseStack, final SubmitNodeCollector collector, final int lightCoords, final RotellinoRenderState state, final float yRot, final float xRot
		) {
			if (state.maglietta == 0 || state.isInvisible) {
				return;
			}

			collector.order(3)
				.submitModel(
					this.getParentModel(),
					state,
					poseStack,
					MAGLIETTA,
					lightCoords,
					LivingEntityRenderer.getOverlayCoords(state, 0.0F),
					state.maglietta,
					null,
					state.outlineColor
				);
		}
	}
}
