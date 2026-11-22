package it.finello76.minecraft.addon.client.coniglio;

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
 * Modello del Coniglio Magichino (texture 64x64, vedi tools/GenConiglio.java): testa tonda di peluche,
 * orecchie lunghe, musetto con il nasino rosa e il mento che si apre, papillon, codina e la bacchetta magica nella mano destra.
 */
public class ConiglioModel extends EntityModel<ConiglioRenderState> {
	public static final ModelLayerLocation LAYER = new ModelLayerLocation(SuperPistoni.id("coniglio_magichino"), "main");

	private static final float ORECCHIO_Z = 0.12F;
	private static final float ORECCHIO_X = -0.12F;
	/** Mento chiuso: tutto dentro il musetto (che va da y = -5 a y = -2). */
	private static final float MENTO_Y = -4.05F;

	private final ModelPart upper;
	private final ModelPart head;
	private final ModelPart jaw;
	private final ModelPart rightEar;
	private final ModelPart leftEar;
	private final ModelPart tail;
	private final ModelPart rightArm;
	private final ModelPart leftArm;
	private final ModelPart rightLeg;
	private final ModelPart leftLeg;

	public ConiglioModel(final ModelPart root) {
		super(root);
		this.upper = root.getChild("upper");
		this.head = this.upper.getChild("head");
		this.jaw = this.head.getChild("jaw");
		this.rightEar = this.head.getChild("right_ear");
		this.leftEar = this.head.getChild("left_ear");
		this.tail = this.upper.getChild("tail");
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
		// papillon nero in rilievo sotto il mento: due ali larghe, la strozzatura e il nodino che sporge
		upper.addOrReplaceChild(
			"bow_tie",
			CubeListBuilder.create()
				.texOffs(40, 45).addBox(-3.5F, 0.0F, -0.5F, 2.0F, 3.0F, 1.0F)
				.texOffs(46, 45).addBox(-1.5F, 1.0F, -0.5F, 1.0F, 1.0F, 1.0F)
				.texOffs(50, 45).addBox(-0.5F, 0.5F, -1.0F, 1.0F, 2.0F, 1.0F)
				.mirror()
				.texOffs(40, 45).addBox(1.5F, 0.0F, -0.5F, 2.0F, 3.0F, 1.0F)
				.texOffs(46, 45).addBox(0.5F, 1.0F, -0.5F, 1.0F, 1.0F, 1.0F),
			PartPose.offset(0.0F, -7.0F, -3.5F)
		);
		// codina a batuffolo
		upper.addOrReplaceChild(
			"tail", CubeListBuilder.create().texOffs(40, 31).addBox(-1.5F, -1.5F, 0.0F, 3.0F, 3.0F, 2.0F), PartPose.offset(0.0F, -2.0F, 3.0F)
		);

		PartDefinition head = upper.addOrReplaceChild(
			"head",
			CubeListBuilder.create()
				.texOffs(0, 0).addBox(-6.0F, -9.0F, -4.0F, 12.0F, 8.0F, 8.0F)
				.texOffs(0, 16).addBox(-5.0F, -10.0F, -4.0F, 10.0F, 10.0F, 8.0F)
				.texOffs(0, 34).addBox(-5.0F, -9.0F, -5.0F, 10.0F, 8.0F, 10.0F)
				// musetto da coniglio: sporge poco, con la bocca a "w" disegnata sopra
				.texOffs(10, 52).addBox(-2.5F, -5.0F, -6.3F, 5.0F, 3.0F, 2.0F)
				// nasino rosa piccolo, a bottone, in cima al musetto
				.texOffs(24, 52).addBox(-0.5F, -5.3F, -6.9F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.15F)),
			PartPose.offset(0.0F, -7.0F, 0.0F)
		);
		// il mento: di solito e' nascosto dentro il musetto, scende quando parla e mostra la bocca aperta
		head.addOrReplaceChild(
			"jaw", CubeListBuilder.create().texOffs(30, 52).addBox(-1.5F, 0.0F, -1.0F, 3.0F, 2.0F, 1.0F), PartPose.offset(0.0F, MENTO_Y, -5.1F)
		);
		// orecchie lunghe, vicine e un po' aperte; quella sinistra usa la stessa texture specchiata
		head.addOrReplaceChild(
			"right_ear",
			CubeListBuilder.create().texOffs(0, 52).addBox(-2.0F, -9.0F, -0.5F, 4.0F, 9.0F, 1.0F),
			PartPose.offsetAndRotation(-2.5F, -9.5F, 0.5F, ORECCHIO_X, 0.0F, -ORECCHIO_Z)
		);
		head.addOrReplaceChild(
			"left_ear",
			CubeListBuilder.create().texOffs(0, 52).mirror().addBox(-2.0F, -9.0F, -0.5F, 4.0F, 9.0F, 1.0F),
			PartPose.offsetAndRotation(2.5F, -9.5F, 0.5F, ORECCHIO_X, 0.0F, ORECCHIO_Z)
		);

		PartDefinition rightArm = upper.addOrReplaceChild(
			"right_arm", CubeListBuilder.create().texOffs(40, 24).addBox(-2.0F, -1.0F, -1.0F, 2.0F, 5.0F, 2.0F), PartPose.offset(-4.0F, -6.0F, 0.0F)
		);
		// la bacchetta magica: nera con la punta bianca, tenuta in avanti
		rightArm.addOrReplaceChild(
			"wand", CubeListBuilder.create().texOffs(40, 37).addBox(-0.5F, -0.5F, -7.0F, 1.0F, 1.0F, 7.0F), PartPose.offset(-1.0F, 3.5F, 0.5F)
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
	public void setupAnim(final ConiglioRenderState state) {
		super.setupAnim(state);
		float age = state.ageInTicks;
		float pos = state.walkAnimationPos;
		float speed = Math.min(state.walkAnimationSpeed, 1.0F);

		this.head.yRot = state.yRot * Mth.DEG_TO_RAD;
		this.head.xRot = state.xRot * Mth.DEG_TO_RAD;

		// camminata a saltelli: gambette, braccia che dondolano e un piccolo balzo a ogni passo
		float swing = Mth.cos(pos * 0.6662F);
		this.rightLeg.xRot = swing * 1.2F * speed;
		this.leftLeg.xRot = -swing * 1.2F * speed;
		this.rightArm.xRot = -swing * 0.6F * speed;
		this.leftArm.xRot = swing * 0.9F * speed;
		this.upper.zRot = Mth.sin(pos * 0.6662F) * 0.05F * speed;
		float balzo = Math.abs(Mth.sin(pos * 0.6662F)) * 1.4F * speed;
		this.upper.y -= balzo;

		// "respiro": braccia un po' aperte che oscillano piano
		this.rightArm.zRot = 0.1F + Mth.cos(age * 0.09F) * 0.04F;
		this.leftArm.zRot = -0.1F - Mth.cos(age * 0.09F) * 0.04F;

		// le orecchie ballonzolano quando cammina e ogni tanto una fa uno scatto
		float flop = Mth.sin(pos * 0.6662F * 2.0F) * 0.12F * speed;
		this.rightEar.xRot += flop;
		this.leftEar.xRot += flop;
		float left = age % 110.0F;
		if (left < 6.0F) {
			this.leftEar.zRot += Mth.sin(left / 6.0F * Mth.PI) * 0.3F;
		}
		float right = (age + 45.0F) % 140.0F;
		if (right < 6.0F) {
			this.rightEar.zRot -= Mth.sin(right / 6.0F * Mth.PI) * 0.3F;
		}
		this.tail.xRot = Mth.sin(age * 0.2F) * 0.1F;

		if (state.parla) {
			// la bocca si apre e si chiude mentre parla
			this.jaw.y += (0.5F - 0.5F * Mth.cos(age * 1.1F)) * 1.9F;
			this.head.zRot = Mth.sin(age * 0.55F) * 0.06F;
			this.leftArm.xRot += -0.35F + Mth.sin(age * 0.5F) * 0.25F;
		}

		if (state.saluta) {
			// saltelli di gioia agitando le braccia
			float flap = 1.2F + Mth.sin(age * 0.45F) * 0.3F;
			this.rightArm.xRot = -0.2F;
			this.leftArm.xRot = -0.2F;
			this.rightArm.zRot = flap;
			this.leftArm.zRot = -flap;
			float hop = Math.abs(Mth.sin(age * 0.22F)) * 1.2F;
			this.upper.y -= hop;
			this.rightLeg.y -= hop;
			this.leftLeg.y -= hop;
		}

		if (state.bacchetta) {
			// la magia: la bacchetta alzata in avanti che disegna dei cerchi, l'altra mano aperta da mago
			this.rightArm.xRot = -1.75F + Mth.sin(age * 0.7F) * 0.3F;
			this.rightArm.yRot = 0.0F;
			this.rightArm.zRot = 0.15F + Mth.cos(age * 0.7F) * 0.3F;
			this.leftArm.xRot = -0.7F;
			this.leftArm.zRot = -0.7F;
			this.rightEar.zRot -= 0.1F;
			this.leftEar.zRot += 0.1F;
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
