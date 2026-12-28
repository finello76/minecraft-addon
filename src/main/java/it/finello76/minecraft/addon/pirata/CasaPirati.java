package it.finello76.minecraft.addon.pirata;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.finello76.minecraft.addon.casa.Cantiere;
import it.finello76.minecraft.addon.nave.ModNave;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import java.util.stream.LongStream;
import it.finello76.minecraft.addon.pirata.Bozza.Cubo;
import it.finello76.minecraft.addon.pirata.Bozza.Stile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * La casa che i pirati si costruiscono accanto al tesoro: l'elenco dei cubi da mettere, nell'ordine, e a che punto sono.
 * <p>
 * Che casa e' e quanto e' grande dipende dalle monete: una tenda, una tettoia, poi una taverna, una torre di vedetta o una
 * casa a forma di nave (vedi {@link Bozza}). Con i cubi che avanzano aggiungono lanterne, botti, la bandiera e il recinto. Si costruisce solo su terreno naturale e libero: quello
 * che ha fatto il giocatore non si tocca.
 */
public final class CasaPirati {
	/** Quanto lontano dal baule puo' stare la porta. */
	private static final int LONTANO = 32;
	/** Raggio della carta del terreno: la porta lontana piu' la casa piu' lunga. */
	private static final int CARTA = LONTANO + 22;
	private static final int DISLIVELLO = 2;

	public static final Codec<CasaPirati> CODEC = RecordCodecBuilder.create(i -> i.group(
		Codec.STRING.fieldOf("tipo").forGetter(c -> c.tipo),
		BlockState.CODEC.listOf().fieldOf("tavolozza").forGetter(c -> c.tavolozza),
		Codec.LONG_STREAM.fieldOf("posti").forGetter(c -> LongStream.of(c.posti)),
		Codec.INT_STREAM.fieldOf("cubi").forGetter(c -> IntStream.of(c.cubi)),
		Codec.INT_STREAM.fieldOf("fasi").forGetter(c -> IntStream.of(c.fasi)),
		Pianta.CODEC.fieldOf("pianta").forGetter(c -> c.pianta),
		Codec.INT.fieldOf("fatti").forGetter(c -> c.fatti)
	).apply(i, (tipo, tavolozza, posti, cubi, fasi, pianta, fatti) -> new CasaPirati(tipo, tavolozza, posti.toArray(), cubi.toArray(), fasi.toArray(), pianta, fatti)));

	/**
	 * La pianta della casa, per muoversi mentre la si costruisce (e dopo).
	 *
	 * @param scatola   dove sta la casa, tetto compreso
	 * @param pavimento l'altezza del pavimento del piano terra; i piani di sopra sono 4 blocchi piu' su ciascuno
	 * @param piani     quanti piani ci sono
	 * @param cima      dove comincia il tetto (sopra si lavora stando sui muri e sul tetto stesso)
	 * @param porta     la casella davanti alla porta
	 * @param scala     il primo piolo della scala, al piano terra (se c'e' un solo piano non c'e' la scala)
	 * @param davanti   da che parte si scende dalla scala
	 */
	public record Pianta(net.minecraft.world.level.levelgen.structure.BoundingBox scatola, int pavimento, int piani, int cima, BlockPos porta, BlockPos scala, Direction davanti) {
		public static final Codec<Pianta> CODEC = RecordCodecBuilder.create(i -> i.group(
			net.minecraft.world.level.levelgen.structure.BoundingBox.CODEC.fieldOf("scatola").forGetter(Pianta::scatola),
			Codec.INT.fieldOf("pavimento").forGetter(Pianta::pavimento),
			Codec.INT.fieldOf("piani").forGetter(Pianta::piani),
			Codec.INT.fieldOf("cima").forGetter(Pianta::cima),
			BlockPos.CODEC.fieldOf("porta").forGetter(Pianta::porta),
			BlockPos.CODEC.fieldOf("scala").forGetter(Pianta::scala),
			Direction.CODEC.fieldOf("davanti").forGetter(Pianta::davanti)
		).apply(i, Pianta::new));

		/** L'altezza a cui si hanno i piedi al piano {@code n} (0 = piano terra). */
		public int piedi(final int n) {
			return this.pavimento + 1 + 4 * n;
		}

		/** Dentro il perimetro della casa (o a un passo). */
		public boolean dentro(final BlockPos pos) {
			return pos.getX() >= this.scatola.minX() - 1 && pos.getX() <= this.scatola.maxX() + 1 && pos.getZ() >= this.scatola.minZ() - 1 && pos.getZ() <= this.scatola.maxZ() + 1;
		}

		/** La scala a pioli arriva gia' fino al piano {@code n}? */
		public boolean scalaFino(final BlockGetter level, final int n) {
			if (n < 1 || n >= this.piani) {
				return false;
			}
			for (int y = this.piedi(0); y < this.piedi(n); y++) {
				if (!level.getBlockState(this.scala.atY(y)).is(Blocks.LADDER)) {
					return false;
				}
			}
			return true;
		}
	}

	/** Com'e' il posto del prossimo cubo. */
	enum Stato {
		LIBERO, OCCUPATO, QUALCUNO
	}

	private final String tipo;
	private final List<BlockState> tavolozza;
	private final long[] posti;
	private final int[] cubi;
	/** I cubi della stessa fase si possono mettere in qualunque ordine (uno strato di muro, la scala, i mobili...). */
	private final int[] fasi;
	private final Pianta pianta;
	private int fatti;

	private CasaPirati(final String tipo, final List<BlockState> tavolozza, final long[] posti, final int[] cubi, final int[] fasi, final Pianta pianta, final int fatti) {
		this.tipo = tipo;
		this.tavolozza = tavolozza;
		this.posti = posti;
		this.cubi = cubi;
		this.fasi = fasi;
		this.pianta = pianta;
		this.fatti = fatti;
	}

	// ================================================================ costruire

	public int totale() {
		return this.posti.length;
	}

	public int mancano() {
		return this.posti.length - this.fatti;
	}

	public boolean finita() {
		return this.fatti >= this.posti.length;
	}

	/** Che casa e': il nome di un {@link Bozza.Tipo}. */
	public String tipo() {
		return this.tipo;
	}

	public Pianta pianta() {
		return this.pianta;
	}

	/** I cubi che si possono mettere adesso, nell'ordine che si vuole. */
	public List<BlockPos> daMettere() {
		List<BlockPos> adesso = new ArrayList<>();
		for (int i = this.fatti; i < this.posti.length && this.fasi[i] == this.fasi[this.fatti]; i++) {
			adesso.add(BlockPos.of(this.posti[i]));
		}
		return adesso;
	}

	/** Porta il cubo che va in {@code pos} per primo della sua fase (false: non e' da mettere adesso). */
	private boolean scegli(final BlockPos pos) {
		long cercato = pos.asLong();
		for (int i = this.fatti; i < this.posti.length && this.fasi[i] == this.fasi[this.fatti]; i++) {
			if (this.posti[i] == cercato) {
				int cubo = this.cubi[i];
				this.posti[i] = this.posti[this.fatti];
				this.cubi[i] = this.cubi[this.fatti];
				this.posti[this.fatti] = cercato;
				this.cubi[this.fatti] = cubo;
				return true;
			}
		}
		return false;
	}

	/** Il cubo che va in {@code pos} (null: li' adesso non c'e' niente da mettere). */
	public @Nullable BlockState cubo(final BlockPos pos) {
		return this.scegli(pos) ? this.tavolozza.get(this.cubi[this.fatti]) : null;
	}

	void salta() {
		this.fatti++;
	}

	Stato guarda(final ServerLevel level, final BlockPos pos) {
		BlockState cubo = this.cubo(pos);
		BlockPos altra = altraMeta(pos, cubo);
		if (!this.accetta(level, pos, cubo) || altra != null && !this.libero(level, altra) || !cubo.canSurvive(level, pos)) {
			return Stato.OCCUPATO;
		}
		if (!cubo.getCollisionShape(level, pos).isEmpty()) {
			for (LivingEntity chi : level.getEntitiesOfClass(LivingEntity.class, new AABB(pos).deflate(0.01), LivingEntity::isAlive)) {
				if (chi instanceof Pirata pirata) {
					pirata.scansati(level, this);
					return Stato.QUALCUNO;
				}
				if (chi instanceof Player) {
					if (!chi.isSpectator()) {
						return Stato.QUALCUNO; // il giocatore si spostera'
					}
				} else {
					Vec3 fuori = Vec3.atBottomCenterOf(this.pianta.porta());
					chi.teleportTo(fuori.x, fuori.y, fuori.z);
				}
			}
		}
		return Stato.LIBERO;
	}

	/** Grotte, navi e passaggi segreti si fanno anche nell'acqua e nel terreno; le case solo sulla terra. */
	private boolean accetta(final ServerLevel level, final BlockPos pos, final BlockState cubo) {
		boolean scava = this.tipo.equals(Grotta.TIPO) || this.tipo.equals(Passaggio.TIPO);
		if (!scava && !this.tipo.equals(Veliero.TIPO)) {
			return this.libero(level, pos);
		}
		BlockState ora = level.getBlockState(pos);
		if (cubo.isAir()) {
			return !ora.isAir() && (vuoto(ora) || scavabile(ora) || Costa.acqua(level, pos, ora));
		}
		if (cubo.is(Blocks.WATER)) {
			return !Costa.acqua(level, pos, ora) && (vuoto(ora) || scavabile(ora));
		}
		if (cubo.getBlock() instanceof it.finello76.minecraft.addon.amico.gadget.MattoneSegretoBlock) {
			return !ora.hasBlockEntity(); // prende il posto di un'asse del pavimento o della roccia
		}
		return vuoto(ora) || Costa.acqua(level, pos, ora) || scava && scavabile(ora);
	}

	/** Scavare e far entrare l'acqua non costa niente: si pagano solo i cubi messi. */
	static boolean gratis(final BlockState cubo) {
		return cubo.isAir() || cubo.is(Blocks.WATER);
	}

	/** Quanti cubi si pagano in tutto. */
	public int costo() {
		int n = 0;
		for (int cubo : this.cubi) {
			n += gratis(this.tavolozza.get(cubo)) ? 0 : 1;
		}
		return n;
	}

	/** Si puo' scavare: terreno vero, le fondamenta delle case dei pirati, i minerali comuni. */
	static boolean scavabile(final BlockState stato) {
		return naturale(stato) || stato.is(Blocks.COBBLESTONE) || stato.is(Blocks.CLAY) || stato.is(Blocks.COAL_ORE) || stato.is(Blocks.IRON_ORE) || stato.is(Blocks.COPPER_ORE);
	}

	private boolean libero(final ServerLevel level, final BlockPos pos) {
		BlockState ora = level.getBlockState(pos);
		return vuoto(ora) || pos.getY() <= this.pianta.pavimento() && naturale(ora);
	}

	/** Mette il cubo scelto con {@link #guarda}. */
	void metti(final ServerLevel level, final BlockPos pos, final BlockPos baule) {
		BlockState cubo = this.cubo(pos);
		BlockPos altra = altraMeta(pos, cubo);
		if (cubo.isAir() || cubo.is(Blocks.WATER)) {
			level.levelEvent(net.minecraft.world.level.block.LevelEvent.PARTICLES_DESTROY_BLOCK, pos, Block.getId(level.getBlockState(pos)));
			level.setBlock(pos, cubo, Block.UPDATE_ALL);
			this.fatti++;
			return;
		}
		if (cubo.is(Bozza.MAPPA)) {
			if (!level.getBlockState(pos).isAir()) {
				level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
			}
			MappaDelTesoro.appendi(level, pos, cubo.getValue(net.minecraft.world.level.block.TripWireHookBlock.FACING), baule);
		} else if (altra != null) {
			// porte e letti: le due meta' insieme, contano come un cubo solo
			BlockState seconda = cubo.getBlock() instanceof BedBlock ? cubo.setValue(BedBlock.PART, BedPart.HEAD) : cubo.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER);
			level.setBlock(pos, cubo, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
			level.setBlock(altra, seconda, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
		} else {
			level.setBlock(pos, Block.updateFromNeighbourShapes(cubo, level, pos), Block.UPDATE_ALL);
			if (this.tipo.equals(Grotta.TIPO) && level.getBlockEntity(pos) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity nascosto) {
				// i bauli del nascondiglio non sono vuoti
				nascosto.setLootTable(net.minecraft.world.level.storage.loot.BuiltInLootTables.SHIPWRECK_TREASURE, level.getRandom().nextLong());
			}
		}
		level.playSound(null, pos, cubo.getSoundType().getPlaceSound(), SoundSource.BLOCKS, 0.7F, 0.9F);
		level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, cubo), pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 5, 0.3, 0.3, 0.3, 0.0);
		this.fatti++;
	}

	private static @Nullable BlockPos altraMeta(final BlockPos pos, final BlockState cubo) {
		if (cubo.getBlock() instanceof BedBlock) {
			return pos.relative(cubo.getValue(BedBlock.FACING));
		}
		return cubo.getBlock() instanceof DoorBlock ? pos.above() : null;
	}

	/** Aria, erba, fiori: ci si puo' costruire. (Le torce e le altre cose del giocatore no.) */
	static boolean vuoto(final BlockState stato) {
		return stato.isAir() || stato.canBeReplaced() && stato.getFluidState().isEmpty() || stato.is(BlockTags.FLOWERS);
	}

	/** Terreno vero: terra, erba, sabbia, pietra. */
	static boolean naturale(final BlockState stato) {
		return stato.is(BlockTags.DIRT) || stato.is(BlockTags.SUBSTRATE_OVERWORLD) || stato.is(BlockTags.SAND) || stato.is(BlockTags.BASE_STONE_OVERWORLD)
			|| stato.is(Blocks.GRAVEL) || stato.is(Blocks.SANDSTONE);
	}

	// ================================================================ scegliere casa e posto

	/**
	 * La casa che si puo' fare con {@code cubi} cubi vicino al baule (null se non c'e' posto per niente). Tra i tipi di casa
	 * che spendono bene le monete se ne sceglie uno a caso; se non c'e' il posto si passa agli altri, e poi alle piu' piccole.
	 */
	public static @Nullable CasaPirati progetta(final ServerLevel level, final BlockPos baule, final int cubi, final RandomSource caso) {
		return progetta(level, baule, cubi, caso, null);
	}

	/** Come sopra, ma di un tipo preciso, se si puo' (per i test: il nome di un {@link Bozza.Tipo}). */
	public static @Nullable CasaPirati progetta(final ServerLevel level, final BlockPos baule, final int cubi, final RandomSource caso, final @Nullable String preferito) {
		Stile stile = Stile.values()[caso.nextInt(Stile.values().length)];
		List<Bozza> bozze = new ArrayList<>();
		for (Bozza b : Bozza.tutte(stile)) {
			if (b.costo() <= cubi) {
				bozze.add(b);
			}
		}
		if (bozze.isEmpty()) {
			return null;
		}
		bozze.sort(Comparator.comparingInt(Bozza::costo).reversed());
		int massimo = bozze.getFirst().costo();
		List<Bozza.Tipo> tipi = new ArrayList<>();
		for (Bozza b : bozze) {
			if (b.costo() >= massimo * 0.8 && !tipi.contains(b.tipo)) {
				tipi.add(b.tipo);
			}
		}
		Bozza.Tipo scelto = tipi.get(caso.nextInt(tipi.size()));
		for (Bozza.Tipo t : tipi) {
			scelto = t.name().equals(preferito) ? t : scelto;
		}
		Terreno terreno = new Terreno(level, baule);
		Map<Integer, java.util.Optional<Sito>> siti = new HashMap<>();
		Bozza.Tipo tipo = scelto;
		CasaPirati casa = prova(terreno, siti, bozze.stream().filter(b -> b.tipo == tipo && b.costo() >= massimo * 0.7).toList(), cubi);
		return casa != null ? casa : prova(terreno, siti, bozze, cubi);
	}

	private static @Nullable CasaPirati prova(final Terreno terreno, final Map<Integer, java.util.Optional<Sito>> siti, final List<Bozza> bozze, final int cubi) {
		for (Bozza bozza : bozze) {
			Sito sito = siti.computeIfAbsent(bozza.larga * 100 + bozza.lunga, k -> java.util.Optional.ofNullable(terreno.cerca(bozza.larga, bozza.lunga))).orElse(null);
			if (sito == null) {
				continue;
			}
			Map<BlockPos, Cubo> elenco = terreno.fondamenta(bozza, sito, bozza.stile);
			if (elenco.size() + bozza.costo() > cubi) {
				continue; // il terreno e' in pendenza e con le fondamenta costa troppo
			}
			for (Map.Entry<BlockPos, Cubo> e : bozza.cubi.entrySet()) {
				elenco.put(sito.nelMondo(e.getKey()), new Cubo(e.getValue().stato().rotate(sito.giro), e.getValue().fase()));
			}
			var scatola = net.minecraft.world.level.levelgen.structure.BoundingBox.encapsulatingPositions(elenco.keySet()).orElseThrow();
			terreno.extra(bozza, sito, bozza.stile, elenco, cubi - elenco.size());
			Pianta pianta = new Pianta(scatola, sito.pavimento, bozza.piani, sito.pavimento + bozza.cima, sito.nelMondo(new BlockPos(bozza.larga / 2, 1, -1)),
				sito.nelMondo(new BlockPos(bozza.scalaX, 1, bozza.scalaZ)), sito.giro.rotate(Direction.NORTH));
			return impacchetta(elenco, pianta, bozza.tipo.name());
		}
		return null;
	}

	static CasaPirati impacchetta(final Map<BlockPos, Cubo> elenco, final Pianta pianta, final String tipo) {
		return impacchetta(elenco.entrySet(), pianta, tipo);
	}

	/** Come sopra; la stessa casella puo' comparire in piu' fasi (prima si tappa, poi si scava, poi ci va la scala). */
	static CasaPirati impacchetta(final java.util.Collection<Map.Entry<BlockPos, Cubo>> elenco, final Pianta pianta, final String tipo) {
		List<Map.Entry<BlockPos, Cubo>> ordine = new ArrayList<>(elenco);
		ordine.sort(Comparator.comparingInt(e -> e.getValue().fase()));
		List<BlockState> tavolozza = new ArrayList<>();
		long[] posti = new long[ordine.size()];
		int[] cubi = new int[ordine.size()];
		int[] fasi = new int[ordine.size()];
		for (int n = 0; n < posti.length; n++) {
			Cubo cubo = ordine.get(n).getValue();
			int quale = tavolozza.indexOf(cubo.stato());
			if (quale < 0) {
				quale = tavolozza.size();
				tavolozza.add(cubo.stato());
			}
			posti[n] = ordine.get(n).getKey().asLong();
			cubi[n] = quale;
			fasi[n] = cubo.fase();
		}
		return new CasaPirati(tipo, List.copyOf(tavolozza), posti, cubi, fasi, pianta, 0);
	}

	/** Dove sta la casa: il suo angolo (0, 0, 0) nel mondo, da che parte e' girata e l'altezza del pavimento. */
	private record Sito(BlockPos origine, Rotation giro, int pavimento) {
		BlockPos nelMondo(final BlockPos l) {
			return this.origine.offset(Cantiere.ruota(l.getX(), l.getY(), l.getZ(), this.giro));
		}
	}

	/** La carta del terreno intorno al baule. */
	private static final class Terreno {
		private static final int LATO = 2 * CARTA + 1;
		private final BlockPos baule;
		/** La cosa piu' alta di ogni colonna (MAX_VALUE: troppo in alto, li' non si costruisce). */
		private final int[] cima = new int[LATO * LATO];
		/** In cima c'e' terreno naturale. */
		private final boolean[] terra = new boolean[LATO * LATO];
		private final List<int[]> posti = new ArrayList<>();

		Terreno(final ServerLevel level, final BlockPos baule) {
			this.baule = baule;
			BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
			for (int j = -CARTA; j <= CARTA; j++) {
				for (int i = -CARTA; i <= CARTA; i++) {
					int k = (j + CARTA) * LATO + i + CARTA;
					this.cima[k] = Integer.MAX_VALUE;
					if (!level.hasChunkAt(baule.getX() + i, baule.getZ() + j)) {
						continue;
					}
					// dall'alto: deve esserci cielo libero (niente alberi, tetti o ponti sopra la casa)
					for (int y = Math.min(level.getMaxY(), baule.getY() + 32); y >= baule.getY() - 16; y--) {
						BlockState stato = level.getBlockState(pos.set(baule.getX() + i, y, baule.getZ() + j));
						if (!vuoto(stato)) {
							if (y <= baule.getY() + 8) {
								this.cima[k] = y;
								this.terra[k] = naturale(stato);
							}
							break;
						}
					}
				}
			}
			for (int j = -LONTANO; j <= LONTANO; j++) {
				for (int i = -LONTANO; i <= LONTANO; i++) {
					if (i * i + j * j <= LONTANO * LONTANO) {
						this.posti.add(new int[] {i, j});
					}
				}
			}
			this.posti.sort(Comparator.comparingInt(p -> p[0] * p[0] + p[1] * p[1]));
		}

		private int k(final BlockPos pos) {
			int i = pos.getX() - this.baule.getX() + CARTA;
			int j = pos.getZ() - this.baule.getZ() + CARTA;
			return i < 0 || j < 0 || i >= LATO || j >= LATO ? -1 : j * LATO + i;
		}

		/** Il posto piu' vicino al baule per una casa larga e lunga cosi', meglio se con la porta verso il baule. */
		@Nullable Sito cerca(final int larga, final int lunga) {
			for (int passata = 0; passata < 2; passata++) {
				for (int[] p : this.posti) {
					for (Rotation giro : Rotation.values()) {
						BlockPos fuori = Cantiere.ruota(0, 0, -1, giro);
						if (passata == 0 && -p[0] * fuori.getX() - p[1] * fuori.getZ() <= 0) {
							continue;
						}
						BlockPos porta = this.baule.offset(p[0], 0, p[1]);
						Sito sito = this.prova(larga, lunga, porta.subtract(Cantiere.ruota(larga / 2, 0, -1, giro)), giro);
						if (sito != null) {
							return sito;
						}
					}
				}
			}
			return null;
		}

		private @Nullable Sito prova(final int larga, final int lunga, final BlockPos angolo, final Rotation giro) {
			int alto = Integer.MIN_VALUE;
			int basso = Integer.MAX_VALUE;
			for (int z = 0; z < lunga; z++) {
				for (int x = 0; x < larga; x++) {
					int k = this.k(angolo.offset(Cantiere.ruota(x, 0, z, giro)));
					if (k < 0 || !this.terra[k]) {
						return null;
					}
					alto = Math.max(alto, this.cima[k]);
					basso = Math.min(basso, this.cima[k]);
				}
				if (alto - basso > DISLIVELLO) {
					return null;
				}
			}
			// intorno: niente di alto (la sporgenza del tetto) e il baule un po' in disparte
			for (int z = -3; z <= lunga + 1; z++) {
				for (int x = -2; x <= larga + 1; x++) {
					BlockPos pos = angolo.offset(Cantiere.ruota(x, 0, z, giro));
					if (pos.getX() == this.baule.getX() && pos.getZ() == this.baule.getZ()) {
						return null;
					}
					if (x >= -1 && x <= larga && z >= -1 && z <= lunga) {
						int k = this.k(pos);
						if (k < 0 || this.cima[k] > alto + 1) {
							return null;
						}
					}
				}
			}
			// davanti alla porta si cammina
			for (int z = -2; z <= -1; z++) {
				int k = this.k(angolo.offset(Cantiere.ruota(larga / 2, 0, z, giro)));
				if (!this.terra[k] || this.cima[k] > alto || this.cima[k] < alto - 1) {
					return null;
				}
			}
			return new Sito(angolo.atY(alto), giro, alto);
		}

		/** Dove il terreno e' piu' basso del pavimento si riempie di pietre. */
		Map<BlockPos, Cubo> fondamenta(final Bozza bozza, final Sito sito, final Stile stile) {
			Map<BlockPos, Cubo> elenco = new LinkedHashMap<>();
			for (int y = sito.pavimento - DISLIVELLO; y <= sito.pavimento; y++) {
				for (int z = 0; z < bozza.lunga; z++) {
					for (int x = 0; x < bozza.larga; x++) {
						BlockPos pos = sito.nelMondo(new BlockPos(x, 0, z)).atY(y);
						if (y > this.cima[this.k(pos)] && !bozza.cubi.containsKey(new BlockPos(x, y - sito.pavimento, z))) {
							elenco.put(pos, new Cubo(stile.pietra, y - sito.pavimento - 100));
						}
					}
				}
			}
			return elenco;
		}

		/** Con i cubi che avanzano: il falo', le lanterne sui pali, le botti, la bandiera, il recinto. */
		void extra(final Bozza bozza, final Sito sito, final Stile stile, final Map<BlockPos, Cubo> elenco, final int cubi) {
			int c = bozza.larga / 2;
			int restano = cubi;
			BlockState palo = stile.staccionata;
			BlockState lanterna = Blocks.LANTERN.defaultBlockState();
			BlockState botte = Blocks.BARREL.defaultBlockState().setValue(net.minecraft.world.level.block.BarrelBlock.FACING, Direction.UP);
			restano -= this.pila(sito, elenco, restano, c + 2, -4, Blocks.CAMPFIRE.defaultBlockState());
			restano -= this.pila(sito, elenco, restano, bozza.larga - 1, -1, botte);
			restano -= this.pila(sito, elenco, restano, c - 2, -2, palo, lanterna);
			restano -= this.pila(sito, elenco, restano, 0, -1, botte, botte);
			restano -= this.pila(sito, elenco, restano, c + 2, -2, palo, lanterna);
			BlockState asta = Bozza.asta();
			restano -= this.pila(sito, elenco, restano, -2, -3, asta, asta, asta, asta,
				ModNave.BANDIERA_PIRATA.defaultBlockState().setValue(it.finello76.minecraft.addon.nave.PezzoNaveBlock.FACING, Direction.WEST));

			// il recinto solo se basta per farlo tutto
			Map<BlockPos, Cubo> recinto = new LinkedHashMap<>();
			for (int z = -6; z <= bozza.lunga + 2; z++) {
				for (int x = -4; x <= bozza.larga + 3; x++) {
					boolean bordo = z == -6 || z == bozza.lunga + 2 || x == -4 || x == bozza.larga + 3;
					if (bordo && (z != -6 || Math.abs(x - c) > 1)) {
						this.pila(sito, recinto, 1000, x, z, palo);
					}
				}
			}
			if (recinto.size() <= restano) {
				elenco.putAll(recinto);
			}
		}

		/** Una pila di cubi appoggiata per terra nel punto (x, z) della casa; quanti ne ha messi (0 se non c'e' posto o non bastano). */
		private int pila(final Sito sito, final Map<BlockPos, Cubo> elenco, final int restano, final int x, final int z, final BlockState... cubi) {
			BlockPos giu = sito.nelMondo(new BlockPos(x, 0, z));
			int k = this.k(giu);
			if (cubi.length > restano || k < 0 || !this.terra[k] || Math.abs(this.cima[k] - sito.pavimento) > DISLIVELLO
				|| Math.abs(giu.getX() - this.baule.getX()) + Math.abs(giu.getZ() - this.baule.getZ()) < 2) {
				return 0;
			}
			for (int n = 0; n < cubi.length; n++) {
				elenco.put(giu.atY(this.cima[k] + 1 + n), new Cubo(cubi[n].rotate(sito.giro), 2000 + n));
			}
			return cubi.length;
		}
	}

	/** Per i test: quanti cubi costa la casetta piu' piccola. */
	public static int costoCasetta() {
		return Bozza.tutte(Bozza.Stile.ABETE).stream().filter(b -> b.tipo == Bozza.Tipo.TAVERNA).mapToInt(Bozza::costo).min().orElseThrow();
	}

	/** Per i test: e' terreno naturale o vuoto? */
	public static boolean toccabile(final BlockGetter level, final BlockPos pos) {
		BlockState stato = level.getBlockState(pos);
		return vuoto(stato) || naturale(stato);
	}
}
