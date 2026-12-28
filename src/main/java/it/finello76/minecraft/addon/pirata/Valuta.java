package it.finello76.minecraft.addon.pirata;

import java.util.List;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** Le monete dei pirati e che cosa ci comprano: con l'oro le case, col bronzo le grotte, col rame le navi. */
public enum Valuta {
	ORO, BRONZO, RAME;

	/** Come si chiama nei nomi dei blocchi: blocco_monete_10, blocco_monete_bronzo_10, blocco_monete_rame_10. */
	String nome() {
		return this == ORO ? "" : this.name().toLowerCase(java.util.Locale.ROOT) + "_";
	}

	public Item moneta() {
		return switch (this) {
			case ORO -> ModPirati.MONETA_D_ORO;
			case BRONZO -> ModPirati.MONETA_DI_BRONZO;
			case RAME -> ModPirati.MONETA_DI_RAME;
		};
	}

	/** Che denaro e' (null: non e' denaro). */
	public static @Nullable Valuta di(final ItemStack stack) {
		if (stack.is(ModPirati.MONETA_DI_BRONZO)) {
			return BRONZO;
		}
		if (stack.is(ModPirati.MONETA_DI_RAME)) {
			return RAME;
		}
		if (stack.getItem() instanceof net.minecraft.world.item.BlockItem item && item.getBlock() instanceof BloccoDiMoneteBlock blocco) {
			return blocco.valuta();
		}
		return stack.is(ModPirati.MONETA_D_ORO) ? ORO : null;
	}

	/** Con che monete si paga questo lavoro, nell'ordine. */
	static List<Valuta> per(final String tipo) {
		return switch (tipo) {
			case Grotta.TIPO -> List.of(BRONZO);
			case Passaggio.TIPO -> List.of(BRONZO, ORO);
			case Veliero.TIPO -> List.of(RAME);
			default -> List.of(ORO);
		};
	}
}
