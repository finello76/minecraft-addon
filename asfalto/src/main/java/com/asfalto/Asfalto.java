package com.asfalto;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Tutto per fare le strade: asfalto con e senza righe, cartelli stradali, jersey e lampioni. */
public class Asfalto implements ModInitializer {
	public static final String MOD_ID = "asfalto";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	private static final List<Block> BLOCCHI = new ArrayList<>();

	public static Block ASFALTO;
	public static Block RIGA_TRATTEGGIATA;
	public static Block RIGA_CONTINUA;

	public static Block CARTELLO_CURVA;
	public static Block CARTELLO_PARCHEGGIO;
	public static Block CARTELLO_DIVIETO;
	public static Block CARTELLO_SENSO_UNICO;

	public static Block JERSEY;
	public static Block JERSEY_ROSSO;
	public static Block JERSEY_BIANCO;

	public static Block LAMPIONE;
	/** Lucina invisibile che i lampioni accesi mettono intorno per fare piu' luce (vedi LuceDiffusa). Non ha oggetto. */
	public static Block LUCE_DIFFUSA;

	@Override
	public void onInitialize() {
		ASFALTO = registra("asfalto", Block::new, asfalto());
		RIGA_TRATTEGGIATA = registra("asfalto_riga_tratteggiata", AsfaltoRigaBlock::new, asfalto());
		RIGA_CONTINUA = registra("asfalto_riga_continua", AsfaltoRigaBlock::new, asfalto());

		CARTELLO_CURVA = registra("cartello_curva_pericolosa", p -> new CartelloBlock(p, true), metallo());
		CARTELLO_PARCHEGGIO = registra("cartello_parcheggio", p -> new CartelloBlock(p, false), metallo());
		CARTELLO_DIVIETO = registra("cartello_divieto_di_accesso", p -> new CartelloBlock(p, false), metallo());
		CARTELLO_SENSO_UNICO = registra("cartello_senso_unico", p -> new CartelloBlock(p, true), metallo());

		JERSEY = registra("jersey", JerseyBlock::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.STONE).instrument(NoteBlockInstrument.BASEDRUM).requiresCorrectToolForDrops().strength(1.8F, 6.0F));
		JERSEY_ROSSO = registra("jersey_rosso", JerseyBlock::new, plastica(MapColor.COLOR_RED));
		JERSEY_BIANCO = registra("jersey_bianco", JerseyBlock::new, plastica(MapColor.SNOW));

		ResourceKey<Block> lucina = ResourceKey.create(Registries.BLOCK, id("luce_diffusa"));
		LUCE_DIFFUSA = Registry.register(BuiltInRegistries.BLOCK, lucina, new LuceDiffusa.LucinaBlock(BlockBehaviour.Properties.of()
			.setId(lucina).replaceable().instabreak().mapColor(MapColor.NONE).noLootTable().noOcclusion().noCollision()
			.lightLevel(s -> 15).randomTicks().pushReaction(PushReaction.POPPED)));
		LAMPIONE = registra("lampione", LampioneBlock::new, metallo().lightLevel(LampioneBlock::luce));

		if (FabricLoader.getInstance().isModLoaded("lastreverticali")) {
			// Per non avere troppe schede: con le Lastre verticali installate, l'asfalto va in cima alla scheda "Costruzioni".
			ResourceKey<CreativeModeTab> costruzioni = ResourceKey.create(Registries.CREATIVE_MODE_TAB,
				Identifier.fromNamespaceAndPath("lastreverticali", "lastre_verticali"));
			CreativeModeTabEvents.modifyOutputEvent(costruzioni).register(output -> {
				for (int i = BLOCCHI.size() - 1; i >= 0; i--) {
					output.prepend(BLOCCHI.get(i));
				}
			});
		} else {
			// Da solo: una scheda tutta sua nell'inventario creativo
			ResourceKey<CreativeModeTab> scheda = ResourceKey.create(Registries.CREATIVE_MODE_TAB, id("asfalto"));
			Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, scheda, FabricCreativeModeTab.builder()
				.title(Component.translatable("itemGroup.asfalto"))
				.icon(() -> new ItemStack(RIGA_TRATTEGGIATA))
				.displayItems((params, output) -> BLOCCHI.forEach(output::accept))
				.build());
		}

		LOGGER.info("Asfalto pronto: {} blocchi per le strade", BLOCCHI.size());
	}

	/** Tutti i blocchi del mod, nell'ordine del menu creativo. */
	public static List<Block> tutti() {
		return Collections.unmodifiableList(BLOCCHI);
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	/** Duro come la pietra, si rompe con il piccone. */
	private static BlockBehaviour.Properties asfalto() {
		return BlockBehaviour.Properties.of()
			.mapColor(MapColor.COLOR_BLACK)
			.instrument(NoteBlockInstrument.BASEDRUM)
			.requiresCorrectToolForDrops()
			.strength(1.5F, 6.0F)
			.sound(SoundType.STONE);
	}

	/** Pali di ferro: si rompono meglio col piccone, ma cadono anche a mani nude. I pistoni non li spostano (sono a pezzi). */
	private static BlockBehaviour.Properties metallo() {
		return BlockBehaviour.Properties.of()
			.mapColor(MapColor.METAL)
			.strength(1.5F, 6.0F)
			.sound(SoundType.METAL)
			.noOcclusion()
			.pushReaction(PushReaction.IMMOVEABLE);
	}

	private static BlockBehaviour.Properties plastica(MapColor colore) {
		return BlockBehaviour.Properties.of()
			.mapColor(colore)
			.strength(1.0F, 3.0F)
			.sound(SoundType.WOOD);
	}


	private static Block registra(String nome, Function<BlockBehaviour.Properties, Block> fabbrica, BlockBehaviour.Properties properties) {
		ResourceKey<Block> blockKey = ResourceKey.create(Registries.BLOCK, id(nome));
		Block block = Registry.register(BuiltInRegistries.BLOCK, blockKey, fabbrica.apply(properties.setId(blockKey)));

		ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, id(nome));
		BlockItem item = new BlockItem(block, new Item.Properties().setId(itemKey).useBlockDescriptionPrefix());
		item.registerBlocks(Item.BY_BLOCK, item);
		Registry.register(BuiltInRegistries.ITEM, itemKey, item);
		BLOCCHI.add(block);
		return block;
	}
}
