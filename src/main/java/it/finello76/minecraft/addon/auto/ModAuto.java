package it.finello76.minecraft.addon.auto;

import it.finello76.minecraft.addon.SuperPistoni;
import it.finello76.minecraft.addon.auto.PezzoAutoBlock.Tipo;
import java.util.List;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityDataRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

/** I pezzi per costruire le automobili e la macchina che viaggia. */
public final class ModAuto {
	public static final Block RUOTA = blocco("ruota", Tipo.RUOTA, MapColor.COLOR_BLACK);
	public static final Block VOLANTE = blocco("volante", Tipo.VOLANTE, MapColor.COLOR_GRAY);
	public static final Block PULSANTE_AVANTI = blocco("pulsante_avanti", Tipo.AVANTI, MapColor.COLOR_LIGHT_GREEN);
	public static final Block PULSANTE_INDIETRO = blocco("pulsante_indietro", Tipo.INDIETRO, MapColor.COLOR_RED);

	public static final List<Block> PEZZI = List.of(RUOTA, VOLANTE, PULSANTE_AVANTI, PULSANTE_INDIETRO);

	public static final ResourceKey<EntityType<?>> AUTOMOBILE_KEY = ResourceKey.create(Registries.ENTITY_TYPE, SuperPistoni.id("automobile"));
	public static final EntityType<Automobile> AUTOMOBILE = Registry.register(
		BuiltInRegistries.ENTITY_TYPE,
		AUTOMOBILE_KEY,
		EntityType.Builder.<Automobile>of(Automobile::new, MobCategory.MISC)
			.sized(1.0F, 1.0F)
			.fireImmune()
			.clientTrackingRange(10)
			.updateInterval(1)
			.build(AUTOMOBILE_KEY)
	);

	/** La scheda "Automobili" dell'inventario creativo. */
	public static final CreativeModeTab SCHEDA = FabricCreativeModeTab.builder()
		.title(Component.translatable("itemGroup.superpistoni.automobili"))
		.icon(() -> new ItemStack(RUOTA))
		.displayItems((parameters, output) -> PEZZI.forEach(output::accept))
		.build();

	private ModAuto() {
	}

	public static void init() {
		FabricEntityDataRegistry.register(SuperPistoni.id("carrozzeria"), Automobile.SERIALIZER);
		Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, SuperPistoni.id("automobili"), SCHEDA);
	}

	private static Block blocco(final String nome, final Tipo tipo, final MapColor colore) {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, SuperPistoni.id(nome));
		BlockBehaviour.Properties properties = BlockBehaviour.Properties.of()
			.mapColor(colore)
			.strength(1.5F)
			.sound(SoundType.METAL)
			.noOcclusion()
			.setId(key);
		Block block = Registry.register(BuiltInRegistries.BLOCK, key, new PezzoAutoBlock(tipo, properties));
		ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, SuperPistoni.id(nome));
		BlockItem item = new BlockItem(block, new Item.Properties().setId(itemKey).useBlockDescriptionPrefix());
		item.registerBlocks(Item.BY_BLOCK, item);
		Registry.register(BuiltInRegistries.ITEM, itemKey, item);
		return block;
	}
}
