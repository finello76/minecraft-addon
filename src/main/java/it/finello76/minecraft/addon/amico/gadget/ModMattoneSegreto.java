package it.finello76.minecraft.addon.amico.gadget;

import it.finello76.minecraft.addon.SuperPistoni;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;

/**
 * Registrazione del Mattone segreto, gadget di Gattodoro: sembra un mattone qualsiasi, ma i giocatori (e solo loro)
 * ci passano attraverso. Serve per i passaggi segreti. Il blocco vero e' {@link MattoneSegretoBlock}.
 * <p>
 * Viene caricata da {@link ModGadget#GADGET} (lo zainetto), quindi durante l'avvio del mod.
 */
public final class ModMattoneSegreto {
	public static final Block MATTONE_SEGRETO = blocco();
	/** Nell'inventario luccica e ha una scritta, cosi' non lo si confonde con i mattoni veri. */
	public static final Item MATTONE_SEGRETO_ITEM = oggetto(MATTONE_SEGRETO);
	/** Quanti mattoni segreti tira fuori Gattodoro in una volta (gli altri gadget escono uno alla volta). */
	public static final int DALLO_ZAINETTO = 16;

	private ModMattoneSegreto() {
	}

	/** Quello che Gattodoro tira fuori dallo zainetto per questo gadget: i mattoni a manciate, tutto il resto uno solo. */
	public static ItemStack dalloZainetto(final Item gadget) {
		return new ItemStack(gadget, gadget == MATTONE_SEGRETO_ITEM ? DALLO_ZAINETTO : 1);
	}

	/** Come i mattoni veri (ma si raccoglie anche a mani nude); dentro non si soffoca, si vede solo il muro scuro. */
	private static Block blocco() {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, SuperPistoni.id("mattone_segreto"));
		BlockBehaviour.Properties properties = BlockBehaviour.Properties.of()
			.mapColor(MapColor.COLOR_RED)
			.instrument(NoteBlockInstrument.BASEDRUM)
			.strength(2.0F, 6.0F)
			.isSuffocating((state, level, pos) -> false)
			.isViewBlocking((state, level, pos, nearPlane) -> true)
			.setId(key);
		return Registry.register(BuiltInRegistries.BLOCK, key, new MattoneSegretoBlock(properties));
	}

	private static Item oggetto(final Block block) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, BuiltInRegistries.BLOCK.getKey(block));
		Item.Properties properties = new Item.Properties()
			.component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true)
			.component(DataComponents.LORE, new ItemLore(List.of(spiegazione("superpistoni.mattone.passa"), spiegazione("superpistoni.mattone.scendi"))))
			.setId(key)
			.useBlockDescriptionPrefix();
		BlockItem item = new BlockItem(block, properties);
		item.registerBlocks(Item.BY_BLOCK, item);
		return Registry.register(BuiltInRegistries.ITEM, key, item);
	}

	private static Component spiegazione(final String key) {
		return Component.translatable(key).withStyle(style -> style.withColor(ChatFormatting.GRAY).withItalic(false));
	}
}
