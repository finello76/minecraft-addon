package it.finello76.minecraft.addon;

import it.finello76.minecraft.addon.amico.ModAmico;
import it.finello76.minecraft.addon.auto.ModAuto;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Items;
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
		ModAuto.init();

		// Mette i nuovi blocchi nella scheda "Redstone" dell'inventario creativo, subito dopo il pistone appiccicoso.
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.REDSTONE_BLOCKS).register(output -> output.insertAfter(
			Items.STICKY_PISTON,
			ModBlocks.PISTONE_DELICATO,
			ModBlocks.PISTONE_TRE_LATI,
			ModBlocks.PISTONE_DUE_LATI,
			ModBlocks.PISTONE_ANGOLO,
			ModBlocks.SUPER_COLLA,
			ModBlocks.CABINA_ASCENSORE,
			ModBlocks.PIANO_ASCENSORE,
			ModBlocks.PULSANTE_SU,
			ModBlocks.PULSANTE_GIU
		));

		LOGGER.info("Super Pistoni caricato!");
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
