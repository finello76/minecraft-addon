package it.finello76.minecraft.addon.client.natale;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import it.finello76.minecraft.addon.SuperPistoni;
import it.finello76.minecraft.addon.natale.Slitta;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

/** La slitta: cassa rossa coi bordi d'oro, pattini, due panche e i pacchi nel cassone quando ci sono regali. */
public class SlittaRenderer extends EntityRenderer<Slitta, SlittaRenderer.Stato> {
	private static final Identifier TEXTURE = SuperPistoni.id("textures/entity/natale/slitta.png");
	private final Modello modello;

	public static class Stato extends EntityRenderState {
		float yRot;
		int regali;
		float scossa;
	}

	static final class Modello extends EntityModel<Stato> {
		private final ModelPart[] pacchi = new ModelPart[5];

		Modello(final ModelPart root) {
			super(root, RenderTypes::entityCutout);
			for (int i = 0; i < this.pacchi.length; i++) {
				this.pacchi[i] = root.getChild("pacco" + i);
			}
		}

		@Override
		public void setupAnim(final Stato state) {
			super.setupAnim(state);
			// un pacco ogni 5 posti pieni (almeno uno se c'e' qualcosa)
			int visibili = state.regali <= 0 ? 0 : Math.min(this.pacchi.length, 1 + (state.regali - 1) / 5);
			for (int i = 0; i < this.pacchi.length; i++) {
				this.pacchi[i].visible = i < visibili;
			}
		}
	}

	public SlittaRenderer(final EntityRendererProvider.Context context) {
		super(context);
		this.modello = new Modello(context.bakeLayer(NataleModelli.SLITTA));
		this.shadowRadius = 1.0F;
	}

	@Override
	public Stato createRenderState() {
		return new Stato();
	}

	@Override
	public void extractRenderState(final Slitta entity, final Stato state, final float partialTicks) {
		super.extractRenderState(entity, state, partialTicks);
		state.yRot = entity.getYRot(partialTicks);
		state.regali = entity.quantiRegali();
		state.scossa = Math.max(0.0F, entity.getScossa() - partialTicks);
	}

	@Override
	public void submit(final Stato state, final PoseStack poseStack, final SubmitNodeCollector collector, final CameraRenderState camera) {
		poseStack.pushPose();
		poseStack.rotateDegrees(Axis.YP, 180.0F - state.yRot);
		if (state.scossa > 0.0F) {
			// colpita: traballa di qua e di la
			poseStack.rotateDegrees(Axis.ZP, net.minecraft.util.Mth.sin(state.scossa * 1.5F) * state.scossa * 0.8F);
		}
		poseStack.scale(-1.0F, -1.0F, 1.0F);
		poseStack.translate(0.0F, -1.501F, 0.0F);
		collector.submitModel(this.modello, state, poseStack, TEXTURE, state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
		poseStack.popPose();
		super.submit(state, poseStack, collector, camera);
	}
}
