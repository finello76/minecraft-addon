package it.finello76.minecraft.addon.pirata;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.finello76.minecraft.addon.nave.Rotta;
import it.finello76.minecraft.addon.nave.Varo;
import it.finello76.minecraft.addon.pirata.Bozza.Cubo;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.PointedDripstoneBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SkullBlock;
import net.minecraft.world.level.block.TripWireHookBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.jspecify.annotations.Nullable;

/**
 * Una grotta costruita dai pirati con le monete di bronzo. Quella sul mare ha il canale dove entra la nave, il molo di lato e
 * in fondo; quella a secco (se il mare e' lontano o le monete sono poche) e' una caverna di roccia. In fondo, dietro due
 * pietre segrete che i giocatori attraversano, c'e' il nascondiglio coi bauli.
 * <p>
 * Nel sistema della grotta la bocca e' il lato z = 0 e guarda a nord; y = 0 e' il pelo dell'acqua (o il pavimento). La x va da
 * 0 (muro) a canale + 3 (muro): il canale, poi due caselle di molo.
 *
 * @param mare    ci entra il mare, e quindi le navi
 * @param origine l'angolo (0, 0, 0)
 * @param giro    da che parte guarda la bocca
 * @param canale  quanto e' largo il canale
 * @param lunga   dalla bocca alla parete di fondo
 * @param alta    quanto e' alta in mezzo
 */
public record Grotta(boolean mare, BlockPos origine, Rotation giro, int canale, int lunga, int alta) {
	static final String TIPO = "GROTTA";
	/** Con meno monete non si fa nemmeno la caverna piu' piccola. */
	static final int MONETE_MINIME = 10;
	private static final int LONTANO = 48;

	public static final Codec<Grotta> CODEC = RecordCodecBuilder.create(i -> i.group(
		Codec.BOOL.fieldOf("mare").forGetter(Grotta::mare),
		BlockPos.CODEC.fieldOf("origine").forGetter(Grotta::origine),
		Rotation.CODEC.fieldOf("giro").forGetter(Grotta::giro),
		Codec.INT.fieldOf("canale").forGetter(Grotta::canale),
		Codec.INT.fieldOf("lunga").forGetter(Grotta::lunga),
		Codec.INT.fieldOf("alta").forGetter(Grotta::alta)
	).apply(i, Grotta::new));

	/** Un lavoro pronto e la grotta che ne verra' fuori. */
	record Progetto(CasaPirati lavoro, Grotta grotta) {
	}

	public BlockPos nelMondo(final BlockPos l) {
		return this.origine.offset(Costa.gira(l, this.giro));
	}

	private int larga() {
		return this.canale + 4;
	}

	/** La casella del molo di fondo dove arriva il passaggio segreto. */
	public BlockPos botola() {
		return this.nelMondo(new BlockPos(2, 0, this.lunga - 1));
	}

	/** La casella (dei piedi) davanti alla pietra segreta del nascondiglio. */
	public BlockPos davantiAlNascondiglio() {
		return this.nelMondo(new BlockPos((this.larga() - 1) / 2, 1, this.lunga - 1));
	}

	// ================================================================ la nave

	/** L'angolo di prua di una nave larga cosi', in mezzo al canale con la prua verso la bocca. */
	BlockPos ormeggio(final int larga) {
		return new BlockPos(1 + (this.canale - larga) / 2, 0, 1);
	}

	/** Una nave cosi' ci sta, con un po' d'acqua intorno? */
	boolean ciSta(final int larga, final int lunga, final int alta) {
		return this.mare && larga <= this.canale - 2 && lunga <= this.lunga - 4 && alta < this.alta;
	}

	/** Il canale e' vuoto. */
	boolean libera(final ServerLevel level) {
		if (!this.mare) {
			return false;
		}
		for (int z = 0; z < this.lunga - 2; z++) {
			for (int x = 1; x <= this.canale; x++) {
				BlockPos pos = this.nelMondo(new BlockPos(x, 0, z));
				if (!level.isLoaded(pos) || !Costa.acqua(level, pos, level.getBlockState(pos)) || !level.getBlockState(pos.above()).isAir()) {
					return false;
				}
			}
		}
		return true;
	}

	/** Questa casella e' davanti alla bocca, dove passano le navi che entrano ed escono? */
	boolean davantiAllaBocca(final BlockPos pos) {
		BlockPos l = Costa.gira(pos.subtract(this.origine), Costa.alContrario(this.giro));
		return this.mare && l.getX() >= -3 && l.getX() <= this.canale + 6 && l.getZ() < this.lunga && l.getZ() >= -this.lunga * 2;
	}

	/** Il timone e' gia' nel canale di questa grotta? */
	boolean contiene(final BlockPos timone) {
		BlockPos l = Costa.gira(timone.subtract(this.origine), Costa.alContrario(this.giro));
		return l.getX() >= 1 && l.getX() <= this.canale && l.getZ() >= 0 && l.getZ() < this.lunga;
	}

	/** Questa nave (che adesso e' ormeggiata altrove) come starebbe nella grotta (null: non ci sta). */
	Varo.@Nullable Ferma ormeggia(final Varo.Ferma nave) {
		if (!this.mare || nave.superficie() != this.origine.getY()) {
			return null;
		}
		Rotation dritta = Costa.alContrario(Costa.giro(Direction.fromYRot(nave.yaw())));
		Map<BlockPos, BlockPos> locali = new LinkedHashMap<>();
		int minX = Integer.MAX_VALUE;
		int minZ = Integer.MAX_VALUE;
		int maxX = Integer.MIN_VALUE;
		int maxZ = Integer.MIN_VALUE;
		int maxY = Integer.MIN_VALUE;
		for (BlockPos pos : nave.blocchi()) {
			BlockPos l = Costa.gira(pos.subtract(nave.timone()), dritta);
			locali.put(pos, l);
			minX = Math.min(minX, l.getX());
			maxX = Math.max(maxX, l.getX());
			minZ = Math.min(minZ, l.getZ());
			maxZ = Math.max(maxZ, l.getZ());
			maxY = Math.max(maxY, pos.getY());
		}
		int largaNave = maxX - minX + 1;
		int lungaNave = maxZ - minZ + 1;
		if (!this.ciSta(largaNave, lungaNave, maxY - nave.superficie())) {
			return null;
		}
		BlockPos angolo = this.ormeggio(largaNave);
		Set<BlockPos> blocchi = new HashSet<>();
		BlockPos sposta = new BlockPos(angolo.getX() - minX, nave.timone().getY() - this.origine.getY(), angolo.getZ() - minZ);
		for (BlockPos l : locali.values()) {
			blocchi.add(this.nelMondo(l.offset(sposta)));
		}
		Set<BlockPos> stiva = new HashSet<>();
		for (BlockPos pos : nave.stiva()) {
			stiva.add(this.nelMondo(Costa.gira(pos.subtract(nave.timone()), dritta).offset(sposta)));
		}
		BlockPos a = this.nelMondo(angolo);
		BlockPos b = this.nelMondo(angolo.offset(largaNave - 1, 0, lungaNave - 1));
		return new Varo.Ferma(this.nelMondo(sposta), blocchi, stiva, nave.galleggiamento(), nave.superficie(),
			(a.getX() + b.getX() + 1) / 2.0, (a.getZ() + b.getZ() + 1) / 2.0, this.giro.rotate(Direction.NORTH).toYRot());
	}

	// ================================================================ costruirla

	/**
	 * {canale, lunga, alta, nascondiglio}: sul mare (una per ogni taglia di nave) e a secco, dalle piu' grandi. L'ultimo numero di
	 * quelle sul mare: con meno cubi, dove non c'e' una collina, e' inutile provarci.
	 */
	private static final int[][] SUL_MARE = {{11, 23, 18, 1, 1700}, {9, 19, 16, 1, 1200}, {7, 15, 12, 1, 800}, {5, 11, 8, 1, 420}};
	private static final int[][] A_SECCO = {{7, 9, 7, 1}, {5, 7, 5, 1}, {3, 5, 4, 1}, {3, 4, 3, 0}};
	/** Quanto scendono i fianchi del monte a ogni passo, dal piu' dolce: si sceglie il piu' dolce che le monete permettono. */
	private static final double[] PENDENZE = {1.2, 1.7, 2.4, 3.6};
	/** Meglio una grotta un po' piu' piccola sotto un monte vero che una grande sotto uno spuntone: prima si prova fin qui. */
	private static final double[] RIPIDO = {1.7, 3.6};

	/** Dove si cerca il posto: dentro una collina che c'e' gia', sulla spiaggia, su uno scoglio in mare. */
	private enum Modo {
		COLLINA, SPIAGGIA, SCOGLIO
	}

	/**
	 * La grotta piu' grande che si puo' fare con {@code cubi} cubi, sul mare se si puo' (null: non c'e' posto, o le monete non
	 * bastano). Se vicino al mare c'e' una collina la scavano li' dentro e usano la terra che c'e' (scavare non costa niente);
	 * se no le costruiscono intorno un monte con la terra e l'erba.
	 */
	static @Nullable Progetto progetta(final ServerLevel level, final BlockPos baule, final int cubi, final RandomSource caso) {
		Costa costa = new Costa(level, baule);
		List<BlockPos> posti = costa.vicini(LONTANO);
		if (costa.mare != Costa.NIENTE_MARE) {
			for (double ripido : RIPIDO) {
				for (Modo modo : Modo.values()) {
					Progetto progetto = sulMare(level, costa, posti, cubi, modo, ripido, caso);
					if (progetto != null) {
						return progetto;
					}
				}
			}
		}
		for (Modo modo : new Modo[] {Modo.COLLINA, Modo.SPIAGGIA}) {
			for (int[] m : A_SECCO) {
				int contate = 0;
				for (BlockPos pos : posti) {
					if (contate >= 4 || !costa.terra(pos)) {
						continue;
					}
					for (Rotation giro : Rotation.values()) {
						Grotta g = new Grotta(false, pos.atY(costa.cima(pos)).subtract(Costa.gira(new BlockPos(m[0] / 2 + 1, 0, -1), giro)), giro, m[0], m[1], m[2])
							.aSecco(costa, m[3] == 1, modo == Modo.COLLINA);
						if (g == null) {
							continue;
						}
						contate++;
						Map<BlockPos, Cubo> elenco = g.elenco(level, costa, m[3] == 1, caso);
						if (costo(elenco) <= cubi) {
							Progetto progetto = g.colMonte(level, costa, elenco, m[3] == 1, cubi, 9.0, caso);
							if (progetto != null) {
								return progetto;
							}
						}
					}
				}
			}
		}
		return null;
	}

	private static @Nullable Progetto sulMare(final ServerLevel level, final Costa costa, final List<BlockPos> posti, final int cubi, final Modo modo, final double ripido, final RandomSource caso) {
		int prove = 0;
		for (int[] m : SUL_MARE) {
			if (modo != Modo.COLLINA && cubi < m[4]) {
				continue;
			}
			int fatte = 0;
			int contate = 0;
			for (BlockPos pos : posti) {
				if (fatte >= 3 || prove >= 6 || contate >= 10) {
					break;
				}
				if (modo == Modo.SCOGLIO ? !costa.acqua(pos) || !costa.vicinoAllaRiva(pos, 6) : !costa.terra(pos)) {
					continue;
				}
				for (Rotation giro : Rotation.values()) {
					// pos: il molo di fondo
					BlockPos origine = pos.atY(costa.mare).subtract(Costa.gira(new BlockPos(2, 0, m[1] - 1), giro));
					Grotta g = new Grotta(true, origine, giro, m[0], m[1], m[2]);
					if (fatte >= 3 || !g.sullaRiva(costa, modo)) {
						continue;
					}
					contate++;
					Map<BlockPos, Cubo> elenco = g.elenco(level, costa, m[3] == 1, caso);
					if (costo(elenco) > cubi) {
						continue;
					}
					Progetto progetto = g.colMonte(level, costa, elenco, m[3] == 1, cubi, ripido, caso);
					if (progetto == null) {
						continue;
					}
					fatte++;
					prove++;
					if (g.siEsce(level, caso)) {
						return progetto;
					}
				}
			}
		}
		return null;
	}

	/** I cubi da pagare: scavare (e far entrare l'acqua) e' gratis. */
	private static int costo(final Map<BlockPos, Cubo> elenco) {
		int n = 0;
		for (Cubo cubo : elenco.values()) {
			n += CasaPirati.gratis(cubo.stato()) ? 0 : 1;
		}
		return n;
	}

	/**
	 * Il canale sull'acqua (o, dentro una collina, almeno la bocca), davanti il mare aperto, e niente che non sia terreno o mare.
	 * Una COLLINA deve coprire almeno mezza grotta; la SPIAGGIA deve stare sotto il fondo; lo SCOGLIO puo' stare in acqua.
	 */
	private boolean sullaRiva(final Costa costa, final Modo modo) {
		int in = this.canale / 2 + 1;
		// prima un'occhiata veloce, perche' i posti da guardare sono tanti
		if (!costa.acqua(this.nelMondo(new BlockPos(in, 0, -1))) || !costa.acqua(this.nelMondo(new BlockPos(in, 0, -this.lunga)))
			|| modo != Modo.SCOGLIO && !costa.terra(this.nelMondo(new BlockPos(in, 0, this.lunga - 1)))
			|| modo == Modo.COLLINA && costa.cima(this.nelMondo(new BlockPos(in, 0, this.lunga * 2 / 3))) < this.origine.getY() + this.alta) {
			return false;
		}
		int bagnate = 0;
		int canale = 0;
		int fondo = 0;
		int fondoTerra = 0;
		int dietro = 0;
		int dietroTerra = 0;
		int sala = 0;
		int coperte = 0;
		for (int z = 0; z <= this.lunga + 5; z++) {
			for (int x = -1; x <= this.larga(); x++) {
				BlockPos pos = this.nelMondo(new BlockPos(x, 0, z));
				boolean terra = costa.terra(pos);
				boolean acqua = costa.acqua(pos);
				if (!terra && !acqua || terra && (costa.cima(pos) < costa.mare - 2 || costa.albero(pos) && costa.cima(pos) < costa.mare + this.alta + 1)) {
					return false;
				}
				if (z < this.lunga && x >= 1 && x <= this.canale + 2) {
					sala++;
					coperte += terra && costa.cima(pos) > costa.mare + this.alta ? 1 : 0;
				}
				if (z < this.lunga - 2 && x >= 1 && x <= this.canale) {
					canale++;
					bagnate += acqua ? 1 : 0;
				} else if (z >= this.lunga - 2 && z < this.lunga && x >= 1 && x <= this.canale + 2) {
					fondo++;
					fondoTerra += terra ? 1 : 0;
				} else if (z >= this.lunga) {
					dietro++;
					dietroTerra += terra ? 1 : 0;
				}
			}
		}
		if (modo == Modo.COLLINA ? coperte < sala * 0.5 : bagnate < canale * 0.6) {
			return false;
		}
		if (modo == Modo.SPIAGGIA && (fondoTerra < fondo * 0.6 || dietroTerra < dietro * 0.5)) {
			return false;
		}
		for (int z = -1; z >= -this.lunga; z--) {
			for (int x = 0; x <= this.canale + 1; x++) {
				if (!costa.acqua(this.nelMondo(new BlockPos(x, 0, z)))) {
					return false;
				}
			}
		}
		return true;
	}

	/** Una nave della taglia giusta, appena fuori dalla bocca, riesce ad andare al largo? */
	private boolean siEsce(final ServerLevel level, final RandomSource caso) {
		Set<BlockPos> blocchi = new HashSet<>();
		int lungaNave = this.lunga - 5;
		int larga = this.canale - 2;
		for (int z = 0; z < lungaNave; z++) {
			for (int x = 0; x < larga; x++) {
				blocchi.add(this.nelMondo(new BlockPos(2 + x, 0, z - lungaNave - 1)));
			}
		}
		BlockPos a = this.nelMondo(new BlockPos(2, 0, -lungaNave - 1));
		BlockPos b = this.nelMondo(new BlockPos(1 + larga, 0, -2));
		return Rotta.progetta(level, new Varo.Ferma(a, blocchi, Set.of(), this.origine.getY(), this.origine.getY(), (a.getX() + b.getX() + 1) / 2.0,
			(a.getZ() + b.getZ() + 1) / 2.0, this.giro.rotate(Direction.NORTH).toYRot()), caso) != null;
	}

	/**
	 * Lontano dal mare: su terra quasi piatta, oppure con la bocca ai piedi di una collina che la copre. Torna la grotta col
	 * pavimento all'altezza giusta (null: qui no).
	 */
	private @Nullable Grotta aSecco(final Costa costa, final boolean nascondiglio, final boolean collina) {
		int alto = Integer.MIN_VALUE;
		int basso = Integer.MAX_VALUE;
		int coperte = 0;
		int sala = 0;
		int fine = this.lunga + (nascondiglio ? 5 : 1);
		for (int z = -2; z <= fine; z++) {
			for (int x = -1; x <= this.larga(); x++) {
				BlockPos pos = this.nelMondo(new BlockPos(x, 0, z));
				if (!costa.terra(pos)) {
					return null;
				}
				int cima = costa.cima(pos);
				if (z < 0 || !collina) {
					alto = Math.max(alto, cima);
					basso = Math.min(basso, cima);
					if (alto - basso > 2) {
						return null;
					}
				} else if (cima < alto - 1) {
					return null;
				}
				if (z >= 0 && costa.albero(pos) && cima <= alto + this.alta) {
					return null;
				}
				if (z >= 0 && z < this.lunga && x >= 1 && x <= this.canale + 2) {
					sala++;
					coperte += cima > alto + this.alta ? 1 : 0;
				}
			}
		}
		return collina && coperte < sala * 0.5 ? null : new Grotta(false, this.origine.atY(alto), this.giro, this.canale, this.lunga, this.alta);
	}

	/**
	 * Lo spazio vuoto: la sala con la volta tonda, che verso il fondo si abbassa, con le nicchie e le gobbe di una grotta vera, e
	 * dietro la parete il nascondiglio.
	 */
	private Set<BlockPos> dentro(final boolean nascondiglio) {
		Set<BlockPos> dentro = new LinkedHashSet<>();
		double mezza = (this.larga() - 1) / 2.0;
		double raggio = (this.larga() - 2) / 2.0 + 0.3;
		for (int z = 0; z < this.lunga; z++) {
			int alFondo = this.lunga - 1 - z;
			double alta = this.alta * (this.alta < 5 || alFondo > 1 ? 1.0 : 0.8);
			for (int x = 1; x <= this.canale + 2; x++) {
				for (int y = 1; y <= this.alta; y++) {
					if (Math.pow(Math.abs(x - mezza) / raggio, 4.0) + Math.pow((y - 0.5) / alta, 4.0) <= 1.0) {
						dentro.add(new BlockPos(x, y, z));
					}
				}
			}
		}
		// le nicchie: bolle scavate nei fianchi e nella volta (sempre le stesse per la stessa grotta)
		java.util.Random seme = new java.util.Random(this.origine.asLong() * 31 + this.canale);
		for (int n = 0; n < this.lunga * this.alta / 14; n++) {
			double r = 1.4 + seme.nextDouble() * 1.4;
			int z = 3 + seme.nextInt(Math.max(1, this.lunga - 6));
			boolean volta = seme.nextInt(3) == 0;
			double x = volta ? 2 + seme.nextInt(this.canale + 1) : seme.nextBoolean() ? 0.6 : this.larga() - 1.6;
			double y = volta ? this.alta - 0.5 : r + 1.0 + seme.nextInt(Math.max(1, this.alta - 4));
			for (BlockPos pos : BlockPos.betweenClosed((int) Math.floor(x - r), (int) Math.floor(y - r), (int) Math.floor(z - r), (int) Math.ceil(x + r), (int) Math.ceil(y + r), (int) Math.ceil(z + r))) {
				if (pos.getY() >= 2 && pos.getZ() >= 2 && pos.getZ() < this.lunga - 1 && pos.distToLowCornerSqr(x, y, z) <= r * r) {
					dentro.add(pos.immutable());
				}
			}
		}
		if (nascondiglio) {
			int c = (this.larga() - 1) / 2;
			for (int z = this.lunga + 1; z <= this.lunga + 3; z++) {
				for (int x = c - 1; x <= c + 1; x++) {
					for (int y = 1; y <= 3; y++) {
						dentro.add(new BlockPos(x, y, z));
					}
				}
			}
		}
		return dentro;
	}

	private static BlockState roccia(final RandomSource caso) {
		int n = caso.nextInt(100);
		return (n < 45 ? Blocks.STONE : n < 65 ? Blocks.COBBLESTONE : n < 80 ? Blocks.ANDESITE : n < 90 ? Blocks.MOSSY_COBBLESTONE : Blocks.TUFF).defaultBlockState();
	}

	/** Tutti i cubi della grotta, tenendo conto del terreno che c'e' gia' (dove c'e' roccia vera non serve metterla). */
	private Map<BlockPos, Cubo> elenco(final ServerLevel level, final Costa costa, final boolean nascondiglio, final RandomSource caso) {
		Map<BlockPos, Cubo> elenco = new LinkedHashMap<>();
		Set<BlockPos> dentro = this.dentro(nascondiglio);
		int c = (this.larga() - 1) / 2;
		// 1) si scava quello che ingombra, dall'alto in basso; nel canale entra l'acqua
		for (BlockPos l : dentro) {
			if (this.pieno(level, costa, l)) {
				elenco.put(l, new Cubo(Blocks.AIR.defaultBlockState(), -200 - l.getY()));
			}
		}
		BlockState molo = Blocks.SPRUCE_PLANKS.defaultBlockState();
		int fine = this.lunga + (nascondiglio ? 4 : 0);
		for (int z = 0; z <= fine; z++) {
			for (int x = 0; x <= this.larga() - 1; x++) {
				boolean canale = this.mare && x >= 1 && x <= this.canale && z < this.lunga - 2;
				boolean pavimento = !canale && dentro.contains(new BlockPos(x, 1, z));
				boolean parete = !canale && !pavimento && this.vicino(dentro, new BlockPos(x, 1, z));
				for (int y = -1; y <= 0; y++) {
					BlockPos l = new BlockPos(x, y, z);
					boolean terra = this.pieno(level, costa, l);
					if (terra && canale) {
						elenco.put(l, new Cubo(Blocks.WATER.defaultBlockState(), -20 + y));
					} else if (pavimento && y == 0 && (this.mare || !terra)) {
						elenco.put(l, new Cubo(this.mare && z < this.lunga ? molo : roccia(caso), -10));
					} else if (!terra && parete) {
						elenco.put(l, new Cubo(roccia(caso), y));
					}
				}
			}
		}
		// 2) la volta e le pareti, uno strato alla volta; dietro la parete di fondo le pietre segrete
		for (BlockPos l : dentro) {
			for (Direction d : Direction.values()) {
				BlockPos v = l.relative(d);
				if (v.getZ() < 0 || v.getY() < 1 || dentro.contains(v) || elenco.containsKey(v)) {
					continue;
				}
				boolean segreta = nascondiglio && v.getX() == c && v.getZ() == this.lunga && v.getY() <= 2;
				// (la parete tra la sala e il nascondiglio e' sempre roccia; la sabbia e la ghiaia cadrebbero)
				if (segreta || !this.pieno(level, costa, v) || this.lunga == v.getZ() && nascondiglio || level.getBlockState(this.nelMondo(v)).getBlock() instanceof net.minecraft.world.level.block.FallingBlock) {
					elenco.put(v, new Cubo(segreta ? ModPirati.PIETRA_SEGRETA.defaultBlockState() : roccia(caso), v.getY() * 10));
				}
			}
		}
		// 3) i mobili
		int muro = this.canale + 2;
		for (int z = 1; z < this.lunga - 1; z += 5) {
			this.arredo(elenco, dentro, muro, 1, z, Blocks.SPRUCE_FENCE.defaultBlockState());
			this.arredo(elenco, dentro, muro, 2, z, Blocks.LANTERN.defaultBlockState());
		}
		this.arredo(elenco, dentro, muro, 1, this.lunga - 1, Blocks.BARREL.defaultBlockState());
		this.arredo(elenco, dentro, muro - 1, 1, this.lunga - 1, Blocks.BARREL.defaultBlockState());
		if (c + 1 < muro - 1 || !this.mare) {
			this.arredo(elenco, dentro, c + 1, 2, this.lunga - 1, Bozza.MAPPA.defaultBlockState().setValue(TripWireHookBlock.FACING, Direction.NORTH));
		}
		// stalattiti sopra il molo (non sopra il canale: ci passano gli alberi delle navi)
		for (int z = 2; z < this.lunga - 2; z++) {
			if (caso.nextInt(3) == 0) {
				int x = this.canale + 1 + caso.nextInt(2);
				int y = this.alta + 3;
				while (y > 3 && !dentro.contains(new BlockPos(x, y, z))) {
					y--;
				}
				if (y > 3) {
					elenco.putIfAbsent(new BlockPos(x, y, z), new Cubo(Blocks.POINTED_DRIPSTONE.defaultBlockState().setValue(PointedDripstoneBlock.TIP_DIRECTION, Direction.DOWN), 1900));
				}
			}
		}
		if (nascondiglio) {
			int f = this.lunga + 3;
			BlockState baule = Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.NORTH);
			this.arredo(elenco, dentro, c - 1, 1, f, baule);
			this.arredo(elenco, dentro, c + 1, 1, f, baule);
			this.arredo(elenco, dentro, c, 1, f, Blocks.BARREL.defaultBlockState());
			this.arredo(elenco, dentro, c, 2, f, Blocks.SKELETON_SKULL.defaultBlockState().setValue(SkullBlock.ROTATION, 0));
			this.arredo(elenco, dentro, c, 3, f - 1, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
		}
		return elenco;
	}

	private void arredo(final Map<BlockPos, Cubo> elenco, final Set<BlockPos> dentro, final int x, final int y, final int z, final BlockState stato) {
		BlockPos l = new BlockPos(x, y, z);
		Cubo prima = elenco.get(l);
		if (!dentro.contains(l) || prima != null && !prima.stato().isAir()) {
			return;
		}
		// dove si e' scavato il mobile va dopo: la casella e' una sola, quindi si scava mettendo direttamente il mobile
		elenco.put(l, new Cubo(stato, 1000 + y * 10));
	}

	private boolean vicino(final Set<BlockPos> dentro, final BlockPos l) {
		for (Direction d : Direction.Plane.HORIZONTAL) {
			if (dentro.contains(l.relative(d))) {
				return true;
			}
		}
		return false;
	}

	/** Li' c'e' gia' il terreno (e non una caverna naturale). */
	private boolean pieno(final ServerLevel level, final Costa costa, final BlockPos l) {
		BlockPos pos = this.nelMondo(l);
		return costa.terra(pos) && pos.getY() <= costa.cima(pos) && !level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
	}

	// ================================================================ il monte

	/** Copre la grotta con un monte, il piu' dolce che le monete permettono, e lo semina (null: non bastano per nessun monte). */
	private @Nullable Progetto colMonte(final ServerLevel level, final Costa costa, final Map<BlockPos, Cubo> grotta, final boolean nascondiglio, final int cubi, final double ripido, final RandomSource caso) {
		int restano = cubi - costo(grotta);
		Set<BlockPos> dentro = this.dentro(nascondiglio);
		long seme = caso.nextLong();
		for (double pendenza : PENDENZE) {
			if (pendenza > ripido) {
				break;
			}
			Map<BlockPos, Cubo> monte = this.monte(costa, dentro, grotta, pendenza, seme);
			if (monte.size() > restano) {
				continue;
			}
			Map<BlockPos, Cubo> elenco = new LinkedHashMap<>(grotta);
			elenco.putAll(monte);
			this.semina(elenco, monte, restano - monte.size(), new java.util.Random(seme));
			return this.pronta(costa, elenco);
		}
		return null;
	}

	/** Un rilievo morbido, sempre uguale nello stesso punto: da 0 a 1. */
	private static double rilievo(final long seme, final double x, final double z) {
		int x0 = (int) Math.floor(x);
		int z0 = (int) Math.floor(z);
		double fx = x - x0;
		double fz = z - z0;
		fx = fx * fx * (3 - 2 * fx);
		fz = fz * fz * (3 - 2 * fz);
		double a = punto(seme, x0, z0) * (1 - fx) + punto(seme, x0 + 1, z0) * fx;
		double b = punto(seme, x0, z0 + 1) * (1 - fx) + punto(seme, x0 + 1, z0 + 1) * fx;
		return a * (1 - fz) + b * fz;
	}

	private static double punto(final long seme, final int x, final int z) {
		return new java.util.Random(seme + x * 341873128712L + z * 132897987541L).nextDouble();
	}

	/**
	 * La pelle del monte: sopra la grotta la segue, intorno scende fino a terra (o al mare) con questa pendenza. Dove il terreno
	 * e' gia' piu' alto resta quello che c'e'. In cima erba, sotto terra, e dove scende ripido si vede la roccia. Dalla parte del
	 * mare e' una scogliera irregolare con la bocca della grotta.
	 */
	private Map<BlockPos, Cubo> monte(final Costa costa, final Set<BlockPos> dentro, final Map<BlockPos, Cubo> grotta, final double pendenza, final long seme) {
		Map<Long, Integer> volta = new java.util.HashMap<>();
		int massimo = 0;
		for (BlockPos l : dentro) {
			volta.merge(BlockPos.asLong(l.getX(), 0, l.getZ()), l.getY() + 2, Math::max);
			massimo = Math.max(massimo, l.getY() + 2);
		}
		int largo = (int) Math.ceil((massimo + 1) / pendenza);
		int x0 = -largo - 2;
		int nx = this.larga() + 2 * largo + 4;
		int nz = this.lunga + 7 + largo;
		int[][] alto = new int[nx][nz];
		int[][] suolo = new int[nx][nz];
		List<int[]> colonne = new ArrayList<>();
		volta.forEach((k, y) -> colonne.add(new int[] {BlockPos.getX(k), BlockPos.getZ(k), y}));
		for (int i = 0; i < nx; i++) {
			for (int z = 0; z < nz; z++) {
				int x = x0 + i;
				BlockPos pos = this.nelMondo(new BlockPos(x, 0, z));
				boolean terra = costa.terra(pos);
				Integer sopra = volta.get(BlockPos.asLong(x, 0, z));
				suolo[i][z] = terra ? costa.cima(pos) - this.origine.getY() : -2;
				// la scogliera: fuori dalla bocca il fronte rientra a onde, di qualche passo
				boolean davanti = sopra == null && z < rilievo(seme + 1, x / 3.0, 0.0) * 4.0 - 0.5 && !(x >= 0 && x < this.larga());
				if (!terra && !costa.acqua(pos) || costa.albero(pos) || davanti) {
					alto[i][z] = Integer.MIN_VALUE; // un albero, una casa, il baule: il monte gli gira intorno
					continue;
				}
				double h = -100.0;
				for (int[] c : colonne) {
					double d = Math.sqrt((c[0] - x) * (c[0] - x) + (c[1] - z) * (c[1] - z));
					h = Math.max(h, c[2] - d * pendenza);
				}
				h += rilievo(seme, x / 4.0, z / 4.0) * 3.0 - 0.5;
				alto[i][z] = Math.max((int) Math.floor(h), sopra == null ? Integer.MIN_VALUE : sopra);
			}
		}
		java.util.Random caso = new java.util.Random(seme);
		RandomSource sassi = RandomSource.create(seme);
		Map<BlockPos, Cubo> monte = new LinkedHashMap<>();
		for (int i = 0; i < nx; i++) {
			for (int z = 0; z < nz; z++) {
				int h = alto[i][z];
				if (h <= Math.max(0, suolo[i][z])) {
					continue; // qui basta il terreno che c'e'
				}
				int basso = h;
				for (Direction d : Direction.Plane.HORIZONTAL) {
					int vi = i + d.getStepX();
					int vz = z + d.getStepZ();
					int vicino = vi < 0 || vz < 0 || vi >= nx || vz >= nz ? Integer.MIN_VALUE : Math.max(alto[vi][vz], suolo[vi][vz]);
					basso = Math.min(basso, vicino == Integer.MIN_VALUE ? -1 : vicino + 1);
				}
				basso = Math.max(Math.max(basso, suolo[i][z] + 1), -1);
				for (int y = Math.min(basso, h); y <= h; y++) {
					BlockPos l = new BlockPos(x0 + i, y, z);
					if (dentro.contains(l) || grotta.containsKey(l) || this.canale(l)) {
						continue;
					}
					BlockState stato = y == h ? costa.pelle : y == h - 1 && h - basso < 4 ? costa.sotto : roccia(sassi);
					monte.put(l, new Cubo(stato, y * 10 + 5));
				}
				// una torcia nascosta nei vuoti sotto il monte: al buio nascerebbero i mostri
				int sotto = Math.max(suolo[i][z], 0) + 1;
				BlockPos t = new BlockPos(x0 + i, sotto, z);
				if (i % 5 == 2 && z % 5 == 2 && basso > sotto + 1 && suolo[i][z] >= 0 && !dentro.contains(t) && !grotta.containsKey(t) && caso.nextInt(4) > 0) {
					monte.putIfAbsent(t, new Cubo(Blocks.TORCH.defaultBlockState(), -5));
				}
			}
		}
		return monte;
	}

	private boolean canale(final BlockPos l) {
		return this.mare && l.getX() >= 1 && l.getX() <= this.canale && l.getZ() < this.lunga - 2 && l.getY() <= 0;
	}

	/** Con le monete che avanzano: qualche albero, erba alta e fiori sul monte. */
	private void semina(final Map<BlockPos, Cubo> elenco, final Map<BlockPos, Cubo> monte, final int cubi, final java.util.Random caso) {
		List<BlockPos> prati = new ArrayList<>();
		monte.forEach((l, cubo) -> {
			if (cubo.stato().is(Blocks.GRASS_BLOCK) && l.getZ() >= 2 && !elenco.containsKey(l.above())) {
				prati.add(l.above());
			}
		});
		java.util.Collections.shuffle(prati, caso);
		int restano = cubi;
		List<BlockPos> alberi = new ArrayList<>();
		for (BlockPos l : prati) {
			if (alberi.size() >= 1 + prati.size() / 70 || restano < 40) {
				break;
			}
			if (alberi.stream().allMatch(a -> a.distSqr(l) > 36.0)) {
				restano -= albero(elenco, l, 4 + caso.nextInt(2));
				alberi.add(l);
			}
		}
		for (BlockPos l : prati) {
			if (restano > 0 && !elenco.containsKey(l) && caso.nextInt(100) < 38) {
				int n = caso.nextInt(12);
				elenco.put(l, new Cubo((n == 0 ? Blocks.POPPY : n == 1 ? Blocks.DANDELION : n == 2 ? Blocks.FERN : Blocks.SHORT_GRASS).defaultBlockState(), 1950));
				restano--;
			}
		}
	}

	/** Una quercia piccola; torna quanti cubi. */
	private static int albero(final Map<BlockPos, Cubo> elenco, final BlockPos l, final int alto) {
		int prima = elenco.size();
		for (int y = 0; y < alto; y++) {
			elenco.putIfAbsent(l.above(y), new Cubo(Blocks.OAK_LOG.defaultBlockState(), 1940 + y));
		}
		BlockState foglie = Blocks.OAK_LEAVES.defaultBlockState().setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true);
		for (int y = alto - 2; y <= alto; y++) {
			int r = y < alto - 1 ? 2 : 1;
			for (int x = -r; x <= r; x++) {
				for (int z = -r; z <= r; z++) {
					if (Math.abs(x) + Math.abs(z) < 2 * r || r == 1 && y < alto) {
						elenco.putIfAbsent(l.offset(x, y, z), new Cubo(foglie, 1946 + y));
					}
				}
			}
		}
		return elenco.size() - prima;
	}

	private Progetto pronta(final Costa costa, final Map<BlockPos, Cubo> elenco) {
		Map<BlockPos, Cubo> mondo = new LinkedHashMap<>();
		for (Map.Entry<BlockPos, Cubo> e : elenco.entrySet()) {
			mondo.put(this.nelMondo(e.getKey()), new Cubo(e.getValue().stato().rotate(this.giro), e.getValue().fase()));
		}
		BoundingBox scatola = BoundingBox.encapsulatingPositions(mondo.keySet()).orElseThrow();
		BlockPos riva = costa.aTerra(this.nelMondo(new BlockPos(this.canale / 2, 0, this.mare ? this.lunga + 6 : -2)), scatola.minX(), scatola.minZ(), scatola.maxX(), scatola.maxZ());
		// (il terreno intorno puo' essere piu' alto del mare: non e' "il tetto")
		int pavimento = this.origine.getY() + (this.mare ? 3 : 0);
		CasaPirati.Pianta pianta = new CasaPirati.Pianta(scatola, pavimento, 0, this.origine.getY() - 5, riva, riva, Direction.NORTH);
		return new Progetto(CasaPirati.impacchetta(mondo, pianta, TIPO), this);
	}
}
