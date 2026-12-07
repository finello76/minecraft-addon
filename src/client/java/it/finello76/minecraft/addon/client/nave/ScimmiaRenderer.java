package it.finello76.minecraft.addon.client.nave;

import com.mojang.blaze3d.vertex.PoseStack;
import it.finello76.minecraft.addon.SuperPistoni;
import it.finello76.minecraft.addon.nave.ModNave;
import it.finello76.minecraft.addon.nave.Scimmia;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

/** Disegna la scimmietta (i cuccioli piu' piccoli). */
public class ScimmiaRenderer extends MobRenderer<Scimmia, ScimmiaRenderState, ScimmiaModel> {
	private static final Identifier TEXTURE = SuperPistoni.id("textures/entity/scimmia.png");

	public ScimmiaRenderer(final EntityRendererProvider.Context context) {
		super(context, new ScimmiaModel(context.bakeLayer(ScimmiaModel.LAYER)), 0.3F);
	}

	public static void register() {
		ModelLayerRegistry.registerModelLayer(ScimmiaModel.LAYER, ScimmiaModel::createBodyLayer);
		EntityRendererRegistry.register(ModNave.SCIMMIA, ScimmiaRenderer::new);
	}

	@Override
	public ScimmiaRenderState createRenderState() {
		return new ScimmiaRenderState();
	}

	@Override
	public void extractRenderState(final Scimmia entity, final ScimmiaRenderState state, final float partialTicks) {
		super.extractRenderState(entity, state, partialTicks);
		state.seduto = entity.isInSittingPose() || entity.isPassenger();
		state.arrampica = entity.staArrampicando();
	}

	@Override
	public Identifier getTextureLocation(final ScimmiaRenderState state) {
		return TEXTURE;
	}

	@Override
	protected void scale(final ScimmiaRenderState state, final PoseStack poseStack) {
		float s = state.isBaby ? 0.5F : 0.9F;
		poseStack.scale(s, s, s);
	}
}
