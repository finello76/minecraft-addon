package it.finello76.minecraft.addon.auto;

import it.finello76.minecraft.addon.auto.PezzoAutoBlock.Parte;
import it.finello76.minecraft.addon.auto.PezzoAutoBlock.Tipo;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.Clearable;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Trasforma una macchina fatta di blocchi in una macchina che viaggia (e viceversa, vedi {@link Automobile#parcheggia}).
 * <p>
 * La macchina e' tutto quello che e' attaccato al pezzo cliccato, dall'altezza delle ruote in su: il terreno sotto le
 * ruote non viene mai preso. Terra, pietra, sabbia, foglie e tronchi degli alberi non fanno mai parte della macchina,
 * cosi' non si porta via il prato o l'albero vicino.
 */
public final class Montaggio {
	/** Al massimo tanti blocchi: oltre, probabilmente la macchina tocca un muro o una casa. */
	public static final int MAX_PEZZI = 400;
	/** Quanto lontano (in orizzontale) dal pezzo cliccato puo' arrivare la macchina. */
	public static final int RAGGIO = 16;
	private static final int FLAGS_TOGLI = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS
		| Block.UPDATE_SKIP_BLOCK_ENTITY_SIDEEFFECTS;

	private Montaggio() {
	}

	/** Clic destro su un pezzo della macchina: la macchina si mette in moto e il giocatore si siede al volante. */
	public static void sali(final ServerLevel level, final BlockPos cliccato, final Player player) {
		if (player.getVehicle() instanceof PostoSedile) {
			player.stopRiding(); // era seduto su un sedile: ora si mette al volante
		}
		if (player.isPassenger()) {
			return;
		}
		Automobile auto = monta(level, cliccato, player);
		if (auto != null) {
			player.startRiding(auto, true, true);
			// chi era seduto sui sedili della macchina parte con lei, ognuno sul suo sedile
			for (var seduto : auto.sedutiAllaPartenza.entrySet()) {
				if (seduto.getKey() != player) {
					auto.faiSalire(seduto.getKey(), seduto.getValue());
				}
			}
			auto.sedutiAllaPartenza.clear();
			level.playSound(null, cliccato, SoundEvents.IRON_DOOR_CLOSE, SoundSource.BLOCKS, 0.7F, 1.3F);
		}
	}

	/**
	 * Toglie i blocchi della macchina dal mondo e crea la macchina che viaggia. Restituisce null (e lo spiega al
	 * giocatore, se c'e') quando non e' una macchina completa.
	 */
	public static @Nullable Automobile monta(final ServerLevel level, final BlockPos cliccato, final @Nullable Player player) {
		AutoParcheggiate libretto = AutoParcheggiate.di(level);
		Integer altezzaRuote;
		Set<BlockPos> blocchi = dalLibretto(level, libretto, cliccato);
		if (blocchi != null) {
			// una macchina che si era parcheggiata: prende solo i suoi blocchi, non quelli che la toccano per caso
			altezzaRuote = Integer.MAX_VALUE;
			for (BlockPos pos : blocchi) {
				if (PezzoAutoBlock.is(level.getBlockState(pos), Tipo.RUOTA)) {
					altezzaRuote = Math.min(altezzaRuote, pos.getY());
				}
			}
			final int sotto = altezzaRuote;
			blocchi.removeIf(pos -> pos.getY() < sotto);
		} else {
			// 1) l'altezza delle ruote: quella della ruota "piu' vicina" al pezzo cliccato
			altezzaRuote = cercaRuota(level, cliccato);
			if (altezzaRuote == null) {
				return errore(level, cliccato, player, "auto.manca_ruota");
			}

			// 2) tutti i blocchi attaccati, ma mai sotto le ruote
			blocchi = collegati(level, cliccato, altezzaRuote);
			if (blocchi == null) {
				return errore(level, cliccato, player, "auto.troppo_grande");
			}
		}
		BlockPos volante = null;
		if (PezzoAutoBlock.is(level.getBlockState(cliccato), Tipo.VOLANTE)) {
			volante = cliccato;
		} else {
			for (BlockPos pos : blocchi) {
				if (PezzoAutoBlock.is(level.getBlockState(pos), Tipo.VOLANTE)) {
					volante = pos;
					break;
				}
			}
		}
		if (volante == null) {
			return errore(level, cliccato, player, "auto.manca_volante");
		}

		// 3) dal mondo al "sistema della macchina" (che guarda verso sud)
		Direction avanti = level.getBlockState(volante).getValue(PezzoAutoBlock.FACING).getOpposite();
		Rotation versoSud = Rotation.values()[(4 - avanti.get2DDataValue()) % 4];
		float yaw = avanti.toYRot();
		int minX = Integer.MAX_VALUE;
		int minZ = Integer.MAX_VALUE;
		int maxX = Integer.MIN_VALUE;
		int maxZ = Integer.MIN_VALUE;
		for (BlockPos pos : blocchi) {
			minX = Math.min(minX, pos.getX());
			maxX = Math.max(maxX, pos.getX());
			minZ = Math.min(minZ, pos.getZ());
			maxZ = Math.max(maxZ, pos.getZ());
		}
		double perX = (minX + maxX + 1) / 2.0;
		double perZ = (minZ + maxZ + 1) / 2.0;

		// il volante scelto va per primo: e' quello davanti a cui si siede chi guida
		List<BlockPos> ordinati = new ArrayList<>(blocchi.size());
		ordinati.add(volante);
		for (BlockPos pos : blocchi) {
			if (!pos.equals(volante)) {
				ordinati.add(pos);
			}
		}
		List<Carrozzeria.Pezzo> pezzi = new ArrayList<>(ordinati.size());
		List<CompoundTag> dati = new ArrayList<>(ordinati.size());
		Map<BlockPos, Carrozzeria.Pezzo> sedili = new HashMap<>();
		for (BlockPos pos : ordinati) {
			Vec3 locale = new Vec3(pos.getX() + 0.5 - perX, 0.0, pos.getZ() + 0.5 - perZ).yRot((float) Math.toRadians(yaw));
			float x = Math.round(locale.x * 2.0) / 2.0F;
			float z = Math.round(locale.z * 2.0) / 2.0F;
			BlockState stato = sistema(level.getBlockState(pos).rotate(versoSud), x);
			Carrozzeria.Pezzo pezzo = new Carrozzeria.Pezzo(x, pos.getY() - altezzaRuote, z, stato);
			pezzi.add(pezzo);
			if (stato.getBlock() instanceof SedileBlock) {
				sedili.put(pos, pezzo);
			}
			// il contenuto dei portabagagli viaggia con la macchina
			BlockEntity be = level.getBlockEntity(pos);
			dati.add(be == null ? new CompoundTag() : be.saveWithFullMetadata(level.registryAccess()));
		}

		Automobile auto = ModAuto.AUTOMOBILE.create(level, net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
		if (auto == null) {
			return null;
		}
		auto.setCarrozzeria(new Carrozzeria(List.copyOf(pezzi)));
		auto.setDati(dati);
		auto.snapTo(perX, altezzaRuote, perZ, yaw, 0.0F);

		// chi e' seduto sui sedili si alza un attimo: risalira' sulla macchina allo stesso posto
		AABB area = new AABB(minX, altezzaRuote, minZ, maxX + 1, altezzaRuote + RAGGIO, maxZ + 1);
		for (PostoSedile posto : level.getEntitiesOfClass(PostoSedile.class, area)) {
			Carrozzeria.Pezzo sedile = sedili.get(posto.blockPosition());
			Entity seduto = posto.getFirstPassenger();
			if (sedile != null && seduto != null) {
				List<Automobile.Posto> posti = auto.posti();
				for (int i = 0; i < posti.size(); i++) {
					if (posti.get(i).x() == sedile.x() && posti.get(i).z() == sedile.z() && Math.abs(posti.get(i).piedi() - sedile.y() - SedileBlock.ALTEZZA) < 0.01) {
						seduto.stopRiding();
						auto.sedutiAllaPartenza.put(seduto, i);
						break;
					}
				}
			}
			posto.discard();
		}

		// le cornici e i quadri appesi alla macchina viaggiano con lei
		auto.setAppesi(Appeso.raccogli(level, blocchi, perX, perZ, altezzaRuote, yaw, versoSud));

		for (BlockPos pos : ordinati) {
			if (level.getBlockEntity(pos) instanceof Clearable svuotabile) {
				svuotabile.clearContent();
			}
		}
		togli(level, ordinati);
		libretto.dimentica(ordinati);
		level.addFreshEntity(auto);
		return auto;
	}

	/**
	 * I blocchi della macchina parcheggiata a cui appartiene il pezzo cliccato, presi dal libretto (solo quelli che ci
	 * sono ancora). Null se il pezzo non e' di una macchina parcheggiata, o se nel libretto non c'e' piu' una macchina
	 * completa (ruota e volante): allora la macchina si cerca come al solito, guardando i blocchi attaccati.
	 */
	private static @Nullable Set<BlockPos> dalLibretto(final ServerLevel level, final AutoParcheggiate libretto, final BlockPos cliccato) {
		List<BlockPos> registrati = libretto.macchina(cliccato);
		if (registrati == null) {
			return null;
		}
		Set<BlockPos> blocchi = new LinkedHashSet<>();
		boolean ruota = false;
		boolean volante = false;
		for (BlockPos pos : registrati) {
			BlockState stato = level.getBlockState(pos);
			if (materiale(level, pos, stato)) {
				blocchi.add(pos);
				ruota |= PezzoAutoBlock.is(stato, Tipo.RUOTA);
				volante |= PezzoAutoBlock.is(stato, Tipo.VOLANTE);
			}
		}
		if (!ruota || !volante) {
			libretto.dimentica(registrati);
			return null;
		}
		return blocchi;
	}

	/**
	 * Mette a posto i pezzi della macchina: le ruote guardano sempre di lato (verso l'esterno), cosi' girano nel verso
	 * giusto; gli sportelli si chiudono quando si parte.
	 */
	private static BlockState sistema(BlockState stato, final float x) {
		if (stato.getBlock() instanceof PezzoAutoBlock pezzo) {
			stato = stato.setValue(PezzoAutoBlock.PARTE, Parte.TUTTO);
			Direction facing = stato.getValue(PezzoAutoBlock.FACING);
			if (pezzo.tipo() == Tipo.RUOTA && facing.getAxis() == Direction.Axis.Z) {
				stato = stato.setValue(PezzoAutoBlock.FACING, x >= 0 ? Direction.EAST : Direction.WEST);
			}
		}
		if (stato.getBlock() instanceof SportelloBlock) {
			stato = stato.setValue(SportelloBlock.APERTO, false);
		}
		return stato;
	}

	/** Toglie i blocchi senza farli cadere come oggetti e senza far staccare torce o pulsanti attaccati. */
	private static void togli(final ServerLevel level, final List<BlockPos> blocchi) {
		BlockState aria = Blocks.AIR.defaultBlockState();
		for (BlockPos pos : blocchi) {
			level.setBlock(pos, aria, FLAGS_TOGLI);
		}
		for (BlockPos pos : blocchi) {
			aria.updateNeighbourShapes(level, pos, Block.UPDATE_CLIENTS);
			level.updateNeighborsAt(pos, Blocks.AIR);
		}
	}

	private static @Nullable Automobile errore(final ServerLevel level, final BlockPos pos, final @Nullable Player player, final String chiave) {
		if (player != null) {
			player.sendOverlayMessage(Component.translatable(chiave));
		}
		level.playSound(null, pos, SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.BLOCKS, 0.8F, 0.6F);
		return null;
	}

	// ---------------------------------------------------------------- ricerca dei blocchi

	/** Altezza della prima ruota che si incontra partendo dal pezzo cliccato (o null se non ce ne sono). */
	private static @Nullable Integer cercaRuota(final BlockGetter level, final BlockPos inizio) {
		Set<BlockPos> visti = new LinkedHashSet<>();
		Deque<BlockPos> coda = new ArrayDeque<>();
		visti.add(inizio);
		coda.add(inizio);
		while (!coda.isEmpty() && visti.size() < 3000) {
			BlockPos pos = coda.poll();
			if (PezzoAutoBlock.is(level.getBlockState(pos), Tipo.RUOTA)) {
				return pos.getY();
			}
			for (Direction direction : Direction.values()) {
				BlockPos vicino = pos.relative(direction);
				if (!visti.contains(vicino) && vicino(inizio, vicino) && Math.abs(vicino.getY() - inizio.getY()) <= 8
					&& materiale(level, vicino, level.getBlockState(vicino))) {
					visti.add(vicino);
					coda.add(vicino);
				}
			}
		}
		return null;
	}

	/** I blocchi attaccati al pezzo cliccato, dall'altezza delle ruote in su (null se sono troppi). */
	private static @Nullable Set<BlockPos> collegati(final BlockGetter level, final BlockPos inizio, final int altezzaRuote) {
		Set<BlockPos> visti = new LinkedHashSet<>();
		Deque<BlockPos> coda = new ArrayDeque<>();
		visti.add(inizio);
		coda.add(inizio);
		while (!coda.isEmpty()) {
			BlockPos pos = coda.poll();
			for (Direction direction : Direction.values()) {
				BlockPos vicino = pos.relative(direction);
				if (vicino.getY() < altezzaRuote || visti.contains(vicino) || !materiale(level, vicino, level.getBlockState(vicino))) {
					continue;
				}
				if (!vicino(inizio, vicino) || visti.size() >= MAX_PEZZI) {
					return null;
				}
				visti.add(vicino);
				coda.add(vicino);
			}
		}
		return visti;
	}

	private static boolean vicino(final BlockPos inizio, final BlockPos pos) {
		return Math.abs(pos.getX() - inizio.getX()) <= RAGGIO && Math.abs(pos.getZ() - inizio.getZ()) <= RAGGIO
			&& Math.abs(pos.getY() - inizio.getY()) <= RAGGIO;
	}

	/** Puo' far parte di una macchina? (niente aria, acqua, erba, terreno, alberi, blocchi con dentro qualcosa...) */
	public static boolean materiale(final BlockGetter level, final BlockPos pos, final BlockState state) {
		if (state.isAir() || state.getBlock() instanceof LiquidBlock || state.canBeReplaced()) {
			return false;
		}
		// i blocchi con dentro qualcosa (portabagagli, barili...) solo se sono disegnati con un modello normale:
		// i bauli e i cartelli si disegnano in un altro modo e non si vedrebbero mentre la macchina viaggia
		if (state.hasBlockEntity() && state.getRenderShape() != RenderShape.MODEL) {
			return false;
		}
		if (state.getDestroySpeed(level, pos) < 0.0F || state.is(Blocks.MOVING_PISTON) || state.is(Blocks.PISTON_HEAD)) {
			return false;
		}
		return !(state.is(BlockTags.DIRT)
			|| state.is(BlockTags.SUBSTRATE_OVERWORLD)
			|| state.is(BlockTags.SAND)
			|| state.is(BlockTags.BASE_STONE_OVERWORLD)
			|| state.is(BlockTags.BASE_STONE_NETHER)
			|| state.is(BlockTags.LEAVES)
			|| state.is(BlockTags.OVERWORLD_NATURAL_LOGS)
			|| state.is(BlockTags.ICE)
			|| state.is(BlockTags.SNOW)
			|| state.is(Blocks.GRAVEL)
			|| state.is(Blocks.CLAY)
			|| state.is(Blocks.BEDROCK));
	}
}
