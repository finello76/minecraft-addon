package it.finello76.minecraft.addon;

import it.finello76.minecraft.addon.block.ElevatorButtonBlock;
import it.finello76.minecraft.addon.block.ElevatorCabinBlock;
import it.finello76.minecraft.addon.block.ElevatorFloorBlock;
import it.finello76.minecraft.addon.block.GentlePistonBlock;
import it.finello76.minecraft.addon.block.LongPistonArmBlock;
import it.finello76.minecraft.addon.block.LongPistonBlock;
import it.finello76.minecraft.addon.block.MultiArmPistonBlock;
import it.finello76.minecraft.addon.block.MultiArmPistonBlock.Arm;
import it.finello76.minecraft.addon.block.SuperGlueBlock;
import it.finello76.minecraft.addon.block.SuperPistonBaseBlock;
import it.finello76.minecraft.addon.block.SuperPistonHeadBlock;
import java.util.function.Function;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

public final class ModBlocks {
	/** Testa (braccio) condivisa da tutti i super pistoni. Non ha un oggetto: compare solo quando il pistone e' esteso. */
	public static final Block TESTA_PISTONE = register(
		"testa_pistone",
		SuperPistonHeadBlock::new,
		BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(1.5F).noLootTable().pushReaction(PushReaction.IMMOVEABLE),
		false
	);

	/** 1) Pistone appiccicoso con 3 lati: avanti, sinistra e destra. */
	public static final Block PISTONE_TRE_LATI = register(
		"pistone_tre_lati", p -> new MultiArmPistonBlock(p, Arm.FRONT, Arm.LEFT, Arm.RIGHT), pistonProperties(), true
	);

	/** 2) Pistone appiccicoso con 2 lati: sinistra e destra. */
	public static final Block PISTONE_DUE_LATI = register(
		"pistone_due_lati", p -> new MultiArmPistonBlock(p, Arm.LEFT, Arm.RIGHT), pistonProperties(), true
	);

	/** 3) Pistone appiccicoso con 2 lati ad angolo: avanti e sinistra. */
	public static final Block PISTONE_ANGOLO = register(
		"pistone_angolo", p -> new MultiArmPistonBlock(p, Arm.FRONT, Arm.LEFT), pistonProperties(), true
	);

	/** 4) Super colla: incolla tutto quello che tocca e alza il limite dei blocchi spostabili. */
	public static final Block SUPER_COLLA = register(
		"super_colla",
		SuperGlueBlock::new,
		BlockBehaviour.Properties.of().mapColor(MapColor.SAND).strength(0.5F).sound(SoundType.HONEY_BLOCK),
		true
	);

	/** 5) Pistone appiccicoso delicato: sposta anche torce, redstone, leve, binari... senza romperli. */
	public static final Block PISTONE_DELICATO = register("pistone_delicato", GentlePistonBlock::new, pistonProperties(), true);

	/** 6) Pistone appiccicoso che si allunga di 1, 2, 3 o 4 blocchi. */
	public static final Block PISTONE_LUNGO = register("pistone_lungo", LongPistonBlock::new, pistonProperties(), true);

	/** Braccio e testa del pistone lungo. Non ha un oggetto: compare solo quando il pistone e' acceso. */
	public static final Block BRACCIO_PISTONE_LUNGO = register(
		"braccio_pistone_lungo",
		LongPistonArmBlock::new,
		BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(1.5F).noLootTable().pushReaction(PushReaction.IMMOVEABLE),
		false
	);

	// ---------------------------------------------------------------- ascensore a piani

	/** Cabina dell'ascensore: il blocco su cui sali. */
	public static final Block CABINA_ASCENSORE = register(
		"cabina_ascensore",
		ElevatorCabinBlock::new,
		BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.0F).sound(SoundType.METAL).pushReaction(PushReaction.PUSH_PULL),
		true
	);

	/** Piano dell'ascensore: nella parete del vano a ogni piano; chiama la cabina (pulsante, leva o clic). */
	public static final Block PIANO_ASCENSORE = register(
		"piano_ascensore",
		ElevatorFloorBlock::new,
		BlockBehaviour.Properties.of()
			.mapColor(MapColor.STONE)
			.strength(1.5F)
			.sound(SoundType.STONE)
			.lightLevel(state -> state.getValue(ElevatorFloorBlock.CALLED) ? 10 : 0),
		true
	);

	public static final Block PULSANTE_SU = register("pulsante_su", p -> new ElevatorButtonBlock(Direction.UP, p), buttonProperties(), true);
	public static final Block PULSANTE_GIU = register("pulsante_giu", p -> new ElevatorButtonBlock(Direction.DOWN, p), buttonProperties(), true);

	private ModBlocks() {
	}

	/** Forza il caricamento della classe (e quindi la registrazione dei blocchi) durante l'avvio del mod. */
	public static void init() {
	}

	private static BlockBehaviour.Properties buttonProperties() {
		return BlockBehaviour.Properties.of().noCollision().strength(0.5F).sound(SoundType.STONE).pushReaction(PushReaction.POPPED);
	}

	private static BlockBehaviour.Properties pistonProperties() {
		return BlockBehaviour.Properties.of()
			.mapColor(MapColor.STONE)
			.strength(1.5F)
			.isRedstoneConductor((state, level, pos) -> false)
			.isSuffocating((state, level, pos) -> !state.getValue(SuperPistonBaseBlock.EXTENDED))
			// Da ritratto puo' essere spinto come un pistone normale; da esteso lo blocca il mixin su PistonBaseBlock.isPushable.
			.pushReaction(PushReaction.PUSH_PULL);
	}

	private static Block register(String name, Function<BlockBehaviour.Properties, Block> factory, BlockBehaviour.Properties properties, boolean withItem) {
		ResourceKey<Block> blockKey = ResourceKey.create(Registries.BLOCK, SuperPistoni.id(name));
		Block block = Registry.register(BuiltInRegistries.BLOCK, blockKey, factory.apply(properties.setId(blockKey)));

		if (withItem) {
			ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, SuperPistoni.id(name));
			BlockItem item = new BlockItem(block, new Item.Properties().setId(itemKey).useBlockDescriptionPrefix());
			item.registerBlocks(Item.BY_BLOCK, item);
			Registry.register(BuiltInRegistries.ITEM, itemKey, item);
		}

		return block;
	}
}
