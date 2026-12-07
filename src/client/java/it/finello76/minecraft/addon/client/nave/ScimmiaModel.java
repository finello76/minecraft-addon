package it.finello76.minecraft.addon.client.nave;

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

/**
 * Modello della scimmietta (texture 64x32, vedi tools/GenScimmia.java): testa tonda con il musetto chiaro e le orecchie,
 * braccia lunghe, gambette corte e la coda a ricciolo. Quando si arrampica alza le braccia una alla volta.
 */
public class ScimmiaModel extends EntityModel<ScimmiaRenderState> {
	public static final ModelLayerLocation LAYER = new ModelLayerLocation(SuperPistoni.id("scimmia"), "main");

	private final ModelPart upper;
	private final ModelPart head;
	private final ModelPart rightArm;
	private final ModelPart leftArm;
	private final ModelPart rightLeg;
	private final ModelPart leftLeg;
	private final ModelPart tail;
	private final ModelPart tailTip;

	public ScimmiaModel(final ModelPart root) {
		super(root);
		this.upper = root.getChild("upper");
		this.head = this.upper.getChild("head");
		this.rightArm = this.upper.getChild("right_arm");
		this.leftArm = this.upper.getChild("left_arm");
		this.tail = this.upper.getChild("tail");
		this.tailTip = this.tail.getChild("tip");
		this.rightLeg = root.getChild("right_leg");
		this.leftLeg = root.getChild("left_leg");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		// sopra le gambe (anca a y = 18, terreno a y = 24)
		PartDefinition upper = root.addOrReplaceChild("upper", CubeListBuilder.create(), PartPose.offset(0.0F, 18.0F, 0.0F));
		upper.addOrReplaceChild("body", CubeListBuilder.create().texOffs(28, 0).addBox(-3.0F, -7.0F, -2.0F, 6.0F, 7.0F, 4.0F), PartPose.ZERO);
		PartDefinition head = upper.addOrReplaceChild(
			"head",
			CubeListBuilder.create()
				.texOffs(0, 0).addBox(-3.5F, -6.0F, -3.5F, 7.0F, 6.0F, 7.0F)
				.texOffs(48, 0).addBox(-2.0F, -3.0F, -4.5F, 4.0F, 3.0F, 1.0F)
				.texOffs(48, 5).addBox(-5.0F, -4.5F, -0.5F, 2.0F, 2.0F, 1.0F)
				.mirror()
				.texOffs(48, 5).addBox(3.0F, -4.5F, -0.5F, 2.0F, 2.0F, 1.0F),
			PartPose.offset(0.0F, -7.0F, 0.0F)
		);
		upper.addOrReplaceChild("right_arm", CubeListBuilder.create().texOffs(0, 14).addBox(-1.0F, -0.5F, -1.0F, 2.0F, 9.0F, 2.0F),
			PartPose.offset(-4.0F, -6.5F, 0.0F));
		upper.addOrReplaceChild("left_arm", CubeListBuilder.create().texOffs(0, 14).mirror().addBox(-1.0F, -0.5F, -1.0F, 2.0F, 9.0F, 2.0F),
			PartPose.offset(4.0F, -6.5F, 0.0F));
		PartDefinition tail = upper.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(16, 14).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 6.0F),
			PartPose.offsetAndRotation(0.0F, -1.0F, 2.0F, -0.5F, 0.0F, 0.0F));
		tail.addOrReplaceChild("tip", CubeListBuilder.create().texOffs(30, 14).addBox(-0.5F, -4.5F, -0.5F, 1.0F, 5.0F, 1.0F),
			PartPose.offsetAndRotation(0.0F, 0.0F, 5.5F, 0.6F, 0.0F, 0.0F));
		root.addOrReplaceChild("right_leg", CubeListBuilder.create().texOffs(8, 14).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 6.0F, 2.0F),
			PartPose.offset(-1.6F, 18.0F, 0.0F));
		root.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(8, 14).mirror().addBox(-1.0F, 0.0F, -1.0F, 2.0F, 6.0F, 2.0F),
			PartPose.offset(1.6F, 18.0F, 0.0F));
		return LayerDefinition.create(mesh, 64, 32);
	}

	@Override
	public void setupAnim(final ScimmiaRenderState state) {
		super.setupAnim(state);
		float age = state.ageInTicks;
		float pos = state.walkAnimationPos;
		float speed = Math.min(state.walkAnimationSpeed, 1.0F);

		this.head.yRot = state.yRot * Mth.DEG_TO_RAD;
		this.head.xRot = state.xRot * Mth.DEG_TO_RAD;

		// la coda si muove sempre un pochino
		this.tail.yRot = Mth.sin(age * 0.08F) * 0.35F;
		this.tailTip.xRot = 0.6F + Mth.sin(age * 0.11F) * 0.2F;

		if (state.seduto) {
			// seduta: gambe in avanti, braccia sulle ginocchia
			this.upper.y += 5.0F;
			this.rightLeg.y += 5.0F;
			this.leftLeg.y += 5.0F;
			this.rightLeg.xRot = -1.5F;
			this.leftLeg.xRot = -1.5F;
			this.rightLeg.yRot = 0.25F;
			this.leftLeg.yRot = -0.25F;
			this.rightArm.xRot = -0.7F;
			this.leftArm.xRot = -0.7F;
			this.tail.xRot = 0.2F;
			return;
		}
		if (state.arrampica) {
			// si arrampica: braccia in su che si alternano, gambe che spingono
			float s = Mth.sin(age * 0.6F);
			this.rightArm.xRot = -2.6F + s * 0.5F;
			this.leftArm.xRot = -2.6F - s * 0.5F;
			this.rightLeg.xRot = -0.5F - s * 0.5F;
			this.leftLeg.xRot = -0.5F + s * 0.5F;
			this.upper.xRot = -0.15F;
			return;
		}
		// camminata: braccia lunghe che dondolano molto, un piccolo saltello
		float swing = Mth.cos(pos * 0.6662F);
		this.rightLeg.xRot = swing * 1.3F * speed;
		this.leftLeg.xRot = -swing * 1.3F * speed;
		this.rightArm.xRot = -swing * 1.1F * speed;
		this.leftArm.xRot = swing * 1.1F * speed;
		this.upper.y -= Math.abs(Mth.sin(pos * 0.6662F)) * 1.0F * speed;
		this.upper.xRot = 0.15F * speed;
		this.rightArm.zRot = 0.12F + Mth.cos(age * 0.09F) * 0.04F;
		this.leftArm.zRot = -0.12F - Mth.cos(age * 0.09F) * 0.04F;
	}
}
