package com.cubodeltempo;

import java.util.function.Function;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class CuboDelTempo implements ModInitializer {
	public static final String MOD_ID = "cubodeltempo";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public static final Block CUBO_DEL_TEMPO = registra("cubo_del_tempo", CuboDelTempoBlock::new, BlockBehaviour.Properties.of()
		.mapColor(MapColor.COLOR_LIGHT_BLUE)
		.strength(0.6F)
		.sound(SoundType.GLASS)
		// il sole fa un po' di luce, la luna un pochino
		.lightLevel(state -> switch (state.getValue(CuboDelTempoBlock.METEO)) {
			case SOLE -> 12;
			case LUNA -> 6;
			default -> 0;
		}));

	public static final Block CUBO_DEL_GIORNO = registra("cubo_del_giorno", CuboDelGiornoBlock::new, BlockBehaviour.Properties.of()
		.mapColor(MapColor.GOLD)
		.strength(0.6F)
		.sound(SoundType.GLASS)
		.lightLevel(state -> state.getValue(CuboDelGiornoBlock.NOTTE) ? 7 : 15)
		// i pistoni non lo spostano: per il mondo sarebbe un cubo tolto e poi rimesso
		.pushReaction(PushReaction.IMMOVEABLE));

	@Override
	public void onInitialize() {
		MeteoGlobale.init();
		GiornoEterno.init();

		if (FabricLoader.getInstance().isModLoaded("superpistoni")) {
			// Con Super Pistoni installato i due cubi stanno nella scheda di Gattodoro, insieme ai suoi gadget.
			ResourceKey<CreativeModeTab> gattodoro = ResourceKey.create(Registries.CREATIVE_MODE_TAB,
				Identifier.fromNamespaceAndPath("superpistoni", "gattodoro"));
			CreativeModeTabEvents.modifyOutputEvent(gattodoro).register(output -> {
				output.accept(CUBO_DEL_TEMPO);
				output.accept(CUBO_DEL_GIORNO);
			});
		} else {
			// Da solo: inventario creativo, scheda "Redstone", subito dopo il sensore di luce diurna.
			CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.REDSTONE_BLOCKS).register(output -> {
				output.insertAfter(Items.DAYLIGHT_DETECTOR, CUBO_DEL_TEMPO);
				output.insertAfter(CUBO_DEL_TEMPO, CUBO_DEL_GIORNO);
			});
		}

		LOGGER.info("Cubo del Tempo caricato!");
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	/** Registra il blocco e l'oggetto per tenerlo in mano, con lo stesso nome. */
	private static Block registra(String nome, Function<BlockBehaviour.Properties, Block> crea, BlockBehaviour.Properties properties) {
		ResourceKey<Block> blockKey = ResourceKey.create(Registries.BLOCK, id(nome));
		Block block = Registry.register(BuiltInRegistries.BLOCK, blockKey, crea.apply(properties.setId(blockKey)));

		ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, id(nome));
		BlockItem item = new BlockItem(block, new Item.Properties().setId(itemKey).useBlockDescriptionPrefix());
		item.registerBlocks(Item.BY_BLOCK, item);
		Registry.register(BuiltInRegistries.ITEM, itemKey, item);
		return block;
	}
}
