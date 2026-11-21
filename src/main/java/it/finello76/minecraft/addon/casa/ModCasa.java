package it.finello76.minecraft.addon.casa;

import it.finello76.minecraft.addon.SuperPistoni;
import java.util.List;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.ItemLore;

/**
 * Il Cubo Casa, gadget di Gattodoro: si lancia e dove cade nasce una casa arredata.
 * Qui si registrano l'oggetto, il cubo in volo e il tipo di casa scelto (salvato nell'oggetto).
 */
public final class ModCasa {
	/** Il tipo di casa scelto con accovacciato + clic (indice di {@link TipoCasa}); se manca, la casa e' a sorpresa. */
	public static final DataComponentType<Integer> TIPO_CASA = Registry.register(
		BuiltInRegistries.DATA_COMPONENT_TYPE,
		SuperPistoni.id("tipo_casa"),
		DataComponentType.<Integer>builder().persistent(ExtraCodecs.NON_NEGATIVE_INT).networkSynchronized(ByteBufCodecs.VAR_INT).build()
	);

	public static final ResourceKey<Item> CUBO_CASA_KEY = ResourceKey.create(Registries.ITEM, SuperPistoni.id("cubo_casa"));
	public static final Item CUBO_CASA = Registry.register(
		BuiltInRegistries.ITEM,
		CUBO_CASA_KEY,
		new CuboCasaItem(List.of(TipoCasa.values()), "superpistoni.casa", new Item.Properties()
			.setId(CUBO_CASA_KEY)
			.stacksTo(1)
			.component(DataComponents.LORE, new ItemLore(List.of(
				spiegazione("superpistoni.casa.aiuto.lancia"),
				spiegazione("superpistoni.casa.aiuto.cambia"),
				spiegazione("superpistoni.casa.aiuto.togli")
			))))
	);

	/** Il Cubo Castello: come il Cubo Casa, ma costruisce castelli medievali veri (in piccolo). */
	public static final ResourceKey<Item> CUBO_CASTELLO_KEY = ResourceKey.create(Registries.ITEM, SuperPistoni.id("cubo_castello"));
	public static final Item CUBO_CASTELLO = Registry.register(
		BuiltInRegistries.ITEM,
		CUBO_CASTELLO_KEY,
		new CuboCasaItem(List.of(TipoCastello.values()), "superpistoni.castello", new Item.Properties()
			.setId(CUBO_CASTELLO_KEY)
			.stacksTo(1)
			.component(DataComponents.LORE, new ItemLore(List.of(
				spiegazione("superpistoni.castello.aiuto.lancia"),
				spiegazione("superpistoni.castello.aiuto.cambia"),
				spiegazione("superpistoni.castello.aiuto.togli")
			))))
	);

	public static final ResourceKey<EntityType<?>> CUBO_CASA_LANCIATO_KEY = ResourceKey.create(Registries.ENTITY_TYPE, SuperPistoni.id("cubo_casa"));
	public static final EntityType<CuboCasaLanciato> CUBO_CASA_LANCIATO = Registry.register(
		BuiltInRegistries.ENTITY_TYPE,
		CUBO_CASA_LANCIATO_KEY,
		EntityType.Builder.<CuboCasaLanciato>of(CuboCasaLanciato::new, MobCategory.MISC)
			.noLootTable()
			.sized(0.25F, 0.25F)
			.clientTrackingRange(4)
			.updateInterval(10)
			.build(CUBO_CASA_LANCIATO_KEY)
	);

	private ModCasa() {
	}

	public static void init() {
		ServerTickEvents.END_SERVER_TICK.register(server -> Cantiere.tick());
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> Cantiere.finisciTutti());
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> Cantiere.dimentica());

		// nella scheda Gattodoro, dopo il cubo "a sorpresa" (che sta tra i gadget), un cubo per ogni tipo di casa
		ResourceKey<CreativeModeTab> scheda = ResourceKey.create(Registries.CREATIVE_MODE_TAB, SuperPistoni.id("gattodoro"));
		CreativeModeTabEvents.modifyOutputEvent(scheda).register(output -> {
			output.insertAfter(CUBO_CASA, ((CuboCasaItem) CUBO_CASA).varianti());
			output.insertAfter(CUBO_CASTELLO, ((CuboCasaItem) CUBO_CASTELLO).varianti());
		});
	}

	private static Component spiegazione(final String chiave) {
		return Component.translatable(chiave).withStyle(style -> style.withItalic(false).withColor(ChatFormatting.GRAY));
	}
}
