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

/**
 * Tunica scura lunga fino ai piedi con sopra un mantello grigio aperto davanti e le maniche larghe. La gonna si apre con le
 * gambe quando si cammina e il mantello si alza un po' dietro.
 * Texture (tools/GenMago.java): righe 0-47 mantello grigio, 48-95 tunica scura, 96-127 scarpe.
 */
public class VestitoMagoModel extends HumanoidModel<HumanoidRenderState> {
	public static final ModelLayerLocation LAYER = new ModelLayerLocation(SuperPistoni.id("mago"), "vestito");
	private static final int TUNICA = 48;
	private static final int SCARPE = 96;

	private final ModelPart mantello;
	private final ModelPart davanti;
	private final ModelPart dietro;

	public VestitoMagoModel(final ModelPart root) {
		super(root);
		this.mantello = this.body.getChild("mantello");
		this.davanti = this.body.getChild("davanti");
		this.dietro = this.body.getChild("dietro");
	}

	public static LayerDefinition createLayer() {
		MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F);
		PartDefinition root = mesh.getRoot().clearRecursively();
		PartDefinition corpo = root.getChild("body");

		corpo.addOrReplaceChild("busto", CubeListBuilder.create()
			.texOffs(0, TUNICA).addBox(-4.0F, 0.0F, -2.0F, 8.0F, 12.0F, 4.0F, new CubeDeformation(0.45F))
			// il mantello sulle spalle e i due bordi che scendono davanti
			.texOffs(0, 0).addBox(-5.0F, -0.7F, -3.0F, 10.0F, 3.0F, 6.0F)
			.texOffs(34, 0).addBox(2.8F, 2.0F, -3.1F, 2.0F, 10.0F, 6.0F)
			.texOffs(52, 0).addBox(-4.8F, 2.0F, -3.1F, 2.0F, 10.0F, 6.0F), PartPose.ZERO);

		corpo.addOrReplaceChild("mantello", CubeListBuilder.create()
			.texOffs(70, 0).addBox(-6.0F, 0.0F, 0.0F, 12.0F, 11.0F, 1.0F)
			.texOffs(70, 14).addBox(-7.5F, 11.0F, 0.05F, 15.0F, 11.0F, 1.0F), PartPose.offset(0.0F, 0.4F, 2.7F));

		corpo.addOrReplaceChild("davanti", CubeListBuilder.create()
			.texOffs(30, TUNICA).addBox(-4.5F, 0.0F, -3.0F, 9.0F, 12.0F, 1.0F)
			.texOffs(0, 18).addBox(3.2F, -0.3F, -3.3F, 3.0F, 12.0F, 2.0F)
			.texOffs(12, 18).addBox(-6.2F, -0.3F, -3.3F, 3.0F, 12.0F, 2.0F), PartPose.offset(0.0F, 11.0F, 0.0F));
		corpo.addOrReplaceChild("dietro", CubeListBuilder.create()
			.texOffs(24, 18).addBox(-5.5F, 0.0F, 1.9F, 11.0F, 12.0F, 1.0F), PartPose.offset(0.0F, 11.0F, 0.0F));
		corpo.addOrReplaceChild("lato_sinistro", CubeListBuilder.create()
			.texOffs(50, 18).addBox(-0.5F, 0.0F, -2.5F, 1.0F, 12.0F, 5.0F), PartPose.offsetAndRotation(4.9F, 11.0F, 0.0F, 0.0F, 0.0F, -0.1F));
		corpo.addOrReplaceChild("lato_destro", CubeListBuilder.create()
			.texOffs(50, 18).addBox(-0.5F, 0.0F, -2.5F, 1.0F, 12.0F, 5.0F), PartPose.offsetAndRotation(-4.9F, 11.0F, 0.0F, 0.0F, 0.0F, 0.1F));

		root.getChild("right_arm").addOrReplaceChild("manica", CubeListBuilder.create()
			.texOffs(102, 0).addBox(-3.0F, -2.0F, -2.0F, 4.0F, 9.0F, 4.0F, new CubeDeformation(0.5F))
			.texOffs(102, 14).addBox(-3.5F, 4.0F, -2.5F, 5.0F, 4.0F, 5.0F, new CubeDeformation(0.4F)), PartPose.ZERO);
		root.getChild("left_arm").addOrReplaceChild("manica", CubeListBuilder.create()
			.texOffs(102, 0).addBox(-1.0F, -2.0F, -2.0F, 4.0F, 9.0F, 4.0F, new CubeDeformation(0.5F))
			.texOffs(102, 14).addBox(-1.5F, 4.0F, -2.5F, 5.0F, 4.0F, 5.0F, new CubeDeformation(0.4F)), PartPose.ZERO);

		for (String gamba : new String[] { "right_leg", "left_leg" }) {
			root.getChild(gamba).addOrReplaceChild("calza", CubeListBuilder.create()
				.texOffs(54, TUNICA).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 10.0F, 4.0F, new CubeDeformation(0.35F))
				.texOffs(0, SCARPE).addBox(-2.0F, 10.0F, -3.4F, 4.0F, 2.0F, 6.0F, new CubeDeformation(0.4F, 0.05F, 0.0F)), PartPose.ZERO);
		}
		return LayerDefinition.create(mesh, 128, 128);
	}

	@Override
	public void setupAnim(final HumanoidRenderState state) {
		super.setupAnim(state);
		// la gonna e' appesa al busto: le gambe la spingono avanti e indietro
		float avanti = Math.min(0.0F, Math.min(this.rightLeg.xRot, this.leftLeg.xRot));
		float indietro = Math.max(0.0F, Math.max(this.rightLeg.xRot, this.leftLeg.xRot));
		this.davanti.xRot = avanti - 0.04F - this.body.xRot;
		this.dietro.xRot = indietro + 0.05F - this.body.xRot;
		float vento = Math.min(state.walkAnimationSpeed, 1.0F);
		this.mantello.xRot = Math.max(0.09F + vento * 0.35F + 0.02F * Mth.sin(state.ageInTicks * 0.08F), indietro * 0.65F + 0.09F) - this.body.xRot * 0.6F;
	}
}
