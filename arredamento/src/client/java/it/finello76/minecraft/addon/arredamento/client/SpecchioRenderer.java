package it.finello76.minecraft.addon.arredamento.client;

import com.mojang.blaze3d.vertex.PoseStack;
import it.finello76.minecraft.addon.arredamento.MobileBlock;
import it.finello76.minecraft.addon.arredamento.SpecchioBlock;
import it.finello76.minecraft.addon.arredamento.SpecchioBlockEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * I riflessi nello specchio. Minecraft non sa disegnare il mondo riflesso, ma possiamo disegnare chi sta davanti allo
 * specchio (giocatori e animali) come lo vedresti in uno specchio vero:
 * <ol>
 * <li>lo si ribalta dall'altra parte della superficie (destra e sinistra si scambiano, come nello specchio);</li>
 * <li>lo si rimpicciolisce verso gli occhi di chi guarda, cosi' sembra lontano il doppio, come un vero riflesso;</li>
 * <li>lo si schiaccia sulla superficie, appena davanti al vetro, perche' dietro lo specchio c'e' il muro che lo
 * nasconderebbe;</li>
 * <li>lo si ritaglia sul vetro (SpecchioRitaglio): fuori dallo specchio il riflesso non si vede.</li>
 * </ol>
 * Visto da chi guarda, il risultato e' quasi uguale a un riflesso vero. Ogni blocco di specchio disegna il pezzo di
 * figura che cade sul suo vetro: cosi' gli specchi uniti, di qualunque forma, mostrano la figura intera senza buchi.
 */
public class SpecchioRenderer implements BlockEntityRenderer<SpecchioBlockEntity, SpecchioRenderer.Stato> {
	/** Fin dove arrivano i riflessi, in blocchi. */
	private static final double PORTATA = 10;
	/** Quanto resta "spessa" la figura schiacciata (rispetto a quella rimpicciolita). */
	private static final double SCHIACCIA = 0.15;
	/** Larghezza della cornice, che copre il vetro sui lati non uniti a un altro specchio. */
	private static final float CORNICE = 1 / 16f;

	record Riflesso(EntityRenderState stato, double x, double y, double z, float tx, float ty, float tz, float sx, float sy, float sz) {
	}

	public static class Stato extends BlockEntityRenderState {
		final List<Riflesso> riflessi = new ArrayList<>();
		/** Occhio di chi guarda e angoli del vetro (in giro), nelle coordinate del blocco. */
		final Vector3f occhio = new Vector3f();
		final Vector3f[] vetro = { new Vector3f(), new Vector3f(), new Vector3f(), new Vector3f() };
	}

	private final EntityRenderDispatcher entita;

	public SpecchioRenderer(BlockEntityRendererProvider.Context context) {
		this.entita = context.entityRenderer();
	}

	@Override
	public Stato createRenderState() {
		return new Stato();
	}

	@Override
	public void extractRenderState(SpecchioBlockEntity be, Stato stato, float partialTicks, Vec3 camera, ModelFeatureRenderer.@Nullable CrumblingOverlay rottura) {
		BlockEntityRenderer.super.extractRenderState(be, stato, partialTicks, camera, rottura);
		stato.riflessi.clear();
		Level level = be.getLevel();
		if (level == null) {
			return;
		}
		BlockPos pos = be.getBlockPos();
		BlockState blocco = be.getBlockState();
		Direction davanti = blocco.getValue(MobileBlock.FACING);
		Direction.Axis asse = davanti.getAxis();
		boolean suX = asse == Direction.Axis.X;
		int s = davanti.getAxisDirection().getStep();
		// piano della superficie, nelle coordinate del blocco (0..1) lungo l'asse
		double q = 0.5 - s * (8 - (16 - SpecchioBlock.SUPERFICIE)) / 16;
		Vec3 c = camera.subtract(Vec3.atLowerCornerOf(pos));
		double dC = s * (c.get(asse) - q);
		if (dC < 0.05) {
			return; // chi guarda sta dietro lo specchio
		}
		// il vetro di questo blocco: "u" e' la coordinata orizzontale lungo il muro; dove c'e' la cornice il vetro finisce prima
		boolean sxInBasso = davanti.getCounterClockWise().getAxisDirection().getStep() < 0;
		boolean unitoU0 = blocco.getValue(sxInBasso ? SpecchioBlock.SX : SpecchioBlock.DX);
		boolean unitoU1 = blocco.getValue(sxInBasso ? SpecchioBlock.DX : SpecchioBlock.SX);
		float u0 = unitoU0 ? 0 : CORNICE, u1 = unitoU1 ? 1 : 1 - CORNICE;
		float y0 = blocco.getValue(SpecchioBlock.DOWN) ? 0 : CORNICE, y1 = blocco.getValue(SpecchioBlock.UP) ? 1 : 1 - CORNICE;
		float[][] giro = { { u0, y0 }, { u1, y0 }, { u1, y1 }, { u0, y1 } };
		for (int i = 0; i < 4; i++) {
			stato.vetro[i].set(suX ? (float) q : giro[i][0], giro[i][1], suX ? giro[i][0] : (float) q);
		}
		stato.occhio.set((float) c.x, (float) c.y, (float) c.z);
		double cu = suX ? c.z : c.x;
		// chi sta dietro lo specchio lo scarta il controllo su dV qui sotto
		for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(pos).inflate(PORTATA), e -> !e.isInvisible() && !e.isSpectator())) {
			Vec3 p = e.getPosition(partialTicks).subtract(Vec3.atLowerCornerOf(pos));
			double dV = s * (p.get(asse) - q);
			if (dV < 0.1 || dV > PORTATA) {
				continue;
			}
			double t = dC / (dC + dV);
			// la figura (con un po' di margine per braccia e oggetti in mano), vista da chi guarda, cade su questo vetro?
			double pu = suX ? p.z : p.x, largo = e.getBbWidth() / 2 + 0.6;
			double tVicino = dC / (dC + Math.max(dV - largo, 0.01)), tLontano = dC / (dC + dV + largo);
			double minU = Double.MAX_VALUE, maxU = -Double.MAX_VALUE, minY = Double.MAX_VALUE, maxY = -Double.MAX_VALUE;
			for (double tt : new double[] { tVicino, tLontano }) {
				for (double du : new double[] { -largo, largo }) {
					double u = cu + (pu + du - cu) * tt;
					minU = Math.min(minU, u);
					maxU = Math.max(maxU, u);
				}
				for (double dy : new double[] { -0.3, e.getBbHeight() + 0.6 }) {
					double y = c.y + (p.y + dy - c.y) * tt;
					minY = Math.min(minY, y);
					maxY = Math.max(maxY, y);
				}
			}
			if (maxU < u0 || minU > u1 || maxY < y0 || minY > y1) {
				continue;
			}
			EntityRenderState st = entita.extractEntity(e, partialTicks);
			st.nameTag = null;
			st.shadowRadius = 0;
			st.shadowPieces.clear();
			st.outlineColor = 0;
			// trasformazione (vedi sopra): sugli assi del muro rimpicciolisce verso l'occhio, sull'asse dello specchio
			// ribalta, rimpicciolisce e schiaccia, lasciando la figura appena davanti alla superficie
			double spessore = (e.getBbWidth() / 2 + 0.4) * t * SCHIACCIA;
			double scost = spessore + 0.004;
			double sa = -SCHIACCIA * t;
			double ta = q + s * scost + SCHIACCIA * (c.get(asse) * (1 - t) + 2 * t * q - q);
			float tx = (float) (suX ? ta : c.x * (1 - t));
			float tz = (float) (suX ? c.z * (1 - t) : ta);
			float ty = (float) (c.y * (1 - t));
			float sx = (float) (suX ? sa : t);
			float sz = (float) (suX ? t : sa);
			stato.riflessi.add(new Riflesso(st, p.x, p.y, p.z, tx, ty, tz, sx, (float) t, sz));
		}
	}

	@Override
	public void submit(Stato stato, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
		if (stato.riflessi.isEmpty()) {
			return;
		}
		// i piani di taglio nelle coordinate in cui arriveranno i vertici
		Matrix4f m = pose.last().pose();
		Vector3f[] angoli = new Vector3f[4];
		for (int i = 0; i < 4; i++) {
			angoli[i] = m.transformPosition(stato.vetro[i], new Vector3f());
		}
		float[][] piani = SpecchioRitaglio.piani(m.transformPosition(stato.occhio, new Vector3f()), angoli);
		SubmitNodeCollector ritagliato = SpecchioRitaglio.raccoglitore(collector, piani);
		for (Riflesso r : stato.riflessi) {
			pose.pushPose();
			pose.translate(r.tx, r.ty, r.tz);
			pose.scale(r.sx, r.sy, r.sz);
			entita.submit(r.stato, camera, r.x, r.y, r.z, pose, ritagliato);
			pose.popPose();
		}
	}
}
