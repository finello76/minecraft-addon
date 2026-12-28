package it.finello76.minecraft.addon.client.mare;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import it.finello76.minecraft.addon.SuperPistoni;
import it.finello76.minecraft.addon.mare.CavalluccioMarino;
import it.finello76.minecraft.addon.mare.Gestuale;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Mob;

/** Disegna paguro, granchio, aragosta e cavalluccio marino: cambiano solo modello, texture e grandezza. */
public class MareRenderer<T extends Mob & Gestuale> extends MobRenderer<T, MareRenderState, EntityModel<MareRenderState>> {
	private final Identifier[] texture;
	private final float grandezza;
	private final boolean pesce;

	public MareRenderer(final EntityRendererProvider.Context context, final EntityModel<MareRenderState> modello, final float ombra, final float grandezza,
		final boolean pesce, final String... texture) {
		super(context, modello, ombra);
		this.grandezza = grandezza;
		this.pesce = pesce;
		this.texture = new Identifier[texture.length];
		for (int i = 0; i < texture.length; i++) {
			this.texture[i] = SuperPistoni.id("textures/entity/" + texture[i] + ".png");
		}
	}

	@Override
	public MareRenderState createRenderState() {
		return new MareRenderState();
	}

	@Override
	public void extractRenderState(final T entity, final MareRenderState state, final float partialTicks) {
		super.extractRenderState(entity, state, partialTicks);
		state.gesto = entity.gesto(partialTicks);
		state.colore = entity instanceof CavalluccioMarino c ? c.getColore() : 0;
	}

	@Override
	public Identifier getTextureLocation(final MareRenderState state) {
		return this.texture[state.colore % this.texture.length];
	}

	@Override
	protected void scale(final MareRenderState state, final PoseStack poseStack) {
		poseStack.scale(this.grandezza, this.grandezza, this.grandezza);
	}

	@Override
	protected void setupRotations(final MareRenderState state, final PoseStack poseStack, final float bodyRot, final float entityScale) {
		super.setupRotations(state, poseStack, bodyRot, entityScale);
		if (this.pesce && !state.isInWater) {
			// fuori dall'acqua sta sdraiato su un fianco, come i pesci
			poseStack.translate(0.4F, 0.1F, 0.0F);
			poseStack.rotateDegrees(Axis.ZP, 90.0F);
		}
	}
}
