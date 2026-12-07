package it.finello76.minecraft.addon.client.persona;

import com.mojang.blaze3d.platform.NativeImage;
import it.finello76.minecraft.addon.SuperPistoni;
import it.finello76.minecraft.addon.persona.Aspetto;
import it.finello76.minecraft.addon.persona.Persona;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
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
import com.mojang.blaze3d.vertex.PoseStack;

/**
 * Disegna una persona col modello del giocatore: braccia larghe (come Steve) per i maschi, sottili (come Alex) per le
 * femmine, e il modello da bambino (testa grande) per i bambini. La pelle si dipinge al volo dal suo {@link Aspetto} e
 * si tiene da parte: persone uguali usano la stessa texture.
 */
public class PersonaRenderer extends MobRenderer<Persona, PersonaRenderer.Stato, HumanoidModel<PersonaRenderer.Stato>> {
	public static final ModelLayerLocation LARGO = new ModelLayerLocation(SuperPistoni.id("persona"), "largo");
	public static final ModelLayerLocation SOTTILE = new ModelLayerLocation(SuperPistoni.id("persona"), "sottile");
	public static final ModelLayerLocation LARGO_BAMBINO = new ModelLayerLocation(SuperPistoni.id("persona"), "largo_bambino");
	public static final ModelLayerLocation SOTTILE_BAMBINO = new ModelLayerLocation(SuperPistoni.id("persona"), "sottile_bambino");

	private static final Map<Integer, Identifier> PELLI = new HashMap<>();

	private final HumanoidModel<Stato> largo, sottile, largoBambino, sottileBambino;

	public static class Stato extends HumanoidRenderState {
		public int aspetto;
		public boolean femmina;
	}

	public PersonaRenderer(final EntityRendererProvider.Context context) {
		super(context, new HumanoidModel<>(context.bakeLayer(LARGO)), 0.5F);
		this.largo = this.model;
		this.sottile = new HumanoidModel<>(context.bakeLayer(SOTTILE));
		this.largoBambino = new HumanoidModel<>(context.bakeLayer(LARGO_BAMBINO));
		this.sottileBambino = new HumanoidModel<>(context.bakeLayer(SOTTILE_BAMBINO));
		this.addLayer(new CustomHeadLayer<>(this, context.getModelSet(), context.getPlayerSkinRenderCache(), CustomHeadLayer.Transforms.DEFAULT));
		this.addLayer(new ItemInHandLayer<>(this));
	}

	@Override
	public Stato createRenderState() {
		return new Stato();
	}

	@Override
	public void extractRenderState(final Persona entity, final Stato state, final float partialTicks) {
		super.extractRenderState(entity, state, partialTicks);
		HumanoidMobRenderer.extractHumanoidRenderState(entity, state, partialTicks, this.itemModelResolver);
		state.aspetto = entity.getCodiceAspetto() == -1 ? entity.getId() : entity.getCodiceAspetto();
		state.femmina = new Aspetto(state.aspetto).femmina;
	}

	@Override
	public void submit(final Stato state, final PoseStack poseStack, final SubmitNodeCollector collector, final CameraRenderState camera) {
		this.model = state.isBaby ? (state.femmina ? this.sottileBambino : this.largoBambino) : (state.femmina ? this.sottile : this.largo);
		super.submit(state, poseStack, collector, camera);
	}

	@Override
	protected void scale(final Stato state, final PoseStack poseStack) {
		// come i giocatori (il modello e' alto 32 pixel = 1.8 blocchi)
		poseStack.scale(0.9375F, 0.9375F, 0.9375F);
	}

	@Override
	public Identifier getTextureLocation(final Stato state) {
		return pelle(state.aspetto);
	}

	/** La texture della pelle di questo aspetto (la dipinge la prima volta). */
	public static Identifier pelle(final int codice) {
		return PELLI.computeIfAbsent(codice, c -> {
			int[] px = new Aspetto(c).dipingi();
			NativeImage img = new NativeImage(64, 64, true);
			for (int y = 0; y < 64; y++) {
				for (int x = 0; x < 64; x++) {
					img.setPixel(x, y, px[y * 64 + x]);
				}
			}
			Identifier id = SuperPistoni.id("persona/pelle_" + Integer.toHexString(c));
			Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(id::toString, img));
			return id;
		});
	}
}
