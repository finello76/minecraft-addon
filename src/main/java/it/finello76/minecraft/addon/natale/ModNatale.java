package it.finello76.minecraft.addon.natale;

import it.finello76.minecraft.addon.SuperPistoni;
import it.finello76.minecraft.addon.persona.ModPersona;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;

/**
 * Natale: Babbo Natale, gli elfi, le renne (fatte partendo dal cavallo) e la slitta volante con lo spazio per i regali.
 * Di notte Babbo Natale sale sulla slitta e porta un regalo a ogni bambino che dorme. Tutto nella scheda di Gattodoro.
 */
public final class ModNatale {
	private static <T extends net.minecraft.world.entity.Entity> EntityType<T> entita(final String nome, final EntityType.Builder<T> builder) {
		ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, SuperPistoni.id(nome));
		return Registry.register(BuiltInRegistries.ENTITY_TYPE, key, builder.build(key));
	}

	public static final EntityType<BabboNatale> BABBO_NATALE = entita("babbo_natale",
		EntityType.Builder.<BabboNatale>of(BabboNatale::new, MobCategory.MISC).sized(0.7F, 1.95F).eyeHeight(1.62F).vehicleAttachment(net.minecraft.world.entity.Avatar.DEFAULT_VEHICLE_ATTACHMENT).clientTrackingRange(10));
	public static final EntityType<Elfo> ELFO = entita("elfo",
		EntityType.Builder.<Elfo>of(Elfo::new, MobCategory.MISC).sized(0.45F, 1.15F).eyeHeight(0.95F).clientTrackingRange(10));
	public static final EntityType<Renna> RENNA = entita("renna",
		EntityType.Builder.<Renna>of(Renna::new, MobCategory.CREATURE).sized(1.3964844F, 1.6F).eyeHeight(1.52F).clientTrackingRange(10));
	public static final EntityType<Slitta> SLITTA = entita("slitta",
		EntityType.Builder.<Slitta>of(Slitta::new, MobCategory.MISC).sized(1.6F, 1.1F).clientTrackingRange(10).updateInterval(1));

	private static Item uovo(final String nome, final EntityType<?> tipo) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, SuperPistoni.id(nome));
		return Registry.register(BuiltInRegistries.ITEM, key, new SpawnEggItem(new Item.Properties().setId(key).spawnEgg(tipo)));
	}

	public static final Item UOVO_BABBO_NATALE = uovo("uovo_babbo_natale", BABBO_NATALE);
	public static final Item UOVO_ELFO = uovo("uovo_elfo", ELFO);
	public static final Item UOVO_RENNA = uovo("uovo_renna", RENNA);

	public static final ResourceKey<Item> SLITTA_KEY = ResourceKey.create(Registries.ITEM, SuperPistoni.id("slitta"));
	public static final Item SLITTA_ITEM = Registry.register(BuiltInRegistries.ITEM, SLITTA_KEY,
		new SlittaItem(new Item.Properties().setId(SLITTA_KEY).stacksTo(1)));

	private ModNatale() {
	}

	public static void init() {
		FabricDefaultAttributeRegistry.register(BABBO_NATALE, BabboNatale.createAttributes());
		FabricDefaultAttributeRegistry.register(ELFO, Elfo.createAttributes());
		FabricDefaultAttributeRegistry.register(RENNA, Renna.createRennaAttributes());

		ResourceKey<CreativeModeTab> gattodoro = ResourceKey.create(Registries.CREATIVE_MODE_TAB, SuperPistoni.id("gattodoro"));
		CreativeModeTabEvents.modifyOutputEvent(gattodoro).register(output -> {
			output.insertAfter(ModPersona.UOVO_BAMBINO, UOVO_BABBO_NATALE);
			output.insertAfter(UOVO_BABBO_NATALE, UOVO_ELFO);
			output.insertAfter(UOVO_ELFO, UOVO_RENNA);
			output.insertAfter(UOVO_RENNA, SLITTA_ITEM);
		});
	}
}
