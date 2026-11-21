package com.persiane;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.registry.FlammableBlockRegistry;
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
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Persiane implements ModInitializer {
	public static final String MOD_ID = "persiane";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public static final Block PERSIANA_VERDE = registra("persiana_verde", MapColor.COLOR_GREEN);
	public static final Block PERSIANA_MARRONE = registra("persiana_marrone", MapColor.COLOR_BROWN);
	public static final Block PERSIANA_BIANCA = registra("persiana_bianca", MapColor.SNOW);

	public static final Block[] TUTTE = {PERSIANA_VERDE, PERSIANA_MARRONE, PERSIANA_BIANCA};

	@Override
	public void onInitialize() {
		// Inventario creativo, scheda "Blocchi da costruzione", subito dopo la botola di quercia.
		if (FabricLoader.getInstance().isModLoaded("arredamento")) {
			// Con l'Arredamento installato le persiane stanno nella scheda "Casa", insieme ai mobili.
			ResourceKey<CreativeModeTab> casa = ResourceKey.create(Registries.CREATIVE_MODE_TAB,
				Identifier.fromNamespaceAndPath("arredamento", "casa"));
			CreativeModeTabEvents.modifyOutputEvent(casa).register(output -> {
				for (Block persiana : TUTTE) {
					output.accept(persiana);
				}
			});
		} else CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.BUILDING_BLOCKS).register(output -> {
			// Da sole: scheda "Blocchi da costruzione", subito dopo la botola di quercia.
			output.insertAfter(Items.OAK_TRAPDOOR, PERSIANA_VERDE);
			output.insertAfter(PERSIANA_VERDE, PERSIANA_MARRONE);
			output.insertAfter(PERSIANA_MARRONE, PERSIANA_BIANCA);
		});

		// sono di legno: bruciano come le porte e le botole
		for (Block persiana : TUTTE) {
			FlammableBlockRegistry.getDefaultInstance().add(persiana, 5, 20);
		}

		LOGGER.info("Persiane caricate!");
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	/** Registra la persiana e l'oggetto per tenerla in mano, con lo stesso nome. */
	private static Block registra(String nome, MapColor colore) {
		ResourceKey<Block> blockKey = ResourceKey.create(Registries.BLOCK, id(nome));
		Block block = Registry.register(BuiltInRegistries.BLOCK, blockKey, new PersianaBlock(BlockBehaviour.Properties.of()
			.mapColor(colore)
			.instrument(NoteBlockInstrument.BASS)
			.strength(3.0F)
			.sound(SoundType.WOOD)
			.noOcclusion()
			.isValidSpawn((state, level, pos, type) -> false)
			.ignitedByLava()
			// come le porte: se un pistone la spinge, si stacca e cade come oggetto
			.pushReaction(PushReaction.POPPED)
			.setId(blockKey)));

		ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, id(nome));
		BlockItem item = new BlockItem(block, new Item.Properties().setId(itemKey).useBlockDescriptionPrefix());
		item.registerBlocks(Item.BY_BLOCK, item);
		Registry.register(BuiltInRegistries.ITEM, itemKey, item);
		return block;
	}
}
