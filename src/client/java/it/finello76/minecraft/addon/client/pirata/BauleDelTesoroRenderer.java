package it.finello76.minecraft.addon.client.pirata;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import it.finello76.minecraft.addon.nave.PezzoNaveBlock;
import it.finello76.minecraft.addon.pirata.BauleDelTesoroBlock;
import it.finello76.minecraft.addon.pirata.BauleDelTesoroBlock.Parte;
import it.finello76.minecraft.addon.pirata.BauleDelTesoroBlockEntity;
import it.finello76.minecraft.addon.pirata.ModPirati;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.BlockModelResolver;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Il coperchio del baule del tesoro mentre si apre, sta aperto o si chiude (chiuso e' un blocco normale tutto intero). */
public class BauleDelTesoroRenderer implements BlockEntityRenderer<BauleDelTesoroBlockEntity, BauleDelTesoroRenderer.Stato> {
	private static final BlockDisplayContext CONTESTO = BlockDisplayContext.create();
	/** La cerniera: dietro (a sud, con il davanti a nord), all'altezza dove il coperchio poggia sulla cassa. */
	private static final float CERNIERA_Y = 9.0F / 16.0F;
	private static final float CERNIERA_Z = 14.0F / 16.0F;
	private static final float APERTURA = 80.0F;

	private final BlockModelResolver risolutore;
	private @Nullable BlockModelRenderState coperchio;

	public static class Stato extends BlockEntityRenderState {
		private boolean visibile;
		private float gradi;
		private float giro;
	}

	public BauleDelTesoroRenderer(final BlockEntityRendererProvider.Context context) {
		this.risolutore = context.blockModelResolver();
	}

	public static void register() {
		BlockEntityRenderers.register(ModPirati.BAULE_BE, BauleDelTesoroRenderer::new);
	}

	@Override
	public Stato createRenderState() {
		return new Stato();
	}

	@Override
	public void extractRenderState(final BauleDelTesoroBlockEntity baule, final Stato stato, final float partialTicks, final Vec3 camera,
		final ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
		BlockEntityRenderer.super.extractRenderState(baule, stato, partialTicks, camera, breakProgress);
		BlockState blocco = baule.getBlockState();
		stato.visibile = blocco.getValue(BauleDelTesoroBlock.PARTE) != Parte.CHIUSO;
		float chiuso = 1.0F - baule.aperto(partialTicks);
		stato.gradi = (1.0F - chiuso * chiuso * chiuso) * APERTURA;
		stato.giro = 180.0F - blocco.getValue(PezzoNaveBlock.FACING).toYRot();
	}

	@Override
	public void submit(final Stato stato, final PoseStack poseStack, final SubmitNodeCollector collector, final CameraRenderState camera) {
		if (!stato.visibile) {
			return;
		}
		if (this.coperchio == null) {
			this.coperchio = new BlockModelRenderState();
			this.risolutore.update(this.coperchio, ModPirati.BAULE_DEL_TESORO.defaultBlockState().setValue(BauleDelTesoroBlock.PARTE, Parte.COPERCHIO), CONTESTO);
		}
		poseStack.pushPose();
		poseStack.translate(0.5F, 0.0F, 0.5F);
		poseStack.rotate(Axis.YP.rotationDegrees(stato.giro));
		poseStack.translate(-0.5F, CERNIERA_Y, CERNIERA_Z - 0.5F);
		poseStack.rotate(Axis.XP.rotationDegrees(stato.gradi));
		poseStack.translate(0.0F, -CERNIERA_Y, -CERNIERA_Z);
		this.coperchio.submit(poseStack, collector, stato.lightCoords, OverlayTexture.NO_OVERLAY, 0);
		poseStack.popPose();
	}
}
