package it.finello76.minecraft.addon.client.coniglio;

import com.mojang.blaze3d.vertex.PoseStack;
import it.finello76.minecraft.addon.SuperPistoni;
import it.finello76.minecraft.addon.amico.Maglietta;
import it.finello76.minecraft.addon.coniglio.ConiglioMagichino;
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
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;

/** Disegna il Coniglio Magichino: espressioni (occhi che sbattono, bocca che parla), colore del pelo e il fumetto. */
public class ConiglioRenderer extends MobRenderer<ConiglioMagichino, ConiglioRenderState, ConiglioModel> {
	private static final Identifier NORMALE = texture("coniglio_magichino");
	private static final Identifier OCCHI_CHIUSI = texture("coniglio_magichino_blink");
	private static final RenderType PELO = RenderTypes.entityCutout(texture("coniglio_magichino_pelo"));

	private static final RenderType MAGLIETTA = RenderTypes.entityCutout(SuperPistoni.id("textures/entity/maglietta_amici.png"));

	/** Come Gattodoro: arriva al petto del giocatore (orecchie escluse). */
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

	public ConiglioRenderer(final EntityRendererProvider.Context context) {
		super(context, new ConiglioModel(context.bakeLayer(ConiglioModel.LAYER)), 0.35F);
		this.addLayer(new StratoPelo(this));
		this.addLayer(new StratoMaglietta(this));
	}

	private static Identifier texture(final String name) {
		return SuperPistoni.id("textures/entity/coniglio_magichino/" + name + ".png");
	}

	@Override
	public ConiglioRenderState createRenderState() {
		return new ConiglioRenderState();
	}

	@Override
	public void extractRenderState(final ConiglioMagichino entity, final ConiglioRenderState state, final float partialTicks) {
		super.extractRenderState(entity, state, partialTicks);
		state.seduto = entity.isInSittingPose();
		state.bacchetta = entity.agitaBacchetta();
		ItemStack maglietta = entity.getMaglietta();
		state.maglietta = maglietta.isEmpty() ? 0 : Maglietta.colore(maglietta);
		DyeColor colore = entity.getColore();
		state.colorato = colore != null;
		state.colorePelo = colore != null ? colore.getTextureDiffuseColor() : -1;

		Component frase = entity.getFrase();
		String testo = frase.getString();
		float eta = entity.etaFrase(partialTicks);
		if (!testo.isEmpty() && eta < ConiglioMagichino.DURATA_FRASE) {
			state.fumetto = this.getFont().split(frase, LARGHEZZA_MAX);
			float entrata = Mth.clamp(eta / 4.0F, 0.0F, 1.0F);
			float uscita = Mth.clamp((ConiglioMagichino.DURATA_FRASE - eta) / 4.0F, 0.0F, 1.0F);
			state.scalaFumetto = rimbalzo(entrata) * uscita;
			state.parla = eta < Math.min(ConiglioMagichino.DURATA_FRASE - 20, 14 + testo.length() * 1.3F);
			state.saluta = entity.getGesto() == ConiglioMagichino.GESTO_SALUTA && eta < 60.0F && !state.bacchetta;
		} else {
			state.fumetto = List.of();
			state.scalaFumetto = 0.0F;
			state.parla = false;
			state.saluta = false;
		}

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
	public Identifier getTextureLocation(final ConiglioRenderState state) {
		return state.occhiChiusi ? OCCHI_CHIUSI : NORMALE;
	}

	@Override
	protected void scale(final ConiglioRenderState state, final PoseStack poseStack) {
		poseStack.scale(SCALA, SCALA, SCALA);
	}

	@Override
	public void submit(final ConiglioRenderState state, final PoseStack poseStack, final SubmitNodeCollector collector, final CameraRenderState camera) {
		super.submit(state, poseStack, collector, camera);
		if (!state.fumetto.isEmpty() && state.scalaFumetto > 0.01F && !state.isInvisible && state.distanceToCameraSq < 40.0 * 40.0) {
			this.disegnaFumetto(state, poseStack, collector, camera);
		}
	}

	/** Fumetto bianco con il bordo scuro, sempre rivolto verso chi guarda, sopra le orecchie. */
	private void disegnaFumetto(final ConiglioRenderState state, final PoseStack poseStack, final SubmitNodeCollector collector, final CameraRenderState camera) {
		Font font = this.getFont();
		int larghezzaTesto = 0;
		for (FormattedCharSequence riga : state.fumetto) {
			larghezzaTesto = Math.max(larghezzaTesto, font.width(riga));
		}

		float mezzo = Mth.ceil(larghezzaTesto / 2.0F) + MARGINE_X;
		float fondo = -CODA;
		float cima = fondo - (state.fumetto.size() * RIGA - 1 + MARGINE_Y * 2);
		float altezza = state.boundingBoxHeight + (state.seduto ? 0.35F : 0.5F) + (state.nameTag != null ? 0.4F : 0.0F);
		int luce = LightCoordsUtil.FULL_BRIGHT;

		poseStack.pushPose();
		poseStack.translate(0.0F, altezza, 0.0F);
		poseStack.rotate(camera.orientation);
		float k = PIXEL * state.scalaFumetto;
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

	/** Il pelo colorato con la tintura scelta (disegnato sopra quello bianco). */
	private static final class StratoPelo extends RenderLayer<ConiglioRenderState, ConiglioModel> {
		StratoPelo(final RenderLayerParent<ConiglioRenderState, ConiglioModel> parent) {
			super(parent);
		}

		@Override
		public void submit(
			final PoseStack poseStack, final SubmitNodeCollector collector, final int lightCoords, final ConiglioRenderState state, final float yRot, final float xRot
		) {
			if (!state.colorato || state.isInvisible) {
				return;
			}

			collector.order(1)
				.submitModel(
					this.getParentModel(),
					state,
					poseStack,
					PELO,
					lightCoords,
					LivingEntityRenderer.getOverlayCoords(state, 0.0F),
					state.colorePelo,
					null,
					state.outlineColor
				);
		}
	}
	/** La maglietta: busto e maniche corte ridisegnati sopra al pelo, del colore della maglietta. */
	private static final class StratoMaglietta extends RenderLayer<ConiglioRenderState, ConiglioModel> {
		StratoMaglietta(final RenderLayerParent<ConiglioRenderState, ConiglioModel> parent) {
			super(parent);
		}

		@Override
		public void submit(
			final PoseStack poseStack, final SubmitNodeCollector collector, final int lightCoords, final ConiglioRenderState state, final float yRot, final float xRot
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
