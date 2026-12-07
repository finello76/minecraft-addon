package it.finello76.minecraft.addon.client.natale;

import com.mojang.blaze3d.vertex.PoseStack;
import it.finello76.minecraft.addon.SuperPistoni;
import it.finello76.minecraft.addon.natale.Renna;
import net.minecraft.client.model.animal.equine.EquineSaddleModel;
import net.minecraft.client.model.animal.equine.HorseModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.AbstractHorseRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.layers.SimpleEquipmentLayer;
import net.minecraft.client.renderer.entity.state.EquineRenderState;
import net.minecraft.client.resources.model.EquipmentClientInfo;
import net.minecraft.resources.Identifier;

/** La renna: il modello del cavallo con le corna e il naso, la sella del cavallo. I piccoli sono la renna in piccolo. */
public class RennaRenderer extends AbstractHorseRenderer<Renna, EquineRenderState, HorseModel> {
	private static final Identifier TEXTURE = SuperPistoni.id("textures/entity/natale/renna.png");

	public RennaRenderer(final EntityRendererProvider.Context context) {
		super(context, new HorseModel(context.bakeLayer(NataleModelli.RENNA)), new HorseModel(context.bakeLayer(NataleModelli.RENNA)));
		this.addLayer(new SimpleEquipmentLayer<>(this, context.getEquipmentRenderer(), EquipmentClientInfo.LayerType.HORSE_SADDLE, state -> state.saddle,
			new EquineSaddleModel(context.bakeLayer(ModelLayers.HORSE_SADDLE)), null, 2));
	}

	@Override
	public EquineRenderState createRenderState() {
		return new EquineRenderState();
	}

	@Override
	public Identifier getTextureLocation(final EquineRenderState state) {
		return TEXTURE;
	}

	@Override
	protected void scale(final EquineRenderState state, final PoseStack poseStack) {
		if (state.isBaby) {
			poseStack.scale(0.55F, 0.55F, 0.55F);
		}
	}
}
