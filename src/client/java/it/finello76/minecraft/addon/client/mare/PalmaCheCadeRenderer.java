package it.finello76.minecraft.addon.client.mare;

import com.mojang.blaze3d.vertex.PoseStack;
import it.finello76.minecraft.addon.auto.Carrozzeria;
import it.finello76.minecraft.addon.mare.PalmaCheCade;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.BlockModelResolver;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

/** Disegna la palma che cade: i suoi blocchi, tutti insieme, che ruotano attorno alla base del tronco. */
public class PalmaCheCadeRenderer extends EntityRenderer<PalmaCheCade, PalmaCheCadeRenderer.Stato> {
	private static final BlockDisplayContext CONTESTO = BlockDisplayContext.create();
	/** Distanza dal centro al bordo del tronco: la palma si rovescia su quel bordo. */
	private static final float BORDO = 5.0F / 16.0F;

	private final BlockModelResolver risolutore;
	private final Map<BlockState, BlockModelRenderState> modelli = new HashMap<>();

	public PalmaCheCadeRenderer(final EntityRendererProvider.Context context) {
		super(context);
		this.risolutore = context.getBlockModelResolver();
		this.shadowRadius = 0.0F;
	}

	public static class Stato extends EntityRenderState {
		final List<Pezzo> pezzi = new ArrayList<>();
		float inclinazione;
		Vec3 verso = Vec3.ZERO;
	}

	record Pezzo(BlockModelRenderState modello, float x, float y, float z) {
	}

	@Override
	public Stato createRenderState() {
		return new Stato();
	}

	/** La palma e' molto piu' grande della sua entita': si disegna anche se la base e' fuori dallo schermo. */
	@Override
	protected boolean affectedByCulling(final PalmaCheCade entity) {
		return false;
	}

	@Override
	public void extractRenderState(final PalmaCheCade palma, final Stato stato, final float partialTicks) {
		super.extractRenderState(palma, stato, partialTicks);
		stato.inclinazione = palma.inclinazione(partialTicks);
		stato.verso = palma.verso();
		stato.pezzi.clear();
		for (Carrozzeria.Pezzo p : palma.getPezzi().pezzi()) {
			BlockModelRenderState modello = this.modelli.computeIfAbsent(p.stato(), b -> {
				BlockModelRenderState nuovo = new BlockModelRenderState();
				this.risolutore.update(nuovo, b, CONTESTO);
				return nuovo;
			});
			if (!modello.isEmpty()) {
				stato.pezzi.add(new Pezzo(modello, p.x() - 0.5F, p.y(), p.z() - 0.5F));
			}
		}
	}

	@Override
	public void submit(final Stato stato, final PoseStack poseStack, final SubmitNodeCollector collector, final CameraRenderState camera) {
		float dx = (float) stato.verso.x;
		float dz = (float) stato.verso.z;
		poseStack.pushPose();
		poseStack.translate(dx * BORDO, 0.0F, dz * BORDO);
		poseStack.rotate(new Quaternionf().rotationAxis((float) Math.toRadians(stato.inclinazione), dz, 0.0F, -dx));
		poseStack.translate(-dx * BORDO, 0.0F, -dz * BORDO);
		for (Pezzo p : stato.pezzi) {
			poseStack.pushPose();
			poseStack.translate(p.x(), p.y(), p.z());
			p.modello().submit(poseStack, collector, stato.lightCoords, OverlayTexture.NO_OVERLAY, stato.outlineColor);
			poseStack.popPose();
		}
		poseStack.popPose();
		super.submit(stato, poseStack, collector, camera);
	}
}
