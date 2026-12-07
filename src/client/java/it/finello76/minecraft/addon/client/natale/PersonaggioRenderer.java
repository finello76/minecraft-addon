package it.finello76.minecraft.addon.client.natale;

import com.mojang.blaze3d.vertex.PoseStack;
import it.finello76.minecraft.addon.SuperPistoni;
import it.finello76.minecraft.addon.natale.PersonaggioNatale;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;

/** Babbo Natale e gli elfi: il modello del giocatore con cappello a punta (e barba e pancione, o orecchie a punta). */
public class PersonaggioRenderer<T extends PersonaggioNatale> extends MobRenderer<T, PersonaggioRenderer.Stato, HumanoidModel<PersonaggioRenderer.Stato>> {
	private final Identifier texture;
	private final float scala;
	private final float larghezza;

	public static class Stato extends HumanoidRenderState {
		Fumetto fumetto;
	}

	public PersonaggioRenderer(final EntityRendererProvider.Context context, final ModelLayerLocation layer, final String texture, final float scala,
		final float larghezza) {
		super(context, new HumanoidModel<>(context.bakeLayer(layer)), 0.5F * scala);
		this.texture = SuperPistoni.id("textures/entity/natale/" + texture + ".png");
		this.scala = scala;
		this.larghezza = larghezza;
		this.addLayer(new ItemInHandLayer<>(this));
	}

	@Override
	public Stato createRenderState() {
		return new Stato();
	}

	@Override
	public void extractRenderState(final T entity, final Stato state, final float partialTicks) {
		super.extractRenderState(entity, state, partialTicks);
		HumanoidMobRenderer.extractHumanoidRenderState(entity, state, partialTicks, this.itemModelResolver);
		state.fumetto = Fumetto.di(entity, this.getFont(), partialTicks);
	}

	@Override
	protected void scale(final Stato state, final PoseStack poseStack) {
		poseStack.scale(this.scala * this.larghezza, this.scala, this.scala * this.larghezza);
	}

	@Override
	public Identifier getTextureLocation(final Stato state) {
		return this.texture;
	}

	@Override
	public void submit(final Stato state, final PoseStack poseStack, final SubmitNodeCollector collector, final CameraRenderState camera) {
		super.submit(state, poseStack, collector, camera);
		if (state.fumetto != null && !state.isInvisible && state.distanceToCameraSq < 40.0 * 40.0) {
			float altezza = state.boundingBoxHeight + 0.55F + (state.nameTag != null ? 0.4F : 0.0F) + (state.isPassenger ? -0.4F : 0.0F);
			state.fumetto.disegna(this.getFont(), altezza, poseStack, collector, camera);
		}
	}
}
