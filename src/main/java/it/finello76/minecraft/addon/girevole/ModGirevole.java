package it.finello76.minecraft.addon.girevole;

import it.finello76.minecraft.addon.SuperPistoni;
import java.util.Set;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

/** Il pistone appiccicoso girevole, per mulini a vento, ruote panoramiche e giostre. */
public final class ModGirevole {
	/** Sedili, sedie e divani: restano dritti mentre la ruota gira e ci si puo' salire. */
	public static final TagKey<Block> POSTI_A_SEDERE = TagKey.create(Registries.BLOCK, SuperPistoni.id("posti_a_sedere"));

	public static final Block PISTONE_GIREVOLE = blocco();
	public static final BlockEntityType<PistoneGirevoleBlockEntity> PISTONE_GIREVOLE_BE = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE,
		SuperPistoni.id("pistone_girevole"),
		new BlockEntityType<>(PistoneGirevoleBlockEntity::new, Set.of(PISTONE_GIREVOLE))
	);

	private static final ResourceKey<EntityType<?>> POSTO_KEY = ResourceKey.create(Registries.ENTITY_TYPE, SuperPistoni.id("posto_girevole"));
	/** La posizione la calcolano da soli sia il server sia il client (dall'angolo del pistone): inutile spedirla di continuo. */
	public static final EntityType<PostoGirevole> POSTO_GIREVOLE = Registry.register(
		BuiltInRegistries.ENTITY_TYPE,
		POSTO_KEY,
		EntityType.Builder.<PostoGirevole>of(PostoGirevole::new, MobCategory.MISC)
			.sized(0.9F, 0.9F)
			.noSummon()
			.fireImmune()
			.clientTrackingRange(10)
			.updateInterval(10000)
			.build(POSTO_KEY)
	);

	private ModGirevole() {
	}

	public static void init() {
	}

	private static Block blocco() {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, SuperPistoni.id("pistone_girevole"));
		Block block = Registry.register(BuiltInRegistries.BLOCK, key, new PistoneGirevoleBlock(BlockBehaviour.Properties.of()
			.setId(key)
			.mapColor(MapColor.STONE)
			.strength(1.5F)
			.noOcclusion()
			.isRedstoneConductor((state, level, pos) -> false)
			.isSuffocating((state, level, pos) -> false)
			.pushReaction(PushReaction.IMMOVEABLE)));
		ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, SuperPistoni.id("pistone_girevole"));
		BlockItem item = new BlockItem(block, new Item.Properties().setId(itemKey).useBlockDescriptionPrefix());
		item.registerBlocks(Item.BY_BLOCK, item);
		Registry.register(BuiltInRegistries.ITEM, itemKey, item);
		return block;
	}
}
