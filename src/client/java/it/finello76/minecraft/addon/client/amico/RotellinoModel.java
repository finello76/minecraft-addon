package it.finello76.minecraft.addon.client.amico;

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

/**
 * Modello di Rotellino (texture 64x64, vedi tools/GenRotellino.java).
 * La testa e il corpo sono fatti di cubi incrociati che smussano gli spigoli: stile Minecraft ma un po' arrotondato.
 */
public class RotellinoModel extends EntityModel<RotellinoRenderState> {
	public static final ModelLayerLocation LAYER = new ModelLayerLocation(SuperPistoni.id("rotellino"), "main");

	private final ModelPart upper;
	private final ModelPart head;
	private final ModelPart tail;
	private final ModelPart tailTip;
	private final ModelPart rightCatEar;
	private final ModelPart leftCatEar;
	private final ModelPart hat;
	private final ModelPart propeller;
	private final ModelPart rightArm;
	private final ModelPart leftArm;
	private final ModelPart rightLeg;
	private final ModelPart leftLeg;

	public RotellinoModel(final ModelPart root) {
		super(root);
		this.upper = root.getChild("upper");
		this.head = this.upper.getChild("head");
		this.tail = this.upper.getChild("tail");
		this.tailTip = this.tail.getChild("tail_tip");
		this.rightCatEar = this.head.getChild("right_cat_ear");
		this.leftCatEar = this.head.getChild("left_cat_ear");
		this.hat = this.head.getChild("hat");
		this.propeller = this.hat.getChild("propeller");
		this.rightArm = this.upper.getChild("right_arm");
		this.leftArm = this.upper.getChild("left_arm");
		this.rightLeg = root.getChild("right_leg");
		this.leftLeg = root.getChild("left_leg");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();

		// tutto quello che sta sopra le gambe (y = 21 e' l'anca, il terreno e' a y = 24)
		PartDefinition upper = root.addOrReplaceChild("upper", CubeListBuilder.create(), PartPose.offset(0.0F, 21.0F, 0.0F));
		upper.addOrReplaceChild(
			"body",
			CubeListBuilder.create()
				.texOffs(40, 0).addBox(-4.0F, -7.0F, -2.0F, 8.0F, 7.0F, 4.0F)
				.texOffs(40, 11).addBox(-3.0F, -7.0F, -3.0F, 6.0F, 7.0F, 6.0F),
			PartPose.ZERO
		);
		// coda: parte da sotto lo zainetto, va indietro e poi si alza
		PartDefinition tail = upper.addOrReplaceChild(
			"tail", CubeListBuilder.create().texOffs(40, 31).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 5.0F), PartPose.offsetAndRotation(0.0F, -0.5F, 3.0F, 0.1F, 0.0F, 0.0F)
		);
		tail.addOrReplaceChild(
			"tail_tip", CubeListBuilder.create().texOffs(52, 56).addBox(-1.0F, -1.0F, -0.5F, 2.0F, 2.0F, 4.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 4.8F, 1.1F, 0.0F, 0.0F)
		);
		upper.addOrReplaceChild(
			"backpack",
			CubeListBuilder.create()
				.texOffs(40, 39).addBox(-3.0F, -7.0F, 3.0F, 6.0F, 6.0F, 3.0F)
				.texOffs(40, 48).addBox(-2.0F, -4.0F, 6.0F, 4.0F, 3.0F, 1.0F),
			PartPose.ZERO
		);

		PartDefinition head = upper.addOrReplaceChild(
			"head",
			CubeListBuilder.create()
				.texOffs(0, 0).addBox(-6.0F, -9.0F, -4.0F, 12.0F, 8.0F, 8.0F)
				.texOffs(0, 16).addBox(-5.0F, -10.0F, -4.0F, 10.0F, 10.0F, 8.0F)
				.texOffs(0, 34).addBox(-5.0F, -9.0F, -5.0F, 10.0F, 8.0F, 10.0F),
			PartPose.offset(0.0F, -7.0F, 0.0F)
		);

		// baffi: due per lato, sottili, davanti alle guance; partono vicino al naso e spuntano oltre la testa
		float[][] baffi = {{-3.0F, -3.6F, 0.14F}, {-3.0F, -2.6F, -0.14F}, {3.0F, -3.6F, -0.14F}, {3.0F, -2.6F, 0.14F}};
		for (int i = 0; i < baffi.length; i++) {
			boolean destra = baffi[i][0] < 0;
			head.addOrReplaceChild(
				"whisker_" + i,
				CubeListBuilder.create().texOffs(54, 31).addBox(destra ? -5.0F : 0.0F, -0.5F, 0.0F, 5.0F, 1.0F, 0.0F),
				PartPose.offsetAndRotation(baffi[i][0], baffi[i][1], -5.2F, 0.0F, 0.0F, baffi[i][2])
			);
		}
		head.addOrReplaceChild(
			"right_cat_ear",
			CubeListBuilder.create()
				.texOffs(0, 52).addBox(-2.0F, -2.0F, -0.5F, 4.0F, 2.0F, 1.0F)
				.texOffs(10, 52).addBox(-1.0F, -3.0F, -0.5F, 2.0F, 1.0F, 1.0F),
			PartPose.offsetAndRotation(-3.0F, -10.0F, -0.5F, 0.0F, 0.0F, -0.22F)
		);
		head.addOrReplaceChild(
			"left_cat_ear",
			CubeListBuilder.create()
				.mirror()
				.texOffs(0, 52).addBox(-2.0F, -2.0F, -0.5F, 4.0F, 2.0F, 1.0F)
				.texOffs(10, 52).addBox(-1.0F, -3.0F, -0.5F, 2.0F, 1.0F, 1.0F),
			PartPose.offsetAndRotation(3.0F, -10.0F, -0.5F, 0.0F, 0.0F, 0.22F)
		);

		// cappello a elica: si vede solo quando anche il suo amico lo indossa
		PartDefinition hat = head.addOrReplaceChild(
			"hat",
			CubeListBuilder.create()
				.texOffs(16, 52).addBox(-5.0F, -12.0F, -4.0F, 10.0F, 2.0F, 8.0F, new CubeDeformation(0.25F))
				.texOffs(52, 52).addBox(-0.5F, -15.25F, -0.5F, 1.0F, 3.0F, 1.0F),
			PartPose.ZERO
		);
		// l'elica sta sopra le punte delle orecchie (che arrivano a -15), un filo sopra il perno
		hat.addOrReplaceChild(
			"propeller", CubeListBuilder.create().texOffs(0, 62).addBox(-6.0F, 0.0F, -1.0F, 12.0F, 0.0F, 2.0F), PartPose.offset(0.0F, -15.4F, 0.0F)
		);

		upper.addOrReplaceChild(
			"right_arm", CubeListBuilder.create().texOffs(40, 24).addBox(-2.0F, -1.0F, -1.0F, 2.0F, 5.0F, 2.0F), PartPose.offset(-4.0F, -6.0F, 0.0F)
		);
		upper.addOrReplaceChild(
			"left_arm", CubeListBuilder.create().texOffs(40, 24).mirror().addBox(0.0F, -1.0F, -1.0F, 2.0F, 5.0F, 2.0F), PartPose.offset(4.0F, -6.0F, 0.0F)
		);
		root.addOrReplaceChild(
			"right_leg", CubeListBuilder.create().texOffs(48, 24).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 3.0F, 3.0F), PartPose.offset(-2.0F, 21.0F, 0.0F)
		);
		root.addOrReplaceChild(
			"left_leg", CubeListBuilder.create().texOffs(48, 24).mirror().addBox(-1.5F, 0.0F, -1.5F, 3.0F, 3.0F, 3.0F), PartPose.offset(2.0F, 21.0F, 0.0F)
		);
		return LayerDefinition.create(mesh, 64, 64);
	}

	@Override
	public void setupAnim(final RotellinoRenderState state) {
		super.setupAnim(state);
		float age = state.ageInTicks;
		float pos = state.walkAnimationPos;
		float speed = Math.min(state.walkAnimationSpeed, 1.0F);

		this.head.yRot = state.yRot * Mth.DEG_TO_RAD;
		this.head.xRot = state.xRot * Mth.DEG_TO_RAD;

		// camminata buffa: gambette corte, braccia che dondolano e un leggero ondeggiare
		float swing = Mth.cos(pos * 0.6662F);
		this.rightLeg.xRot = swing * 1.3F * speed;
		this.leftLeg.xRot = -swing * 1.3F * speed;
		this.rightArm.xRot = -swing * 0.9F * speed;
		this.leftArm.xRot = swing * 0.9F * speed;
		this.upper.zRot = Mth.sin(pos * 0.6662F) * 0.07F * speed;
		this.upper.y -= Math.abs(Mth.sin(pos * 0.6662F)) * 0.9F * speed;

		// "respiro": braccia un po' aperte che oscillano piano
		this.rightArm.zRot = 0.1F + Mth.cos(age * 0.09F) * 0.04F;
		this.leftArm.zRot = -0.1F - Mth.cos(age * 0.09F) * 0.04F;

		// la coda scodinzola piano (di piu' quando cammina) e la punta si arriccia
		this.tail.yRot = Mth.sin(age * 0.12F) * 0.35F + Mth.sin(pos * 0.6662F) * 0.3F * speed;
		this.tailTip.xRot += Mth.sin(age * 0.09F) * 0.15F;

		// ogni tanto un'orecchia da gatto fa uno scatto
		float left = age % 120.0F;
		if (left < 6.0F) {
			this.leftCatEar.zRot += Mth.sin(left / 6.0F * Mth.PI) * 0.35F;
		}
		float right = (age + 50.0F) % 150.0F;
		if (right < 6.0F) {
			this.rightCatEar.zRot -= Mth.sin(right / 6.0F * Mth.PI) * 0.35F;
		}

		if (state.parla) {
			this.head.zRot = Mth.sin(age * 0.55F) * 0.06F;
			this.rightArm.xRot += -0.35F + Mth.sin(age * 0.5F) * 0.25F;
		}

		if (state.saluta) {
			// saltelli di gioia agitando le braccia (fuori dalla testona, cosi' si vedono)
			float flap = 1.2F + Mth.sin(age * 0.45F) * 0.3F;
			this.rightArm.xRot = -0.2F;
			this.leftArm.xRot = -0.2F;
			this.rightArm.zRot = flap;
			this.leftArm.zRot = -flap;
			if (!state.vola) {
				float hop = Math.abs(Mth.sin(age * 0.22F)) * 1.0F;
				this.upper.y -= hop;
				this.rightLeg.y -= hop;
				this.leftLeg.y -= hop;
			}
		}

		// cappello a elica, con le orecchie da gatto che spuntano fuori
		this.hat.visible = state.cappello;
		if (state.cappello) {
			this.rightCatEar.y -= 2.0F;
			this.leftCatEar.y -= 2.0F;
			this.propeller.yRot = age * (state.vola ? 1.5F : 0.3F);
		}

		if (state.vola) {
			// in volo: braccia aperte come ali, gambe che penzolano, un po' inclinato in avanti
			this.upper.xRot = 0.15F;
			this.rightArm.xRot = -0.3F;
			this.leftArm.xRot = -0.3F;
			this.rightArm.zRot = 1.1F + Mth.sin(age * 0.5F) * 0.2F;
			this.leftArm.zRot = -1.1F - Mth.sin(age * 0.5F) * 0.2F;
			this.rightLeg.xRot = Mth.sin(age * 0.3F) * 0.3F;
			this.leftLeg.xRot = -Mth.sin(age * 0.3F) * 0.3F;
		}

		if (state.seduto) {
			this.upper.y += 3.0F;
			this.rightLeg.y += 1.5F;
			this.leftLeg.y += 1.5F;
			this.rightLeg.z -= 2.0F;
			this.leftLeg.z -= 2.0F;
			this.rightLeg.xRot = -Mth.HALF_PI;
			this.leftLeg.xRot = -Mth.HALF_PI;
			this.rightLeg.yRot = 0.2F;
			this.leftLeg.yRot = -0.2F;
			if (!state.saluta) {
				this.rightArm.xRot = -0.45F;
				this.leftArm.xRot = -0.45F;
			}
		}
	}
}
