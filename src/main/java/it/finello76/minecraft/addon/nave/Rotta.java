package it.finello76.minecraft.addon.nave;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * La rotta di una nave che naviga da sola (quella dei pirati): esce dall'ormeggio, fa un giro in mare aperto e torna
 * esattamente dov'era.
 * <p>
 * Si decide tutta prima di salpare, guardando il mare intorno:
 * <ol>
 *   <li>{@code manovra}: di casella in casella, senza girarsi, dall'ormeggio al primo punto "al largo", dove intorno c'e'
 *       tanta acqua libera che la nave puo' girare su se stessa senza toccare niente;</li>
 *   <li>{@code punti}: il giro in mare aperto, che passa solo dove la nave puo' girare liberamente e finisce al largo;</li>
 *   <li>la stessa manovra al contrario, fino all'ormeggio.</li>
 * </ol>
 */
public final class Rotta {
	/** Quanto lontano dall'ormeggio si guarda il mare (blocchi, in ogni direzione). */
	public static final int RAGGIO = 240;
	/** Il giro deve arrivare almeno cosi' lontano dal largo, se no non vale la pena di salpare. */
	private static final int GIRO_MINIMO = 10;

	/** I pezzi del viaggio, nell'ordine. */
	public static final int ESCE = 0;
	public static final int NAVIGA = 1;
	public static final int RADDRIZZA = 2;
	public static final int RIENTRA = 3;

	public static final Codec<Rotta> CODEC = RecordCodecBuilder.create(i -> i.group(
		Vec3.CODEC.listOf().fieldOf("manovra").forGetter(r -> r.manovra),
		Vec3.CODEC.listOf().fieldOf("punti").forGetter(r -> r.punti),
		Codec.FLOAT.fieldOf("yaw").forGetter(r -> r.yaw),
		Codec.INT.fieldOf("saluto").forGetter(r -> r.saluto),
		Codec.INT.fieldOf("fase").forGetter(r -> r.fase),
		Codec.INT.fieldOf("indice").forGetter(r -> r.indice),
		Vec3.CODEC.listOf().optionalFieldOf("rientro", List.of()).forGetter(r -> r.rientro),
		Codec.FLOAT.optionalFieldOf("yaw_rientro", 0.0F).forGetter(r -> r.yawRientro)
	).apply(i, Rotta::new));

	/** Dall'ormeggio (il primo) al largo (l'ultimo). */
	final List<Vec3> manovra;
	/** Il giro in mare; l'ultimo e' di nuovo il largo. */
	final List<Vec3> punti;
	/** Da che parte guarda la nave all'ormeggio. */
	final float yaw;
	/** Arrivati a questo punto del giro i cannoni sparano a salve. */
	final int saluto;
	int fase;
	int indice;
	/** Se al ritorno si ormeggia in un altro posto (nella grotta): dal largo all'ormeggio nuovo, e da che parte guarda li'. Vuoto: dov'era. */
	private final List<Vec3> rientro;
	private final float yawRientro;

	private Rotta(final List<Vec3> manovra, final List<Vec3> punti, final float yaw, final int saluto, final int fase, final int indice, final List<Vec3> rientro, final float yawRientro) {
		this.manovra = manovra;
		this.punti = punti;
		this.yaw = yaw;
		this.saluto = saluto;
		this.fase = fase;
		this.indice = indice;
		this.rientro = rientro;
		this.yawRientro = yawRientro;
	}

	public boolean cambiaOrmeggio() {
		return !this.rientro.isEmpty();
	}

	/** Il passo {@code n} del rientro, dal largo (0) all'ormeggio. */
	Vec3 rientro(final int n) {
		return this.cambiaOrmeggio() ? this.rientro.get(n) : this.manovra.get(this.manovra.size() - 1 - n);
	}

	int passiDiRientro() {
		return this.cambiaOrmeggio() ? this.rientro.size() : this.manovra.size();
	}

	/** Da che parte guarda la nave quando rientra. */
	float yawArrivo() {
		return this.cambiaOrmeggio() ? this.yawRientro : this.yaw;
	}

	public Vec3 ormeggio() {
		return this.manovra.getFirst();
	}

	public List<Vec3> punti() {
		return this.punti;
	}

	public int fase() {
		return this.fase;
	}

	// ================================================================ progetto

	/** Progetta un giro per la nave ferma {@code nave} (null se non c'e' abbastanza mare libero). */
	public static @Nullable Rotta progetta(final ServerLevel level, final Varo.Ferma nave, final RandomSource caso) {
		return progetta(level, nave, caso, null);
	}

	/** Come sopra; al ritorno la nave si ormeggia come in {@code arrivo}, se ci si riesce ad arrivare (null: dov'era). */
	public static @Nullable Rotta progetta(final ServerLevel level, final Varo.Ferma nave, final RandomSource caso, final Varo.@Nullable Ferma arrivo) {
		return new Progetto(level, nave).fai(caso, arrivo);
	}

	/** La carta del mare intorno alla nave. Le caselle sono spostamenti interi (i, j) dall'ormeggio. */
	private static final class Progetto {
		private static final int LATO = 2 * RAGGIO + 1;
		private static final int[][] LATI = {{0, 1}, {0, -1}, {1, 0}, {-1, 0}};
		private static final int[][] OTTO = {{0, 1}, {0, -1}, {1, 0}, {-1, 0}, {1, 1}, {1, -1}, {-1, 1}, {-1, -1}};

		private final ServerLevel level;
		private final Varo.Ferma nave;
		/** La colonna di blocchi al centro della carta. */
		private final int cx;
		private final int cz;
		/** Acqua fino alla chiglia, anche se sopra c'e' qualcosa (la volta di una grotta). */
		private final boolean[] acqua = new boolean[LATO * LATO];
		/** La prima cosa che si incontra salendo dal pelo dell'acqua (MAX_VALUE: il cielo). */
		private final int[] soffitto = new int[LATO * LATO];
		/** Qui la nave galleggia: acqua fino alla chiglia e niente sopra. */
		private final boolean[] mare = new boolean[LATO * LATO];
		/** Il blocco piu' alto di ogni colonna (senza contare la nave). */
		private final int[] alto = new int[LATO * LATO];
		/** Quanto e' lontana la cosa piu' vicina che non e' mare (in terzi di blocco). */
		private final int[] spazio = new int[LATO * LATO];
		/** Quanto spazio serve intorno al centro per girare senza toccare niente (in terzi di blocco). */
		private int serve;

		Progetto(final ServerLevel level, final Varo.Ferma nave) {
			this.level = level;
			this.nave = nave;
			this.cx = Mth.floor(nave.centroX());
			this.cz = Mth.floor(nave.centroZ());
			this.guardaIlMare(level);
			this.misuraLoSpazio();
		}

		private static int casella(final int i, final int j) {
			return (j + RAGGIO) * LATO + i + RAGGIO;
		}

		private static boolean dentro(final int i, final int j) {
			return Math.abs(i) <= RAGGIO && Math.abs(j) <= RAGGIO;
		}

		private void guardaIlMare(final ServerLevel level) {
			BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
			LevelChunk chunk = null;
			boolean vivo = false;
			for (int j = -RAGGIO; j <= RAGGIO; j++) {
				for (int i = -RAGGIO; i <= RAGGIO; i++) {
					int x = this.cx + i;
					int z = this.cz + j;
					if (chunk == null && !vivo || i == -RAGGIO || (x & 15) == 0) {
						chunk = level.getChunkSource().getChunkNow(x >> 4, z >> 4);
						// solo dove il mondo si muove: piu' lontano dal giocatore la nave resterebbe ferma in mezzo al mare
						vivo = chunk != null && level.isPositionEntityTicking(pos.set(x, this.nave.superficie(), z));
					}
					int k = casella(i, j);
					this.alto[k] = Integer.MAX_VALUE;
					this.soffitto[k] = Integer.MIN_VALUE;
					if (!vivo) {
						continue;
					}
					int cima = chunk.getHeight(Heightmap.Types.MOTION_BLOCKING, x & 15, z & 15);
					boolean vicino = Math.abs(i) <= Varo.RAGGIO + 1 && Math.abs(j) <= Varo.RAGGIO + 1; // qui ci puo' essere la nave stessa
					while (vicino && this.nave.blocchi().contains(pos.set(x, cima, z)) || cima > this.nave.superficie() && chunk.getBlockState(pos.set(x, cima, z)).isAir()) {
						cima--; // sotto la nave
					}
					cima = this.ostacolo(level, chunk, pos, x, z, cima);
					this.alto[k] = cima;
					this.acqua[k] = this.galleggia(level, chunk, pos, x, z);
					this.mare[k] = cima <= this.nave.superficie() && this.acqua[k];
					this.soffitto[k] = cima <= this.nave.superficie() ? Integer.MAX_VALUE : this.soffitto(level, chunk, pos, x, z, cima);
				}
			}
		}

		/**
		 * I blocchi dei mod (le vele di un'altra nave, per esempio) nella carta delle altezze di Minecraft non ci sono: si
		 * guardano uno per uno, fino a 40 blocchi sopra il mare.
		 */
		private int ostacolo(final ServerLevel level, final LevelChunk chunk, final BlockPos.MutableBlockPos pos, final int x, final int z, final int cima) {
			int alto = Math.max(cima, this.nave.superficie());
			for (int y = Math.min(level.getMaxY(), this.nave.superficie() + 40); y > alto; y--) {
				if (chunk.getSection(level.getSectionIndex(y)).hasOnlyAir()) {
					y = y >> 4 << 4; // tutta la sezione e' vuota
					continue;
				}
				BlockState stato = chunk.getBlockState(pos.set(x, y, z));
				if (!stato.isAir() && !this.nave.blocchi().contains(pos) && !stato.getCollisionShape(level, pos).isEmpty()) {
					return y;
				}
			}
			return cima;
		}

		private int soffitto(final ServerLevel level, final LevelChunk chunk, final BlockPos.MutableBlockPos pos, final int x, final int z, final int cima) {
			for (int y = this.nave.superficie() + 1; y < cima; y++) {
				BlockState stato = chunk.getBlockState(pos.set(x, y, z));
				if (!stato.isAir() && !this.nave.blocchi().contains(pos) && !stato.getCollisionShape(level, pos).isEmpty()) {
					return y;
				}
			}
			return cima;
		}

		/** Dalla superficie alla chiglia c'e' solo acqua (o la nave stessa, con la sua stiva). */
		private boolean galleggia(final ServerLevel level, final LevelChunk chunk, final BlockPos.MutableBlockPos pos, final int x, final int z) {
			for (int y = this.nave.superficie(); y >= this.nave.galleggiamento(); y--) {
				pos.set(x, y, z);
				if (this.nave.blocchi().contains(pos) || this.nave.stiva().contains(pos)) {
					continue;
				}
				BlockState stato = chunk.getBlockState(pos);
				if (!stato.getFluidState().is(FluidTags.WATER) || !stato.getCollisionShape(level, pos).isEmpty()) {
					return false;
				}
			}
			return true;
		}

		/** Per ogni casella la distanza dalla riva piu' vicina: due passate, 3 per lato e 4 in diagonale. */
		private void misuraLoSpazio() {
			for (int k = 0; k < this.spazio.length; k++) {
				this.spazio[k] = this.mare[k] ? 1 << 20 : 0;
			}
			for (int j = -RAGGIO; j <= RAGGIO; j++) {
				for (int i = -RAGGIO; i <= RAGGIO; i++) {
					this.avvicina(i, j, i - 1, j, 3);
					this.avvicina(i, j, i, j - 1, 3);
					this.avvicina(i, j, i - 1, j - 1, 4);
					this.avvicina(i, j, i + 1, j - 1, 4);
				}
			}
			for (int j = RAGGIO; j >= -RAGGIO; j--) {
				for (int i = RAGGIO; i >= -RAGGIO; i--) {
					this.avvicina(i, j, i + 1, j, 3);
					this.avvicina(i, j, i, j + 1, 3);
					this.avvicina(i, j, i + 1, j + 1, 4);
					this.avvicina(i, j, i - 1, j + 1, 4);
				}
			}
			double lontano = 0.0;
			for (BlockPos pos : this.nave.blocchi()) {
				double dx = Math.abs(pos.getX() + 0.5 - this.nave.centroX()) + 0.5;
				double dz = Math.abs(pos.getZ() + 0.5 - this.nave.centroZ()) + 0.5;
				lontano = Math.max(lontano, Math.sqrt(dx * dx + dz * dz));
			}
			this.serve = Mth.ceil((lontano + 1.5) * 1.05 * 3.0);
		}

		private void avvicina(final int i, final int j, final int vi, final int vj, final int passo) {
			int k = casella(i, j);
			int vicino = dentro(vi, vj) ? this.spazio[casella(vi, vj)] : 0; // fuori dalla carta non si sa: come la riva
			this.spazio[k] = Math.min(this.spazio[k], vicino + passo);
		}

		private boolean largo(final int k) {
			return this.spazio[k] >= this.serve;
		}

		@Nullable Rotta fai(final RandomSource caso, final Varo.@Nullable Ferma arrivo) {
			List<Integer> manovra = this.manovra();
			if (manovra == null) {
				return null;
			}
			int largo = manovra.getLast();
			int[] prima = new int[LATO * LATO];
			int[] dalLargo = this.distanze(largo, prima);
			int uno = this.versoIlTesoro(dalLargo, largo, caso);
			if (uno < 0) {
				uno = lontano(dalLargo, null, caso);
			}
			if (uno < 0) {
				return null;
			}
			int[] seconda = new int[LATO * LATO];
			int[] daUno = this.distanze(uno, seconda);
			int due = lontano(daUno, dalLargo, caso);

			List<Integer> giro = new ArrayList<>(this.dritta(alContrario(strada(uno, prima))));
			int saluto = giro.size() - 1;
			if (due >= 0) {
				giro.addAll(this.dritta(alContrario(strada(due, seconda))));
			}
			if (arrivo != null) {
				Rotta altrove = this.versoUnAltroOrmeggio(arrivo, manovra, giro, saluto, due >= 0 ? due : uno);
				if (altrove != null) {
					return altrove;
				}
			}
			if (due >= 0) {
				giro.addAll(this.dritta(strada(due, prima)));
			} else {
				giro.addAll(this.dritta(strada(uno, prima)));
			}
			return new Rotta(this.nelMondo(manovra), this.nelMondo(giro), this.nave.yaw(), saluto, ESCE, 0, List.of(), 0.0F);
		}

		/** Il giro come sopra, ma dall'ultima tappa si va all'ormeggio nuovo (null: non ci si arriva, o la nave non ci sta). */
		private @Nullable Rotta versoUnAltroOrmeggio(final Varo.Ferma arrivo, final List<Integer> manovra, final List<Integer> giro, final int saluto, final int ultima) {
			Progetto la = new Progetto(this.level, arrivo);
			List<Integer> uscita = la.ciSta(la.colonne(), 0, 0) ? la.manovra() : null;
			if (uscita == null) {
				return null;
			}
			List<Vec3> rientro = new ArrayList<>(la.nelMondo(uscita));
			Collections.reverse(rientro);
			int i = (int) Math.round(rientro.getFirst().x - this.nave.centroX());
			int j = (int) Math.round(rientro.getFirst().z - this.nave.centroZ());
			if (!dentro(i, j) || !this.largo(casella(i, j))) {
				return null;
			}
			int[] terza = new int[LATO * LATO];
			int[] distanza = this.distanze(casella(i, j), terza);
			if (distanza[ultima] < 0) {
				return null;
			}
			List<Integer> tutto = new ArrayList<>(giro);
			tutto.addAll(this.dritta(strada(ultima, terza)));
			return new Rotta(this.nelMondo(manovra), this.nelMondo(tutto), this.nave.yaw(), saluto, ESCE, 0, List.copyOf(rientro), arrivo.yaw());
		}

		private List<Vec3> nelMondo(final List<Integer> caselle) {
			List<Vec3> punti = new ArrayList<>(caselle.size());
			for (int k : caselle) {
				punti.add(new Vec3(this.nave.centroX() + k % LATO - RAGGIO, this.nave.galleggiamento(), this.nave.centroZ() + k / LATO - RAGGIO));
			}
			return List.copyOf(punti);
		}

		/** La sagoma della nave: per ogni colonna {i, j, il suo pezzo piu' basso, il piu' alto}. */
		private int[][] colonne() {
			Map<Long, int[]> sagoma = new HashMap<>();
			for (BlockPos pos : this.nave.blocchi()) {
				int i = pos.getX() - this.cx;
				int j = pos.getZ() - this.cz;
				int[] colonna = sagoma.computeIfAbsent((long) i << 32 | j & 0xFFFFFFFFL, l -> new int[] {i, j, Integer.MAX_VALUE, Integer.MIN_VALUE});
				colonna[2] = Math.min(colonna[2], pos.getY());
				colonna[3] = Math.max(colonna[3], pos.getY());
			}
			return sagoma.values().toArray(new int[0][]);
		}

		/** Dall'ormeggio al largo spostandosi di lato, avanti o indietro senza girarsi (null se la nave e' chiusa). */
		private @Nullable List<Integer> manovra() {
			int[][] colonne = this.colonne();
			int[] da = new int[LATO * LATO];
			Arrays.fill(da, -1);
			int inizio = casella(0, 0);
			da[inizio] = inizio;
			ArrayDeque<Integer> coda = new ArrayDeque<>();
			coda.add(inizio);
			while (!coda.isEmpty()) {
				int k = coda.poll();
				if (this.largo(k)) {
					return alContrario(strada(k, da));
				}
				int i = k % LATO - RAGGIO;
				int j = k / LATO - RAGGIO;
				for (int[] d : LATI) {
					int vi = i + d[0];
					int vj = j + d[1];
					if (dentro(vi, vj) && da[casella(vi, vj)] < 0 && this.ciSta(colonne, vi, vj)) {
						da[casella(vi, vj)] = k;
						coda.add(casella(vi, vj));
					}
				}
			}
			return null;
		}

		private boolean ciSta(final int[][] colonne, final int i, final int j) {
			for (int[] c : colonne) {
				int x = c[0] + i;
				int z = c[1] + j;
				if (!dentro(x, z)) {
					return false;
				}
				int k = casella(x, z);
				// un pezzo in acqua ha bisogno d'acqua sotto e di aria sopra; uno sospeso di non toccare niente
				if (c[2] <= this.nave.superficie() ? !this.acqua[k] || this.soffitto[k] <= c[3] : this.alto[k] >= c[2] && this.soffitto[k] <= c[3]) {
					return false;
				}
			}
			return true;
		}

		/** Le distanze (10 per lato, 14 in diagonale) da {@code inizio} a tutto il largo che si raggiunge; -1 dove non si arriva. */
		private int[] distanze(final int inizio, final int[] da) {
			int[] distanza = new int[LATO * LATO];
			Arrays.fill(distanza, -1);
			// un passo costa al massimo 14: bastano 15 cassetti a rotazione, uno per distanza (la carta ha 230 mila caselle)
			IntArrayList[] cassetti = new IntArrayList[15];
			for (int n = 0; n < cassetti.length; n++) {
				cassetti[n] = new IntArrayList();
			}
			distanza[inizio] = 0;
			da[inizio] = inizio;
			cassetti[0].add(inizio);
			int restano = 1;
			for (int adesso = 0; restano > 0; adesso++) {
				IntArrayList cassetto = cassetti[adesso % 15];
				for (int n = 0; n < cassetto.size(); n++) {
					int k = cassetto.getInt(n);
					restano--;
					if (distanza[k] != adesso) {
						continue; // ci si arrivava prima da un'altra parte
					}
					int i = k % LATO - RAGGIO;
					int j = k / LATO - RAGGIO;
					for (int[] d : OTTO) {
						if (!dentro(i + d[0], j + d[1])) {
							continue;
						}
						int v = casella(i + d[0], j + d[1]);
						int nuova = adesso + (d[0] != 0 && d[1] != 0 ? 14 : 10);
						if (this.largo(v) && (distanza[v] < 0 || nuova < distanza[v])) {
							distanza[v] = nuova;
							da[v] = k;
							cassetti[nuova % 15].add(v);
							restano++;
						}
					}
				}
				cassetto.clear();
			}
			return distanza;
		}

		/** Una casella a caso, meglio se lontana (anche dall'altra partenza, se c'e'); -1 se sono tutte troppo vicine. */
		private static int lontano(final int[] distanza, final int @Nullable [] altra, final RandomSource caso) {
			IntArrayList buone = new IntArrayList();
			for (int k = 0; k < distanza.length; k++) {
				if (distanza[k] >= GIRO_MINIMO * 10 && (altra == null || altra[k] >= GIRO_MINIMO * 10)) {
					buone.add(k);
				}
			}
			int migliore = -1;
			for (int n = 0; n < 4 && !buone.isEmpty(); n++) {
				int k = buone.getInt(caso.nextInt(buone.size()));
				if (migliore < 0 || punti(k, distanza, altra) > punti(migliore, distanza, altra)) {
					migliore = k;
				}
			}
			return migliore;
		}

		/** Se intorno c'e' un tesoro mai trovato, prima si passa di li': il punto del mare da cui si vede meglio (-1: niente). */
		private int versoIlTesoro(final int[] distanza, final int largo, final RandomSource caso) {
			BlockPos centro = new BlockPos(this.cx, this.nave.superficie(), this.cz);
			BlockPos tesoro = it.finello76.minecraft.addon.pirata.Tesoro.daCercare(this.level, centro, RAGGIO, caso);
			if (tesoro == null) {
				return -1;
			}
			int migliore = -1;
			long vicino = Mth.square((long) it.finello76.minecraft.addon.pirata.Tesoro.VISTA_DAL_MARE - 4);
			for (int k = 0; k < distanza.length; k++) {
				if (distanza[k] < 0 || k == largo) {
					continue;
				}
				long d = Mth.square((long) this.cx + k % LATO - RAGGIO - tesoro.getX()) + Mth.square((long) this.cz + k / LATO - RAGGIO - tesoro.getZ());
				if (d < vicino) {
					vicino = d;
					migliore = k;
				}
			}
			return migliore;
		}

		private static int punti(final int k, final int[] distanza, final int @Nullable [] altra) {
			return altra == null ? distanza[k] : Math.min(distanza[k], altra[k]);
		}

		/** Da {@code k} indietro fino alla partenza. */
		private static List<Integer> strada(int k, final int[] da) {
			List<Integer> strada = new ArrayList<>();
			strada.add(k);
			while (da[k] != k) {
				k = da[k];
				strada.add(k);
			}
			return strada;
		}

		private static List<Integer> alContrario(final List<Integer> strada) {
			List<Integer> copia = new ArrayList<>(strada);
			Collections.reverse(copia);
			return copia;
		}

		/** Toglie i punti inutili: restano solo le svolte (la partenza non c'e': la nave e' gia' li'). */
		private List<Integer> dritta(final List<Integer> strada) {
			List<Integer> svolte = new ArrayList<>();
			int qui = 0;
			while (qui < strada.size() - 1) {
				int prossimo = qui + 1;
				while (prossimo + 1 < strada.size() && this.siVede(strada.get(qui), strada.get(prossimo + 1))) {
					prossimo++;
				}
				svolte.add(strada.get(prossimo));
				qui = prossimo;
			}
			return svolte;
		}

		private boolean siVede(final int a, final int b) {
			double ai = a % LATO;
			double aj = a / LATO;
			double di = b % LATO - ai;
			double dj = b / LATO - aj;
			int passi = Mth.ceil(Math.max(Math.abs(di), Math.abs(dj)) * 2.0);
			for (int n = 1; n < passi; n++) {
				double t = (double) n / passi;
				if (!this.largo((int) Math.round(aj + dj * t) * LATO + (int) Math.round(ai + di * t))) {
					return false;
				}
			}
			return true;
		}
	}
}
