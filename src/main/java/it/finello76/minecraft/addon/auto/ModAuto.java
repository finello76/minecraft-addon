package it.finello76.minecraft.addon.auto;

import it.finello76.minecraft.addon.SuperPistoni;
import it.finello76.minecraft.addon.auto.PezzoAutoBlock.Tipo;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.function.Function;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityDataRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

/** I pezzi per costruire le automobili e la macchina che viaggia. */
public final class ModAuto {
	public static final Block RUOTA = blocco("ruota", p -> new PezzoAutoBlock(Tipo.RUOTA, p), metallo(MapColor.COLOR_BLACK));
	public static final Block VOLANTE = blocco("volante", p -> new PezzoAutoBlock(Tipo.VOLANTE, p), metallo(MapColor.COLOR_GRAY));

	public static final List<Block> SEDILI = new ArrayList<>();
	public static final List<Block> SPORTELLI = new ArrayList<>();
	public static final List<Block> PORTABAGAGLI = new ArrayList<>();

	static {
		for (ColoreAuto colore : ColoreAuto.SEDILI) {
			SEDILI.add(blocco("sedile_" + colore.nome(), p -> new SedileBlock(colore, p),
				BlockBehaviour.Properties.of().mapColor(colore.mappa()).strength(0.8F).sound(SoundType.WOOL).noOcclusion()));
		}
		for (ColoreAuto colore : ColoreAuto.CARROZZERIA) {
			SPORTELLI.add(blocco("sportello_" + colore.nome(), p -> new SportelloBlock(colore, p), metallo(colore.mappa())));
		}
		for (ColoreAuto colore : ColoreAuto.CARROZZERIA) {
			PORTABAGAGLI.add(blocco("portabagagli_" + colore.nome(), p -> new PortabagagliBlock(colore, p), metallo(colore.mappa())));
		}
	}

	public static final Block VETRO = blocco("vetro_auto", VetroBlock::new,
		BlockBehaviour.Properties.of().mapColor(MapColor.NONE).strength(0.5F).sound(SoundType.GLASS).noOcclusion());

	/** Tutti i pezzi, nell'ordine dell'inventario creativo. */
	public static final List<Block> PEZZI = elenco();

	public static final BlockEntityType<PortabagagliBlockEntity> PORTABAGAGLI_BE = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE,
		SuperPistoni.id("portabagagli"),
		new BlockEntityType<>(PortabagagliBlockEntity::new, new HashSet<>(PORTABAGAGLI))
	);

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

	public static final ResourceKey<EntityType<?>> POSTO_SEDILE_KEY = ResourceKey.create(Registries.ENTITY_TYPE, SuperPistoni.id("posto_sedile"));
	public static final EntityType<PostoSedile> POSTO_SEDILE = Registry.register(
		BuiltInRegistries.ENTITY_TYPE,
		POSTO_SEDILE_KEY,
		EntityType.Builder.<PostoSedile>of(PostoSedile::new, MobCategory.MISC)
			.sized(0.2F, 0.2F)
			.noSummon()
			.clientTrackingRange(10)
			.build(POSTO_SEDILE_KEY)
	);

	private ModAuto() {
	}

	/** I pezzi stanno nella scheda "Pistoni, ascensore e auto" (vedi SuperPistoni), per non avere troppe schede. */
	public static void init() {
		FabricEntityDataRegistry.register(SuperPistoni.id("carrozzeria"), Automobile.SERIALIZER);
		FabricEntityDataRegistry.register(SuperPistoni.id("posti_auto"), Automobile.SERIALIZER_POSTI);
		FabricEntityDataRegistry.register(SuperPistoni.id("appesi_auto"), Automobile.SERIALIZER_APPESI);
	}

	private static List<Block> elenco() {
		List<Block> pezzi = new ArrayList<>();
		pezzi.add(RUOTA);
		pezzi.add(VOLANTE);
		pezzi.addAll(SEDILI);
		pezzi.addAll(SPORTELLI);
		pezzi.addAll(PORTABAGAGLI);
		pezzi.add(VETRO);
		return List.copyOf(pezzi);
	}

	private static BlockBehaviour.Properties metallo(final MapColor colore) {
		return BlockBehaviour.Properties.of().mapColor(colore).strength(1.5F).sound(SoundType.METAL).noOcclusion();
	}

	private static Block blocco(final String nome, final Function<BlockBehaviour.Properties, Block> factory, final BlockBehaviour.Properties properties) {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, SuperPistoni.id(nome));
		Block block = Registry.register(BuiltInRegistries.BLOCK, key, factory.apply(properties.setId(key)));
		ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, SuperPistoni.id(nome));
		BlockItem item = new BlockItem(block, new Item.Properties().setId(itemKey).useBlockDescriptionPrefix());
		item.registerBlocks(Item.BY_BLOCK, item);
		Registry.register(BuiltInRegistries.ITEM, itemKey, item);
		return block;
	}
}
