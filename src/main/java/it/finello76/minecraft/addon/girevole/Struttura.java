package it.finello76.minecraft.addon.girevole;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Tutto quello che gira attaccato a un pistone girevole. Le misure sono in blocchi e partono dal centro del pistone.
 * <p>
 * I pezzi del gruppo 0 ruotano davvero. Gli altri gruppi sono le cabine e i sedili: ognuno ha un perno che gira con la ruota,
 * ma i suoi pezzi restano sempre dritti, come le cabine di una ruota panoramica.
 */
public record Struttura(List<Pezzo> pezzi, List<Vec3> perni, List<Sede> sedi) {
	public static final Struttura VUOTA = new Struttura(List.of(), List.of(), List.of());

	/** Un blocco: quanto dista dal pistone, che blocco e', e di che gruppo fa parte (0 = la ruota). */
	public record Pezzo(BlockPos off, BlockState stato, int gruppo) {
	}

	/**
	 * Un posto per una persona o un animale: {@code punto} e' dove si appoggia. {@code pezzo} e' il numero del sedile (-1 = sta
	 * in piedi su un pezzo); su quelli {@code libero} si puo' salire con un clic anche mentre la ruota gira.
	 */
	public record Sede(Vec3 punto, int gruppo, float yaw, int pezzo, boolean libero) {
		static final Codec<Sede> CODEC = RecordCodecBuilder.create(i -> i.group(
			Vec3.CODEC.fieldOf("punto").forGetter(Sede::punto),
			Codec.INT.fieldOf("gruppo").forGetter(Sede::gruppo),
			Codec.FLOAT.fieldOf("yaw").forGetter(Sede::yaw),
			Codec.INT.fieldOf("pezzo").forGetter(Sede::pezzo),
			Codec.BOOL.fieldOf("libero").forGetter(Sede::libero)
		).apply(i, Sede::new));
	}

	/** I pezzi sono tanti: si salvano come numeri (x, y, z, quale blocco, gruppo), con l'elenco dei blocchi diversi a parte. */
	public static final Codec<Struttura> CODEC = RecordCodecBuilder.create(i -> i.group(
		BlockState.CODEC.listOf().fieldOf("blocchi").forGetter(s -> s.pezzi.stream().map(Pezzo::stato).distinct().toList()),
		Codec.INT_STREAM.fieldOf("pezzi").forGetter(Struttura::numeri),
		Vec3.CODEC.listOf().fieldOf("perni").forGetter(Struttura::perni),
		Sede.CODEC.listOf().fieldOf("sedi").forGetter(Struttura::sedi)
	).apply(i, Struttura::daNumeri));

	public boolean isEmpty() {
		return this.pezzi.isEmpty();
	}

	private IntStream numeri() {
		Map<BlockState, Integer> indici = new HashMap<>();
		this.pezzi.forEach(p -> indici.putIfAbsent(p.stato(), indici.size()));
		return this.pezzi.stream().flatMapToInt(p -> IntStream.of(p.off().getX(), p.off().getY(), p.off().getZ(), indici.get(p.stato()), p.gruppo()));
	}

	private static Struttura daNumeri(final List<BlockState> blocchi, final IntStream numeri, final List<Vec3> perni, final List<Sede> sedi) {
		int[] n = numeri.toArray();
		List<Pezzo> pezzi = new ArrayList<>(n.length / 5);
		for (int i = 0; i + 4 < n.length; i += 5) {
			pezzi.add(new Pezzo(new BlockPos(n[i], n[i + 1], n[i + 2]), blocchi.get(n[i + 3]), n[i + 4]));
		}
		return new Struttura(List.copyOf(pezzi), perni, sedi);
	}

	/** I pezzi che si possono vedere: quelli chiusi da tutti i lati da cubi pieni dello stesso gruppo non si disegnano. */
	public List<Pezzo> visibili() {
		Map<Integer, Set<BlockPos>> pieni = new HashMap<>();
		for (Pezzo pezzo : this.pezzi) {
			if (pezzo.stato().isSolidRender()) {
				pieni.computeIfAbsent(pezzo.gruppo(), g -> new HashSet<>()).add(pezzo.off());
			}
		}
		List<Pezzo> visibili = new ArrayList<>();
		for (Pezzo pezzo : this.pezzi) {
			Set<BlockPos> intorno = pieni.getOrDefault(pezzo.gruppo(), Set.of());
			for (Direction direction : Direction.values()) {
				if (!intorno.contains(pezzo.off().relative(direction))) {
					visibili.add(pezzo);
					break;
				}
			}
		}
		return visibili;
	}

	// ---------------------------------------------------------------- geometria

	/** Dove finisce il punto {@code v} (fermo rispetto al suo gruppo) quando la ruota e' girata di {@code gradi}. */
	public Vec3 posizione(final Vec3 v, final int gruppo, final Direction fronte, final double gradi) {
		if (gruppo == 0) {
			return ruota(v, fronte, gradi);
		}
		Vec3 perno = this.perni.get(gruppo - 1);
		return ruota(perno, fronte, gradi).add(v).subtract(perno);
	}

	/** Gira {@code v} intorno all'asse che esce dal pistone; gradi positivi = antiorario per chi guarda la testa. */
	public static Vec3 ruota(final Vec3 v, final Direction fronte, final double gradi) {
		Vec3 asse = Vec3.atLowerCornerOf(fronte.getUnitVec3i());
		double r = Math.toRadians(gradi);
		double cos = Math.cos(r);
		return v.scale(cos).add(asse.cross(v).scale(Math.sin(r))).add(asse.scale(asse.dot(v) * (1.0 - cos)));
	}
}
