package com.asfalto;

import java.util.List;
import java.util.function.Function;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Tre cubi per fare le strade: asfalto, asfalto con riga tratteggiata, asfalto con riga continua. */
public class Asfalto implements ModInitializer {
	public static final String MOD_ID = "asfalto";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public static Block ASFALTO;
	public static Block RIGA_TRATTEGGIATA;
	public static Block RIGA_CONTINUA;

	@Override
	public void onInitialize() {
		ASFALTO = registra("asfalto", Block::new);
		RIGA_TRATTEGGIATA = registra("asfalto_riga_tratteggiata", AsfaltoRigaBlock::new);
		RIGA_CONTINUA = registra("asfalto_riga_continua", AsfaltoRigaBlock::new);

		// Una scheda tutta sua nell'inventario creativo
		ResourceKey<CreativeModeTab> scheda = ResourceKey.create(Registries.CREATIVE_MODE_TAB, id("asfalto"));
		Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, scheda, FabricCreativeModeTab.builder()
			.title(Component.translatable("itemGroup.asfalto"))
			.icon(() -> new ItemStack(RIGA_TRATTEGGIATA))
			.displayItems((params, output) -> tutti().forEach(output::accept))
			.build());

		LOGGER.info("Asfalto pronto: 3 cubi per le strade");
	}

	public static List<Block> tutti() {
		return List.of(ASFALTO, RIGA_TRATTEGGIATA, RIGA_CONTINUA);
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	/** Duro come la pietra, si rompe con il piccone. */
	private static Block registra(String nome, Function<BlockBehaviour.Properties, Block> fabbrica) {
		ResourceKey<Block> blockKey = ResourceKey.create(Registries.BLOCK, id(nome));
		BlockBehaviour.Properties properties = BlockBehaviour.Properties.of()
			.mapColor(MapColor.COLOR_BLACK)
			.instrument(NoteBlockInstrument.BASEDRUM)
			.requiresCorrectToolForDrops()
			.strength(1.5F, 6.0F)
			.sound(SoundType.STONE)
			.setId(blockKey);
		Block block = Registry.register(BuiltInRegistries.BLOCK, blockKey, fabbrica.apply(properties));

		ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, id(nome));
		BlockItem item = new BlockItem(block, new Item.Properties().setId(itemKey).useBlockDescriptionPrefix());
		item.registerBlocks(Item.BY_BLOCK, item);
		Registry.register(BuiltInRegistries.ITEM, itemKey, item);
		return block;
	}
}
