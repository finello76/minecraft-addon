package it.finello76.minecraft.addon;

import it.finello76.minecraft.addon.amico.ModAmico;
import it.finello76.minecraft.addon.auto.ModAuto;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SuperPistoni implements ModInitializer {
	public static final String MOD_ID = "superpistoni";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		ModBlocks.init();
		ModAmico.init();
		it.finello76.minecraft.addon.casa.ModCasa.init();
		it.finello76.minecraft.addon.coniglio.ModConiglio.init();
		it.finello76.minecraft.addon.persona.ModPersona.init();
		it.finello76.minecraft.addon.natale.ModNatale.init();
		ModAuto.init();
		it.finello76.minecraft.addon.nave.ModNave.init();
		it.finello76.minecraft.addon.pirata.ModPirati.init();
		it.finello76.minecraft.addon.mare.ModMare.init();
		it.finello76.minecraft.addon.mago.ModMago.init();
		it.finello76.minecraft.addon.girevole.ModGirevole.init();

		// Scheda "Pistoni, ascensore, auto e navi" dell'inventario creativo: tutto quello che si muove, in una scheda sola.
		Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, id("pistoni"), FabricCreativeModeTab.builder()
			.title(Component.translatable("itemGroup.superpistoni.pistoni"))
			.icon(() -> new ItemStack(ModBlocks.PISTONE_TRE_LATI))
			.displayItems((parameters, output) -> {
				output.accept(ModBlocks.PISTONE_TRE_LATI);
				output.accept(ModBlocks.PISTONE_DUE_LATI);
				output.accept(ModBlocks.PISTONE_ANGOLO);
				output.accept(ModBlocks.PISTONE_DELICATO);
				output.accept(ModBlocks.SUPER_COLLA);
				output.accept(ModBlocks.PISTONE_LUNGO);
				output.accept(it.finello76.minecraft.addon.girevole.ModGirevole.PISTONE_GIREVOLE);
				output.accept(ModBlocks.CABINA_ASCENSORE);
				output.accept(ModBlocks.PIANO_ASCENSORE);
				output.accept(ModBlocks.PULSANTE_SU);
				output.accept(ModBlocks.PULSANTE_GIU);
				ModAuto.PEZZI.forEach(output::accept);
				it.finello76.minecraft.addon.nave.ModNave.PEZZI.forEach(output::accept);
				output.accept(it.finello76.minecraft.addon.nave.ModNave.PALLA_DI_CANNONE);
				output.accept(it.finello76.minecraft.addon.nave.ModNave.CAPPELLO_PIRATA);
				output.accept(it.finello76.minecraft.addon.nave.ModNave.UOVO_SCIMMIA);
				output.accept(it.finello76.minecraft.addon.pirata.ModPirati.UOVO_PIRATA);
				output.accept(it.finello76.minecraft.addon.pirata.ModPirati.BAULE_DEL_TESORO);
				output.accept(it.finello76.minecraft.addon.pirata.ModPirati.MONETA_D_ORO);
				output.accept(it.finello76.minecraft.addon.pirata.ModPirati.MONETA_DI_BRONZO);
				output.accept(it.finello76.minecraft.addon.pirata.ModPirati.MONETA_DI_RAME);
				it.finello76.minecraft.addon.pirata.ModPirati.BLOCCHI_DI_MONETE.forEach(output::accept);
			})
			.build());

		LOGGER.info("Super Pistoni caricato!");
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
