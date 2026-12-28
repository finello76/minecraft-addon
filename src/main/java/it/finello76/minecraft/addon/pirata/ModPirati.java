package it.finello76.minecraft.addon.pirata;

import it.finello76.minecraft.addon.SuperPistoni;
import it.finello76.minecraft.addon.nave.PezzoNaveBlock;
import it.finello76.minecraft.addon.persona.ModPersona;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** I pirati: vivono dove li fai nascere e vanno per mare con le navi che hanno la bandiera dei pirati. */
public final class ModPirati {
	public static final ResourceKey<EntityType<?>> PIRATA_KEY = ResourceKey.create(Registries.ENTITY_TYPE, SuperPistoni.id("pirata"));
	public static final EntityType<Pirata> PIRATA = Registry.register(
		BuiltInRegistries.ENTITY_TYPE,
		PIRATA_KEY,
		EntityType.Builder.<Pirata>of(Pirata::new, MobCategory.MISC)
			.sized(0.6F, 1.95F)
			.eyeHeight(1.62F)
			.clientTrackingRange(16)
			.build(PIRATA_KEY)
	);

	public static final ResourceKey<Item> UOVO_PIRATA_KEY = ResourceKey.create(Registries.ITEM, SuperPistoni.id("uovo_pirata"));
	public static final Item UOVO_PIRATA = Registry.register(
		BuiltInRegistries.ITEM, UOVO_PIRATA_KEY, new SpawnEggItem(new Item.Properties().setId(UOVO_PIRATA_KEY).spawnEgg(PIRATA))
	);

	/** Il baule del tesoro (con le monete dentro i pirati si costruiscono la casa) e la moneta d'oro. */
	public static final Block BAULE_DEL_TESORO = baule();
	public static final BlockEntityType<BauleDelTesoroBlockEntity> BAULE_BE = Registry.register(
	BuiltInRegistries.BLOCK_ENTITY_TYPE,
	SuperPistoni.id("baule_del_tesoro"),
	new BlockEntityType<>(BauleDelTesoroBlockEntity::new, Set.of(BAULE_DEL_TESORO))
	);
	public static final ResourceKey<Item> MONETA_D_ORO_KEY = ResourceKey.create(Registries.ITEM, SuperPistoni.id("moneta_d_oro"));
	public static final Item MONETA_D_ORO = Registry.register(BuiltInRegistries.ITEM, MONETA_D_ORO_KEY, new Item(new Item.Properties().setId(MONETA_D_ORO_KEY)));

	/** Il timone che i pirati mettono in casa: uguale a quello delle navi, ma e' un mobile e non fa salpare niente. */
	public static final Block TIMONE_DI_CASA = timoneDiCasa();

	private static Block timoneDiCasa() {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, SuperPistoni.id("timone_di_casa"));
		return Registry.register(BuiltInRegistries.BLOCK, key, new PezzoNaveBlock(Shapes.or(Block.box(4, 0, 5, 12, 9, 13), Block.box(0, 2, 4, 16, 16, 6)), PezzoNaveBlock.Verso.VERSO_DI_TE,
			BlockBehaviour.Properties.of().setId(key).mapColor(MapColor.WOOD).strength(2.0F, 3.0F).sound(SoundType.WOOD).noOcclusion()));
	}

	private static Block baule() {
			ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, SuperPistoni.id("baule_del_tesoro"));
			Block block = Registry.register(BuiltInRegistries.BLOCK, key, new BauleDelTesoroBlock(BlockBehaviour.Properties.of()
				.setId(key).mapColor(MapColor.WOOD).strength(2.5F).sound(SoundType.WOOD).noOcclusion()));
			ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, SuperPistoni.id("baule_del_tesoro"));
			BlockItem item = new BlockItem(block, new Item.Properties().setId(itemKey).useBlockDescriptionPrefix());
			item.registerBlocks(Item.BY_BLOCK, item);
			Registry.register(BuiltInRegistries.ITEM, itemKey, item);
			return block;
		}

	/** La moneta di bronzo (con cui i pirati costruiscono le grotte) e quella di rame (le navi). */
	public static final Item MONETA_DI_BRONZO = moneta("moneta_di_bronzo");
	public static final Item MONETA_DI_RAME = moneta("moneta_di_rame");

	private static Item moneta(final String nome) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, SuperPistoni.id(nome));
		return Registry.register(BuiltInRegistries.ITEM, key, new Item(new Item.Properties().setId(key)));
	}

	/**
	 * I blocchi segreti dei pirati: sembrano pietra o assi come le altre, ma i giocatori ci passano attraverso come nel
	 * Mattone segreto di Gattodoro. Sono anche "arrampicabili", cosi' dalla scala a pioli si risale attraverso il pavimento.
	 */
	public static final Block PIETRA_SEGRETA = segreto("pietra_segreta", MapColor.STONE, SoundType.STONE);
	public static final Block ASSE_SEGRETA_QUERCIA = segreto("asse_segreta_quercia", MapColor.WOOD, SoundType.WOOD);
	public static final Block ASSE_SEGRETA_ABETE = segreto("asse_segreta_abete", MapColor.PODZOL, SoundType.WOOD);

	private static Block segreto(final String nome, final MapColor colore, final SoundType suono) {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, SuperPistoni.id(nome));
		return Registry.register(BuiltInRegistries.BLOCK, key, new it.finello76.minecraft.addon.amico.gadget.MattoneSegretoBlock(BlockBehaviour.Properties.of()
			.setId(key).mapColor(colore).strength(1.5F, 6.0F).sound(suono).isSuffocating((state, level, pos) -> false).isViewBlocking((state, level, pos, nearPlane) -> true)));
	}

	/** I blocchi di monete da 10, 20 e 50: d'oro, di bronzo e di rame. Nel baule valgono quante monete ci sono. */
	public static final List<BloccoDiMoneteBlock> BLOCCHI_DI_MONETE = blocchi();
	/** Quello d'oro da 100 non si fa piu', ma chi ce l'ha non lo perde: vale ancora, e si divide in due da 50. */
	public static final BloccoDiMoneteBlock BLOCCO_DA_100 = blocco(Valuta.ORO, 100, Shapes.block());

	private static List<BloccoDiMoneteBlock> blocchi() {
		List<BloccoDiMoneteBlock> blocchi = new java.util.ArrayList<>();
		for (Valuta valuta : Valuta.values()) {
			blocchi.add(blocco(valuta, 10, Block.box(2, 0, 2, 14, 6, 14)));
			blocchi.add(blocco(valuta, 20, Block.box(1, 0, 1, 15, 8, 15)));
			blocchi.add(blocco(valuta, 50, Block.box(1, 0, 1, 15, 13, 15)));
		}
		return List.copyOf(blocchi);
	}

	private static BloccoDiMoneteBlock blocco(final Valuta valuta, final int monete, final VoxelShape forma) {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, SuperPistoni.id("blocco_monete_" + valuta.nome() + monete));
		BlockBehaviour.Properties properties = BlockBehaviour.Properties.of().setId(key).mapColor(valuta == Valuta.ORO ? MapColor.GOLD : valuta == Valuta.BRONZO ? MapColor.COLOR_BROWN : MapColor.COLOR_ORANGE).strength(1.0F).sound(SoundType.METAL);
		BloccoDiMoneteBlock block = Registry.register(BuiltInRegistries.BLOCK, key, new BloccoDiMoneteBlock(valuta, monete, forma, monete == 100 ? properties : properties.noOcclusion()));
		ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, SuperPistoni.id("blocco_monete_" + valuta.nome() + monete));
		BlockItem item = new BlockItem(block, new Item.Properties().setId(itemKey).useBlockDescriptionPrefix());
		item.registerBlocks(Item.BY_BLOCK, item);
		Registry.register(BuiltInRegistries.ITEM, itemKey, item);
		return block;
	}

	/** Quante monete vale un oggetto (0: non e' denaro). */
	public static int valore(final ItemStack stack) {
		if (stack.is(MONETA_D_ORO) || stack.is(MONETA_DI_BRONZO) || stack.is(MONETA_DI_RAME)) {
			return 1;
		}
		return stack.getItem() instanceof BlockItem item && item.getBlock() instanceof BloccoDiMoneteBlock blocco ? blocco.monete() : 0;
	}

	private ModPirati() {
		}

	/** L'uovo sta nella scheda di Gattodoro con le persone (e in quella delle navi: vedi SuperPistoni). */
	public static void init() {
		FabricDefaultAttributeRegistry.register(PIRATA, Pirata.createAttributes());
		CreativeModeTabEvents.modifyOutputEvent(ResourceKey.create(Registries.CREATIVE_MODE_TAB, SuperPistoni.id("gattodoro")))
			.register(output -> output.insertAfter(ModPersona.UOVO_BAMBINO, UOVO_PIRATA));
	}
}
