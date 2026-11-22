package it.finello76.minecraft.addon.amico.gadget;

import it.finello76.minecraft.addon.amico.Frase;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueInput;
import org.jspecify.annotations.Nullable;

/**
 * Il Timbro Copiaincolla: copia una zona e la incolla da un'altra parte (comodo per le strade).
 * La copia si ricorda com'era "davanti" a chi l'ha copiata: incollando, si allunga davanti a chi incolla
 * (e i blocchi girano insieme a lui), partendo dal blocco cliccato, centrata.
 */
public final class Timbro {
	/** Al massimo 48 blocchi per lato. */
	public static final int MAX_LATO = 48;
	private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS | Block.UPDATE_SKIP_BLOCK_ENTITY_SIDEEFFECTS;
	private static final DustParticleOptions SCINTILLA = new DustParticleOptions(0x55C8FF, 1.0F);
	private static final DustParticleOptions ANGOLO = new DustParticleOptions(0xFFD040, 1.2F);

	/** Un blocco della copia: avanti (f), a destra (r) e in alto (u) rispetto all'angolo di partenza. */
	private record Pezzo(int f, int r, int u, BlockState stato, @Nullable CompoundTag dati) {
	}

	/** Cosa c'e' "in memoria" nel timbro: lunghezza (avanti), larghezza (a destra), altezza. */
	private record Appunti(Direction davanti, int lunghezza, int larghezza, int altezza, List<Pezzo> pezzi) {
	}

	private record Copia(ResourceKey<Level> dimension, List<BlockPos> posizioni, List<BlockState> stati, List<CompoundTag> dati) {
	}

	private static final Map<UUID, BlockPos> PRIMO_ANGOLO = new HashMap<>();
	private static final Map<UUID, Appunti> APPUNTI = new HashMap<>();
	private static final Map<UUID, Copia> ANNULLA = new HashMap<>();

	private Timbro() {
	}

	public static boolean haAppunti(final ServerPlayer player) {
		return APPUNTI.containsKey(player.getUUID());
	}

	/** Accovacciato + clic su un blocco: primo angolo, poi secondo angolo e la zona viene copiata. */
	public static void segnaAngolo(final ServerLevel level, final ServerPlayer player, final BlockPos pos) {
		BlockPos primo = PRIMO_ANGOLO.remove(player.getUUID());
		if (primo == null) {
			PRIMO_ANGOLO.put(player.getUUID(), pos.immutable());
			player.sendOverlayMessage(Component.translatable("superpistoni.timbro.primo"));
			level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.6F, 1.6F);
			return;
		}
		copia(level, player, primo, pos);
	}

	public static void copia(final ServerLevel level, final ServerPlayer player, final BlockPos a, final BlockPos b) {
		BlockPos min = BlockPos.min(a, b);
		BlockPos max = BlockPos.max(a, b);
		int w = max.getX() - min.getX() + 1;
		int h = max.getY() - min.getY() + 1;
		int d = max.getZ() - min.getZ() + 1;
		if (w > MAX_LATO || h > MAX_LATO || d > MAX_LATO) {
			player.sendOverlayMessage(Component.translatable("superpistoni.timbro.troppo", MAX_LATO));
			return;
		}

		Direction davanti = player.getDirection();
		Direction destra = davanti.getClockWise();
		RegistryAccess registries = level.registryAccess();
		List<Pezzo> pezzi = new ArrayList<>(w * h * d);
		int minF = Integer.MAX_VALUE;
		int minR = Integer.MAX_VALUE;
		for (int x = 0; x < w; x++) {
			for (int z = 0; z < d; z++) {
				minF = Math.min(minF, x * davanti.getStepX() + z * davanti.getStepZ());
				minR = Math.min(minR, x * destra.getStepX() + z * destra.getStepZ());
			}
		}
		for (int x = 0; x < w; x++) {
			for (int y = 0; y < h; y++) {
				for (int z = 0; z < d; z++) {
					BlockPos pos = min.offset(x, y, z);
					BlockEntity be = level.getBlockEntity(pos);
					int f = x * davanti.getStepX() + z * davanti.getStepZ() - minF;
					int r = x * destra.getStepX() + z * destra.getStepZ() - minR;
					pezzi.add(new Pezzo(f, r, y, level.getBlockState(pos), be != null ? be.saveWithoutMetadata(registries) : null));
				}
			}
		}
		boolean lungoX = davanti.getAxis() == Direction.Axis.X;
		Appunti appunti = new Appunti(davanti, lungoX ? w : d, lungoX ? d : w, h, pezzi);
		APPUNTI.put(player.getUUID(), appunti);
		level.playSound(null, player.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.0F, 1.2F);
		player.sendOverlayMessage(Component.translatable("superpistoni.timbro.copiato", appunti.larghezza(), appunti.altezza(), appunti.lunghezza()));
	}

	/** Clic su un blocco: incolla, con il blocco cliccato come partenza (al centro del lato vicino) e la copia davanti. */
	public static void incolla(final ServerLevel level, final ServerPlayer player, final BlockPos partenza) {
		Appunti appunti = APPUNTI.get(player.getUUID());
		if (appunti == null) {
			player.sendOverlayMessage(Component.translatable("superpistoni.timbro.vuoto"));
			return;
		}
		if (partenza.getY() + appunti.altezza() - 1 > level.getMaxY() || partenza.getY() < level.getMinY()) {
			player.sendOverlayMessage(Component.translatable("superpistoni.timbro.alto"));
			return;
		}

		Direction davanti = player.getDirection();
		Rotation giro = rotazione(appunti.davanti(), davanti);
		List<BlockPos> posizioni = new ArrayList<>(appunti.pezzi().size());
		for (Pezzo p : appunti.pezzi()) {
			posizioni.add(dove(partenza, davanti, appunti, p));
		}

		// com'era prima, per l'annulla
		RegistryAccess registries = level.registryAccess();
		List<BlockState> prima = new ArrayList<>(posizioni.size());
		List<CompoundTag> primaDati = new ArrayList<>(posizioni.size());
		for (BlockPos pos : posizioni) {
			prima.add(level.getBlockState(pos));
			BlockEntity be = level.getBlockEntity(pos);
			primaDati.add(be != null ? be.saveWithoutMetadata(registries) : null);
		}
		ANNULLA.put(player.getUUID(), new Copia(level.dimension(), posizioni, prima, primaDati));

		List<BlockState> nuovi = new ArrayList<>(posizioni.size());
		List<CompoundTag> nuoviDati = new ArrayList<>(posizioni.size());
		for (Pezzo p : appunti.pezzi()) {
			nuovi.add(p.stato().rotate(giro));
			nuoviDati.add(p.dati());
		}
		scrivi(level, posizioni, nuovi, nuoviDati);

		level.playSound(null, partenza, SoundEvents.BOOK_PUT, SoundSource.PLAYERS, 1.0F, 1.0F);
		level.playSound(null, partenza, SoundEvents.CHICKEN_EGG, SoundSource.PLAYERS, 0.6F, 1.4F);
		BlockPos centro = posizioni.get(posizioni.size() / 2);
		level.sendParticles(ParticleTypes.HAPPY_VILLAGER, centro.getX() + 0.5, centro.getY() + 0.5, centro.getZ() + 0.5, 20, 2.0, 1.0, 2.0, 0.0);
		player.sendOverlayMessage(Component.translatable("superpistoni.timbro.incollato"));
		Gonfiatore.commenta(level, player, Frase.INCOLLA);
	}

	public static void annulla(final ServerLevel level, final ServerPlayer player) {
		Copia copia = ANNULLA.remove(player.getUUID());
		if (copia == null || !copia.dimension().equals(level.dimension())) {
			player.sendOverlayMessage(Component.translatable("superpistoni.timbro.niente"));
			return;
		}
		scrivi(level, copia.posizioni(), copia.stati(), copia.dati());
		level.playSound(null, player.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.0F, 0.7F);
		player.sendOverlayMessage(Component.translatable("superpistoni.timbro.annullato"));
	}

	/** Clic nell'aria: ricorda cosa c'e' in memoria. */
	public static void info(final ServerPlayer player) {
		Appunti appunti = APPUNTI.get(player.getUUID());
		if (appunti == null) {
			player.sendOverlayMessage(Component.translatable("superpistoni.timbro.vuoto"));
		} else {
			player.sendOverlayMessage(Component.translatable("superpistoni.timbro.info", appunti.larghezza(), appunti.altezza(), appunti.lunghezza()));
		}
	}

	/** Mentre il timbro e' in mano: il primo angolo in giallo, e in azzurro dove finira' la copia se clicchi il blocco che guardi. */
	static void mostra(final ServerLevel level, final ServerPlayer player, final @Nullable BlockPos guardato) {
		BlockPos primo = PRIMO_ANGOLO.get(player.getUUID());
		if (primo != null) {
			scatola(level, player, primo, primo, ANGOLO);
		}
		Appunti appunti = APPUNTI.get(player.getUUID());
		if (appunti != null && guardato != null && primo == null) {
			Direction davanti = player.getDirection();
			BlockPos a = dove(guardato, davanti, appunti, new Pezzo(0, 0, 0, Blocks.AIR.defaultBlockState(), null));
			BlockPos b = dove(
				guardato, davanti, appunti, new Pezzo(appunti.lunghezza() - 1, appunti.larghezza() - 1, appunti.altezza() - 1, Blocks.AIR.defaultBlockState(), null)
			);
			scatola(level, player, a, b, SCINTILLA);
		}
	}

	private static BlockPos dove(final BlockPos partenza, final Direction davanti, final Appunti appunti, final Pezzo p) {
		Direction destra = davanti.getClockWise();
		int r = p.r() - appunti.larghezza() / 2;
		return partenza.offset(
			p.f() * davanti.getStepX() + r * destra.getStepX(), p.u(), p.f() * davanti.getStepZ() + r * destra.getStepZ()
		);
	}

	/** Di quanti quarti di giro (in senso orario) bisogna girare la copia. */
	private static Rotation rotazione(final Direction da, final Direction a) {
		int giri = Math.floorMod(a.get2DDataValue() - da.get2DDataValue(), 4);
		return switch (giri) {
			case 1 -> Rotation.CLOCKWISE_90;
			case 2 -> Rotation.CLOCKWISE_180;
			case 3 -> Rotation.COUNTERCLOCKWISE_90;
			default -> Rotation.NONE;
		};
	}

	private static void scrivi(final ServerLevel level, final List<BlockPos> posizioni, final List<BlockState> stati, final List<CompoundTag> dati) {
		for (BlockPos pos : posizioni) {
			level.setBlock(pos, Blocks.AIR.defaultBlockState(), FLAGS);
		}
		for (int i = 0; i < posizioni.size(); i++) {
			if (!stati.get(i).isAir()) {
				level.setBlock(posizioni.get(i), stati.get(i), FLAGS);
			}
		}
		for (int i = 0; i < posizioni.size(); i++) {
			CompoundTag tag = dati.get(i);
			BlockEntity be = tag != null ? level.getBlockEntity(posizioni.get(i)) : null;
			if (be != null) {
				be.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), tag));
				be.setChanged();
				level.sendBlockUpdated(posizioni.get(i), be.getBlockState(), be.getBlockState(), Block.UPDATE_CLIENTS);
			}
		}
		// collegamenti di staccionate, vetri, muretti, scale...
		for (BlockPos pos : posizioni) {
			BlockState stato = level.getBlockState(pos);
			if (!stato.isAir()) {
				BlockState aggiornato = Block.updateFromNeighbourShapes(stato, level, pos);
				if (aggiornato != stato) {
					level.setBlock(pos, aggiornato, FLAGS);
				}
			}
		}
	}

	private static void scatola(final ServerLevel level, final ServerPlayer player, final BlockPos a, final BlockPos b, final DustParticleOptions colore) {
		BlockPos min = BlockPos.min(a, b);
		BlockPos max = BlockPos.max(a, b).offset(1, 1, 1);
		double[] xs = {min.getX(), max.getX()};
		double[] ys = {min.getY(), max.getY()};
		double[] zs = {min.getZ(), max.getZ()};
		for (double y : ys) {
			for (double z : zs) {
				linea(level, player, colore, min.getX(), y, z, max.getX(), y, z);
			}
		}
		for (double x : xs) {
			for (double z : zs) {
				linea(level, player, colore, x, min.getY(), z, x, max.getY(), z);
			}
		}
		for (double x : xs) {
			for (double y : ys) {
				linea(level, player, colore, x, y, min.getZ(), x, y, max.getZ());
			}
		}
	}

	private static void linea(
		final ServerLevel level, final ServerPlayer player, final DustParticleOptions colore, double x0, double y0, double z0, double x1, double y1, double z1
	) {
		int passi = (int) Math.max(1, Math.round(Math.max(Math.abs(x1 - x0), Math.max(Math.abs(y1 - y0), Math.abs(z1 - z0)))));
		for (int i = 0; i <= passi; i++) {
			double t = (double) i / passi;
			level.sendParticles(player, colore, true, false, x0 + (x1 - x0) * t, y0 + (y1 - y0) * t, z0 + (z1 - z0) * t, 1, 0, 0, 0, 0);
		}
	}
}
