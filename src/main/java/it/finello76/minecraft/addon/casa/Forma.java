package it.finello76.minecraft.addon.casa;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.function.BiConsumer;

/**
 * Una forma vista dall'alto, fatta di caselle (x, z) nelle coordinate del {@link Progetto}: rettangoli, cerchi, ellissi,
 * poligoni, e le loro somme e differenze. Serve per i castelli: mura, torri tonde, cortili, fossati.
 */
final class Forma {
	private final Set<Long> celle;

	private Forma(final Set<Long> celle) {
		this.celle = celle;
	}

	private static long chiave(final int x, final int z) {
		return ((long) x << 32) | (z & 0xFFFFFFFFL);
	}

	static Forma vuota() {
		return new Forma(new LinkedHashSet<>());
	}

	static Forma rett(final int x1, final int z1, final int x2, final int z2) {
		Forma f = vuota();
		for (int x = Math.min(x1, x2); x <= Math.max(x1, x2); x++) {
			for (int z = Math.min(z1, z2); z <= Math.max(z1, z2); z++) {
				f.celle.add(chiave(x, z));
			}
		}
		return f;
	}

	/** Cerchio: le caselle col centro a distanza al massimo {@code r} da (cx, cz). */
	static Forma disco(final double cx, final double cz, final double r) {
		return ellisse(cx, cz, r, r);
	}

	static Forma ellisse(final double cx, final double cz, final double a, final double b) {
		Forma f = vuota();
		for (int x = (int) Math.floor(cx - a); x <= (int) Math.ceil(cx + a); x++) {
			for (int z = (int) Math.floor(cz - b); z <= (int) Math.ceil(cz + b); z++) {
				double dx = (x - cx) / a;
				double dz = (z - cz) / b;
				if (dx * dx + dz * dz <= 1.0) {
					f.celle.add(chiave(x, z));
				}
			}
		}
		return f;
	}

	/** Poligono con i vertici (x0, z0, x1, z1, ...): le caselle col centro dentro. */
	static Forma poligono(final double... xz) {
		double minX = Double.MAX_VALUE;
		double maxX = -Double.MAX_VALUE;
		double minZ = Double.MAX_VALUE;
		double maxZ = -Double.MAX_VALUE;
		for (int i = 0; i < xz.length; i += 2) {
			minX = Math.min(minX, xz[i]);
			maxX = Math.max(maxX, xz[i]);
			minZ = Math.min(minZ, xz[i + 1]);
			maxZ = Math.max(maxZ, xz[i + 1]);
		}
		Forma f = vuota();
		for (int x = (int) Math.floor(minX); x <= (int) Math.ceil(maxX); x++) {
			for (int z = (int) Math.floor(minZ); z <= (int) Math.ceil(maxZ); z++) {
				if (dentro(xz, x, z)) {
					f.celle.add(chiave(x, z));
				}
			}
		}
		return f;
	}

	private static boolean dentro(final double[] xz, final double px, final double pz) {
		boolean dentro = false;
		int n = xz.length / 2;
		for (int i = 0, j = n - 1; i < n; j = i++) {
			double xi = xz[2 * i];
			double zi = xz[2 * i + 1];
			double xj = xz[2 * j];
			double zj = xz[2 * j + 1];
			if ((zi > pz) != (zj > pz) && px < (xj - xi) * (pz - zi) / (zj - zi) + xi) {
				dentro = !dentro;
			}
		}
		return dentro;
	}

	Forma piu(final Forma altra) {
		Forma f = new Forma(new LinkedHashSet<>(this.celle));
		f.celle.addAll(altra.celle);
		return f;
	}

	Forma meno(final Forma altra) {
		Forma f = new Forma(new LinkedHashSet<>(this.celle));
		f.celle.removeAll(altra.celle);
		return f;
	}

	boolean ha(final int x, final int z) {
		return this.celle.contains(chiave(x, z));
	}

	/** Il bordo: le caselle che toccano (anche solo di spigolo) una casella fuori. Fa muri chiusi senza buchi. */
	Forma bordo() {
		Forma f = vuota();
		this.per((x, z) -> {
			for (int dx = -1; dx <= 1; dx++) {
				for (int dz = -1; dz <= 1; dz++) {
					if (!this.ha(x + dx, z + dz)) {
						f.celle.add(chiave(x, z));
						return;
					}
				}
			}
		});
		return f;
	}

	/** La forma allargata di una casella tutto intorno (anche in diagonale). */
	Forma allarga() {
		Forma f = vuota();
		this.per((x, z) -> {
			for (int dx = -1; dx <= 1; dx++) {
				for (int dz = -1; dz <= 1; dz++) {
					f.celle.add(chiave(x + dx, z + dz));
				}
			}
		});
		return f;
	}

	/** L'interno senza il bordo. */
	Forma dentro() {
		return this.meno(this.bordo());
	}

	void per(final BiConsumer<Integer, Integer> azione) {
		for (long c : this.celle) {
			azione.accept((int) (c >> 32), (int) c);
		}
	}
}
