package it.finello76.minecraft.addon.client.natale;

import it.finello76.minecraft.addon.SuperPistoni;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.animal.equine.AbstractEquineModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/**
 * I modelli di Natale. Le coordinate delle texture (texOffs) devono restare uguali a quelle di tools/GenNatale.java,
 * che dipinge le texture.
 */
public final class NataleModelli {
	public static final ModelLayerLocation BABBO = new ModelLayerLocation(SuperPistoni.id("babbo_natale"), "main");
	public static final ModelLayerLocation ELFO = new ModelLayerLocation(SuperPistoni.id("elfo"), "main");
	public static final ModelLayerLocation RENNA = new ModelLayerLocation(SuperPistoni.id("renna"), "main");
	public static final ModelLayerLocation SLITTA = new ModelLayerLocation(SuperPistoni.id("slitta"), "main");

	private NataleModelli() {
	}

	/** Il cappello a punta che si piega all'indietro, con il pon pon (o il campanellino dell'elfo). */
	private static void cappello(final PartDefinition head) {
		// niente facce a filo tra un pezzo e l'altro (sfarfallerebbero): il secondo cono e' un po' piu' avanti, il pon pon un po' gonfio
		head.addOrReplaceChild("hat",
			CubeListBuilder.create()
				.texOffs(64, 0).addBox(-4.5F, -9.0F, -4.5F, 9.0F, 2.0F, 9.0F)
				.texOffs(64, 12).addBox(-3.5F, -12.0F, -3.0F, 7.0F, 3.0F, 7.0F)
				.texOffs(92, 12).addBox(-2.5F, -14.0F, -1.4F, 5.0F, 3.0F, 5.0F)
				.texOffs(112, 12).addBox(-1.5F, -15.0F, 2.0F, 3.0F, 2.0F, 3.0F)
				.texOffs(100, 0).addBox(-1.5F, -15.5F, 4.5F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.3F)),
			PartPose.ZERO);
	}

	public static LayerDefinition babbo() {
		MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F);
		PartDefinition root = mesh.getRoot();
		PartDefinition head = root.getChild("head");
		cappello(head);
		// barba bianca e baffi (la barba un po' gonfia: i suoi lati non sono a filo con quelli della testa)
		head.addOrReplaceChild("barba",
			CubeListBuilder.create()
				.texOffs(64, 24).addBox(-4.0F, -3.5F, -5.0F, 8.0F, 7.0F, 2.0F, new CubeDeformation(0.3F))
				.texOffs(84, 24).addBox(-3.5F, -4.5F, -5.5F, 7.0F, 1.0F, 1.0F)
				.texOffs(104, 24).addBox(-3.0F, 3.5F, -4.6F, 6.0F, 2.0F, 2.0F),
			PartPose.ZERO);
		// il pancione col cinturone
		root.getChild("body").addOrReplaceChild("pancia",
			CubeListBuilder.create().texOffs(64, 34).addBox(-4.5F, 3.5F, -3.5F, 9.0F, 8.0F, 2.0F), PartPose.ZERO);
		return LayerDefinition.create(mesh, 128, 64);
	}

	public static LayerDefinition elfo() {
		MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F);
		PartDefinition head = mesh.getRoot().getChild("head");
		cappello(head);
		// orecchie a punta
		head.addOrReplaceChild("orecchie",
			CubeListBuilder.create()
				.texOffs(64, 24).addBox(4.0F, -5.5F, -0.5F, 1.0F, 3.0F, 1.0F)
				.texOffs(68, 24).addBox(5.0F, -7.0F, -0.5F, 1.0F, 3.0F, 1.0F)
				.texOffs(64, 24).mirror().addBox(-5.0F, -5.5F, -0.5F, 1.0F, 3.0F, 1.0F)
				.texOffs(68, 24).mirror().addBox(-6.0F, -7.0F, -0.5F, 1.0F, 3.0F, 1.0F),
			PartPose.ZERO);
		return LayerDefinition.create(mesh, 128, 64);
	}

	/** Il cavallo con le corna: stessi pezzi (e stesse animazioni) del cavallo. */
	public static LayerDefinition renna() {
		MeshDefinition mesh = AbstractEquineModel.createBodyMesh(CubeDeformation.NONE);
		PartDefinition head = mesh.getRoot().getChild("head_parts").getChild("head");
		CubeListBuilder corna = CubeListBuilder.create();
		for (int lato = -1; lato <= 1; lato += 2) {
			boolean m = lato < 0;
			// base, ramo verso l'esterno, ramo in su, punte
			corna.texOffs(26, 0).mirror(m).addBox(m ? -2.5F : 1.5F, -14.0F, 3.0F, 1.0F, 3.0F, 1.0F);
			corna.texOffs(26, 0).mirror(m).addBox(m ? -5.5F : 2.5F, -15.0F, 3.0F, 3.0F, 1.0F, 1.0F);
			corna.texOffs(26, 0).mirror(m).addBox(m ? -5.5F : 4.5F, -20.0F, 3.0F, 1.0F, 5.0F, 1.0F);
			corna.texOffs(26, 0).mirror(m).addBox(m ? -5.5F : 4.5F, -18.0F, 0.5F, 1.0F, 1.0F, 2.5F);
			corna.texOffs(26, 0).mirror(m).addBox(m ? -7.5F : 5.5F, -21.0F, 3.0F, 2.0F, 1.0F, 1.0F);
			corna.texOffs(26, 0).mirror(m).addBox(m ? -3.5F : 2.5F, -18.0F, 3.0F, 1.0F, 3.0F, 1.0F);
		}
		head.addOrReplaceChild("corna", corna, PartPose.ZERO);
		// il naso scuro sul muso
		mesh.getRoot().getChild("head_parts").addOrReplaceChild("naso",
			CubeListBuilder.create().texOffs(26, 13).addBox(-1.5F, -11.2F, -7.3F, 3.0F, 2.0F, 1.0F), PartPose.ZERO);
		return LayerDefinition.create(mesh, 64, 64);
	}

	/**
	 * La slitta, lunga 2,5 blocchi: pattini col ricciolo davanti, cassa rossa, due panche (davanti chi guida, dietro il
	 * passeggero) e dietro il cassone con i pacchi (che si vedono quando ci sono regali). Il davanti e' verso -Z.
	 */
	public static LayerDefinition slitta() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		CubeListBuilder pattini = CubeListBuilder.create();
		for (int lato = -1; lato <= 1; lato += 2) {
			float x = lato < 0 ? -10.0F : 8.0F;
			pattini.texOffs(0, 0).addBox(x, 22.0F, -16.0F, 2.0F, 2.0F, 36.0F);
			// davanti il pattino sale alto e si arriccia all'indietro, sopra la cassa
			pattini.texOffs(86, 0).addBox(x, 20.0F, -20.0F, 2.0F, 2.0F, 4.0F);
			pattini.texOffs(76, 0).addBox(x, 5.0F, -22.0F, 2.0F, 17.0F, 2.0F);
			pattini.texOffs(86, 0).addBox(x, 3.0F, -22.0F, 2.0F, 2.0F, 5.0F);
			pattini.texOffs(86, 0).addBox(x, 20.0F, 20.0F, 2.0F, 2.0F, 2.0F);
			for (float z : new float[] { -12.0F, 0.0F, 14.0F }) {
				pattini.texOffs(100, 0).addBox(x, 18.0F, z, 2.0F, 4.0F, 2.0F);
			}
		}
		root.addOrReplaceChild("pattini", pattini, PartPose.ZERO);
		root.addOrReplaceChild("cassa",
			CubeListBuilder.create()
				.texOffs(0, 38).addBox(-11.0F, 15.0F, -16.0F, 22.0F, 3.0F, 38.0F)
				.texOffs(0, 79).addBox(-11.0F, 8.0F, -16.0F, 2.0F, 7.0F, 36.0F)
				.texOffs(0, 79).mirror().addBox(9.0F, 8.0F, -16.0F, 2.0F, 7.0F, 36.0F)
				.texOffs(80, 79).addBox(-11.0F, 4.0F, -18.0F, 22.0F, 11.0F, 2.0F)
				.texOffs(76, 13).addBox(-11.0F, 1.0F, -19.0F, 22.0F, 3.0F, 3.0F)
				.texOffs(80, 92).addBox(-11.0F, 2.0F, 20.0F, 22.0F, 13.0F, 2.0F),
			PartPose.ZERO);
		root.addOrReplaceChild("panche",
			CubeListBuilder.create()
				.texOffs(80, 107).addBox(-9.0F, 11.0F, -7.0F, 18.0F, 4.0F, 5.0F)
				.texOffs(80, 116).addBox(-9.0F, 5.0F, -2.0F, 18.0F, 6.0F, 2.0F)
				.texOffs(80, 107).addBox(-9.0F, 11.0F, 5.0F, 18.0F, 4.0F, 5.0F)
				.texOffs(80, 116).addBox(-9.0F, 5.0F, 10.0F, 18.0F, 6.0F, 2.0F),
			PartPose.ZERO);
		// i pacchi nel cassone (uno per ogni gruppo di regali)
		root.addOrReplaceChild("pacco0", CubeListBuilder.create().texOffs(76, 19).addBox(-8.0F, 9.0F, 13.0F, 6.0F, 6.0F, 6.0F), PartPose.ZERO);
		root.addOrReplaceChild("pacco1", CubeListBuilder.create().texOffs(100, 19).addBox(1.0F, 11.0F, 14.0F, 5.0F, 4.0F, 5.0F), PartPose.ZERO);
		root.addOrReplaceChild("pacco2", CubeListBuilder.create().texOffs(100, 28).addBox(-2.0F, 9.0F, 15.0F, 4.0F, 6.0F, 4.0F), PartPose.ZERO);
		root.addOrReplaceChild("pacco3", CubeListBuilder.create().texOffs(108, 0).addBox(-6.0F, 4.0F, 14.0F, 5.0F, 5.0F, 5.0F), PartPose.ZERO);
		root.addOrReplaceChild("pacco4", CubeListBuilder.create().texOffs(76, 31).addBox(2.0F, 8.0F, 15.0F, 3.0F, 3.0F, 3.0F), PartPose.ZERO);
		return LayerDefinition.create(mesh, 128, 128);
	}
}
