package com.lastreverticali;

import java.util.Locale;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.DoorBlock;

/** La porta di legno attaccata a un cubo cavo con entrata (le stesse di Minecraft; l'elenco e' anche in GenLastre). */
public enum TipoPorta implements StringRepresentable {
	NESSUNA, OAK, SPRUCE, BIRCH, JUNGLE, ACACIA, DARK_OAK, PALE_OAK, CRIMSON, WARPED, MANGROVE, BAMBOO, CHERRY, POPLAR;

	@Override
	public String getSerializedName() {
		return name().toLowerCase(Locale.ROOT);
	}

	/** Il blocco porta di Minecraft (non chiamarlo su NESSUNA). */
	public DoorBlock porta() {
		return (DoorBlock) BuiltInRegistries.BLOCK.getValue(Identifier.withDefaultNamespace(getSerializedName() + "_door"));
	}

	/** Che porta e' l'oggetto in mano, o NESSUNA se non e' una porta di legno. */
	public static TipoPorta di(ItemStack stack) {
		for (TipoPorta tipo : values()) {
			if (tipo != NESSUNA && stack.is(tipo.porta().asItem())) {
				return tipo;
			}
		}
		return NESSUNA;
	}
}
