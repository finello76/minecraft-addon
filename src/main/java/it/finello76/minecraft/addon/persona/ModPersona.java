package it.finello76.minecraft.addon.persona;

import it.finello76.minecraft.addon.SuperPistoni;
import it.finello76.minecraft.addon.coniglio.ModConiglio;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;

/** Le persone (e i bambini): vivono come i villici ma sembrano giocatori, ognuna diversa. Uova nella scheda di Gattodoro. */
public final class ModPersona {
	public static final ResourceKey<EntityType<?>> PERSONA_KEY = ResourceKey.create(Registries.ENTITY_TYPE, SuperPistoni.id("persona"));
	public static final EntityType<Persona> PERSONA = Registry.register(
		BuiltInRegistries.ENTITY_TYPE,
		PERSONA_KEY,
		EntityType.Builder.<Persona>of(Persona::new, MobCategory.MISC)
			.sized(0.6F, 1.95F)
			.eyeHeight(1.62F)
			.clientTrackingRange(10)
			.build(PERSONA_KEY)
	);

	public static final ResourceKey<Item> UOVO_PERSONA_KEY = ResourceKey.create(Registries.ITEM, SuperPistoni.id("uovo_persona"));
	public static final Item UOVO_PERSONA = Registry.register(
		BuiltInRegistries.ITEM, UOVO_PERSONA_KEY, new UovoPersonaItem(new Item.Properties().setId(UOVO_PERSONA_KEY).spawnEgg(PERSONA), false)
	);
	public static final ResourceKey<Item> UOVO_BAMBINO_KEY = ResourceKey.create(Registries.ITEM, SuperPistoni.id("uovo_bambino"));
	public static final Item UOVO_BAMBINO = Registry.register(
		BuiltInRegistries.ITEM, UOVO_BAMBINO_KEY, new UovoPersonaItem(new Item.Properties().setId(UOVO_BAMBINO_KEY).spawnEgg(PERSONA), true)
	);

	private ModPersona() {
	}

	public static void init() {
		FabricDefaultAttributeRegistry.register(PERSONA, Villager.createAttributes());

		ResourceKey<CreativeModeTab> gattodoro = ResourceKey.create(Registries.CREATIVE_MODE_TAB, SuperPistoni.id("gattodoro"));
		CreativeModeTabEvents.modifyOutputEvent(gattodoro).register(output -> {
			output.insertAfter(ModConiglio.CAPPELLO_MAGICO_ITEM, UOVO_PERSONA);
			output.insertAfter(UOVO_PERSONA, UOVO_BAMBINO);
		});
	}
}
