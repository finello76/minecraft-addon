package it.finello76.minecraft.addon.arredamento;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.shapes.Shapes;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * I mobili di casa: sedie e tavoli di 4 legni, lampade con l'interruttore, comodino e cassettiera, armadio, frigorifero,
 * lavandini, fornello, water, televisore e lavatrice, divani e il trono del re con la corona, piu' i vestiti da indossare (magliette, pantaloni, calzini). Tutti nella scheda "Casa" dell'inventario creativo.
 */
public class Arredamento implements ModInitializer {
	public static final String MOD_ID = "arredamento";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	/** I legni di sedie e tavoli: nome del mod -> nome del legno di Minecraft. */
	public static final Map<String, String> LEGNI = new LinkedHashMap<>();

	static {
		LEGNI.put("quercia", "oak");
		LEGNI.put("abete", "spruce");
		LEGNI.put("betulla", "birch");
		LEGNI.put("quercia_scura", "dark_oak");
	}

	private static final List<Block> BLOCCHI = new ArrayList<>();
	private static final List<Block> CONTENITORI = new ArrayList<>();
	/** Blocchi e oggetti nell'ordine del menu creativo. */
	private static final List<net.minecraft.world.level.ItemLike> MENU = new ArrayList<>();

	public static final Map<String, Block> SEDIE = new LinkedHashMap<>();
	public static final Map<String, Block> TAVOLI = new LinkedHashMap<>();
	/** I divani: colore -> divano. Gli stessi colori di tools/GenSalotto.java. */
	public static final Map<String, Block> DIVANI = new LinkedHashMap<>();
	public static final String[] COLORI_DIVANO = { "rosso", "blu", "verde", "grigio", "marrone" };
	/** Il trono del re (alto 2) e la corona da mettere in testa. */
	public static Block TRONO;
	public static Item CORONA;
	public static Block ABAT_JOUR;
	public static Block LAMPADA_DA_TERRA;
	public static Block LAMPADARIO;
	/** Lucina invisibile che le lampade accese mettono intorno per fare piu' luce (vedi LuceDiffusa). Non ha oggetto. */
	public static Block LUCE_DIFFUSA;
	public static Block INTERRUTTORE;
	public static Block COMODINO;
	public static Block CASSETTIERA;
	public static Block ARMADIO;
	public static Block FRIGORIFERO;
	public static Block LAVANDINO;
	public static Block FORNELLO;
	public static Item PADELLA;
	public static Block SPECCHIO;
	public static Block LAVANDINO_BAGNO;
	public static Block WATER;
	public static Block TELEVISORE;
	public static Block LAVATRICE;
	/** I vestiti che si indossano (e si lavano): nome -> oggetto. Gli stessi nomi di tools/GenArredamento.java. */
	public static final Map<String, Item> VESTITI = new LinkedHashMap<>();
	/** I regali: il pacco col fiocco e cosa ci puo' essere dentro. */
	public static Block PACCO_REGALO;
	public static final Map<String, Block> MATTONCINI = new LinkedHashMap<>();
	public static Block ORSACCHIOTTO;
	public static Block BAMBOLA;
	public static Block MACCHININA;
	public static Block PAPPAGALLO;
	public static Block MATITE;
	public static final Map<String, Block> ADESIVI = new LinkedHashMap<>();
	/** Il pacco postale alto 3 che, rotto, lascia l'albero di Natale. */
	public static Block PACCO_DI_NATALE;
	public static Block ALBERO_DI_NATALE;

	public static BlockEntityType<MobileContenitoreBlockEntity> CONTENITORE;
	public static BlockEntityType<FornelloBlockEntity> FORNELLO_BE;
	public static BlockEntityType<SpecchioBlockEntity> SPECCHIO_BE;
	public static BlockEntityType<LavatriceBlockEntity> LAVATRICE_BE;

	public static final ResourceKey<EntityType<?>> SEDUTA_KEY = ResourceKey.create(Registries.ENTITY_TYPE, id("seduta"));
	public static final EntityType<Seduta> SEDUTA = Registry.register(BuiltInRegistries.ENTITY_TYPE, SEDUTA_KEY,
		EntityType.Builder.<Seduta>of(Seduta::new, MobCategory.MISC)
			.noLootTable()
			.noSummon()
			.sized(0.25F, 0.25F)
			.clientTrackingRange(10)
			.build(SEDUTA_KEY));

	@Override
	public void onInitialize() {
		for (String legno : LEGNI.keySet()) {
			SEDIE.put(legno, registra("sedia_" + legno, SediaBlock::new, legno()));
		}
		for (String legno : LEGNI.keySet()) {
			TAVOLI.put(legno, registra("tavolo_" + legno, TavoloBlock::new, legno()));
		}
		for (String colore : COLORI_DIVANO) {
			DIVANI.put(colore, registra("divano_" + colore, DivanoBlock::new, BlockBehaviour.Properties.of()
				.mapColor(MapColor.WOOL).strength(0.8F).sound(SoundType.WOOL).noOcclusion().ignitedByLava()
				// ci si salta sopra come sul letto
				.bounceRestitution(0.66F).fallDistanceReduction(0.5F)));
		}
		TRONO = registra("trono", TronoBlock::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.GOLD).strength(3.0F, 6.0F).sound(SoundType.METAL).noOcclusion().pushReaction(PushReaction.IMMOVEABLE));
		CORONA = indossabile("corona", EquipmentSlot.HEAD, SoundEvents.ARMOR_EQUIP_GOLD);

		ResourceKey<Block> lucina = ResourceKey.create(Registries.BLOCK, id("luce_diffusa"));
		LUCE_DIFFUSA = Registry.register(BuiltInRegistries.BLOCK, lucina, new LuceDiffusa.LucinaBlock(BlockBehaviour.Properties.of()
			.setId(lucina).replaceable().instabreak().mapColor(MapColor.NONE).noLootTable().noOcclusion().noCollision()
			.lightLevel(s -> 15).randomTicks().pushReaction(PushReaction.POPPED)));
		ABAT_JOUR = registra("abat_jour", p -> new LampadaBlock(p, Block.box(4, 0, 4, 12, 14, 12)), lampada().lightLevel(Lampada::luce));
		LAMPADA_DA_TERRA = registra("lampada_da_terra", LampadaDaTerraBlock::new, lampada().lightLevel(LampadaDaTerraBlock::luce));
		LAMPADARIO = registra("lampadario", p -> new LampadaBlock(p, Block.box(3, 4, 3, 13, 16, 13)), lampada().lightLevel(Lampada::luce));
		INTERRUTTORE = registra("interruttore", InterruttoreBlock::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.SNOW).strength(0.5F).sound(SoundType.STONE).noCollision().pushReaction(PushReaction.POPPED));

		COMODINO = contenitore(registra("comodino",
			p -> new CassettiBlock(p, Block.box(1, 0, 1, 15, 14, 15), 2, SoundEvents.BARREL_OPEN, SoundEvents.BARREL_CLOSE), legno()));
		CASSETTIERA = contenitore(registra("cassettiera",
			p -> new CassettiBlock(p, Shapes.block(), 3, SoundEvents.BARREL_OPEN, SoundEvents.BARREL_CLOSE), legno()));
		ARMADIO = contenitore(registra("armadio",
			p -> new ArmadioBlock(p, 6, SoundEvents.WOODEN_DOOR_OPEN, SoundEvents.WOODEN_DOOR_CLOSE), legno().pushReaction(PushReaction.IMMOVEABLE)));
		FRIGORIFERO = contenitore(registra("frigorifero",
			p -> new ArmadioBlock(p, 3, SoundEvents.IRON_DOOR_OPEN, SoundEvents.IRON_DOOR_CLOSE), elettrodomestico(MapColor.SNOW)));

		LAVANDINO = registra("lavandino", p -> new LavandinoBlock(p, Shapes.block(), 10), legno());
		FORNELLO = registra("fornello", FornelloBlock::new, elettrodomestico(MapColor.SNOW).lightLevel(FornelloBlock::luce));
		PADELLA = oggetto("padella");
		LAVANDINO_BAGNO = registra("lavandino_bagno", p -> new LavandinoBlock(p, Block.box(3, 0, 3, 13, 15, 15), 11), ceramica());
		SPECCHIO = registra("specchio", SpecchioBlock::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.METAL).strength(0.5F).sound(SoundType.GLASS).noOcclusion().pushReaction(PushReaction.POPPED));
		WATER = registra("water", GabinettoBlock::new, ceramica());
		TELEVISORE = registra("televisore", TelevisoreBlock::new, elettrodomestico(MapColor.COLOR_BLACK).lightLevel(TelevisoreBlock::luce));
		LAVATRICE = registra("lavatrice", LavatriceBlock::new, elettrodomestico(MapColor.SNOW));
		for (String colore : new String[] { "rossa", "blu", "gialla", "verde" }) {
			vestito("maglietta_" + colore, EquipmentSlot.CHEST);
		}
		for (String colore : new String[] { "blu", "neri", "verdi" }) {
			vestito("pantaloni_" + colore, EquipmentSlot.LEGS);
		}
		for (String colore : new String[] { "bianchi", "rossi", "a_righe" }) {
			vestito("calzini_" + colore, EquipmentSlot.FEET);
		}

		// ---- regali
		PACCO_REGALO = registra("pacco_regalo", RegaloBlock::new, carta());
		for (String colore : new String[] { "rosso", "blu", "giallo", "verde" }) {
			MATTONCINI.put(colore, registra("mattoncino_" + colore, p -> new MobileBlock(p, Shapes.block()), plastica()));
		}
		ORSACCHIOTTO = registra("orsacchiotto", p -> new GiocattoloBlock(p, Block.box(3, 0, 2, 13, 15, 12)), peluche());
		BAMBOLA = registra("bambola", p -> new GiocattoloBlock(p, Block.box(4, 0, 5, 12, 17, 11)), peluche());
		MACCHININA = registra("macchinina", MacchininaBlock::new, plastica().noOcclusion().pushReaction(PushReaction.POPPED));
		PAPPAGALLO = registra("pappagallo_di_peluche", p -> new GiocattoloBlock(p, Block.box(4, 0, 4, 12, 14, 15), SoundEvents.PARROT_AMBIENT, 1.2F, true), peluche());
		MATITE = registra("matite_colorate", p -> new GiocattoloBlock(p, Block.box(3, 0, 2, 13, 13, 12), SoundEvents.BOOK_PAGE_TURN, 1.3F, false), plastica().noOcclusion().pushReaction(PushReaction.POPPED));
		for (String disegno : ADESIVI_DISEGNI) {
			ADESIVI.put(disegno, registra("adesivo_" + disegno, AdesivoBlock::new, BlockBehaviour.Properties.of()
				.mapColor(MapColor.SNOW).instabreak().noCollision().noOcclusion().sound(SoundType.WOOL).pushReaction(PushReaction.POPPED)));
		}
		PACCO_DI_NATALE = registra("pacco_di_natale", PaccoNataleBlock::new, carta().mapColor(MapColor.COLOR_BROWN).strength(0.6F).pushReaction(PushReaction.IMMOVEABLE));
		ALBERO_DI_NATALE = registra("albero_di_natale", AlberoDiNataleBlock::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.PLANT).strength(0.6F).sound(SoundType.AZALEA_LEAVES).noOcclusion().lightLevel(s -> 15).pushReaction(PushReaction.IMMOVEABLE));

		CONTENITORE = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, id("mobile_contenitore"),
			new BlockEntityType<>(MobileContenitoreBlockEntity::new, new HashSet<>(CONTENITORI)));
		FORNELLO_BE = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, id("fornello"),
			new BlockEntityType<>(FornelloBlockEntity::new, java.util.Set.of(FORNELLO)));
		SPECCHIO_BE = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, id("specchio"),
			new BlockEntityType<>(SpecchioBlockEntity::new, java.util.Set.of(SPECCHIO)));
		LAVATRICE_BE = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, id("lavatrice"),
			new BlockEntityType<>(LavatriceBlockEntity::new, java.util.Set.of(LAVATRICE)));

		// Una scheda tutta sua nell'inventario creativo
		ResourceKey<CreativeModeTab> scheda = ResourceKey.create(Registries.CREATIVE_MODE_TAB, id("casa"));
		Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, scheda, FabricCreativeModeTab.builder()
			.title(Component.translatable("itemGroup.arredamento"))
			.icon(() -> new ItemStack(SEDIE.get("quercia")))
			.displayItems((params, output) -> MENU.forEach(output::accept))
			.build());

		LOGGER.info("Arredamento pronto: {} mobili per la casa", BLOCCHI.size());
	}

	/** Tutti i blocchi del mod, nell'ordine del menu creativo. */
	public static List<Block> tutti() {
		return Collections.unmodifiableList(BLOCCHI);
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	private static BlockBehaviour.Properties legno() {
		return BlockBehaviour.Properties.of()
			.mapColor(MapColor.WOOD)
			.instrument(NoteBlockInstrument.BASS)
			.strength(2.0F, 3.0F)
			.sound(SoundType.WOOD)
			.noOcclusion()
			.ignitedByLava();
	}

	/** I disegni degli adesivi (gli stessi di tools/GenArredamento.java). */
	public static final String[] ADESIVI_DISEGNI = { "stella", "cuore", "arcobaleno", "fiore", "gattino", "faccina" };

	private static BlockBehaviour.Properties carta() {
		return BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED).strength(0.4F).sound(SoundType.WOOL).noOcclusion().ignitedByLava();
	}

	private static BlockBehaviour.Properties plastica() {
		return BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED).strength(0.3F).sound(SoundType.BAMBOO_WOOD);
	}

	private static BlockBehaviour.Properties peluche() {
		return BlockBehaviour.Properties.of().mapColor(MapColor.WOOL).strength(0.3F).sound(SoundType.WOOL).noOcclusion().pushReaction(PushReaction.POPPED);
	}

	private static BlockBehaviour.Properties lampada() {
		return BlockBehaviour.Properties.of()
			.mapColor(MapColor.WOOL)
			.strength(0.8F)
			.sound(SoundType.LANTERN)
			.noOcclusion()
			.pushReaction(PushReaction.POPPED);
	}

	private static BlockBehaviour.Properties elettrodomestico(MapColor colore) {
		return BlockBehaviour.Properties.of()
			.mapColor(colore)
			.strength(2.5F, 6.0F)
			.sound(SoundType.METAL)
			.noOcclusion()
			.pushReaction(PushReaction.IMMOVEABLE);
	}

	private static BlockBehaviour.Properties ceramica() {
		return BlockBehaviour.Properties.of()
			.mapColor(MapColor.QUARTZ)
			.instrument(NoteBlockInstrument.BASEDRUM)
			.strength(1.5F, 6.0F)
			.sound(SoundType.STONE)
			.noOcclusion();
	}

	private static Block contenitore(Block b) {
		CONTENITORI.add(b);
		return b;
	}

	private static Block registra(String nome, Function<BlockBehaviour.Properties, Block> fabbrica, BlockBehaviour.Properties properties) {
		ResourceKey<Block> blockKey = ResourceKey.create(Registries.BLOCK, id(nome));
		Block block = Registry.register(BuiltInRegistries.BLOCK, blockKey, fabbrica.apply(properties.setId(blockKey)));

		ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, id(nome));
		BlockItem item = new BlockItem(block, new Item.Properties().setId(itemKey).useBlockDescriptionPrefix());
		item.registerBlocks(Item.BY_BLOCK, item);
		Registry.register(BuiltInRegistries.ITEM, itemKey, item);
		BLOCCHI.add(block);
		MENU.add(block);
		return block;
	}

	/** Un vestito da indossare (e da lavare in lavatrice). */
	private static Item vestito(String nome, EquipmentSlot slot) {
		Item item = indossabile(nome, slot, SoundEvents.ARMOR_EQUIP_LEATHER);
		VESTITI.put(nome, item);
		return item;
	}

	/** Qualcosa da mettersi addosso: il disegno addosso e' in assets/arredamento/equipment/<nome>.json. */
	private static Item indossabile(String nome, EquipmentSlot slot, net.minecraft.core.Holder<net.minecraft.sounds.SoundEvent> suono) {
		ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, id(nome));
		Equippable indossabile = Equippable.builder(slot)
			.setEquipSound(suono)
			.setAsset(ResourceKey.create(EquipmentAssets.ROOT_ID, id(nome)))
			.build();
		Item item = Registry.register(BuiltInRegistries.ITEM, itemKey,
			new Item(new Item.Properties().setId(itemKey).stacksTo(1).component(DataComponents.EQUIPPABLE, indossabile)));
		MENU.add(item);
		return item;
	}

	/** Un oggetto semplice (non un blocco), come la padella. */
	private static Item oggetto(String nome) {
		ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, id(nome));
		Item item = Registry.register(BuiltInRegistries.ITEM, itemKey, new Item(new Item.Properties().setId(itemKey).stacksTo(16)));
		MENU.add(item);
		return item;
	}
}
