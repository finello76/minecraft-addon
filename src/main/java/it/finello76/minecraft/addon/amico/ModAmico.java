package it.finello76.minecraft.addon.amico;

import it.finello76.minecraft.addon.SuperPistoni;
import com.mojang.serialization.Codec;
import it.finello76.minecraft.addon.amico.gadget.ModGadget;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item;

/** Rotellino, il robottino amico: registrazione dell'entita' e del suo uovo generatore. */
public final class ModAmico {
	public static final ResourceKey<EntityType<?>> ROTELLINO_KEY = ResourceKey.create(Registries.ENTITY_TYPE, SuperPistoni.id("rotellino"));
	public static final EntityType<Rotellino> ROTELLINO = Registry.register(
		BuiltInRegistries.ENTITY_TYPE,
		ROTELLINO_KEY,
		EntityType.Builder.of(Rotellino::new, MobCategory.CREATURE)
			.sized(0.6F, 1.0F)
			.eyeHeight(0.72F)
			.clientTrackingRange(10)
			.build(ROTELLINO_KEY)
	);

	/**
	 * Il nome con cui Gattodoro chiama il giocatore, insegnato con il cartellino (accovacciato + clic).
	 * Sta sul giocatore, cosi' vale per tutti i suoi Gattodoro e resta anche dopo l'uovo o la morte.
	 */
	public static final AttachmentType<String> NOME_AMICO = AttachmentRegistry.create(
		SuperPistoni.id("nome_amico"),
		builder -> builder.persistent(Codec.STRING).copyOnDeath()
	);

	public static final ResourceKey<Item> UOVO_KEY = ResourceKey.create(Registries.ITEM, SuperPistoni.id("uovo_rotellino"));
	public static final Item UOVO_ROTELLINO = Registry.register(
		BuiltInRegistries.ITEM,
		UOVO_KEY,
		new RotellinoEggItem(new Item.Properties().setId(UOVO_KEY).spawnEgg(ROTELLINO))
	);

	/** La scheda "Gattodoro" dell'inventario creativo: l'uovo e tutti i gadget dello zainetto. */
	public static final CreativeModeTab SCHEDA = FabricCreativeModeTab.builder()
		.title(Component.translatable("itemGroup.superpistoni.gattodoro"))
		.icon(() -> new ItemStack(UOVO_ROTELLINO))
		.displayItems((parameters, output) -> {
			output.accept(UOVO_ROTELLINO);
			for (Item gadget : ModGadget.GADGET) {
				output.accept(gadget);
			}
		})
		.build();

	private ModAmico() {
	}

	public static void init() {
		ModGadget.init();
		FabricDefaultAttributeRegistry.register(ROTELLINO, Rotellino.createAttributes());
		Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, SuperPistoni.id("gattodoro"), SCHEDA);
	}
}
