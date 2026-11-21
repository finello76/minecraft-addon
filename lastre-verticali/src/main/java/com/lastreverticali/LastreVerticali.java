package com.lastreverticali;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.fabricmc.fabric.api.registry.FlammableBlockRegistry;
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
import net.minecraft.world.level.block.state.BlockBehaviour;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class LastreVerticali implements ModInitializer {
	public static final String MOD_ID = "lastreverticali";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	/** Tutte le lastre verticali, nell'ordine di {@link Materiali#TUTTI}. */
	private static final List<Block> LASTRE = new ArrayList<>();
	public static final List<Block> TUTTE = Collections.unmodifiableList(LASTRE);

	@Override
	public void onInitialize() {
		for (Materiali.Materiale m : Materiali.TUTTI) {
			Block base = BuiltInRegistries.BLOCK.getValue(Identifier.withDefaultNamespace(m.base()));
			Block lastra = registra("lastra_verticale_" + m.id(), base);
			LASTRE.add(lastra);
			switch (m.tipo()) {
				case LEGNO -> FlammableBlockRegistry.getDefaultInstance().add(lastra, 5, 20);
				case LANA -> FlammableBlockRegistry.getDefaultInstance().add(lastra, 30, 60);
				case PIETRA -> {
				}
			}
		}

		// La scheda "Costruzioni": qui ci sono le lastre, e ci entrano anche asfalto e nuvole se installati
		ResourceKey<CreativeModeTab> scheda = ResourceKey.create(Registries.CREATIVE_MODE_TAB, id("lastre_verticali"));
		Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, scheda, FabricCreativeModeTab.builder()
			.title(Component.translatable("itemGroup.lastreverticali"))
			.icon(() -> new ItemStack(LASTRE.getFirst()))
			.displayItems((params, output) -> LASTRE.forEach(output::accept))
			.build());

		LOGGER.info("Lastre Verticali caricate: {}", LASTRE.size());
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	/** Registra la lastra (stesse caratteristiche del blocco di partenza: durezza, suono, attrezzo giusto) e il suo oggetto. */
	private static Block registra(String nome, Block base) {
		ResourceKey<Block> blockKey = ResourceKey.create(Registries.BLOCK, id(nome));
		BlockBehaviour.Properties properties = BlockBehaviour.Properties.ofLegacyCopy(base)
			// come le lastre normali: la telecamera "dentro" la lastra non vede nero
			.isViewBlocking((state, level, pos, box) -> {
				for (var pezzo : state.getOcclusionShape().toAabbs()) {
					if (pezzo.move(pos).intersects(box)) {
						return true;
					}
				}
				return false;
			})
			.setId(blockKey);
		Block block = Registry.register(BuiltInRegistries.BLOCK, blockKey, new LastraVerticaleBlock(properties));

		ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, id(nome));
		BlockItem item = new BlockItem(block, new Item.Properties().setId(itemKey).useBlockDescriptionPrefix());
		item.registerBlocks(Item.BY_BLOCK, item);
		Registry.register(BuiltInRegistries.ITEM, itemKey, item);
		return block;
	}
}
