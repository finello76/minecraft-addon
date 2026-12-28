package it.finello76.minecraft.addon.client.mare;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * Le zampette e le chele, uguali per granchio, aragosta e paguro. Ogni zampa ha due pezzi: la coscia che esce dal fianco
 * un po' in su e la punta che scende a terra. Lato -1 = destra (x negativa), 1 = sinistra.
 */
final class Zampe {
	private static final float ALZATA = 0.35F;

	private final ModelPart[] zampe;
	private final int perLato;

	Zampe(final ModelPart corpo, final int perLato) {
		this.perLato = perLato;
		this.zampe = new ModelPart[perLato * 2];
		for (int i = 0; i < this.zampe.length; i++) {
			this.zampe[i] = corpo.getChild("zampa" + i);
		}
	}

	/** Aggiunge le zampe: x, y del fianco, z della prima, distanza fra una e l'altra, lunghezza di coscia e punta. */
	static void aggiungi(final PartDefinition corpo, final int perLato, final float x, final float y, final float z, final float passo, final int coscia,
		final int punta, final int uCoscia, final int vCoscia, final int uPunta, final int vPunta) {
		for (int i = 0; i < perLato * 2; i++) {
			int lato = i < perLato ? -1 : 1;
			int n = i % perLato;
			// a ventaglio: le prime un po' in avanti, le ultime un po' indietro
			float ventaglio = (n - (perLato - 1) / 2.0F) * -0.3F * lato;
			PartDefinition zampa = corpo.addOrReplaceChild("zampa" + i,
				CubeListBuilder.create().texOffs(uCoscia, vCoscia).addBox(lato < 0 ? -coscia : 0.0F, -0.5F, -0.5F, coscia, 1.0F, 1.0F),
				PartPose.offsetAndRotation(x * lato, y, z + n * passo, 0.0F, ventaglio, -ALZATA * lato));
			zampa.addOrReplaceChild("punta", CubeListBuilder.create().texOffs(uPunta, vPunta).addBox(-0.5F, -0.5F, -0.5F, 1.0F, punta, 1.0F),
				PartPose.offsetAndRotation((coscia - 0.4F) * lato, 0.0F, 0.0F, 0.0F, 0.0F, 0.2F * lato));
		}
	}

	/** La chela: braccio, pinza sopra e pinza sotto che si apre. */
	static void aggiungiChela(final PartDefinition corpo, final String nome, final int lato, final float x, final float y, final float z,
		final int braccio, final int uBraccio, final int vBraccio, final int sopra, final int uSopra, final int vSopra, final int uSotto, final int vSotto) {
		PartDefinition b = corpo.addOrReplaceChild(nome, CubeListBuilder.create().texOffs(uBraccio, vBraccio).addBox(-1.0F, -1.0F, -braccio, 2.0F, 2.0F, braccio),
			PartPose.offsetAndRotation(x * lato, y, z, 0.0F, -0.75F * lato, 0.0F));
		PartDefinition pinza = b.addOrReplaceChild("pinza", CubeListBuilder.create().texOffs(uSopra, vSopra).addBox(-1.5F, -1.5F, -sopra, 3.0F, 2.0F, sopra),
			PartPose.offsetAndRotation(0.0F, 0.0F, -braccio + 0.5F, 0.0F, 0.85F * lato, 0.0F));
		pinza.addOrReplaceChild("sotto", CubeListBuilder.create().texOffs(uSotto, vSotto).addBox(-1.5F, 0.0F, -sopra + 1.0F, 3.0F, 1.0F, sopra - 1.0F),
			PartPose.offset(0.0F, 0.5F, 0.0F));
	}

	/** Camminata a onda: le zampe si alzano e vanno avanti e indietro una dopo l'altra. */
	void cammina(final float pos, final float velocita, final boolean diLato) {
		for (int i = 0; i < this.zampe.length; i++) {
			int lato = i < this.perLato ? -1 : 1;
			float fase = pos * 1.6F + (i % this.perLato) * 2.1F + (lato < 0 ? Mth.PI : 0.0F);
			ModelPart z = this.zampe[i];
			z.zRot -= Math.max(0.0F, Mth.sin(fase)) * 0.5F * velocita * lato;
			if (diLato) {
				z.getChild("punta").zRot += Mth.cos(fase) * 0.4F * velocita;
			} else {
				z.yRot += Mth.cos(fase) * 0.5F * velocita;
			}
		}
	}

	/** Apre la pinza (0 = chiusa) e alza il braccio (0 = in avanti). */
	static void muoviChela(final ModelPart chela, final float apertura, final float alzata) {
		ModelPart pinza = chela.getChild("pinza");
		pinza.xRot -= apertura * 0.4F;
		pinza.getChild("sotto").xRot += apertura;
		chela.xRot -= alzata;
	}

	/** Ogni tanto apre e chiude la pinza due volte, da ferma. */
	static float pizzico(final float age, final float sfasa) {
		float t = (age + sfasa) % 90.0F;
		return t < 16.0F ? Math.abs(Mth.sin(t * Mth.PI / 8.0F)) * 0.5F : 0.05F;
	}
}
