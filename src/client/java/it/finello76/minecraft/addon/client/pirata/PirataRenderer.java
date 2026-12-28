package it.finello76.minecraft.addon.client.pirata;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import it.finello76.minecraft.addon.SuperPistoni;
import it.finello76.minecraft.addon.client.persona.PersonaRenderer;
import it.finello76.minecraft.addon.nave.ModNave;
import it.finello76.minecraft.addon.nave.Nave;
import it.finello76.minecraft.addon.persona.Aspetto;
import it.finello76.minecraft.addon.pirata.Pirata;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.CustomHeadLayer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.phys.Vec3;

/**
 * Disegna un pirata con gli stessi modelli delle persone (largo per i maschi, sottile per le femmine) e la pelle dipinta
 * al volo coi vestiti da pirata. Sulla nave sta in piedi; intorno al falo' sta seduto per terra.
 */
public class PirataRenderer extends MobRenderer<Pirata, PirataRenderer.Stato, HumanoidModel<PirataRenderer.Stato>> {
	private static final Map<Long, Identifier> PELLI = new HashMap<>();

	private final HumanoidModel<Stato> largo, sottile;

	public static class Stato extends HumanoidRenderState {
		public int aspetto;
		public boolean femmina;
		public boolean cappello;
		public boolean seduto;
	}

	public PirataRenderer(final EntityRendererProvider.Context context) {
		super(context, new HumanoidModel<>(context.bakeLayer(PersonaRenderer.LARGO)), 0.5F);
		this.largo = this.model;
		this.sottile = new HumanoidModel<>(context.bakeLayer(PersonaRenderer.SOTTILE));
		this.addLayer(new CustomHeadLayer<>(this, context.getModelSet(), context.getPlayerSkinRenderCache(), CustomHeadLayer.Transforms.DEFAULT));
		this.addLayer(new ItemInHandLayer<>(this));
	}

	@Override
	public Stato createRenderState() {
		return new Stato();
	}

	@Override
	public void extractRenderState(final Pirata entity, final Stato state, final float partialTicks) {
		super.extractRenderState(entity, state, partialTicks);
		HumanoidMobRenderer.extractHumanoidRenderState(entity, state, partialTicks, this.itemModelResolver);
		state.aspetto = entity.getCodiceAspetto();
		state.femmina = new Aspetto(state.aspetto).femmina;
		state.cappello = entity.getItemBySlot(EquipmentSlot.HEAD).is(ModNave.CAPPELLO_PIRATA);
		state.seduto = entity.isSeduto();
		// il modello "passeggero" e' quello con le gambe piegate
		state.isPassenger = state.seduto || entity.isPassenger() && !(entity.getVehicle() instanceof Nave);
	}

	@Override
	public Vec3 getRenderOffset(final Stato state) {
		return state.seduto ? super.getRenderOffset(state).add(0.0, -0.6, 0.0) : super.getRenderOffset(state);
	}

	@Override
	public void submit(final Stato state, final PoseStack poseStack, final SubmitNodeCollector collector, final CameraRenderState camera) {
		this.model = state.femmina ? this.sottile : this.largo;
		super.submit(state, poseStack, collector, camera);
	}

	@Override
	protected void scale(final Stato state, final PoseStack poseStack) {
		poseStack.scale(0.9375F, 0.9375F, 0.9375F); // come i giocatori
	}

	@Override
	public Identifier getTextureLocation(final Stato state) {
		return PELLI.computeIfAbsent((long) state.aspetto << 1 | (state.cappello ? 1 : 0), k -> {
			int[] px = new Aspetto(state.aspetto).dipingiPirata(state.cappello);
			NativeImage img = new NativeImage(64, 64, true);
			for (int y = 0; y < 64; y++) {
				for (int x = 0; x < 64; x++) {
					img.setPixel(x, y, px[y * 64 + x]);
				}
			}
			Identifier id = SuperPistoni.id("pirata/pelle_" + Long.toHexString(k));
			Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(id::toString, img));
			return id;
		});
	}
}
