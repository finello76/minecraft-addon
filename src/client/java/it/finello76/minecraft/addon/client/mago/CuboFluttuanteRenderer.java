package it.finello76.minecraft.addon.client.mago;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import it.finello76.minecraft.addon.mago.CuboFluttuanteBlockEntity;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.MovingBlockRenderState;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Disegna un cubo sollevato: parte dal suo posto, vola fino a un punto della cupola intorno al mago (piu' o meno dalla parte dove
 * sta il cubo, a un'altezza a caso ma sempre la stessa) e li' dondola piano. Quando il mago se ne va, fa la strada al contrario.
 */
public class CuboFluttuanteRenderer implements BlockEntityRenderer<CuboFluttuanteBlockEntity, CuboFluttuanteRenderer.Stato> {
	private static final double RAGGIO = 3.9;

	public static class Stato extends BlockEntityRenderState {
		public final MovingBlockRenderState cubo = new MovingBlockRenderState();
		public boolean visibile;
		/** Il centro del cubo (o di quello su cui e' appoggiata la pianta), rispetto alla sua casella. */
		public Vec3 centro = Vec3.ZERO;
		public int carico;
		public float scala;
		public float giro;
		public float pendenza;
	}

	@Override
	public Stato createRenderState() {
		return new Stato();
	}

	@Override
	public void extractRenderState(final CuboFluttuanteBlockEntity cubo, final Stato stato, final float partialTicks, final Vec3 camera,
		final ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
		BlockEntityRenderer.super.extractRenderState(cubo, stato, partialTicks, camera, breakProgress);
		stato.visibile = false;
		if (!(cubo.getLevel() instanceof ClientLevel level) || cubo.blocco().isAir()) {
			return;
		}
		BlockPos pos = cubo.getBlockPos();
		BlockPos base = pos.below(cubo.carico());
		Vec3 casa = Vec3.atCenterOf(base);
		float alzata = cubo.alzata(partialTicks);
		// numeri a caso, ma sempre gli stessi per lo stesso cubo
		long seme = Mth.getSeed(base);
		float caso1 = (seme & 0xFF) / 255.0F;
		float caso2 = (seme >> 8 & 0xFF) / 255.0F;
		float caso3 = (seme >> 16 & 0xFF) / 255.0F;
		float tempo = level.getGameTime() % 24000L + partialTicks;

		Vec3 mago = mago(cubo, level, partialTicks);
		Vec3 posto = casa.add(0.0, 2.0, 0.0);
		if (mago != null) {
			double angolo = Math.atan2(casa.z - mago.z, casa.x - mago.x) + (caso3 - 0.5) * 0.6;
			double alto = 0.08 + 0.9 * caso1;
			double largo = Math.sqrt(1.0 - alto * alto);
			double raggio = RAGGIO + 0.5 * caso2 - 0.25;
			posto = mago.add(Math.cos(angolo) * largo * raggio, 0.4 + alto * raggio + 0.12 * Mth.sin(tempo * 0.09F + caso3 * 6.28F), Math.sin(angolo) * largo * raggio);
		}
		Vec3 centro = casa.lerp(posto, alzata);

		stato.scala = Mth.lerp(alzata, 1.0F, cubo.ostacolo() ? 0.4F : 0.58F) * sgombra(cubo.mago(), camera, centro, alzata, partialTicks);
		stato.giro = alzata * (40.0F * Mth.sin(tempo * 0.035F + caso2 * 6.28F) + (caso1 - 0.5F) * 60.0F);
		stato.pendenza = alzata * 14.0F * Mth.sin(tempo * 0.05F + caso3 * 6.28F);
		stato.centro = centro.subtract(pos.getX(), pos.getY(), pos.getZ());
		stato.carico = cubo.carico();

		// la luce e' quella del punto dove si trova adesso
		BlockPos dove = alzata < 0.3F ? pos : BlockPos.containing(centro);
		stato.cubo.randomSeedPos = pos;
		stato.cubo.blockPos = dove;
		stato.cubo.blockState = cubo.blocco();
		stato.cubo.biome = level.getBiome(pos);
		stato.cubo.cardinalLighting = level.cardinalLighting();
		stato.cubo.lightEngine = level.getLightEngine();
		stato.visibile = true;
	}

	private static @Nullable Vec3 mago(final CuboFluttuanteBlockEntity cubo, final ClientLevel level, final float partialTicks) {
		Player player = cubo.mago() == null ? null : level.getPlayerByUUID(cubo.mago());
		if (player != null) {
			Entity chi = player.getRootVehicle();
			cubo.ultimoMago = chi.getPosition(partialTicks);
		}
		return cubo.ultimoMago;
	}

	/** In prima persona i cubi davanti al mirino si fanno piccoli, cosi' il mago vede dove va. */
	private static float sgombra(final @Nullable UUID mago, final Vec3 camera, final Vec3 centro, final float alzata, final float partialTicks) {
		Minecraft client = Minecraft.getInstance();
		if (client.player == null || !client.player.getUUID().equals(mago) || !client.options.getCameraType().isFirstPerson()) {
			return 1.0F;
		}
		double coseno = centro.subtract(camera).normalize().dot(client.player.getViewVector(partialTicks));
		float vicino = (float) Mth.clamp((coseno - 0.82) / 0.14, 0.0, 1.0);
		return 1.0F - 0.7F * vicino * alzata;
	}

	@Override
	public void submit(final Stato stato, final PoseStack poseStack, final SubmitNodeCollector collector, final CameraRenderState camera) {
		if (!stato.visibile) {
			return;
		}
		poseStack.pushPose();
		poseStack.translate(stato.centro.x, stato.centro.y, stato.centro.z);
		poseStack.rotate(Axis.YP.rotationDegrees(stato.giro));
		poseStack.rotate(Axis.XP.rotationDegrees(stato.pendenza));
		poseStack.scale(stato.scala, stato.scala, stato.scala);
		poseStack.translate(-0.5F, -0.5F + stato.carico, -0.5F);
		collector.submitMovingBlock(poseStack, stato.cubo, 0);
		poseStack.popPose();
	}

	/** I cubi volano lontano dalla loro casella: vanno disegnati anche quando la casella non e' inquadrata. */
	@Override
	public boolean shouldRenderOffScreen() {
		return true;
	}
}
