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

/** Il paguro (texture 64x64, vedi tools/GenMare.java): si porta dietro la conchiglia a chiocciola e ci si chiude dentro. */
public class PaguroModel extends EntityModel<MareRenderState> {
	public static final ModelLayerLocation LAYER = new ModelLayerLocation(SuperPistoni.id("paguro"), "main");

	private final ModelPart conchiglia;
	private final ModelPart corpo;
	private final ModelPart occhioDx;
	private final ModelPart occhioSx;
	private final ModelPart antennaDx;
	private final ModelPart antennaSx;
	private final ModelPart chelaDx;
	private final ModelPart chelaSx;
	private final Zampe zampe;

	public PaguroModel(final ModelPart root) {
		super(root);
		this.conchiglia = root.getChild("conchiglia");
		this.corpo = root.getChild("corpo");
		this.occhioDx = this.corpo.getChild("occhio_dx");
		this.occhioSx = this.corpo.getChild("occhio_sx");
		this.antennaDx = this.corpo.getChild("antenna_dx");
		this.antennaSx = this.corpo.getChild("antenna_sx");
		this.chelaDx = this.corpo.getChild("chela_dx");
		this.chelaSx = this.corpo.getChild("chela_sx");
		this.zampe = new Zampe(this.corpo, 2);
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		// la conchiglia: 4 giri sempre piu' piccoli, ognuno un po' ruotato, con la punta in su dietro
		PartDefinition conchiglia = root.addOrReplaceChild("conchiglia", CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, -4.5F, 0.0F, 8.0F, 8.0F, 6.0F),
			PartPose.offsetAndRotation(0.0F, 19.0F, -1.0F, 0.3F, 0.0F, 0.0F));
		PartDefinition giro2 = conchiglia.addOrReplaceChild("giro2", CubeListBuilder.create().texOffs(30, 0).addBox(-3.0F, -3.0F, 0.0F, 6.0F, 6.0F, 3.0F),
			PartPose.offsetAndRotation(0.0F, -0.8F, 5.5F, 0.15F, 0.0F, 0.35F));
		PartDefinition giro3 = giro2.addOrReplaceChild("giro3", CubeListBuilder.create().texOffs(0, 16).addBox(-2.0F, -2.0F, 0.0F, 4.0F, 4.0F, 3.0F),
			PartPose.offsetAndRotation(0.0F, -0.3F, 2.6F, 0.15F, 0.0F, 0.35F));
		giro3.addOrReplaceChild("punta", CubeListBuilder.create().texOffs(16, 16).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 2.0F),
			PartPose.offsetAndRotation(0.0F, 0.0F, 2.6F, 0.1F, 0.0F, 0.35F));

		PartDefinition corpo = root.addOrReplaceChild("corpo", CubeListBuilder.create().texOffs(30, 12).addBox(-1.5F, -1.5F, -4.0F, 3.0F, 3.0F, 5.0F),
			PartPose.offset(0.0F, 20.0F, -1.0F));
		for (int lato : new int[] { -1, 1 }) {
			corpo.addOrReplaceChild(lato < 0 ? "occhio_dx" : "occhio_sx", CubeListBuilder.create()
				.texOffs(26, 16).addBox(-0.5F, -2.0F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.1F))
				.texOffs(48, 0).addBox(-0.5F, -3.0F, -0.5F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.25F)),
				PartPose.offset(1.25F * lato, -1.4F, -3.3F));
			corpo.addOrReplaceChild(lato < 0 ? "antenna_dx" : "antenna_sx",
				CubeListBuilder.create().texOffs(48, 4).addBox(-0.5F, -0.5F, -5.0F, 1.0F, 1.0F, 5.0F, new CubeDeformation(-0.33F)),
				PartPose.offsetAndRotation(0.7F * lato, -0.8F, -3.8F, -0.6F, -0.5F * lato, 0.0F));
			Zampe.aggiungiChela(corpo, lato < 0 ? "chela_dx" : "chela_sx", lato, 1.4F, 0.6F, -2.6F, 3, 0, 26, 4, 12, 26, 28, 26);
		}
		Zampe.aggiungi(corpo, 2, 1.3F, 1.0F, -1.8F, 1.6F, 3, 5, 42, 26, 52, 26);
		return LayerDefinition.create(mesh, 64, 64);
	}

	@Override
	public void setupAnim(final MareRenderState state) {
		super.setupAnim(state);
		float age = state.ageInTicks;
		float velocita = Math.min(state.walkAnimationSpeed * 3.0F, 1.0F);
		this.zampe.cammina(state.walkAnimationPos * 1.5F, velocita, false);
		// la chela sinistra e' piu' piccola, come nei paguri veri
		this.chelaSx.xScale = this.chelaSx.yScale = this.chelaSx.zScale = 0.7F;
		Zampe.muoviChela(this.chelaDx, Zampe.pizzico(age, 0.0F), 0.0F);
		Zampe.muoviChela(this.chelaSx, Zampe.pizzico(age, 40.0F), 0.0F);

		this.occhioDx.zRot = Mth.sin(age * 0.08F) * 0.2F;
		this.occhioSx.zRot = Mth.sin(age * 0.1F + 1.0F) * 0.2F;
		this.antennaDx.xRot += Mth.sin(age * 0.2F) * 0.25F;
		this.antennaSx.xRot += Mth.sin(age * 0.23F + 1.5F) * 0.25F;

		// la conchiglia dondola mentre cammina
		this.conchiglia.zRot = Mth.sin(state.walkAnimationPos * 1.2F) * 0.12F * velocita;
		this.conchiglia.xRot += Mth.sin(age * 0.09F) * 0.02F;

		// si chiude: il corpo rientra, la conchiglia si appoggia a terra
		float g = state.gesto;
		this.corpo.z += 5.0F * g;
		this.corpo.xScale = this.corpo.yScale = this.corpo.zScale = 1.0F - 0.6F * g;
		this.corpo.visible = g < 0.95F;
		this.conchiglia.y += 1.3F * g;
		this.conchiglia.xRot *= 1.0F - 0.6F * g;
	}
}
