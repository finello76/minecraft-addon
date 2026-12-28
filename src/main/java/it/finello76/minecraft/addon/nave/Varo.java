package it.finello76.minecraft.addon.nave;

import it.finello76.minecraft.addon.auto.Appeso;
import it.finello76.minecraft.addon.auto.Carrozzeria;
import it.finello76.minecraft.addon.auto.Montaggio;
import it.finello76.minecraft.addon.auto.PostoSedile;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.Clearable;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Il varo: trasforma una nave fatta di blocchi in una nave che naviga (e quando il capitano scende torna fatta di
 * blocchi, come le macchine).
 * <p>
 * La nave e' tutto quello che e' attaccato al timone, dalla "linea di galleggiamento" in su: il piano dei blocchi
 * galleggianti piu' bassi. Deve toccare l'acqua. I buchi lasciati nell'acqua dalla nave che parte si riempiono d'acqua.
 */
public final class Varo {
	/** Al massimo tanti blocchi: un galeone grande ne ha qualche migliaio. */
	public static final int MAX_PEZZI = 4000;
	/** Quanto lontano dal timone puo' arrivare la nave (in ogni direzione). */
	public static final int RAGGIO = 40;
	private static final int FLAGS_TOGLI = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS
		| Block.UPDATE_SKIP_BLOCK_ENTITY_SIDEEFFECTS;

	private Varo() {
	}

	/** Clic destro sul timone: la nave salpa e il giocatore si mette al timone. */
	public static void salpa(final ServerLevel level, final BlockPos timone, final Player player) {
		if (player.getVehicle() instanceof PostoSedile) {
			player.stopRiding();
		}
		if (player.isPassenger()) {
			return;
		}
		Nave nave = vara(level, timone, player);
		if (nave != null) {
			player.startRiding(nave, true, true);
			// le scimmiette amiche li' vicino salgono a bordo e vanno in cima agli alberi (quelle sedute aspettano a terra)
			for (Scimmia scimmia : level.getEntitiesOfClass(Scimmia.class, player.getBoundingBox().inflate(24.0),
				s -> s.isOwnedBy(player) && !s.isOrderedToSit() && !s.isPassenger() && s.isAlive())) {
				scimmia.getNavigation().stop();
				scimmia.startRiding(nave, true, true);
			}
			// e chi era sul ponte si siede dov'era
			nave.imbarca();
			level.playSound(null, timone, SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 0.8F, 1.2F);
		}
	}

	/**
	 * Una nave ormeggiata, ancora fatta di blocchi: i suoi blocchi, la stiva, il piano della chiglia, il pelo dell'acqua, il
	 * centro e da che parte guarda (gli stessi che avra' la {@link Nave} quando salpa).
	 */
	public record Ferma(BlockPos timone, Set<BlockPos> blocchi, Set<BlockPos> stiva, int galleggiamento, int superficie, double centroX, double centroZ, float yaw) {
	}

	/** Guarda la nave attaccata a questo timone senza toccarla (null se non e' una nave che puo' andare per mare). */
	public static @Nullable Ferma guarda(final ServerLevel level, final BlockPos timone) {
		BlockState stato = level.getBlockState(timone);
		Set<BlockPos> tutti = stato.getBlock() instanceof TimoneBlock ? collegati(level, timone, Integer.MIN_VALUE) : null;
		if (tutti == null) {
			return null;
		}
		int galleggiamento = Integer.MAX_VALUE;
		for (BlockPos pos : tutti) {
			if (ModNave.eScafo(level.getBlockState(pos))) {
				galleggiamento = Math.min(galleggiamento, pos.getY());
			}
		}
		Set<BlockPos> blocchi = galleggiamento == Integer.MAX_VALUE ? null : collegati(level, timone, galleggiamento);
		int superficie = blocchi == null ? Integer.MIN_VALUE : superficie(level, blocchi);
		if (superficie < galleggiamento) {
			return null;
		}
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
		return new Ferma(timone.immutable(), blocchi, stiva(level, blocchi, galleggiamento, superficie), galleggiamento, superficie,
			(minX + maxX + 1) / 2.0, (minZ + maxZ + 1) / 2.0, stato.getValue(PezzoNaveBlock.FACING).getOpposite().toYRot());
	}

	/** Toglie i blocchi della nave dal mondo e crea la nave che naviga (null, e lo spiega, se non si puo'). */
	public static @Nullable Nave vara(final ServerLevel level, final BlockPos timone, final @Nullable Player player) {
		return vara(level, timone, player, false);
	}

	/** Come sopra; con {@code ospiti} partono anche i giocatori che sono sul ponte (salgono sulla nave dei pirati). */
	public static @Nullable Nave vara(final ServerLevel level, final BlockPos timone, final @Nullable Player player, final boolean ospiti) {
		if (!(level.getBlockState(timone).getBlock() instanceof TimoneBlock)) {
			return errore(level, timone, player, "nave.manca_timone");
		}
		// 1) tutto quello che e' attaccato, per trovare lo scafo e il suo piano piu' basso
		Set<BlockPos> tutti = collegati(level, timone, Integer.MIN_VALUE);
		if (tutti == null) {
			return errore(level, timone, player, "nave.troppo_grande");
		}
		int galleggiamento = Integer.MAX_VALUE;
		for (BlockPos pos : tutti) {
			if (ModNave.eScafo(level.getBlockState(pos))) {
				galleggiamento = Math.min(galleggiamento, pos.getY());
			}
		}
		if (galleggiamento == Integer.MAX_VALUE) {
			return errore(level, timone, player, "nave.manca_scafo");
		}
		// 2) di nuovo, ma mai sotto la linea di galleggiamento (cosi' non si porta via i pali del molo)
		Set<BlockPos> blocchi = collegati(level, timone, galleggiamento);
		if (blocchi == null) {
			return errore(level, timone, player, "nave.troppo_grande");
		}
		int superficie = superficie(level, blocchi);
		// con un cubo volante la nave vola: puo' salpare anche dal cielo o da terra
		boolean volante = blocchi.stream().anyMatch(pos -> ModNave.eVolante(level.getBlockState(pos)));
		if (superficie == Integer.MIN_VALUE && !volante) {
			return errore(level, timone, player, "nave.non_in_acqua");
		}

		// 3) dal mondo al "sistema della nave" (che guarda verso sud), come per le macchine
		Direction avanti = level.getBlockState(timone).getValue(PezzoNaveBlock.FACING).getOpposite();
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

		// il timone va per primo: e' quello dietro a cui sta il capitano
		List<BlockPos> ordinati = new ArrayList<>(blocchi.size());
		ordinati.add(timone);
		for (BlockPos pos : blocchi) {
			if (!pos.equals(timone)) {
				ordinati.add(pos);
			}
		}
		// la stiva: lo spazio chiuso dentro lo scafo sotto il pelo dell'acqua viaggia con la nave come aria,
		// cosi' quando la nave ormeggia la stiva resta asciutta
		Set<BlockPos> stiva = superficie == Integer.MIN_VALUE ? Set.of() : stiva(level, blocchi, galleggiamento, superficie);
		ordinati.addAll(stiva);
		List<Carrozzeria.Pezzo> pezzi = new ArrayList<>(ordinati.size());
		List<CompoundTag> dati = new ArrayList<>(ordinati.size());
		for (BlockPos pos : ordinati) {
			Vec3 locale = new Vec3(pos.getX() + 0.5 - perX, 0.0, pos.getZ() + 0.5 - perZ).yRot((float) Math.toRadians(yaw));
			float x = Math.round(locale.x * 2.0) / 2.0F;
			float z = Math.round(locale.z * 2.0) / 2.0F;
			BlockState stato = stiva.contains(pos) ? Blocks.AIR.defaultBlockState() : level.getBlockState(pos).rotate(versoSud);
			if (stato.hasProperty(BlockStateProperties.WATERLOGGED)) {
				stato = stato.setValue(BlockStateProperties.WATERLOGGED, false); // l'acqua resta in mare
			}
			pezzi.add(new Carrozzeria.Pezzo(x, pos.getY() - galleggiamento, z, stato));
			BlockEntity be = stiva.contains(pos) ? null : level.getBlockEntity(pos);
			dati.add(be == null ? new CompoundTag() : be.saveWithFullMetadata(level.registryAccess()));
		}

		Nave nave = ModNave.NAVE.create(level, EntitySpawnReason.TRIGGERED);
		if (nave == null) {
			return null;
		}
		nave.setCarrozzeria(new Carrozzeria(List.copyOf(pezzi)));
		nave.setDati(dati);
		nave.snapTo(perX, galleggiamento, perZ, yaw, 0.0F);

		// chi era seduto su un sedile della nave si alza (i sedili spariscono con la nave)
		AABB area = new AABB(minX, galleggiamento, minZ, maxX + 1, galleggiamento + RAGGIO, maxZ + 1);
		for (PostoSedile posto : level.getEntitiesOfClass(PostoSedile.class, area)) {
			posto.ejectPassengers();
			posto.discard();
		}

		// le cornici e i quadri appesi alla nave viaggiano con lei (se no cadrebbero in acqua)
		nave.setAppesi(Appeso.raccogli(level, blocchi, perX, perZ, galleggiamento, yaw, versoSud));
		// chi sta sul ponte (persone, animali...) parte con la nave, invece di restare in mare
		sulPonte(level, nave, blocchi, player, ospiti);

		for (BlockPos pos : ordinati) {
			if (level.getBlockEntity(pos) instanceof Clearable svuotabile) {
				svuotabile.clearContent();
			}
		}
		togli(level, ordinati);
		riempiDAcqua(level, ordinati, superficie);
		level.addFreshEntity(nave);
		if (player == null) {
			nave.imbarca(); // senza capitano salgono subito (col capitano, dopo di lui: vedi salpa)
		}
		return nave;
	}

	/**
	 * Chi ha i piedi su un blocco della nave (non le scimmiette amiche del capitano, che vanno in cima agli alberi, e i
	 * giocatori solo se sono {@code ospiti}): si segna dove sta, nel sistema della nave.
	 */
	private static void sulPonte(final ServerLevel level, final Nave nave, final Set<BlockPos> blocchi, final @Nullable Player capitano,
		final boolean ospiti) {
		int minX = Integer.MAX_VALUE;
		int minY = Integer.MAX_VALUE;
		int minZ = Integer.MAX_VALUE;
		int maxX = Integer.MIN_VALUE;
		int maxY = Integer.MIN_VALUE;
		int maxZ = Integer.MIN_VALUE;
		for (BlockPos pos : blocchi) {
			minX = Math.min(minX, pos.getX());
			minY = Math.min(minY, pos.getY());
			minZ = Math.min(minZ, pos.getZ());
			maxX = Math.max(maxX, pos.getX());
			maxY = Math.max(maxY, pos.getY());
			maxZ = Math.max(maxZ, pos.getZ());
		}
		AABB zona = new AABB(minX, minY, minZ, maxX + 1, maxY + 2, maxZ + 1);
		for (LivingEntity chi : level.getEntitiesOfClass(LivingEntity.class, zona, e -> e.isAlive() && (!(e instanceof Player) || ospiti && !e.isSpectator())
			&& !e.isPassenger() && !e.isVehicle())) {
			if (chi instanceof Scimmia scimmia && capitano != null && scimmia.isOwnedBy(capitano) && !scimmia.isOrderedToSit()) {
				continue;
			}
			BlockPos sotto = BlockPos.containing(chi.getX(), chi.getY() - 0.2, chi.getZ());
			if (!blocchi.contains(sotto) && !blocchi.contains(chi.blockPosition())) {
				continue;
			}
			nave.sulPonte(chi);
		}
	}

	/**
	 * I posti vuoti (aria o acqua) chiusi dentro lo scafo, piano per piano, dalla linea di galleggiamento fino al pelo
	 * dell'acqua: quelli che, camminando di lato, non portano fuori dalla nave senza passare attraverso un suo blocco.
	 */
	static Set<BlockPos> stiva(final BlockGetter level, final Set<BlockPos> blocchi, final int galleggiamento, final int superficie) {
		Set<BlockPos> stiva = new LinkedHashSet<>();
		int minX = Integer.MAX_VALUE;
		int minZ = Integer.MAX_VALUE;
		int maxX = Integer.MIN_VALUE;
		int maxZ = Integer.MIN_VALUE;
		for (BlockPos pos : blocchi) {
			minX = Math.min(minX, pos.getX() - 1);
			maxX = Math.max(maxX, pos.getX() + 1);
			minZ = Math.min(minZ, pos.getZ() - 1);
			maxZ = Math.max(maxZ, pos.getZ() + 1);
		}
		for (int y = galleggiamento; y <= superficie; y++) {
			// dal bordo del rettangolo (sempre fuori dalla nave) si allaga tutto quello che si raggiunge
			Set<BlockPos> fuori = new HashSet<>();
			Deque<BlockPos> coda = new ArrayDeque<>();
			BlockPos angolo = new BlockPos(minX, y, minZ);
			fuori.add(angolo);
			coda.add(angolo);
			while (!coda.isEmpty()) {
				BlockPos pos = coda.poll();
				for (Direction d : Direction.Plane.HORIZONTAL) {
					BlockPos v = pos.relative(d);
					if (v.getX() >= minX && v.getX() <= maxX && v.getZ() >= minZ && v.getZ() <= maxZ && !blocchi.contains(v) && fuori.add(v)) {
						coda.add(v);
					}
				}
			}
			for (int x = minX; x <= maxX; x++) {
				for (int z = minZ; z <= maxZ; z++) {
					BlockPos pos = new BlockPos(x, y, z);
					BlockState stato = level.getBlockState(pos);
					if (!fuori.contains(pos) && !blocchi.contains(pos) && (stato.isAir() || stato.getBlock() instanceof net.minecraft.world.level.block.LiquidBlock)) {
						stiva.add(pos);
					}
				}
			}
		}
		return stiva;
	}

	/**
	 * L'altezza della superficie dell'acqua in cui sta la nave: l'acqua piu' alta che tocca lo scafo da sotto o di lato
	 * (MIN_VALUE se la nave non tocca l'acqua: e' all'asciutto).
	 */
	private static int superficie(final BlockGetter level, final Set<BlockPos> blocchi) {
		int superficie = Integer.MIN_VALUE;
		for (BlockPos pos : blocchi) {
			for (Direction d : Direction.values()) {
				if (d == Direction.UP) {
					continue;
				}
				BlockPos vicino = pos.relative(d);
				if (!blocchi.contains(vicino) && level.getFluidState(vicino).is(FluidTags.WATER)) {
					superficie = Math.max(superficie, vicino.getY());
				}
			}
		}
		return superficie;
	}

	/** Dove c'era la nave sotto il pelo dell'acqua torna il mare (acqua ferma, senza correnti). */
	private static void riempiDAcqua(final ServerLevel level, final List<BlockPos> tolti, final int superficie) {
		Set<BlockPos> buchi = new HashSet<>();
		for (BlockPos pos : tolti) {
			if (pos.getY() <= superficie) {
				buchi.add(pos);
			}
		}
		Deque<BlockPos> coda = new ArrayDeque<>();
		for (BlockPos pos : buchi) {
			for (Direction d : Direction.values()) {
				if (d != Direction.UP && !buchi.contains(pos.relative(d)) && level.getFluidState(pos.relative(d)).is(FluidTags.WATER)) {
					coda.add(pos);
					break;
				}
			}
		}
		BlockState acqua = Blocks.WATER.defaultBlockState();
		Set<BlockPos> riempiti = new HashSet<>();
		while (!coda.isEmpty()) {
			BlockPos pos = coda.poll();
			if (!riempiti.add(pos) || !level.getBlockState(pos).isAir()) {
				continue;
			}
			level.setBlock(pos, acqua, Block.UPDATE_ALL);
			for (Direction d : Direction.values()) {
				BlockPos vicino = pos.relative(d);
				if (d != Direction.UP && buchi.contains(vicino) && !riempiti.contains(vicino)) {
					coda.add(vicino);
				}
			}
		}
	}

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

	private static @Nullable Nave errore(final ServerLevel level, final BlockPos pos, final @Nullable Player player, final String chiave) {
		if (player != null) {
			player.sendOverlayMessage(Component.translatable(chiave));
		}
		level.playSound(null, pos, SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.BLOCKS, 0.8F, 0.6F);
		return null;
	}

	/** I blocchi attaccati al timone, da {@code fondo} in su (null se sono troppi o arrivano troppo lontano). */
	private static @Nullable Set<BlockPos> collegati(final BlockGetter level, final BlockPos inizio, final int fondo) {
		Set<BlockPos> visti = new LinkedHashSet<>();
		Deque<BlockPos> coda = new ArrayDeque<>();
		visti.add(inizio);
		coda.add(inizio);
		while (!coda.isEmpty()) {
			BlockPos pos = coda.poll();
			for (Direction direction : Direction.values()) {
				BlockPos vicino = pos.relative(direction);
				if (vicino.getY() < fondo || visti.contains(vicino) || !materiale(level, vicino)) {
					continue;
				}
				if (Math.abs(vicino.getX() - inizio.getX()) > RAGGIO || Math.abs(vicino.getZ() - inizio.getZ()) > RAGGIO
					|| Math.abs(vicino.getY() - inizio.getY()) > RAGGIO || visti.size() >= MAX_PEZZI) {
					return null;
				}
				visti.add(vicino);
				coda.add(vicino);
			}
		}
		return visti;
	}

	/**
	 * Puo' far parte di una nave? Come per le macchine, ma niente alghe o altre piante del mare; e i tronchi si' (alberi
	 * maestri, coffe...), tranne quelli degli alberi veri, piantati nella terra della riva.
	 */
	public static boolean materiale(final BlockGetter level, final BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		if (state.is(BlockTags.OVERWORLD_NATURAL_LOGS)) {
			return !alberoVero(level, pos);
		}
		if (!Montaggio.materiale(level, pos, state)) {
			return false;
		}
		return state.getFluidState().isEmpty() || ModNave.PEZZI.contains(state.getBlock()) || state.hasProperty(BlockStateProperties.WATERLOGGED);
	}

	/** Il tronco e' di un albero vero: scendendo lungo il tronco si arriva alla terra (o all'erba, o al muschio). */
	private static boolean alberoVero(final BlockGetter level, final BlockPos pos) {
		BlockPos.MutableBlockPos sotto = pos.mutable();
		for (int i = 0; i < 32 && level.getBlockState(sotto).is(BlockTags.OVERWORLD_NATURAL_LOGS); i++) {
			sotto.move(Direction.DOWN);
		}
		return level.getBlockState(sotto).is(BlockTags.DIRT);
	}
}
