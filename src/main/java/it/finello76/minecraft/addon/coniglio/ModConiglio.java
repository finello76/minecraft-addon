package it.finello76.minecraft.addon.coniglio;

import it.finello76.minecraft.addon.SuperPistoni;
import it.finello76.minecraft.addon.amico.ModAmico;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

/**
 * Il Coniglio Magichino: un coniglio bianco con il papillon che cammina in piedi come Gattodoro.
 * Il suo cappello a cilindro e' un oggetto a parte: messo in testa e' solo un bel cappello,
 * messo per terra vicino al coniglio... ne esce una magia!
 */
public final class ModConiglio {
	public static final ResourceKey<EntityType<?>> CONIGLIO_KEY = ResourceKey.create(Registries.ENTITY_TYPE, SuperPistoni.id("coniglio_magichino"));
	public static final EntityType<ConiglioMagichino> CONIGLIO = Registry.register(
		BuiltInRegistries.ENTITY_TYPE,
		CONIGLIO_KEY,
		EntityType.Builder.of(ConiglioMagichino::new, MobCategory.CREATURE)
			.sized(0.6F, 1.0F)
			.eyeHeight(0.72F)
			.clientTrackingRange(10)
			.build(CONIGLIO_KEY)
	);

	public static final ResourceKey<Item> UOVO_KEY = ResourceKey.create(Registries.ITEM, SuperPistoni.id("uovo_coniglio_magichino"));
	public static final Item UOVO_CONIGLIO = Registry.register(
		BuiltInRegistries.ITEM, UOVO_KEY, new ConiglioEggItem(new Item.Properties().setId(UOVO_KEY).spawnEgg(CONIGLIO))
	);

	/** Il cappello a cilindro messo per terra (a testa in giu', con l'apertura verso l'alto, come fanno i maghi). */
	public static final ResourceKey<Block> CAPPELLO_BLOCK_KEY = ResourceKey.create(Registries.BLOCK, SuperPistoni.id("cappello_magico"));
	public static final Block CAPPELLO_MAGICO = Registry.register(
		BuiltInRegistries.BLOCK,
		CAPPELLO_BLOCK_KEY,
		new CappelloMagicoBlock(
			BlockBehaviour.Properties.of()
				.setId(CAPPELLO_BLOCK_KEY)
				.mapColor(MapColor.COLOR_BLACK)
				.strength(0.3F)
				.sound(SoundType.WOOL)
				.noOcclusion()
				.pushReaction(PushReaction.POPPED)
		)
	);

	/** Il cappello nell'inventario: si mette in testa (clic destro in aria) oppure per terra (clic destro su un blocco). */
	public static final ResourceKey<Item> CAPPELLO_ITEM_KEY = ResourceKey.create(Registries.ITEM, SuperPistoni.id("cappello_magico"));
	public static final Item CAPPELLO_MAGICO_ITEM = registraCappello();

	private ModConiglio() {
	}

	private static Item registraCappello() {
		BlockItem item = new BlockItem(
			CAPPELLO_MAGICO, new Item.Properties().setId(CAPPELLO_ITEM_KEY).useBlockDescriptionPrefix().stacksTo(1).equippable(EquipmentSlot.HEAD)
		);
		item.registerBlocks(Item.BY_BLOCK, item);
		return Registry.register(BuiltInRegistries.ITEM, CAPPELLO_ITEM_KEY, item);
	}

	public static void init() {
		FabricDefaultAttributeRegistry.register(CONIGLIO, ConiglioMagichino.createAttributes());

		// nella scheda di Gattodoro, subito dopo il suo uovo
		ResourceKey<CreativeModeTab> gattodoro = ResourceKey.create(Registries.CREATIVE_MODE_TAB, SuperPistoni.id("gattodoro"));
		CreativeModeTabEvents.modifyOutputEvent(gattodoro).register(output -> {
			output.insertAfter(ModAmico.UOVO_ROTELLINO, UOVO_CONIGLIO);
			output.insertAfter(UOVO_CONIGLIO, CAPPELLO_MAGICO_ITEM);
		});
	}
}
