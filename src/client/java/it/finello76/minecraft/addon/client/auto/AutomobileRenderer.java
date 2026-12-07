package it.finello76.minecraft.addon.client.auto;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import it.finello76.minecraft.addon.auto.Automobile;
import it.finello76.minecraft.addon.auto.Carrozzeria;
import it.finello76.minecraft.addon.auto.PezzoAutoBlock;
import it.finello76.minecraft.addon.auto.PezzoAutoBlock.Parte;
import it.finello76.minecraft.addon.auto.PezzoAutoBlock.Tipo;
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
import net.minecraft.core.BlockPos;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Disegna la macchina in viaggio: ogni blocco al suo posto, ruotato come la macchina. Le ruote girano mentre la
 * macchina va, il volante sterza e i pulsanti si abbassano quando si va avanti o indietro.
 */
public class AutomobileRenderer extends EntityRenderer<Automobile, AutomobileRenderer.Stato> {
	private static final BlockDisplayContext CONTESTO = BlockDisplayContext.create();
	/** Inclinazione del volante (gradi), uguale a quella del modello. */
	private static final float INCLINAZIONE_VOLANTE = 30.0F;
	/** Centro del volante nel modello del blocco (in pixel). */
	/** Altezza del centro della ruota nel modello (10 pixel), dove passa l'asse attorno a cui gira. */
	private static final float CENTRO_RUOTA = 10.0F / 16.0F;
	private static final Vector3f CENTRO_VOLANTE = new Vector3f(8.0F / 16.0F, 18.0F / 16.0F, 3.0F / 16.0F);

	private final BlockModelResolver risolutore;
	/** Un modello pronto per ogni stato di blocco (le macchine usano quasi sempre gli stessi blocchi). */
	private final Map<BlockState, BlockModelRenderState> modelli = new HashMap<>();

	public AutomobileRenderer(final EntityRendererProvider.Context context) {
		super(context);
		this.risolutore = context.getBlockModelResolver();
		this.shadowRadius = 0.0F;
	}

	public static class Stato extends EntityRenderState {
		public final List<Pezzo> pezzi = new ArrayList<>();
		public float yRot;
		public float giroRuote;
		public float sterzo;
		/** Solo per le navi: dondolio sulle onde (gradi di rollio e beccheggio, altezza dell'onda). */
		public float rollio;
		public float beccheggio;
		public float onda;
	}

	/** Un blocco da disegnare: {@code gira} 0 = fermo, 1 = ruota che rotola, 2 = volante che sterza. */
	public record Pezzo(BlockModelRenderState modello, float x, int y, float z, int luce, int gira) {
	}

	@Override
	public Stato createRenderState() {
		return new Stato();
	}

	@Override
	public void extractRenderState(final Automobile auto, final Stato stato, final float partialTicks) {
		super.extractRenderState(auto, stato, partialTicks);
		stato.yRot = auto.getYRot(partialTicks);
		stato.giroRuote = auto.giroRuote(partialTicks);
		stato.sterzo = auto.sterzo(partialTicks);
		if (auto instanceof it.finello76.minecraft.addon.nave.Nave nave) {
			stato.rollio = nave.rollio(partialTicks);
			stato.beccheggio = nave.beccheggio(partialTicks);
			stato.onda = nave.onda(partialTicks);
		} else {
			stato.rollio = 0.0F;
			stato.beccheggio = 0.0F;
			stato.onda = 0.0F;
		}
		stato.pezzi.clear();

		Level level = auto.level();
		Vec3 posizione = auto.getPosition(partialTicks);
		for (Carrozzeria.Pezzo pezzo : auto.getCarrozzeria().pezzi()) {
			Vec3 off = auto.ruota(pezzo.x(), pezzo.y() + 0.5, pezzo.z(), stato.yRot);
			BlockPos pos = BlockPos.containing(posizione.add(off));
			int luce = LightCoordsUtil.pack(level.getBrightness(LightLayer.BLOCK, pos), level.getBrightness(LightLayer.SKY, pos));
			BlockState blocco = pezzo.stato();
			if (blocco.getBlock() instanceof PezzoAutoBlock parte) {
				Tipo tipo = parte.tipo();
				this.aggiungi(stato, blocco.setValue(PezzoAutoBlock.PARTE, Parte.BASE), pezzo, luce, 0);
				this.aggiungi(stato, blocco.setValue(PezzoAutoBlock.PARTE, Parte.MOBILE), pezzo, luce, tipo == Tipo.RUOTA ? 1 : 2);
			} else if (blocco.getRenderShape() != RenderShape.INVISIBLE) {
				this.aggiungi(stato, blocco, pezzo, luce, 0);
			}
		}
	}

	private void aggiungi(final Stato stato, final BlockState blocco, final Carrozzeria.Pezzo pezzo, final int luce, final int gira) {
		BlockModelRenderState modello = this.modelli.computeIfAbsent(blocco, b -> {
			BlockModelRenderState nuovo = new BlockModelRenderState();
			this.risolutore.update(nuovo, b, CONTESTO);
			return nuovo;
		});
		if (!modello.isEmpty()) {
			stato.pezzi.add(new Pezzo(modello, pezzo.x(), pezzo.y(), pezzo.z(), luce, gira));
		}
	}

	@Override
	public void submit(final Stato stato, final PoseStack poseStack, final SubmitNodeCollector collector, final CameraRenderState camera) {
		poseStack.pushPose();
		poseStack.rotate(Axis.YP.rotationDegrees(-stato.yRot));
		if (stato.rollio != 0.0F || stato.onda != 0.0F) {
			poseStack.translate(0.0F, stato.onda, 0.0F);
			poseStack.rotate(Axis.ZP.rotationDegrees(stato.rollio));
			poseStack.rotate(Axis.XP.rotationDegrees(stato.beccheggio));
		}
		Quaternionf rotolo = Axis.XP.rotation(stato.giroRuote);
		Vector3f asseVolante = new Vector3f(0.0F, 0.0F, 1.0F).rotateX((float) Math.toRadians(INCLINAZIONE_VOLANTE));
		Quaternionf sterzata = new Quaternionf().rotationAxis((float) Math.toRadians(-stato.sterzo * 100.0F), asseVolante);
		for (Pezzo pezzo : stato.pezzi) {
			poseStack.pushPose();
			poseStack.translate(pezzo.x() - 0.5F, pezzo.y(), pezzo.z() - 0.5F);
			if (pezzo.gira() == 1) {
				poseStack.translate(0.5F, CENTRO_RUOTA, 0.5F);
				poseStack.rotate(rotolo);
				poseStack.translate(-0.5F, -CENTRO_RUOTA, -0.5F);
			} else if (pezzo.gira() == 2) {
				poseStack.translate(CENTRO_VOLANTE.x, CENTRO_VOLANTE.y, CENTRO_VOLANTE.z);
				poseStack.rotate(sterzata);
				poseStack.translate(-CENTRO_VOLANTE.x, -CENTRO_VOLANTE.y, -CENTRO_VOLANTE.z);
			}
			pezzo.modello().submit(poseStack, collector, pezzo.luce(), OverlayTexture.NO_OVERLAY, stato.outlineColor);
			poseStack.popPose();
		}
		poseStack.popPose();
		super.submit(stato, poseStack, collector, camera);
	}
}
