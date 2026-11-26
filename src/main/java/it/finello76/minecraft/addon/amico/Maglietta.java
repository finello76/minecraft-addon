package it.finello76.minecraft.addon.amico;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;

/**
 * Le magliette che Gattodoro e il Coniglio Magichino possono indossare: sono quelle del mod Arredamento
 * ({@code arredamento:maglietta_<colore>}), riconosciute dal nome cosi' i due mod restano separati.
 */
public final class Maglietta {
	private static final String MOD = "arredamento";
	private static final String PREFISSO = "maglietta_";

	private Maglietta() {
	}

	public static boolean eMaglietta(final ItemStack stack) {
		if (stack.isEmpty()) {
			return false;
		}
		Identifier id = BuiltInRegistries.ITEM.getKey(stack.getItem());
		return id.getNamespace().equals(MOD) && id.getPath().startsWith(PREFISSO);
	}

	/** Il colore (ARGB) con cui disegnarla addosso: gli stessi di arredamento/tools/GenArredamento.java. */
	public static int colore(final ItemStack stack) {
		DyedItemColor tinta = stack.get(DataComponents.DYED_COLOR);
		if (tinta != null) {
			return 0xFF000000 | tinta.rgb();
		}
		String path = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
		String nome = path.startsWith(PREFISSO) ? path.substring(PREFISSO.length()) : path;
		return switch (nome) {
			case "rossa" -> 0xFFD63030;
			case "blu" -> 0xFF345CD6;
			case "gialla" -> 0xFFF4D034;
			case "verde" -> 0xFF46B446;
			default -> 0xFFF0F0F0;
		};
	}
}
