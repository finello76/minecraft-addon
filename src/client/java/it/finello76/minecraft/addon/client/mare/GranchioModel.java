package it.finello76.minecraft.addon.client.mare;

import it.finello76.minecraft.addon.SuperPistoni;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** Il granchio (texture 64x64, vedi tools/GenMare.java): cammina di lato e, toccato, alza le chele e le fa schioccare. */
public class GranchioModel extends EntityModel<MareRenderState> {
	public static final ModelLayerLocation LAYER = new ModelLayerLocation(SuperPistoni.id("granchio"), "main");

	private final ModelPart corpo;
	private final ModelPart occhioDx;
	private final ModelPart occhioSx;
	private final ModelPart chelaDx;
	private final ModelPart chelaSx;
	private final Zampe zampe;

	public GranchioModel(final ModelPart root) {
		super(root);
		this.corpo = root.getChild("corpo");
		this.occhioDx = this.corpo.getChild("occhio_dx");
		this.occhioSx = this.corpo.getChild("occhio_sx");
		this.chelaDx = this.corpo.getChild("chela_dx");
		this.chelaSx = this.corpo.getChild("chela_sx");
		this.zampe = new Zampe(this.corpo, 3);
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition corpo = mesh.getRoot().addOrReplaceChild("corpo",
			CubeListBuilder.create().texOffs(0, 0).addBox(-4.5F, -2.5F, -3.0F, 9.0F, 4.0F, 6.0F), PartPose.offset(0.0F, 19.0F, 0.0F));
		for (int lato : new int[] { -1, 1 }) {
			corpo.addOrReplaceChild(lato < 0 ? "occhio_dx" : "occhio_sx", CubeListBuilder.create()
				.texOffs(0, 12).addBox(-0.5F, -2.0F, -0.5F, 1.0F, 2.0F, 1.0F)
				.texOffs(6, 12).addBox(-1.0F, -4.0F, -1.0F, 2.0F, 2.0F, 2.0F),
				PartPose.offset(2.0F * lato, -2.4F, -2.2F));
			Zampe.aggiungiChela(corpo, lato < 0 ? "chela_dx" : "chela_sx", lato, 4.0F, 0.0F, -2.0F, 4, 48, 0, 5, 32, 0, 32, 8);
		}
		Zampe.aggiungi(corpo, 3, 4.0F, 0.6F, -1.0F, 1.7F, 4, 6, 16, 12, 28, 12);
		return LayerDefinition.create(mesh, 64, 64);
	}

	@Override
	public void setupAnim(final MareRenderState state) {
		super.setupAnim(state);
		float age = state.ageInTicks;
		float velocita = Math.min(state.walkAnimationSpeed * 2.0F, 1.0F);
		// i granchi camminano di lato: mentre va, il corpo e' girato di un quarto
		this.corpo.yRot = Mth.HALF_PI * Math.min(state.walkAnimationSpeed * 5.0F, 1.0F);
		this.corpo.y += Mth.sin(age * 0.1F) * 0.2F - Math.abs(Mth.sin(state.walkAnimationPos * 1.6F)) * 0.6F * velocita;
		this.zampe.cammina(state.walkAnimationPos, velocita, true);

		this.occhioDx.zRot = Mth.sin(age * 0.07F) * 0.15F;
		this.occhioSx.zRot = Mth.sin(age * 0.09F + 1.0F) * 0.15F;

		float g = state.gesto;
		float schiocco = g * (0.35F + 0.35F * Mth.sin(age * 0.9F));
		Zampe.muoviChela(this.chelaDx, Math.max(schiocco, Zampe.pizzico(age, 0.0F)), 0.2F + g * 0.9F);
		Zampe.muoviChela(this.chelaSx, Math.max(schiocco, Zampe.pizzico(age, 37.0F)), 0.2F + g * 0.9F);
	}
}
