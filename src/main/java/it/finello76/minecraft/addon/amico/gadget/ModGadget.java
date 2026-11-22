package it.finello76.minecraft.addon.amico.gadget;

import it.finello76.minecraft.addon.SuperPistoni;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

/** I gadget che Gattodoro tira fuori dallo zainetto. */
public final class ModGadget {
	/** 1) Raddoppia una costruzione: ogni cubo diventa 2x2x2. */
	public static final Item POMPA_GONFIACUBI = item("pompa_gonfiacubi", PompaGonfiacubiItem::new, new Item.Properties().stacksTo(1));
	/** 1b) Il contrario: dimezza una costruzione, ogni gruppo di 2x2x2 cubi diventa un cubo solo. */
	public static final Item POMPA_SGONFIACUBI = item("pompa_sgonfiacubi", p -> new PompaGonfiacubiItem(true, p), new Item.Properties().stacksTo(1));

	/** 1c) Copia una zona e la incolla da un'altra parte, girata come guardi tu (per le strade). */
	public static final Item TIMBRO_COPIAINCOLLA = item("timbro_copiaincolla", TimbroItem::new, new Item.Properties().stacksTo(1));

	/** 2) Portale che porta in un posto a caso e crea li' il portale per tornare. */
	public static final Block PORTALE_CHISSADOVE = block("portale_chissadove", p -> new PortaleBlock(false, p), portale());
	/** Il portale che compare all'arrivo: riporta al portale di partenza. Non si raccoglie. */
	public static final Block PORTALE_RITORNO = block("portale_ritorno", p -> new PortaleBlock(true, p), portale().noLootTable());
	public static final Item PORTALE_CHISSADOVE_ITEM = blockItem(PORTALE_CHISSADOVE);
	public static final BlockEntityType<PortaleBlockEntity> PORTALE_BLOCK_ENTITY = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE,
		SuperPistoni.id("portale"),
		new BlockEntityType<>(PortaleBlockEntity::new, Set.of(PORTALE_CHISSADOVE, PORTALE_RITORNO))
	);

	/** 3) Berretto a spicchi con l'elica: si vola tenendo premuto salto. */
	public static final Item CAPPELLO_ELICA = item("cappello_elica", Item::new, new Item.Properties().stacksTo(1).equippable(EquipmentSlot.HEAD));

	/** L'ordine in cui escono dallo zainetto. */
	public static final List<Item> GADGET = List.of(POMPA_GONFIACUBI, POMPA_SGONFIACUBI, TIMBRO_COPIAINCOLLA, PORTALE_CHISSADOVE_ITEM, CAPPELLO_ELICA, ModMattoneSegreto.MATTONE_SEGRETO_ITEM, it.finello76.minecraft.addon.casa.ModCasa.CUBO_CASA, it.finello76.minecraft.addon.casa.ModCasa.CUBO_CASTELLO);

	private ModGadget() {
	}

	public static void init() {
		ServerTickEvents.END_SERVER_TICK.register(ModGadget::tick);
	}

	private static void tick(final MinecraftServer server) {
		Viaggio.eseguiInAttesa(server);
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			// con l'elica in testa si atterra sempre dolcemente
			if (indossaCappello(player)) {
				player.resetFallDistance();
			}
		}
	}

	public static boolean indossaCappello(final net.minecraft.world.entity.LivingEntity entity) {
		ItemStack head = entity.getItemBySlot(EquipmentSlot.HEAD);
		return head.is(CAPPELLO_ELICA);
	}

	private static BlockBehaviour.Properties portale() {
		return BlockBehaviour.Properties.of()
			.mapColor(MapColor.COLOR_ORANGE)
			.strength(1.0F)
			.sound(SoundType.COPPER)
			.noCollision()
			.noOcclusion()
			.lightLevel(state -> 11)
			.pushReaction(PushReaction.IMMOVEABLE);
	}

	private static Item item(final String name, final Function<Item.Properties, Item> factory, final Item.Properties properties) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, SuperPistoni.id(name));
		return Registry.register(BuiltInRegistries.ITEM, key, factory.apply(properties.setId(key)));
	}

	private static Block block(final String name, final Function<BlockBehaviour.Properties, Block> factory, final BlockBehaviour.Properties properties) {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, SuperPistoni.id(name));
		return Registry.register(BuiltInRegistries.BLOCK, key, factory.apply(properties.setId(key)));
	}

	private static Item blockItem(final Block block) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, BuiltInRegistries.BLOCK.getKey(block));
		BlockItem item = new BlockItem(block, new Item.Properties().setId(key).useBlockDescriptionPrefix().stacksTo(1));
		item.registerBlocks(Item.BY_BLOCK, item);
		return Registry.register(BuiltInRegistries.ITEM, key, item);
	}
}
