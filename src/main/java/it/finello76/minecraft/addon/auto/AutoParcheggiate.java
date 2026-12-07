package it.finello76.minecraft.addon.auto;

import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import org.jspecify.annotations.Nullable;

/**
 * Il "libretto" delle macchine parcheggiate: per ogni macchina ferma, quali blocchi sono suoi.
 * <p>
 * Cosi' quando si riparte la macchina prende solo i suoi blocchi, e non quelli che per caso la toccano (un muro, una
 * casa, un'altra costruzione vicino a cui si e' parcheggiato). Un blocco messo dal giocatore cliccando proprio sulla
 * macchina parcheggiata diventa invece un pezzo nuovo della macchina.
 */
public final class AutoParcheggiate extends SavedData {
	private static final Codec<Set<Long>> MACCHINA = Codec.LONG_STREAM
		.xmap(s -> (Set<Long>) new HashSet<>(s.boxed().toList()), s -> s.stream().mapToLong(Long::longValue));
	private static final Codec<AutoParcheggiate> CODEC = MACCHINA.listOf()
		.xmap(AutoParcheggiate::new, a -> a.macchine);
	public static final SavedDataType<AutoParcheggiate> TYPE = new SavedDataType<>(
		Identifier.fromNamespaceAndPath("superpistoni", "auto_parcheggiate"), AutoParcheggiate::new, CODEC,
		DataFixTypes.SAVED_DATA_COMMAND_STORAGE);

	/** Ogni macchina e' l'insieme delle posizioni (BlockPos.asLong) dei suoi blocchi. */
	private final List<Set<Long>> macchine;
	/** Da una posizione alla sua macchina. */
	private final Map<Long, Set<Long>> indice = new HashMap<>();

	public AutoParcheggiate() {
		this(List.of());
	}

	private AutoParcheggiate(final List<Set<Long>> macchine) {
		this.macchine = new ArrayList<>();
		for (Set<Long> macchina : macchine) {
			Set<Long> copia = new HashSet<>(macchina);
			if (!copia.isEmpty()) {
				this.macchine.add(copia);
				for (Long pos : copia) {
					this.indice.put(pos, copia);
				}
			}
		}
	}

	public static AutoParcheggiate di(final ServerLevel level) {
		return level.getDataStorage().computeIfAbsent(TYPE);
	}

	/** I blocchi della macchina parcheggiata che contiene questa posizione (null se non e' una macchina parcheggiata). */
	public @Nullable List<BlockPos> macchina(final BlockPos pos) {
		Set<Long> macchina = this.indice.get(pos.asLong());
		if (macchina == null) {
			return null;
		}
		List<BlockPos> blocchi = new ArrayList<>(macchina.size());
		for (Long p : macchina) {
			blocchi.add(BlockPos.of(p));
		}
		return blocchi;
	}

	/** Una macchina si e' appena parcheggiata in questi blocchi. */
	public void parcheggiata(final List<BlockPos> blocchi) {
		this.dimentica(blocchi);
		Set<Long> macchina = new HashSet<>();
		for (BlockPos pos : blocchi) {
			macchina.add(pos.asLong());
		}
		if (!macchina.isEmpty()) {
			this.macchine.add(macchina);
			for (Long pos : macchina) {
				this.indice.put(pos, macchina);
			}
			this.setDirty();
		}
	}

	/** Questi blocchi sono partiti (o non sono piu' di nessuna macchina). */
	public void dimentica(final Iterable<BlockPos> blocchi) {
		for (BlockPos pos : blocchi) {
			Set<Long> macchina = this.indice.remove(pos.asLong());
			if (macchina != null) {
				macchina.remove(pos.asLong());
				if (macchina.isEmpty()) {
					this.macchine.remove(macchina);
				}
				this.setDirty();
			}
		}
	}

	/**
	 * Un giocatore ha messo un blocco in {@code pos} cliccando sul blocco {@code contro}: se quello e' un pezzo di una
	 * macchina parcheggiata, il blocco nuovo diventa parte della macchina.
	 */
	public void bloccoMesso(final BlockPos pos, final BlockPos contro) {
		if (this.indice.containsKey(pos.asLong())) {
			return;
		}
		Set<Long> macchina = this.indice.get(contro.asLong());
		if (macchina != null) {
			macchina.add(pos.asLong());
			this.indice.put(pos.asLong(), macchina);
			this.setDirty();
		}
	}

	/** Comodo per i test: il blocco in {@code pos} e' segnato come pezzo di una macchina parcheggiata? */
	public boolean eDiUnaMacchina(final BlockPos pos) {
		return this.indice.containsKey(pos.asLong());
	}
}
