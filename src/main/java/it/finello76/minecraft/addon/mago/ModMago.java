package it.finello76.minecraft.addon.mago;

import it.finello76.minecraft.addon.SuperPistoni;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;

/** Il mago: il bastone che solleva i cubi in una cupola, il cappello con la barba e il vestito. */
public final class ModMago {
	/** Tenuto in mano (destra o sinistra) alza i cubi intorno a chi cammina: vedi {@link Cupola}. */
	public static final Item BASTONE_MAGICO = item("bastone_magico", Item::new, new Item.Properties().stacksTo(1)
		.component(DataComponents.LORE, new ItemLore(List.of(Component.translatable("item.superpistoni.bastone_magico.nota").withStyle(ChatFormatting.AQUA)))));
	/** Cappello a punta, capelli, baffi e barba lunga: tutto insieme. */
	public static final Item CAPPELLO_MAGO = indossabile("cappello_mago", EquipmentSlot.HEAD);
	/** Tunica, maniche larghe e mantello. */
	public static final Item VESTITO_MAGO = indossabile("vestito_mago", EquipmentSlot.CHEST);

	public static final List<Item> OGGETTI = List.of(BASTONE_MAGICO, CAPPELLO_MAGO, VESTITO_MAGO);

	/** Sta al posto di un cubo sollevato e se lo ricorda finche' non torna giu'. Non si prende e non si rompe. */
	public static final Block CUBO_FLUTTUANTE = cuboFluttuante();
	public static final BlockEntityType<CuboFluttuanteBlockEntity> CUBO_FLUTTUANTE_ENTITY = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE,
		SuperPistoni.id("cubo_fluttuante"),
		new BlockEntityType<>(CuboFluttuanteBlockEntity::new, Set.of(CUBO_FLUTTUANTE))
	);

	private ModMago() {
	}

	public static void init() {
		ServerTickEvents.END_SERVER_TICK.register(Cupola::tick);
		CreativeModeTabEvents.modifyOutputEvent(ResourceKey.create(Registries.CREATIVE_MODE_TAB, SuperPistoni.id("gattodoro")))
			.register(output -> OGGETTI.forEach(output::accept));
	}

	private static Block cuboFluttuante() {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, SuperPistoni.id("cubo_fluttuante"));
		return Registry.register(BuiltInRegistries.BLOCK, key, new CuboFluttuanteBlock(BlockBehaviour.Properties.of()
			.setId(key)
			.strength(-1.0F, 3600000.0F)
			.noLootTable()
			.noOcclusion()
			.dynamicShape()
			.forceSolidOn() // l'acqua non ci entra
			.isValidSpawn((state, level, pos, type) -> false)
			.isSuffocating((state, level, pos) -> false)
			.isViewBlocking((state, level, pos, box) -> false)
			.isRedstoneConductor((state, level, pos) -> false)
			.sound(SoundType.AMETHYST)
			.pushReaction(PushReaction.IMMOVEABLE)));
	}

	private static Item indossabile(final String nome, final EquipmentSlot slot) {
		// il disegno addosso lo fa il client (AbitoMagoRenderer): l'asset serve solo a dire che e' un indumento
		return item(nome, Item::new, new Item.Properties().stacksTo(1).component(DataComponents.EQUIPPABLE, Equippable.builder(slot)
			.setEquipSound(SoundEvents.ARMOR_EQUIP_LEATHER)
			.setAsset(ResourceKey.create(EquipmentAssets.ROOT_ID, SuperPistoni.id(nome)))
			.build()));
	}

	private static Item item(final String nome, final Function<Item.Properties, Item> factory, final Item.Properties properties) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, SuperPistoni.id(nome));
		return Registry.register(BuiltInRegistries.ITEM, key, factory.apply(properties.setId(key)));
	}
}
