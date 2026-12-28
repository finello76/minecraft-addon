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

/**
 * Il cavalluccio marino (texture 64x64, vedi tools/GenMare.java): dritto in piedi, muso lungo, coda arricciata in avanti e
 * la pinna sulla schiena che vibra per spingerlo.
 */
public class CavalluccioModel extends EntityModel<MareRenderState> {
	public static final ModelLayerLocation LAYER = new ModelLayerLocation(SuperPistoni.id("cavalluccio_marino"), "main");
	/** Quanto e' piegato ogni pezzo della coda rispetto a quello prima (negativo = in avanti). */
	private static final float[] RICCIOLO = { 0.35F, -0.35F, -0.75F, -1.1F, -1.2F };

	private final ModelPart corpo;
	private final ModelPart collo;
	private final ModelPart testa;
	private final ModelPart pinna;
	private final ModelPart pinnettaDx;
	private final ModelPart pinnettaSx;
	private final ModelPart[] coda = new ModelPart[RICCIOLO.length];

	public CavalluccioModel(final ModelPart root) {
		super(root);
		this.corpo = root.getChild("corpo");
		this.collo = this.corpo.getChild("collo");
		this.testa = this.collo.getChild("testa");
		this.pinna = this.corpo.getChild("pinna");
		this.pinnettaDx = this.testa.getChild("pinnetta_dx");
		this.pinnettaSx = this.testa.getChild("pinnetta_sx");
		ModelPart p = this.corpo;
		for (int i = 0; i < this.coda.length; i++) {
			p = p.getChild("coda" + i);
			this.coda[i] = p;
		}
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition corpo = mesh.getRoot().addOrReplaceChild("corpo", CubeListBuilder.create().texOffs(0, 0).addBox(-2.0F, -3.0F, -2.0F, 4.0F, 6.0F, 4.0F),
			PartPose.offset(0.0F, 13.0F, 0.0F));
		corpo.addOrReplaceChild("pinna", CubeListBuilder.create().texOffs(0, 12).addBox(0.0F, -2.0F, 0.0F, 0.0F, 4.0F, 3.0F), PartPose.offset(0.0F, 0.0F, 2.0F));
		PartDefinition collo = corpo.addOrReplaceChild("collo", CubeListBuilder.create().texOffs(18, 0).addBox(-1.5F, -3.5F, -1.5F, 3.0F, 4.0F, 3.0F),
			PartPose.offsetAndRotation(0.0F, -2.6F, 0.2F, -0.2F, 0.0F, 0.0F));
		PartDefinition testa = collo.addOrReplaceChild("testa", CubeListBuilder.create()
			.texOffs(32, 0).addBox(-1.5F, -2.5F, -2.5F, 3.0F, 3.0F, 4.0F)
			.texOffs(48, 0).addBox(-0.5F, -1.2F, -5.5F, 1.0F, 1.0F, 3.0F, new CubeDeformation(0.1F))
			.texOffs(48, 5).addBox(-0.5F, -1.2F, -6.2F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.35F))
			.texOffs(56, 0).addBox(-0.5F, -4.3F, -1.2F, 1.0F, 2.0F, 3.0F),
			PartPose.offsetAndRotation(0.0F, -3.2F, 0.0F, 0.35F, 0.0F, 0.0F));
		for (int lato : new int[] { -1, 1 }) {
			testa.addOrReplaceChild(lato < 0 ? "pinnetta_dx" : "pinnetta_sx", CubeListBuilder.create().texOffs(8, 12).addBox(0.0F, -1.0F, 0.0F, 0.0F, 2.0F, 2.0F),
				PartPose.offsetAndRotation(1.5F * lato, -0.5F, 0.8F, 0.0F, 0.6F * lato, 0.0F));
		}
		PartDefinition c0 = corpo.addOrReplaceChild("coda0", CubeListBuilder.create().texOffs(14, 12).addBox(-1.5F, -0.3F, -1.5F, 3.0F, 3.0F, 3.0F), coda(0, 2.7F));
		PartDefinition c1 = c0.addOrReplaceChild("coda1", CubeListBuilder.create().texOffs(28, 12).addBox(-1.0F, -0.3F, -1.0F, 2.0F, 3.0F, 2.0F), coda(1, 2.5F));
		PartDefinition c2 = c1.addOrReplaceChild("coda2",
			CubeListBuilder.create().texOffs(38, 12).addBox(-1.0F, -0.3F, -1.0F, 2.0F, 3.0F, 2.0F, new CubeDeformation(-0.2F)), coda(2, 2.4F));
		PartDefinition c3 = c2.addOrReplaceChild("coda3", CubeListBuilder.create().texOffs(48, 12).addBox(-0.5F, -0.3F, -0.5F, 1.0F, 3.0F, 1.0F), coda(3, 2.3F));
		c3.addOrReplaceChild("coda4", CubeListBuilder.create().texOffs(54, 12).addBox(-0.5F, -0.3F, -0.5F, 1.0F, 2.0F, 1.0F), coda(4, 2.4F));
		return LayerDefinition.create(mesh, 64, 64);
	}

	private static PartPose coda(final int i, final float y) {
		return PartPose.offsetAndRotation(0.0F, y, 0.0F, RICCIOLO[i], 0.0F, 0.0F);
	}

	@Override
	public void setupAnim(final MareRenderState state) {
		super.setupAnim(state);
		float age = state.ageInTicks;
		// dondola su e giu' e si inclina in avanti quando nuota
		this.corpo.y += Mth.sin(age * 0.1F) * 0.8F;
		this.corpo.xRot = 0.05F * Mth.sin(age * 0.07F) + 0.35F * Math.min(state.walkAnimationSpeed * 2.0F, 1.0F);
		this.corpo.yRot = state.gesto * Mth.TWO_PI;
		this.testa.yRot = Mth.clamp(state.yRot, -40.0F, 40.0F) * Mth.DEG_TO_RAD;
		this.collo.xRot += 0.05F * Mth.sin(age * 0.08F + 1.0F);

		this.pinna.yRot = Mth.sin(age * 1.8F) * 0.5F;
		this.pinnettaDx.yRot += Mth.sin(age * 1.6F) * 0.35F;
		this.pinnettaSx.yRot -= Mth.sin(age * 1.6F) * 0.35F;
		for (int i = 0; i < this.coda.length; i++) {
			this.coda[i].xRot += Mth.sin(age * 0.09F - i * 0.6F) * 0.12F;
		}
	}
}
