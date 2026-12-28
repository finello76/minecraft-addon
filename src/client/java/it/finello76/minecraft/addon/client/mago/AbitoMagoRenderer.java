package it.finello76.minecraft.addon.client.mago;

import com.mojang.blaze3d.vertex.PoseStack;
import it.finello76.minecraft.addon.SuperPistoni;
import net.fabricmc.fabric.api.client.rendering.v1.ArmorRenderer;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/** Disegna addosso un pezzo dell'abito da mago, con il suo modello 3D al posto della solita armatura. */
public class AbitoMagoRenderer implements ArmorRenderer {
	private final HumanoidModel<HumanoidRenderState> modello;
	private final Identifier texture;

	public AbitoMagoRenderer(final HumanoidModel<HumanoidRenderState> modello, final String nome) {
		this.modello = modello;
		this.texture = SuperPistoni.id("textures/entity/mago/" + nome + ".png");
	}

	@Override
	public void render(final PoseStack poseStack, final SubmitNodeCollector collector, final ItemStack stack, final HumanoidRenderState state,
		final EquipmentSlot slot, final int light, final HumanoidModel<HumanoidRenderState> corpo) {
		if (!state.isBaby) {
			collector.submitModel(this.modello, state, poseStack, this.texture, light, OverlayTexture.NO_OVERLAY, state.outlineColor);
		}
	}

	@Override
	public boolean shouldRenderDefaultHeadItem(final LivingEntity entity, final ItemStack stack) {
		return false;
	}
}
