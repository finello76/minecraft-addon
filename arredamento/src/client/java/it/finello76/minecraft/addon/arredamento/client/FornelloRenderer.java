package it.finello76.minecraft.addon.arredamento.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import it.finello76.minecraft.addon.arredamento.FornelloBlock;
import it.finello76.minecraft.addon.arredamento.FornelloBlockEntity;
import it.finello76.minecraft.addon.arredamento.MobileBlock;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Disegna il cibo dentro le padelle sui 4 fuochi (come sul falo'), girato verso il davanti del fornello. */
public class FornelloRenderer implements BlockEntityRenderer<FornelloBlockEntity, FornelloRenderer.Stato> {
	/** Altezza del fondo delle padelle (che stanno sulle griglie), in blocchi. */
	private static final float FONDO_PADELLA = 18.2F / 16;
	private static final float GRANDEZZA = 0.3F;

	public static class Stato extends BlockEntityRenderState {
		List<ItemStackRenderState> cibo = Collections.emptyList();
		Direction davanti = Direction.NORTH;
	}

	private final ItemModelResolver modelli;

	public FornelloRenderer(BlockEntityRendererProvider.Context context) {
		this.modelli = context.itemModelResolver();
	}

	@Override
	public Stato createRenderState() {
		return new Stato();
	}

	@Override
	public void extractRenderState(FornelloBlockEntity be, Stato stato, float partialTicks, Vec3 camera, ModelFeatureRenderer.@Nullable CrumblingOverlay rottura) {
		BlockEntityRenderer.super.extractRenderState(be, stato, partialTicks, camera, rottura);
		stato.davanti = be.getBlockState().getValue(MobileBlock.FACING);
		int seme = (int) be.getBlockPos().asLong();
		stato.cibo = new ArrayList<>();
		for (int i = 0; i < be.getItems().size(); i++) {
			ItemStackRenderState s = new ItemStackRenderState();
			modelli.updateForTopItem(s, be.getItems().get(i), ItemDisplayContext.FIXED, be.getLevel(), null, seme + i);
			stato.cibo.add(s);
		}
	}

	@Override
	public void submit(Stato stato, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
		for (int i = 0; i < stato.cibo.size(); i++) {
			ItemStackRenderState s = stato.cibo.get(i);
			if (s.isEmpty()) {
				continue;
			}
			pose.pushPose();
			double[] c = FornelloBlock.centro(i, stato.davanti);
			pose.translate(c[0] / 16, FONDO_PADELLA, c[1] / 16);
			// sdraiato sulla griglia, con il disegno leggibile da chi sta davanti al fornello
			pose.rotateDegrees(Axis.YP, 180 - stato.davanti.toYRot());
			pose.rotateDegrees(Axis.XP, 90.0F);
			pose.scale(GRANDEZZA, GRANDEZZA, GRANDEZZA);
			s.submit(pose, collector, stato.lightCoords, OverlayTexture.NO_OVERLAY, 0);
			pose.popPose();
		}
	}
}
