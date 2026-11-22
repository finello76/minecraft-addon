package it.finello76.minecraft.addon.nuvole;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Function;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.loader.api.FabricLoader;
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

/** Nuvole per costruire castelli e templi in cielo, e i pezzi di marmo per le colonne dei templi greci. */
public class Nuvole implements ModInitializer {
	public static final String MOD_ID = "nuvole";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	private static final List<Block> BLOCCHI = new ArrayList<>();

	public static Block NUVOLA;
	public static Block LASTRA_DI_NUVOLA;
	public static Block SCALINI_DI_NUVOLA;

	public static Block COLONNA_BASE;
	public static Block COLONNA_FUSTO;
	public static Block COLONNA_CAPITELLO;
	public static Block TRABEAZIONE;
	/** Marmo liscio, come la trabeazione ma senza greca: per muri e riempimenti. */
	public static Block BLOCCO_DI_MARMO;

	@Override
	public void onInitialize() {
		// le nuvole compaiono davanti a te anche nel vuoto (NuvolaItem)
		NUVOLA = registra("nuvola", NuvolaBlock::new, nuvola(), NuvolaItem::new);
		LASTRA_DI_NUVOLA = registra("lastra_di_nuvola", NuvolaBlock.Lastra::new, nuvola(), NuvolaItem::new);
		SCALINI_DI_NUVOLA = registra("scalini_di_nuvola", p -> new NuvolaBlock.Scalini(NUVOLA.defaultBlockState(), p), nuvola(), NuvolaItem::new);

		COLONNA_BASE = registra("colonna_base", p -> new ColonnaBlock(ColonnaBlock.Pezzo.BASE, p), marmo().noOcclusion(), BlockItem::new);
		COLONNA_FUSTO = registra("colonna_fusto", p -> new ColonnaBlock(ColonnaBlock.Pezzo.FUSTO, p), marmo().noOcclusion(), BlockItem::new);
		COLONNA_CAPITELLO = registra("colonna_capitello", p -> new ColonnaBlock(ColonnaBlock.Pezzo.CAPITELLO, p), marmo().noOcclusion(), BlockItem::new);
		TRABEAZIONE = registra("trabeazione", Block::new, marmo(), BlockItem::new);
		BLOCCO_DI_MARMO = registra("blocco_di_marmo", Block::new, marmo(), BlockItem::new);

		if (FabricLoader.getInstance().isModLoaded("lastreverticali")) {
			// Per non avere troppe schede: con le Lastre verticali installate, nuvole e colonne vanno in cima a "Costruzioni".
			ResourceKey<CreativeModeTab> costruzioni = ResourceKey.create(Registries.CREATIVE_MODE_TAB,
				Identifier.fromNamespaceAndPath("lastreverticali", "lastre_verticali"));
			CreativeModeTabEvents.modifyOutputEvent(costruzioni).register(output -> {
				for (int i = BLOCCHI.size() - 1; i >= 0; i--) {
					output.prepend(BLOCCHI.get(i));
				}
			});
		} else {
			// Da solo: una scheda tutta sua nell'inventario creativo
			ResourceKey<CreativeModeTab> scheda = ResourceKey.create(Registries.CREATIVE_MODE_TAB, id("nuvole"));
			Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, scheda, FabricCreativeModeTab.builder()
				.title(Component.translatable("itemGroup.nuvole"))
				.icon(() -> new ItemStack(NUVOLA))
				.displayItems((params, output) -> BLOCCHI.forEach(output::accept))
				.build());
		}

		LOGGER.info("Nuvole pronte: {} blocchi per costruire in cielo", BLOCCHI.size());
	}

	/** Tutti i blocchi del mod, nell'ordine del menu creativo. */
	public static List<Block> tutti() {
		return Collections.unmodifiableList(BLOCCHI);
	}

	public static Identifier id(final String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	/** Morbida come la lana: si rompe subito anche a mani nude. */
	private static BlockBehaviour.Properties nuvola() {
		return BlockBehaviour.Properties.of()
			.mapColor(MapColor.SNOW)
			.strength(0.2F)
			.sound(SoundType.WOOL);
	}

	/** Come il quarzo: serve il piccone. */
	private static BlockBehaviour.Properties marmo() {
		return BlockBehaviour.Properties.of()
			.mapColor(MapColor.QUARTZ)
			.instrument(NoteBlockInstrument.BASEDRUM)
			.requiresCorrectToolForDrops()
			.strength(0.8F)
			.sound(SoundType.STONE);
	}

	private static Block registra(final String nome, final Function<BlockBehaviour.Properties, Block> fabbrica,
		final BlockBehaviour.Properties properties, final BiFunction<Block, Item.Properties, BlockItem> oggetto) {
		ResourceKey<Block> blockKey = ResourceKey.create(Registries.BLOCK, id(nome));
		Block block = Registry.register(BuiltInRegistries.BLOCK, blockKey, fabbrica.apply(properties.setId(blockKey)));

		ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, id(nome));
		BlockItem item = oggetto.apply(block, new Item.Properties().setId(itemKey).useBlockDescriptionPrefix());
		item.registerBlocks(Item.BY_BLOCK, item);
		Registry.register(BuiltInRegistries.ITEM, itemKey, item);
		BLOCCHI.add(block);
		return block;
	}
}
