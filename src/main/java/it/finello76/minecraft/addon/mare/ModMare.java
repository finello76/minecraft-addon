package it.finello76.minecraft.addon.mare;

import it.finello76.minecraft.addon.SuperPistoni;
import it.finello76.minecraft.addon.nave.ModNave;
import java.util.List;
import java.util.function.Function;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

/**
 * La spiaggia: paguro, granchio, aragosta, cavalluccio marino (uova nella scheda di Gattodoro) e la palma a pezzi con le
 * noci di cocco (nella scheda "Costruzioni", o con le navi se le Lastre verticali non ci sono).
 */
public final class ModMare {
	public static final EntityType<Paguro> PAGURO = entita("paguro",
		EntityType.Builder.of(Paguro::new, MobCategory.CREATURE).sized(0.55F, 0.6F).eyeHeight(0.3F).clientTrackingRange(8));
	public static final EntityType<AnimaleDiSpiaggia> GRANCHIO = entita("granchio",
		EntityType.Builder.of(AnimaleDiSpiaggia::new, MobCategory.CREATURE).sized(0.7F, 0.45F).eyeHeight(0.35F).clientTrackingRange(8));
	public static final EntityType<AnimaleDiSpiaggia> ARAGOSTA = entita("aragosta",
		EntityType.Builder.of(AnimaleDiSpiaggia::new, MobCategory.CREATURE).sized(0.7F, 0.4F).eyeHeight(0.3F).clientTrackingRange(8));
	public static final EntityType<CavalluccioMarino> CAVALLUCCIO_MARINO = entita("cavalluccio_marino",
		EntityType.Builder.<CavalluccioMarino>of(CavalluccioMarino::new, MobCategory.WATER_AMBIENT).sized(0.45F, 0.95F).eyeHeight(0.75F).clientTrackingRange(8));

	/** La palma senza noci, mentre si rovescia. */
	public static final EntityType<PalmaCheCade> PALMA_CHE_CADE = entita("palma_che_cade",
		EntityType.Builder.<PalmaCheCade>of(PalmaCheCade::new, MobCategory.MISC).sized(0.6F, 1.0F).fireImmune().clientTrackingRange(8).updateInterval(1));

	public static final Item UOVO_PAGURO = uovo("uovo_paguro", PAGURO);
	public static final Item UOVO_GRANCHIO = uovo("uovo_granchio", GRANCHIO);
	public static final Item UOVO_ARAGOSTA = uovo("uovo_aragosta", ARAGOSTA);
	public static final Item UOVO_CAVALLUCCIO_MARINO = uovo("uovo_cavalluccio_marino", CAVALLUCCIO_MARINO);

	public static final Block TRONCO_DI_PALMA = blocco("tronco_di_palma", TroncoDiPalmaBlock::new,
		BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(1.5F, 3.0F).sound(SoundType.WOOD).ignitedByLava().noOcclusion());
	public static final Block CIMA_DI_PALMA = blocco("cima_di_palma", CimaDiPalmaBlock::new,
		BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).strength(1.0F).sound(SoundType.AZALEA_LEAVES).ignitedByLava().noOcclusion());
	public static final Block FOGLIA_DI_PALMA = blocco("foglia_di_palma", FogliaDiPalmaBlock::new,
		BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).strength(0.3F).sound(SoundType.AZALEA_LEAVES).ignitedByLava().noOcclusion().noCollision());

	/** Si mangia sempre, anche a pancia piena (come la mela d'oro, ma nutre come una mela). */
	public static final Item NOCE_DI_COCCO = oggetto("noce_di_cocco",
		p -> new Item(p.food(new FoodProperties.Builder().nutrition(4).saturationModifier(0.6F).alwaysEdible().build())));

	private ModMare() {
	}

	public static void init() {
		FabricDefaultAttributeRegistry.register(PAGURO, AnimaleDiSpiaggia.createAttributes(8.0, 0.14));
		FabricDefaultAttributeRegistry.register(GRANCHIO, AnimaleDiSpiaggia.createAttributes(8.0, 0.22));
		FabricDefaultAttributeRegistry.register(ARAGOSTA, AnimaleDiSpiaggia.createAttributes(10.0, 0.18));
		FabricDefaultAttributeRegistry.register(CAVALLUCCIO_MARINO, CavalluccioMarino.createAttributes());

		CreativeModeTabEvents.modifyOutputEvent(ResourceKey.create(Registries.CREATIVE_MODE_TAB, SuperPistoni.id("gattodoro")))
			.register(output -> output.insertAfter(ModNave.UOVO_SCIMMIA, UOVO_PAGURO, UOVO_GRANCHIO, UOVO_ARAGOSTA, UOVO_CAVALLUCCIO_MARINO));

		List<Item> palma = List.of(TRONCO_DI_PALMA.asItem(), CIMA_DI_PALMA.asItem(), FOGLIA_DI_PALMA.asItem(), NOCE_DI_COCCO);
		Identifier scheda = FabricLoader.getInstance().isModLoaded("lastreverticali")
			? Identifier.fromNamespaceAndPath("lastreverticali", "lastre_verticali") : SuperPistoni.id("pistoni");
		CreativeModeTabEvents.modifyOutputEvent(ResourceKey.<CreativeModeTab>create(Registries.CREATIVE_MODE_TAB, scheda)).register(output -> {
			if (scheda.getNamespace().equals(SuperPistoni.MOD_ID)) {
				palma.forEach(output::accept);
			} else {
				// in cima, prima delle 101 lastre
				palma.reversed().forEach(output::prepend);
			}
		});
	}

	private static <T extends Entity> EntityType<T> entita(final String nome, final EntityType.Builder<T> builder) {
		ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, SuperPistoni.id(nome));
		return Registry.register(BuiltInRegistries.ENTITY_TYPE, key, builder.build(key));
	}

	private static Item uovo(final String nome, final EntityType<?> tipo) {
		return oggetto(nome, p -> new SpawnEggItem(p.spawnEgg(tipo)));
	}

	private static Item oggetto(final String nome, final Function<Item.Properties, Item> factory) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, SuperPistoni.id(nome));
		return Registry.register(BuiltInRegistries.ITEM, key, factory.apply(new Item.Properties().setId(key)));
	}

	private static Block blocco(final String nome, final Function<BlockBehaviour.Properties, Block> factory, final BlockBehaviour.Properties properties) {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, SuperPistoni.id(nome));
		Block block = Registry.register(BuiltInRegistries.BLOCK, key, factory.apply(properties.setId(key)));
		oggetto(nome, p -> {
			BlockItem item = new BlockItem(block, p.useBlockDescriptionPrefix());
			item.registerBlocks(Item.BY_BLOCK, item);
			return item;
		});
		return block;
	}
}
