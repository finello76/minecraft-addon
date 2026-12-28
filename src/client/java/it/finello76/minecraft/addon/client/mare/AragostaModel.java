package it.finello76.minecraft.addon.client.mare;

import it.finello76.minecraft.addon.SuperPistoni;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** L'aragosta (texture 64x64, vedi tools/GenMare.java): antenne lunghe, chele grandi e la coda a ventaglio che sbatte. */
public class AragostaModel extends EntityModel<MareRenderState> {
	public static final ModelLayerLocation LAYER = new ModelLayerLocation(SuperPistoni.id("aragosta"), "main");

	private final ModelPart corpo;
	private final ModelPart antennaDx;
	private final ModelPart antennaSx;
	private final ModelPart chelaDx;
	private final ModelPart chelaSx;
	private final ModelPart coda1;
	private final ModelPart coda2;
	private final ModelPart ventaglio;
	private final Zampe zampe;

	public AragostaModel(final ModelPart root) {
		super(root);
		this.corpo = root.getChild("corpo");
		this.antennaDx = this.corpo.getChild("antenna_dx");
		this.antennaSx = this.corpo.getChild("antenna_sx");
		this.chelaDx = this.corpo.getChild("chela_dx");
		this.chelaSx = this.corpo.getChild("chela_sx");
		this.coda1 = this.corpo.getChild("coda1");
		this.coda2 = this.coda1.getChild("coda2");
		this.ventaglio = this.coda2.getChild("ventaglio");
		this.zampe = new Zampe(this.corpo, 4);
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition corpo = mesh.getRoot().addOrReplaceChild("corpo", CubeListBuilder.create()
			.texOffs(0, 0).addBox(-2.5F, -2.5F, -6.0F, 5.0F, 4.0F, 8.0F)
			.texOffs(32, 24).addBox(-0.5F, -2.2F, -8.0F, 1.0F, 1.0F, 2.0F)
			.texOffs(52, 14).addBox(-2.7F, -2.8F, -6.4F, 1.0F, 1.0F, 1.0F)
			.texOffs(52, 14).addBox(1.7F, -2.8F, -6.4F, 1.0F, 1.0F, 1.0F),
			PartPose.offset(0.0F, 20.5F, 0.0F));
		for (int lato : new int[] { -1, 1 }) {
			corpo.addOrReplaceChild(lato < 0 ? "antenna_dx" : "antenna_sx",
				CubeListBuilder.create().texOffs(0, 24).addBox(-0.5F, -0.5F, -11.0F, 1.0F, 1.0F, 11.0F, new CubeDeformation(-0.3F)),
				PartPose.offsetAndRotation(1.2F * lato, -1.0F, -5.8F, -0.6F, -0.4F * lato, 0.0F));
			Zampe.aggiungiChela(corpo, lato < 0 ? "chela_dx" : "chela_sx", lato, 2.0F, 0.6F, -4.5F, 4, 0, 14, 6, 14, 14, 34, 14);
		}
		PartDefinition coda1 = corpo.addOrReplaceChild("coda1", CubeListBuilder.create().texOffs(28, 0).addBox(-2.0F, -1.5F, 0.0F, 4.0F, 3.0F, 3.0F),
			PartPose.offset(0.0F, -0.4F, 1.8F));
		PartDefinition coda2 = coda1.addOrReplaceChild("coda2",
			CubeListBuilder.create().texOffs(44, 0).addBox(-2.0F, -1.5F, 0.0F, 4.0F, 3.0F, 3.0F, new CubeDeformation(-0.2F)), PartPose.offset(0.0F, 0.2F, 2.7F));
		PartDefinition ventaglio = coda2.addOrReplaceChild("ventaglio", CubeListBuilder.create().texOffs(28, 8).addBox(-1.5F, -0.5F, 0.0F, 3.0F, 1.0F, 4.0F),
			PartPose.offset(0.0F, 0.4F, 2.6F));
		for (int lato : new int[] { -1, 1 }) {
			ventaglio.addOrReplaceChild("lato" + lato, CubeListBuilder.create().texOffs(44, 8).addBox(-1.5F, -0.4F, 0.0F, 3.0F, 1.0F, 3.0F),
				PartPose.offsetAndRotation(1.3F * lato, 0.0F, 0.4F, 0.0F, 0.7F * lato, 0.0F));
		}
		Zampe.aggiungi(corpo, 4, 2.2F, 0.7F, -3.0F, 1.4F, 3, 5, 52, 18, 26, 24);
		return LayerDefinition.create(mesh, 64, 64);
	}

	@Override
	public void setupAnim(final MareRenderState state) {
		super.setupAnim(state);
		float age = state.ageInTicks;
		float velocita = Math.min(state.walkAnimationSpeed * 2.0F, 1.0F);
		this.zampe.cammina(state.walkAnimationPos, velocita, false);
		this.corpo.y += Mth.sin(age * 0.1F) * 0.15F;

		this.antennaDx.xRot += Mth.sin(age * 0.11F) * 0.2F;
		this.antennaDx.yRot += Mth.sin(age * 0.07F) * 0.15F;
		this.antennaSx.xRot += Mth.sin(age * 0.13F + 2.0F) * 0.2F;
		this.antennaSx.yRot += Mth.sin(age * 0.08F + 1.0F) * 0.15F;

		// la coda ondeggia piano; quando la tocchi sbatte forte, arricciandosi sotto
		float g = state.gesto;
		float onda = 0.08F * Mth.sin(age * 0.12F) - g * (0.35F + 0.35F * Mth.sin(age * 1.1F));
		this.coda1.xRot = onda;
		this.coda2.xRot = onda;
		this.ventaglio.xRot = onda;
		this.coda1.yRot = Mth.sin(state.walkAnimationPos * 0.8F) * 0.2F * velocita;

		Zampe.muoviChela(this.chelaDx, Math.max(g * 0.5F, Zampe.pizzico(age, 0.0F)), 0.1F + g * 0.5F);
		Zampe.muoviChela(this.chelaSx, Math.max(g * 0.5F, Zampe.pizzico(age, 50.0F)), 0.1F + g * 0.5F);
	}
}
