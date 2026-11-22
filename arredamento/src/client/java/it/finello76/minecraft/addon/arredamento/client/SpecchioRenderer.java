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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * I riflessi nello specchio. Minecraft non sa disegnare il mondo riflesso, ma possiamo disegnare chi sta davanti allo
 * specchio (giocatori e animali) come lo vedresti in uno specchio vero:
 * <ol>
 * <li>lo si ribalta dall'altra parte della superficie (destra e sinistra si scambiano, come nello specchio);</li>
 * <li>lo si rimpicciolisce verso gli occhi di chi guarda, cosi' sembra lontano il doppio, come un vero riflesso;</li>
 * <li>lo si schiaccia sulla superficie, appena davanti al vetro, perche' dietro lo specchio c'e' il muro che lo
 * nasconderebbe.</li>
 * </ol>
 * Visto da chi guarda, il risultato e' quasi uguale a un riflesso vero. Ogni figura la disegna un solo blocco di
 * specchio: quello su cui cade la sua testa (o, se la testa e' fuori dallo specchio, il petto, la pancia, le ginocchia).
 */
public class SpecchioRenderer implements BlockEntityRenderer<SpecchioBlockEntity, SpecchioRenderer.Stato> {
	/** Fin dove arrivano i riflessi, in blocchi. */
	private static final double PORTATA = 10;
	/** Quanto resta "spessa" la figura schiacciata (rispetto a quella rimpicciolita). */
	private static final double SCHIACCIA = 0.15;

	record Riflesso(EntityRenderState stato, double x, double y, double z, float tx, float ty, float tz, float sx, float sy, float sz) {
	}

	public static class Stato extends BlockEntityRenderState {
		final List<Riflesso> riflessi = new ArrayList<>();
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
	public boolean shouldRenderOffScreen() {
		// la figura riflessa puo' uscire dal blocco
		return true;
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
		Direction davanti = be.getBlockState().getValue(MobileBlock.FACING);
		Direction.Axis asse = davanti.getAxis();
		int s = davanti.getAxisDirection().getStep();
		// piano della superficie, nelle coordinate del blocco (0..1) lungo l'asse
		double q = 0.5 - s * (8 - (16 - SpecchioBlock.SUPERFICIE)) / 16;
		Vec3 c = camera.subtract(Vec3.atLowerCornerOf(pos));
		double dC = s * (c.get(asse) - q);
		if (dC < 0.05) {
			return; // chi guarda sta dietro lo specchio
		}
		// chi sta dietro lo specchio lo scarta il controllo su dV qui sotto
		for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(pos).inflate(PORTATA), e -> !e.isInvisible() && !e.isSpectator())) {
			Vec3 p = e.getPosition(partialTicks).subtract(Vec3.atLowerCornerOf(pos));
			double dV = s * (p.get(asse) - q);
			if (dV < 0.1 || dV > PORTATA) {
				continue;
			}
			double t = dC / (dC + dV);
			if (!tocca(level, pos, davanti, asse, q, c, p, t, e)) {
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
			float tx = (float) (asse == Direction.Axis.X ? ta : c.x * (1 - t));
			float tz = (float) (asse == Direction.Axis.Z ? ta : c.z * (1 - t));
			float ty = (float) (c.y * (1 - t));
			float sx = (float) (asse == Direction.Axis.X ? sa : t);
			float sz = (float) (asse == Direction.Axis.Z ? sa : t);
			stato.riflessi.add(new Riflesso(st, p.x, p.y, p.z, tx, ty, tz, sx, (float) t, sz));
		}
	}

	/**
	 * Vero se questa figura la deve disegnare proprio questo blocco: il primo punto (testa, petto, pancia, ginocchia)
	 * che, visto da chi guarda, cade su uno specchio, deve cadere su questo.
	 */
	private static boolean tocca(Level level, BlockPos pos, Direction davanti, Direction.Axis asse, double q, Vec3 c, Vec3 p, double t, LivingEntity e) {
		double[] altezze = { e.getEyeHeight(), e.getBbHeight() * 0.75, e.getBbHeight() * 0.5, e.getBbHeight() * 0.25 };
		for (double h : altezze) {
			// punto riflesso dietro lo specchio, poi portato sulla superficie lungo la linea verso l'occhio
			double vx = p.x, vy = p.y + h, vz = p.z;
			if (asse == Direction.Axis.X) {
				vx = 2 * q - vx;
			} else {
				vz = 2 * q - vz;
			}
			double sx = c.x + (vx - c.x) * t, sy = c.y + (vy - c.y) * t, sz = c.z + (vz - c.z) * t;
			if (asse == Direction.Axis.X) {
				sx = q;
			} else {
				sz = q;
			}
			BlockPos dove = pos.offset((int) Math.floor(sx), (int) Math.floor(sy), (int) Math.floor(sz));
			if (SpecchioBlock.uguale(level, dove, davanti)) {
				return dove.equals(pos);
			}
		}
		return false;
	}

	@Override
	public void submit(Stato stato, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
		for (Riflesso r : stato.riflessi) {
			pose.pushPose();
			pose.translate(r.tx, r.ty, r.tz);
			pose.scale(r.sx, r.sy, r.sz);
			entita.submit(r.stato, camera, r.x, r.y, r.z, pose, collector);
			pose.popPose();
		}
	}
}
