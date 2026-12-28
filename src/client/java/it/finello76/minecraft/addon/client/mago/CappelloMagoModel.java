package it.finello76.minecraft.addon.client.mago;

import it.finello76.minecraft.addon.SuperPistoni;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/**
 * Cappello a punta con la falda larga, capelli bianchi, sopracciglia, baffi e barba lunga. La barba e' appesa al mento ma
 * pende sempre in giu', anche quando si guarda in alto o in basso.
 * Texture (tools/GenMago.java): righe 0-63 feltro, 64-95 sotto la falda, 96-127 peli bianchi.
 */
public class CappelloMagoModel extends HumanoidModel<HumanoidRenderState> {
	public static final ModelLayerLocation LAYER = new ModelLayerLocation(SuperPistoni.id("mago"), "cappello");
	private static final int SCURO = 64;
	private static final int PELO = 96;

	private final ModelPart barba;

	public CappelloMagoModel(final ModelPart root) {
		super(root);
		this.barba = root.getChild("barba");
	}

	public static LayerDefinition createLayer() {
		MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F);
		PartDefinition root = mesh.getRoot().clearRecursively();
		PartDefinition testa = root.getChild("head");

		CubeListBuilder cappello = CubeListBuilder.create();
		// la falda, quasi rotonda: tre rettangoli incrociati (spessori appena diversi, per non sfarfallare)
		cappello.texOffs(0, 0).addBox(-9.0F, -7.0F, -6.0F, 18.0F, 1.0F, 12.0F, new CubeDeformation(0.0F));
		cappello.texOffs(0, 0).addBox(-6.0F, -7.0F, -9.0F, 12.0F, 1.0F, 18.0F, new CubeDeformation(0.02F));
		cappello.texOffs(0, 0).addBox(-8.0F, -7.0F, -8.0F, 16.0F, 1.0F, 16.0F, new CubeDeformation(0.04F));
		cappello.texOffs(0, SCURO).addBox(-8.5F, -6.2F, -5.5F, 17.0F, 1.0F, 11.0F, new CubeDeformation(0.0F, -0.3F, 0.0F));
		cappello.texOffs(0, SCURO).addBox(-5.5F, -6.2F, -8.5F, 11.0F, 1.0F, 17.0F, new CubeDeformation(0.0F, -0.28F, 0.0F));
		cappello.texOffs(0, SCURO).addBox(-7.5F, -6.2F, -7.5F, 15.0F, 1.0F, 15.0F, new CubeDeformation(0.0F, -0.26F, 0.0F));
		// la punta, a gradini sempre piu' stretti
		cappello.texOffs(0, 20).addBox(-6.0F, -8.0F, -6.0F, 12.0F, 1.0F, 12.0F);
		cappello.texOffs(0, 34).addBox(-5.0F, -11.0F, -5.0F, 10.0F, 3.0F, 10.0F);
		cappello.texOffs(48, 20).addBox(-4.0F, -14.0F, -4.0F, 8.0F, 3.0F, 8.0F);
		cappello.texOffs(48, 34).addBox(-3.0F, -17.0F, -3.0F, 6.0F, 3.0F, 6.0F);
		cappello.texOffs(80, 20).addBox(-2.0F, -20.0F, -2.0F, 4.0F, 3.0F, 4.0F);
		cappello.texOffs(80, 34).addBox(-1.0F, -23.0F, -1.0F, 2.0F, 3.0F, 2.0F);
		cappello.texOffs(100, 34).addBox(-0.5F, -25.0F, -0.5F, 1.0F, 2.0F, 1.0F);
		testa.addOrReplaceChild("cappello", cappello, PartPose.ZERO);

		CubeListBuilder peli = CubeListBuilder.create();
		// i capelli, sui lati e dietro
		peli.texOffs(0, PELO).addBox(4.3F, -6.0F, -2.5F, 1.0F, 9.0F, 7.0F);
		peli.texOffs(20, PELO).addBox(-5.3F, -6.0F, -2.5F, 1.0F, 9.0F, 7.0F);
		peli.texOffs(40, PELO).addBox(-4.5F, -6.0F, 4.3F, 9.0F, 10.0F, 1.0F);
		// le basette fino ai baffi
		peli.texOffs(8, PELO).addBox(4.1F, -3.0F, -4.8F, 1.0F, 4.0F, 3.0F);
		peli.texOffs(28, PELO).addBox(-5.1F, -3.0F, -4.8F, 1.0F, 4.0F, 3.0F);
		// le sopracciglia
		peli.texOffs(64, PELO).addBox(1.0F, -5.3F, -4.8F, 3.0F, 1.0F, 1.0F, new CubeDeformation(0.0F, -0.1F, 0.0F));
		peli.texOffs(72, PELO).addBox(-4.0F, -5.3F, -4.8F, 3.0F, 1.0F, 1.0F, new CubeDeformation(0.0F, -0.1F, 0.0F));
		// i baffi, che ricadono ai lati
		peli.texOffs(64, PELO).addBox(-3.5F, -2.4F, -5.7F, 7.0F, 2.0F, 2.0F);
		peli.texOffs(84, PELO).addBox(2.7F, -1.8F, -5.6F, 2.0F, 4.0F, 2.0F);
		peli.texOffs(94, PELO).addBox(-4.7F, -1.8F, -5.6F, 2.0F, 4.0F, 2.0F);
		testa.addOrReplaceChild("peli", peli, PartPose.ZERO);

		CubeListBuilder barba = CubeListBuilder.create();
		barba.texOffs(0, PELO).addBox(-4.5F, 0.0F, -1.2F, 9.0F, 8.0F, 2.0F);
		barba.texOffs(24, PELO).addBox(-3.5F, 8.0F, -1.1F, 7.0F, 5.0F, 2.0F, new CubeDeformation(0.0F, 0.0F, -0.1F));
		barba.texOffs(44, PELO).addBox(-2.5F, 13.0F, -1.0F, 5.0F, 4.0F, 2.0F, new CubeDeformation(0.0F, 0.0F, -0.25F));
		barba.texOffs(60, PELO).addBox(-1.5F, 17.0F, -0.5F, 3.0F, 2.0F, 1.0F);
		barba.texOffs(70, PELO).addBox(-0.5F, 19.0F, -0.5F, 1.0F, 2.0F, 1.0F);
		// ciocche che scendono di piu' ai lati, per il bordo frastagliato
		barba.texOffs(76, PELO).addBox(3.6F, 1.0F, -1.0F, 1.0F, 9.0F, 1.0F);
		barba.texOffs(82, PELO).addBox(-4.6F, 1.0F, -1.0F, 1.0F, 10.0F, 1.0F);
		barba.texOffs(88, PELO).addBox(2.0F, 11.0F, -0.9F, 1.0F, 5.0F, 1.0F);
		barba.texOffs(94, PELO).addBox(-3.0F, 11.0F, -0.9F, 1.0F, 4.0F, 1.0F);
		root.addOrReplaceChild("barba", barba, PartPose.offset(0.0F, -1.0F, -4.4F));

		return LayerDefinition.create(mesh, 128, 128);
	}

	@Override
	public void setupAnim(final HumanoidRenderState state) {
		super.setupAnim(state);
		// il mento, che gira con la testa
		Vector3f mento = new Vector3f(0.0F, -1.0F, -4.4F).rotateX(this.head.xRot).rotateY(this.head.yRot);
		this.barba.x = this.head.x + mento.x;
		this.barba.y = this.head.y + mento.y;
		// guardando in basso la barba non deve entrare nel petto
		this.barba.z = this.head.z + Math.min(mento.z, -3.9F * Mth.cos(this.head.yRot));
		this.barba.yRot = this.head.yRot * 0.8F;
		float vento = Math.min(state.walkAnimationSpeed, 1.0F);
		// pende dritta e ondeggia camminando; le ginocchia che spingono avanti il vestito (o da seduti) la spostano in avanti
		float pende = -0.05F - this.body.xRot * 0.3F + vento * 0.06F * Mth.cos(state.walkAnimationPos * 0.6662F * 2.0F);
		float ginocchia = 0.5F * Math.min(this.rightLeg.xRot, this.leftLeg.xRot);
		this.barba.xRot = Math.max(Math.min(pende, ginocchia), -0.6F);
		this.barba.zRot = vento * 0.05F * Mth.cos(state.walkAnimationPos * 0.6662F) + 0.015F * Mth.sin(state.ageInTicks * 0.07F);
	}
}
