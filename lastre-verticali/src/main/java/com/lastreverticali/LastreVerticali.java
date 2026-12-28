package com.lastreverticali;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;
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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class LastreVerticali implements ModInitializer {
	public static final String MOD_ID = "lastreverticali";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	/** Tutte le lastre verticali, nell'ordine di {@link Materiali#TUTTI}. */
	private static final List<Block> LASTRE = new ArrayList<>();
	public static final List<Block> TUTTE = Collections.unmodifiableList(LASTRE);

	/** I cubi cavi per l'albero nascosto: tronco, mattoni, lana bianca e lana rossa, ognuno chiuso e con un lato aperto. */
	private static final List<Block> CAVI = new ArrayList<>();
	public static final List<Block> CUBI_CAVI = Collections.unmodifiableList(CAVI);

	@Override
	public void onInitialize() {
		cavo("tronco_cavo_quercia", "oak_log", 5, 5);
		cavo("cubo_cavo_mattoni", "bricks", 0, 0);
		cavo("cubo_cavo_lana_bianca", "white_wool", 30, 60);
		cavo("cubo_cavo_lana_rossa", "red_wool", 30, 60);

		for (Materiali.Materiale m : Materiali.TUTTI) {
			Block base = BuiltInRegistries.BLOCK.getValue(Identifier.withDefaultNamespace(m.base()));
			Block lastra = registra("lastra_verticale_" + m.id(), base, LastraVerticaleBlock::new);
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
			.displayItems((params, output) -> {
				CAVI.forEach(output::accept);
				LASTRE.forEach(output::accept);
			})
			.build());

		LOGGER.info("Lastre Verticali caricate: {}", LASTRE.size());
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	/** Un cubo cavo, chiuso e con entrata; prende fuoco come il blocco di partenza (0 = non brucia). */
	private static void cavo(String nome, String idBase, int accensione, int consumo) {
		Block base = BuiltInRegistries.BLOCK.getValue(Identifier.withDefaultNamespace(idBase));
		for (Block cavo : List.of(registra(nome, base, CuboCavoBlock::new), registra(nome + "_aperto", base, CuboCavoApertoBlock::new))) {
			CAVI.add(cavo);
			if (accensione > 0) {
				FlammableBlockRegistry.getDefaultInstance().add(cavo, accensione, consumo);
			}
		}
	}

	/** Registra il blocco (stesse caratteristiche del blocco di partenza: durezza, suono, attrezzo giusto) e il suo oggetto. */
	private static Block registra(String nome, Block base, Function<BlockBehaviour.Properties, Block> fabbrica) {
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
		if (base == Blocks.OAK_LOG) {
			// il colore sulla mappa del tronco dipende dal suo verso, che il cubo cavo non ha
			properties.mapColor(MapColor.WOOD);
		}
		Block block = Registry.register(BuiltInRegistries.BLOCK, blockKey, fabbrica.apply(properties));

		ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, id(nome));
		BlockItem item = new BlockItem(block, new Item.Properties().setId(itemKey).useBlockDescriptionPrefix());
		item.registerBlocks(Item.BY_BLOCK, item);
		Registry.register(BuiltInRegistries.ITEM, itemKey, item);
		return block;
	}
}
