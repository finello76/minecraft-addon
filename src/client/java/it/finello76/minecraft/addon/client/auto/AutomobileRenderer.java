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

	/** Per le navi: un cubo invisibile che nasconde il mare dentro lo scafo (come la "toppa" delle barche di Minecraft). */
	public static final net.minecraft.client.model.geom.ModelLayerLocation MASCHERA = new net.minecraft.client.model.geom.ModelLayerLocation(
		it.finello76.minecraft.addon.SuperPistoni.id("nave_maschera_acqua"), "main");
	private static final net.minecraft.resources.Identifier TEXTURE_MASCHERA = it.finello76.minecraft.addon.SuperPistoni.id("textures/block/nave_scafo_legno.png");
	private final net.minecraft.client.model.Model.Simple maschera;

	private final BlockModelResolver risolutore;
	/** Per disegnare le cornici e i quadri appesi, con i disegni di Minecraft. */
	private final net.minecraft.client.renderer.entity.EntityRenderDispatcher disegnatore;
	/** Un modello pronto per ogni stato di blocco (le macchine usano quasi sempre gli stessi blocchi). */
	private final Map<BlockState, BlockModelRenderState> modelli = new HashMap<>();

	public AutomobileRenderer(final EntityRendererProvider.Context context) {
		super(context);
		this.risolutore = context.getBlockModelResolver();
		this.disegnatore = context.getEntityRenderDispatcher();
		this.maschera = new net.minecraft.client.model.Model.Simple(context.bakeLayer(MASCHERA), t -> net.minecraft.client.renderer.rendertype.RenderTypes.waterMask());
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
		/** Le caselle della nave dove nascondere il mare {x, y, z}. */
		public java.util.List<float[]> maschera = java.util.List.of();
		/** Le cornici e i quadri appesi, ciascuno con la sua posizione nel sistema della macchina. */
		public final List<Disegno> appesi = new ArrayList<>();
	}

	/** Un blocco da disegnare: {@code gira} 0 = fermo, 1 = ruota che rotola, 2 = volante che sterza. */
	public record Pezzo(BlockModelRenderState modello, float x, int y, float z, int luce, int gira) {
	}

	/** Una cornice o un quadro da disegnare: come lo disegna Minecraft, nel punto (x, y, z) della macchina. */
	public record Disegno(EntityRenderState stato, double x, double y, double z) {
	}

	/** Il cubo della maschera: un blocco intero, un pelo piu' alto (l'acqua non spunta quando la nave dondola). */
	public static net.minecraft.client.model.geom.builders.LayerDefinition createMaschera() {
		net.minecraft.client.model.geom.builders.MeshDefinition mesh = new net.minecraft.client.model.geom.builders.MeshDefinition();
		mesh.getRoot().addOrReplaceChild("maschera",
			net.minecraft.client.model.geom.builders.CubeListBuilder.create().addBox(0.0F, 0.0F, 0.0F, 16.0F, 17.0F, 16.0F),
			net.minecraft.client.model.geom.PartPose.ZERO);
		return net.minecraft.client.model.geom.builders.LayerDefinition.create(mesh, 0, 0);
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
			stato.maschera = nave.maschera();
		} else {
			stato.rollio = 0.0F;
			stato.beccheggio = 0.0F;
			stato.onda = 0.0F;
			stato.maschera = java.util.List.of();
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

		// le cornici e i quadri: entita' finte, messe nel blocco del mondo dove sono adesso (per la luce) ma girate come
		// nel sistema della macchina, e disegnate da Minecraft
		stato.appesi.clear();
		List<it.finello76.minecraft.addon.auto.Appeso> appesi = auto.appesi();
		List<net.minecraft.world.entity.Entity> finti = auto.appesiFinti();
		for (int i = 0; i < appesi.size() && i < finti.size(); i++) {
			net.minecraft.world.entity.Entity finto = finti.get(i);
			if (finto == null) {
				continue;
			}
			it.finello76.minecraft.addon.auto.Appeso appeso = appesi.get(i);
			BlockPos pos = BlockPos.containing(posizione.add(auto.ruota(appeso.x(), appeso.y() + 0.5, appeso.z(), stato.yRot)));
			finto.setPos(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
			Vec3 dentro = finto.position().subtract(pos.getX(), pos.getY(), pos.getZ());
			EntityRenderState disegno = this.disegnatore.extractEntity(finto, partialTicks);
			int luce = LightCoordsUtil.pack(level.getBrightness(LightLayer.BLOCK, pos), level.getBrightness(LightLayer.SKY, pos));
			disegno.lightCoords = luce;
			if (disegno instanceof net.minecraft.client.renderer.entity.state.PaintingRenderState quadro) {
				java.util.Arrays.fill(quadro.lightCoordsPerBlock, luce);
			}
			stato.appesi.add(new Disegno(disegno, appeso.x() - 0.5 + dentro.x, appeso.y() + dentro.y, appeso.z() - 0.5 + dentro.z));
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
		for (Disegno appeso : stato.appesi) {
			this.disegnatore.submit(appeso.stato(), camera, appeso.x(), appeso.y(), appeso.z(), poseStack, collector);
		}
		for (float[] casella : stato.maschera) {
			poseStack.pushPose();
			poseStack.translate(casella[0] - 0.5F, casella[1], casella[2] - 0.5F);
			collector.submitModel(this.maschera, net.minecraft.util.Unit.INSTANCE, poseStack, TEXTURE_MASCHERA, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0);
			poseStack.popPose();
		}
		poseStack.popPose();
		super.submit(stato, poseStack, collector, camera);
	}
}
