package it.finello76.minecraft.addon.nave;

import it.finello76.minecraft.addon.SuperPistoni;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Function;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.Shapes;

/**
 * I pezzi per costruire barche e galeoni e la nave che naviga.
 * <p>
 * Si comincia dal cubo galleggiante (si piazza direttamente sull'acqua) e si costruisce lo scafo; poi il timone, gli
 * alberi con le vele, il sartiame per arrampicarsi, le bandiere, l'ancora e i cannoni. Clic destro sul timone: si salpa.
 */
public final class ModNave {
	/** Colore dello scafo: id e nome per cubo (maschile), lastra (femminile) e scalini (plurale). */
	public record Colore(String cubo, String lastra, String scalini, MapColor mappa) {
	}

	public static final List<Colore> COLORI = List.of(
		new Colore("", "", "", MapColor.WOOD),
		new Colore("_rosso", "_rossa", "_rossi", MapColor.COLOR_RED),
		new Colore("_blu", "_blu", "_blu", MapColor.COLOR_BLUE),
		new Colore("_bianco", "_bianca", "_bianchi", MapColor.SNOW),
		new Colore("_nero", "_nera", "_neri", MapColor.COLOR_BLACK));

	/** Tutti i pezzi, nell'ordine dell'inventario creativo. */
	public static final List<Block> PEZZI = new ArrayList<>();
	/** I blocchi dello scafo (cubi, lastre e scalini galleggianti, oblo'): la nave galleggia su questi. */
	public static final List<Block> SCAFO = new ArrayList<>();

	static {
		for (Colore c : COLORI) {
			Block cubo = blocco("cubo_galleggiante" + c.cubo(), Block::new, legno(c.mappa()), GalleggianteItem::new);
			BlockState base = cubo.defaultBlockState();
			Block lastra = blocco("lastra_galleggiante" + c.lastra(), SlabBlock::new, legno(c.mappa()), GalleggianteItem::new);
			Block scalini = blocco("scalini_galleggianti" + c.scalini(), p -> new StairBlock(base, p), legno(c.mappa()), GalleggianteItem::new);
			SCAFO.addAll(List.of(cubo, lastra, scalini));
		}
	}

	public static final Block CUBO_GALLEGGIANTE = SCAFO.getFirst();
	public static final Block OBLO = blocco("oblo", Block::new, legno(MapColor.WOOD), GalleggianteItem::new);

	static {
		SCAFO.add(OBLO);
	}

	/**
	 * I cubi volanti: uguali ai cubi galleggianti, ma una nave che ne ha anche solo uno vola (il galeone volante). Si
	 * piazzano anche nel vuoto, e tutti gli altri pezzi della nave vanno bene anche sulla nave volante.
	 */
	public static final List<Block> VOLANTI = new ArrayList<>();

	static {
		for (Colore c : COLORI) {
			VOLANTI.add(blocco("cubo_volante" + c.cubo(), Block::new, legno(c.mappa()), VolanteItem::new));
		}
	}

	public static final Block CUBO_VOLANTE = VOLANTI.getFirst();

	public static final Block TIMONE = blocco("timone", TimoneBlock::new, legno(MapColor.WOOD).noOcclusion(), BlockItem::new);
	public static final Block ALBERO = blocco("albero", AlberoBlock::new, legno(MapColor.WOOD).noOcclusion(), BlockItem::new);
	public static final Block PARAPETTO = blocco("parapetto", FenceBlock::new, legno(MapColor.WOOD).noOcclusion(), BlockItem::new);

	public static final List<Block> VELE = new ArrayList<>();

	static {
		for (String nome : List.of("vela_bianca", "vela_rossa", "vela_a_strisce", "vela_nera")) {
			VELE.add(blocco(nome, p -> new PezzoNaveBlock(Block.box(0, 0, 7.5, 16, 16, 8.5), PezzoNaveBlock.Verso.DAVANTI, p),
				stoffa(nome.equals("vela_nera") ? MapColor.COLOR_BLACK : nome.equals("vela_rossa") ? MapColor.COLOR_RED : MapColor.WOOL), BlockItem::new));
		}
	}

	/** Rete di corde per arrampicarsi sugli alberi (e' nel tag minecraft:climbable, come le scale a pioli). */
	public static final Block SARTIAME = blocco("sartiame",
		p -> new PezzoNaveBlock(Block.box(0, 0, 7.5, 16, 16, 8.5), PezzoNaveBlock.Verso.DAVANTI, p), stoffa(MapColor.WOOD), BlockItem::new);

	public static final Block BANDIERA_PIRATA = blocco("bandiera_pirata",
		p -> new PezzoNaveBlock(Block.box(7, 0, 7, 9, 16, 9), PezzoNaveBlock.Verso.DAVANTI, p), stoffa(MapColor.COLOR_BLACK), BlockItem::new);
	public static final Block BANDIERA_ITALIANA = blocco("bandiera_italiana",
		p -> new PezzoNaveBlock(Block.box(7, 0, 7, 9, 16, 9), PezzoNaveBlock.Verso.DAVANTI, p), stoffa(MapColor.COLOR_GREEN), BlockItem::new);

	public static final Block ANCORA = blocco("ancora",
		p -> new PezzoNaveBlock(Shapes.or(Block.box(1, 0, 13, 15, 16, 16)), PezzoNaveBlock.Verso.AL_MURO, p), ferro(), BlockItem::new);
	public static final Block CANNONE = blocco("cannone", CannoneBlock::new, ferro(), BlockItem::new);

	/** La palla del cannone (si vede volare quando il cannone spara). */
	public static final Item PALLA_DI_CANNONE = oggetto("palla_di_cannone");

	/** Il cappello da pirata con la benda sull'occhio gia' attaccata: si mette in testa (il modello 3D e' in models/item). */
	public static final ResourceKey<Item> CAPPELLO_PIRATA_KEY = ResourceKey.create(Registries.ITEM, SuperPistoni.id("cappello_pirata"));
	public static final Item CAPPELLO_PIRATA = Registry.register(BuiltInRegistries.ITEM, CAPPELLO_PIRATA_KEY,
		new Item(new Item.Properties().setId(CAPPELLO_PIRATA_KEY).stacksTo(1).equippable(net.minecraft.world.entity.EquipmentSlot.HEAD)));

	public static final ResourceKey<EntityType<?>> NAVE_KEY = ResourceKey.create(Registries.ENTITY_TYPE, SuperPistoni.id("nave"));
	public static final EntityType<Nave> NAVE = Registry.register(
		BuiltInRegistries.ENTITY_TYPE,
		NAVE_KEY,
		EntityType.Builder.<Nave>of(Nave::new, MobCategory.MISC)
			.sized(1.0F, 1.0F)
			.fireImmune()
			.clientTrackingRange(16)
			.updateInterval(1)
			.build(NAVE_KEY)
	);

	/** La scimmietta amica che si arrampica sugli alberi della nave. */
	public static final ResourceKey<EntityType<?>> SCIMMIA_KEY = ResourceKey.create(Registries.ENTITY_TYPE, SuperPistoni.id("scimmia"));
	public static final EntityType<Scimmia> SCIMMIA = Registry.register(
		BuiltInRegistries.ENTITY_TYPE,
		SCIMMIA_KEY,
		EntityType.Builder.of(Scimmia::new, MobCategory.CREATURE)
			.sized(0.5F, 0.8F)
			.eyeHeight(0.65F)
			.clientTrackingRange(10)
			.build(SCIMMIA_KEY)
	);

	public static final ResourceKey<Item> UOVO_SCIMMIA_KEY = ResourceKey.create(Registries.ITEM, SuperPistoni.id("uovo_scimmia"));
	public static final Item UOVO_SCIMMIA = Registry.register(
		BuiltInRegistries.ITEM, UOVO_SCIMMIA_KEY, new ScimmiaEggItem(new Item.Properties().setId(UOVO_SCIMMIA_KEY).spawnEgg(SCIMMIA))
	);

	private ModNave() {
	}

	/** I pezzi stanno nella scheda "Pistoni, ascensore, auto e navi" (vedi SuperPistoni). */
	public static void init() {
		net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityDataRegistry.register(SuperPistoni.id("al_bordo_nave"), Nave.SERIALIZER_AL_BORDO);
		net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry.register(SCIMMIA, Scimmia.createAttributes());
		// l'uovo della scimmietta sta anche nella scheda di Gattodoro, con gli altri amici
		net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents.modifyOutputEvent(
			ResourceKey.create(Registries.CREATIVE_MODE_TAB, SuperPistoni.id("gattodoro"))).register(output -> output.insertAfter(
				it.finello76.minecraft.addon.coniglio.ModConiglio.CAPPELLO_MAGICO_ITEM, UOVO_SCIMMIA));
		SuperPistoni.LOGGER.info("Navi: {} pezzi", PEZZI.size());
	}

	public static boolean eScafo(final BlockState state) {
		return SCAFO.contains(state.getBlock()) || eVolante(state);
	}

	public static boolean eVolante(final BlockState state) {
		return VOLANTI.contains(state.getBlock());
	}

	private static BlockBehaviour.Properties legno(final MapColor colore) {
		return BlockBehaviour.Properties.of().mapColor(colore).instrument(NoteBlockInstrument.BASS).strength(2.0F, 3.0F).sound(SoundType.WOOD);
	}

	private static BlockBehaviour.Properties stoffa(final MapColor colore) {
		return BlockBehaviour.Properties.of().mapColor(colore).strength(0.8F).sound(SoundType.WOOL).noOcclusion();
	}

	private static BlockBehaviour.Properties ferro() {
		return BlockBehaviour.Properties.of().mapColor(MapColor.METAL).requiresCorrectToolForDrops().strength(3.0F).sound(SoundType.METAL).noOcclusion();
	}

	private static Block blocco(final String nome, final Function<BlockBehaviour.Properties, Block> factory, final BlockBehaviour.Properties properties,
		final BiFunction<Block, Item.Properties, BlockItem> oggetto) {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, SuperPistoni.id(nome));
		Block block = Registry.register(BuiltInRegistries.BLOCK, key, factory.apply(properties.setId(key)));
		ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, SuperPistoni.id(nome));
		BlockItem item = oggetto.apply(block, new Item.Properties().setId(itemKey).useBlockDescriptionPrefix());
		item.registerBlocks(Item.BY_BLOCK, item);
		Registry.register(BuiltInRegistries.ITEM, itemKey, item);
		PEZZI.add(block);
		return block;
	}

	private static Item oggetto(final String nome) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, SuperPistoni.id(nome));
		return Registry.register(BuiltInRegistries.ITEM, key, new Item(new Item.Properties().setId(key)));
	}
}
