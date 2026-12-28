package it.finello76.minecraft.addon.client.girevole;

import com.mojang.blaze3d.vertex.PoseStack;
import it.finello76.minecraft.addon.girevole.ModGirevole;
import it.finello76.minecraft.addon.girevole.PistoneGirevoleBlock;
import it.finello76.minecraft.addon.girevole.PistoneGirevoleBlock.Parte;
import it.finello76.minecraft.addon.girevole.PistoneGirevoleBlockEntity;
import it.finello76.minecraft.addon.girevole.Struttura;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.BlockModelResolver;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.jspecify.annotations.Nullable;

/** Disegna la testa del pistone girevole e tutto quello che gira con lei; le cabine e i sedili restano dritti. */
public class PistoneGirevoleRenderer implements BlockEntityRenderer<PistoneGirevoleBlockEntity, PistoneGirevoleRenderer.Stato> {
	private static final BlockDisplayContext CONTESTO = BlockDisplayContext.create();

	private final BlockModelResolver risolutore;
	private final Map<BlockState, BlockModelRenderState> modelli = new HashMap<>();

	public PistoneGirevoleRenderer(final BlockEntityRendererProvider.Context context) {
		this.risolutore = context.blockModelResolver();
	}

	public static void register() {
		BlockEntityRenderers.register(ModGirevole.PISTONE_GIREVOLE_BE, PistoneGirevoleRenderer::new);
		EntityRendererRegistry.register(ModGirevole.POSTO_GIREVOLE, NoopRenderer::new);
	}

	/** Un blocco: dove sta il suo centro rispetto al centro del pistone, e se ruota o resta dritto. */
	private record Disegno(BlockModelRenderState modello, Vec3 centro, boolean dritto, int luce) {
	}

	public static class Stato extends BlockEntityRenderState {
		private final List<Disegno> pezzi = new ArrayList<>();
		private Quaternionf rotazione = new Quaternionf();
	}

	@Override
	public Stato createRenderState() {
		return new Stato();
	}

	@Override
	public void extractRenderState(final PistoneGirevoleBlockEntity pistone, final Stato stato, final float partialTicks, final Vec3 camera,
		final ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
		BlockEntityRenderer.super.extractRenderState(pistone, stato, partialTicks, camera, breakProgress);
		stato.pezzi.clear();
		Level level = pistone.getLevel();
		if (level == null || !pistone.daDisegnare()) {
			return;
		}
		Direction fronte = pistone.fronte();
		double gradi = pistone.gradi(partialTicks);
		stato.rotazione = new Quaternionf().rotationAxis((float) Math.toRadians(gradi), fronte.getStepX(), fronte.getStepY(), fronte.getStepZ());
		if (pistone.gira()) {
			BlockPos davanti = pistone.getBlockPos();
			this.aggiungi(stato, pistone.getBlockState().setValue(PistoneGirevoleBlock.PARTE, Parte.TESTA), Vec3.ZERO, false, luce(level, davanti));
		}
		Struttura struttura = pistone.struttura();
		Vec3 centro = Vec3.atCenterOf(pistone.getBlockPos());
		for (Struttura.Pezzo pezzo : pistone.visibili()) {
			if (pezzo.stato().getRenderShape() == RenderShape.INVISIBLE) {
				continue;
			}
			Vec3 fermo = Vec3.atLowerCornerOf(pezzo.off());
			Vec3 adesso = struttura.posizione(fermo, pezzo.gruppo(), fronte, gradi);
			boolean dritto = pezzo.gruppo() != 0;
			this.aggiungi(stato, pezzo.stato(), dritto ? adesso : fermo, dritto, luce(level, BlockPos.containing(centro.add(adesso))));
		}
	}

	private static int luce(final Level level, final BlockPos pos) {
		return LightCoordsUtil.pack(level.getBrightness(LightLayer.BLOCK, pos), level.getBrightness(LightLayer.SKY, pos));
	}

	private void aggiungi(final Stato stato, final BlockState blocco, final Vec3 centro, final boolean dritto, final int luce) {
		BlockModelRenderState modello = this.modelli.computeIfAbsent(blocco, b -> {
			BlockModelRenderState nuovo = new BlockModelRenderState();
			this.risolutore.update(nuovo, b, CONTESTO);
			return nuovo;
		});
		if (!modello.isEmpty()) {
			stato.pezzi.add(new Disegno(modello, centro, dritto, luce));
		}
	}

	@Override
	public void submit(final Stato stato, final PoseStack poseStack, final SubmitNodeCollector collector, final CameraRenderState camera) {
		if (stato.pezzi.isEmpty()) {
			return;
		}
		poseStack.pushPose();
		poseStack.translate(0.5F, 0.5F, 0.5F);
		this.disegna(stato, true, poseStack, collector);
		poseStack.rotate(stato.rotazione);
		this.disegna(stato, false, poseStack, collector);
		poseStack.popPose();
	}

	private void disegna(final Stato stato, final boolean dritti, final PoseStack poseStack, final SubmitNodeCollector collector) {
		for (Disegno pezzo : stato.pezzi) {
			if (pezzo.dritto() == dritti) {
				poseStack.pushPose();
				poseStack.translate(pezzo.centro().x - 0.5, pezzo.centro().y - 0.5, pezzo.centro().z - 0.5);
				pezzo.modello().submit(poseStack, collector, pezzo.luce(), OverlayTexture.NO_OVERLAY, 0);
				poseStack.popPose();
			}
		}
	}

	/** Le ruote sono piu' grandi della casella del pistone: vanno disegnate anche quando il pistone non e' inquadrato. */
	@Override
	public boolean shouldRenderOffScreen() {
		return true;
	}

	@Override
	public int getViewDistance() {
		return 192;
	}
}
