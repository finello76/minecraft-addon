package it.finello76.minecraft.addon.amico.gadget;

import it.finello76.minecraft.addon.amico.Frase;
import it.finello76.minecraft.addon.amico.Rotellino;
import java.util.HashMap;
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
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

/**
 * La logica della Pompa Gonfiacubi: ogni cubo della zona segnata diventa un cubo 2x2x2 dello stesso blocco.
 * La costruzione cresce a partire dall'angolo in basso a nord-ovest (verso est, verso l'alto e verso sud).
 */
public final class Gonfiatore {
	/** Al massimo 16 blocchi per lato (che diventano 32). */
	public static final int MAX_LATO = 16;
	private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS | Block.UPDATE_SKIP_BLOCK_ENTITY_SIDEEFFECTS;
	private static final DustParticleOptions SCINTILLA = new DustParticleOptions(0xF4A62A, 1.0F);

	private record Selezione(ResourceKey<Level> dimension, BlockPos a, @Nullable BlockPos b) {
	}

	/** Com'era la zona prima dell'ultima gonfiata, per poterla annullare. */
	private record Copia(ResourceKey<Level> dimension, BlockPos min, int w, int h, int d, BlockState[] stati, CompoundTag[] dati) {
	}

	private static final Map<UUID, Selezione> SELEZIONI = new HashMap<>();
	private static final Map<UUID, Copia> ANNULLA = new HashMap<>();
	/** La zona segnata prima dell'ultima gonfiata/sgonfiata: con l'annulla torna quella. */
	private static final Map<UUID, Selezione> SELEZIONE_PRIMA = new HashMap<>();

	private Gonfiatore() {
	}

	public static void segnaAngolo(final ServerLevel level, final ServerPlayer player, final BlockPos pos) {
		Selezione sel = SELEZIONI.get(player.getUUID());
		if (sel == null || sel.b() != null || !sel.dimension().equals(level.dimension())) {
			SELEZIONI.put(player.getUUID(), new Selezione(level.dimension(), pos.immutable(), null));
			player.sendOverlayMessage(Component.translatable("superpistoni.pompa.primo"));
		} else {
			SELEZIONI.put(player.getUUID(), new Selezione(level.dimension(), sel.a(), pos.immutable()));
			player.sendOverlayMessage(Component.translatable("superpistoni.pompa.secondo"));
		}
		level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.6F, 1.6F);
		mostraSelezione(level, player);
	}

	public static void gonfia(final ServerLevel level, final ServerPlayer player) {
		Selezione sel = SELEZIONI.get(player.getUUID());
		if (sel == null || sel.b() == null || !sel.dimension().equals(level.dimension())) {
			player.sendOverlayMessage(Component.translatable("superpistoni.pompa.manca"));
			return;
		}

		BlockPos min = BlockPos.min(sel.a(), sel.b());
		BlockPos max = BlockPos.max(sel.a(), sel.b());
		int w = max.getX() - min.getX() + 1;
		int h = max.getY() - min.getY() + 1;
		int d = max.getZ() - min.getZ() + 1;
		if (w > MAX_LATO || h > MAX_LATO || d > MAX_LATO) {
			player.sendOverlayMessage(Component.translatable("superpistoni.pompa.troppo", MAX_LATO));
			return;
		}
		if (min.getY() + 2 * h - 1 > level.getMaxY()) {
			player.sendOverlayMessage(Component.translatable("superpistoni.pompa.alto"));
			return;
		}

		RegistryAccess registries = level.registryAccess();
		// 1) copia della zona segnata
		BlockState[] sorgente = new BlockState[w * h * d];
		CompoundTag[] sorgenteDati = new CompoundTag[w * h * d];
		for (int x = 0; x < w; x++) {
			for (int y = 0; y < h; y++) {
				for (int z = 0; z < d; z++) {
					BlockPos pos = min.offset(x, y, z);
					int i = indice(x, y, z, h, d);
					sorgente[i] = level.getBlockState(pos);
					BlockEntity be = level.getBlockEntity(pos);
					sorgenteDati[i] = be != null ? be.saveWithoutMetadata(registries) : null;
				}
			}
		}

		// 2) com'era la zona grande, per l'annulla
		int bw = 2 * w;
		int bh = 2 * h;
		int bd = 2 * d;
		Copia prima = copia(level, min, bw, bh, bd);

		// 3) i nuovi blocchi: prima i cubi 2x2x2, poi porte e letti rimessi interi
		BlockState[] nuovi = new BlockState[bw * bh * bd];
		CompoundTag[] nuoviDati = new CompoundTag[bw * bh * bd];
		for (int x = 0; x < w; x++) {
			for (int y = 0; y < h; y++) {
				for (int z = 0; z < d; z++) {
					BlockState stato = sorgente[indice(x, y, z, h, d)];
					BlockState cubo = speciale(stato) ? Blocks.AIR.defaultBlockState() : senzaCoppie(stato);
					for (int dx = 0; dx < 2; dx++) {
						for (int dy = 0; dy < 2; dy++) {
							for (int dz = 0; dz < 2; dz++) {
								nuovi[indice(2 * x + dx, 2 * y + dy, 2 * z + dz, bh, bd)] = cubo;
							}
						}
					}
					// solo un cubo su 8 si tiene il contenuto (bauli, cartelli...), cosi' niente oggetti doppi
					nuoviDati[indice(2 * x, 2 * y, 2 * z, bh, bd)] = speciale(stato) ? null : sorgenteDati[indice(x, y, z, h, d)];
				}
			}
		}
		for (int x = 0; x < w; x++) {
			for (int y = 0; y < h; y++) {
				for (int z = 0; z < d; z++) {
					rimettiIntero(sorgente[indice(x, y, z, h, d)], x, y, z, nuovi, bh, bd);
				}
			}
		}

		// 4) svuota la zona grande e piazza i nuovi blocchi
		for (int x = 0; x < bw; x++) {
			for (int y = 0; y < bh; y++) {
				for (int z = 0; z < bd; z++) {
					level.setBlock(min.offset(x, y, z), Blocks.AIR.defaultBlockState(), FLAGS);
				}
			}
		}
		piazza(level, min, bw, bh, bd, nuovi, nuoviDati);

		// 5) aggiusta i collegamenti (staccionate, vetri, muretti, scale...)
		aggiustaForme(level, min, bw, bh, bd);

		ANNULLA.put(player.getUUID(), prima);
		SELEZIONE_PRIMA.put(player.getUUID(), new Selezione(level.dimension(), min, max));
		SELEZIONI.put(player.getUUID(), new Selezione(level.dimension(), min, min.offset(bw - 1, bh - 1, bd - 1)));
		double cx = min.getX() + w;
		double cy = min.getY() + h;
		double cz = min.getZ() + d;
		level.playSound(null, cx, cy, cz, SoundEvents.BREEZE_INHALE, SoundSource.PLAYERS, 1.0F, 0.8F);
		level.playSound(null, cx, cy, cz, SoundEvents.PISTON_EXTEND, SoundSource.PLAYERS, 0.8F, 1.2F);
		level.sendParticles(ParticleTypes.POOF, cx, cy, cz, 40, w * 0.6, h * 0.6, d * 0.6, 0.02);
		player.sendOverlayMessage(Component.translatable("superpistoni.pompa.fatto"));
		commenta(level, player, Frase.GONFIA);
	}

	/**
	 * Pompa Sgonfiacubi: il contrario della gonfiata. Ogni gruppo di 2x2x2 cubi diventa un cubo solo, quello che c'e' di piu'
	 * (a parita' vince il blocco sull'aria, cosi' i muri sottili non spariscono). Si rimpicciolisce verso l'angolo in basso a nord-ovest.
	 */
	public static void sgonfia(final ServerLevel level, final ServerPlayer player) {
		Selezione sel = SELEZIONI.get(player.getUUID());
		if (sel == null || sel.b() == null || !sel.dimension().equals(level.dimension())) {
			player.sendOverlayMessage(Component.translatable("superpistoni.pompa.manca"));
			return;
		}

		BlockPos min = BlockPos.min(sel.a(), sel.b());
		BlockPos max = BlockPos.max(sel.a(), sel.b());
		int w = max.getX() - min.getX() + 1;
		int h = max.getY() - min.getY() + 1;
		int d = max.getZ() - min.getZ() + 1;
		if (w > 2 * MAX_LATO || h > 2 * MAX_LATO || d > 2 * MAX_LATO) {
			player.sendOverlayMessage(Component.translatable("superpistoni.pompa.troppo", 2 * MAX_LATO));
			return;
		}
		if (w < 2 && h < 2 && d < 2) {
			player.sendOverlayMessage(Component.translatable("superpistoni.pompa.piccolo"));
			return;
		}

		Copia prima = copia(level, min, w, h, d);
		int sw = (w + 1) / 2;
		int sh = (h + 1) / 2;
		int sd = (d + 1) / 2;
		BlockState[] nuovi = new BlockState[sw * sh * sd];
		CompoundTag[] nuoviDati = new CompoundTag[sw * sh * sd];
		for (int x = 0; x < sw; x++) {
			for (int y = 0; y < sh; y++) {
				for (int z = 0; z < sd; z++) {
					// conta i blocchi del gruppo 2x2x2 (porte e letti contano come aria)
					Map<BlockState, Integer> conta = new HashMap<>();
					int celle = 0;
					int indiceScelto = -1;
					for (int dx = 0; dx < 2; dx++) {
						for (int dy = 0; dy < 2; dy++) {
							for (int dz = 0; dz < 2; dz++) {
								int sx = 2 * x + dx;
								int sy = 2 * y + dy;
								int sz = 2 * z + dz;
								if (sx >= w || sy >= h || sz >= d) {
									continue;
								}
								celle++;
								BlockState s = prima.stati()[indice(sx, sy, sz, h, d)];
								if (!s.isAir() && !speciale(s)) {
									conta.merge(senzaCoppie(s), 1, Integer::sum);
								}
							}
						}
					}
					BlockState scelto = Blocks.AIR.defaultBlockState();
					int quanti = 0;
					for (Map.Entry<BlockState, Integer> e : conta.entrySet()) {
						if (e.getValue() > quanti) {
							scelto = e.getKey();
							quanti = e.getValue();
						}
					}
					if (quanti * 2 < celle) {
						scelto = Blocks.AIR.defaultBlockState();
					}
					nuovi[indice(x, y, z, sh, sd)] = scelto;
					// il contenuto (bauli...) lo prende dal primo cubo uguale del gruppo
					for (int dx = 0; dx < 2 && indiceScelto < 0; dx++) {
						for (int dy = 0; dy < 2 && indiceScelto < 0; dy++) {
							for (int dz = 0; dz < 2 && indiceScelto < 0; dz++) {
								int sx = 2 * x + dx;
								int sy = 2 * y + dy;
								int sz = 2 * z + dz;
								if (sx < w && sy < h && sz < d && !scelto.isAir() && senzaCoppie(prima.stati()[indice(sx, sy, sz, h, d)]) == scelto) {
									indiceScelto = indice(sx, sy, sz, h, d);
								}
							}
						}
					}
					nuoviDati[indice(x, y, z, sh, sd)] = indiceScelto >= 0 ? prima.dati()[indiceScelto] : null;
				}
			}
		}

		// gli oggetti dei contenitori che non sopravvivono non si perdono: cadono per terra
		for (int x = 0; x < w; x++) {
			for (int y = 0; y < h; y++) {
				for (int z = 0; z < d; z++) {
					BlockPos pos = min.offset(x, y, z);
					if (level.getBlockEntity(pos) instanceof Container contenitore && !siTiene(prima, nuoviDati, x, y, z, h, d)) {
						Containers.dropContents(level, pos, contenitore);
					}
				}
			}
		}

		for (int x = 0; x < w; x++) {
			for (int y = 0; y < h; y++) {
				for (int z = 0; z < d; z++) {
					level.setBlock(min.offset(x, y, z), Blocks.AIR.defaultBlockState(), FLAGS);
				}
			}
		}
		piazza(level, min, sw, sh, sd, nuovi, nuoviDati);
		aggiustaForme(level, min, sw, sh, sd);

		ANNULLA.put(player.getUUID(), prima);
		SELEZIONE_PRIMA.put(player.getUUID(), new Selezione(level.dimension(), min, max));
		SELEZIONI.put(player.getUUID(), new Selezione(level.dimension(), min, min.offset(sw - 1, sh - 1, sd - 1)));
		double cx = min.getX() + sw / 2.0;
		double cy = min.getY() + sh / 2.0;
		double cz = min.getZ() + sd / 2.0;
		level.playSound(null, cx, cy, cz, SoundEvents.BREEZE_INHALE, SoundSource.PLAYERS, 1.0F, 1.6F);
		level.playSound(null, cx, cy, cz, SoundEvents.PISTON_CONTRACT, SoundSource.PLAYERS, 0.8F, 1.2F);
		level.sendParticles(ParticleTypes.POOF, cx, cy, cz, 30, sw * 0.6, sh * 0.6, sd * 0.6, 0.02);
		player.sendOverlayMessage(Component.translatable("superpistoni.pompa.sgonfiato"));
		commenta(level, player, Frase.SGONFIA);
	}

	/** true se il contenuto di questa cella e' stato scelto per il cubo rimpicciolito (allora non va buttato per terra). */
	private static boolean siTiene(final Copia prima, final CompoundTag[] nuoviDati, final int x, final int y, final int z, final int h, final int d) {
		CompoundTag mio = prima.dati()[indice(x, y, z, h, d)];
		if (mio == null) {
			return false;
		}
		for (CompoundTag scelto : nuoviDati) {
			if (scelto == mio) {
				return true;
			}
		}
		return false;
	}

	/** Ricalcola i collegamenti di staccionate, vetri, muretti, scale... dopo aver piazzato i blocchi. */
	private static void aggiustaForme(final ServerLevel level, final BlockPos min, final int w, final int h, final int d) {
		for (int x = 0; x < w; x++) {
			for (int y = 0; y < h; y++) {
				for (int z = 0; z < d; z++) {
					BlockPos pos = min.offset(x, y, z);
					BlockState stato = level.getBlockState(pos);
					if (!stato.isAir()) {
						BlockState aggiornato = Block.updateFromNeighbourShapes(stato, level, pos);
						if (aggiornato != stato) {
							level.setBlock(pos, aggiornato, FLAGS);
						}
					}
				}
			}
		}
	}

	public static void annulla(final ServerLevel level, final ServerPlayer player) {
		Copia copia = ANNULLA.get(player.getUUID());
		if (copia == null || !copia.dimension().equals(level.dimension())) {
			player.sendOverlayMessage(Component.translatable("superpistoni.pompa.niente"));
			return;
		}

		ANNULLA.remove(player.getUUID());
		for (int x = 0; x < copia.w(); x++) {
			for (int y = 0; y < copia.h(); y++) {
				for (int z = 0; z < copia.d(); z++) {
					level.setBlock(copia.min().offset(x, y, z), Blocks.AIR.defaultBlockState(), FLAGS);
				}
			}
		}
		piazza(level, copia.min(), copia.w(), copia.h(), copia.d(), copia.stati(), copia.dati());
		Selezione primaDi = SELEZIONE_PRIMA.remove(player.getUUID());
		if (primaDi != null) {
			SELEZIONI.put(player.getUUID(), primaDi);
		}
		level.playSound(null, player.blockPosition(), SoundEvents.PISTON_CONTRACT, SoundSource.PLAYERS, 0.8F, 1.2F);
		player.sendOverlayMessage(Component.translatable("superpistoni.pompa.annullato"));
	}

	/** Scintille arancioni sugli spigoli della zona segnata (le vede solo chi tiene la pompa). */
	static void mostraSelezione(final ServerLevel level, final ServerPlayer player) {
		Selezione sel = SELEZIONI.get(player.getUUID());
		if (sel == null || !sel.dimension().equals(level.dimension())) {
			return;
		}

		BlockPos b = sel.b() != null ? sel.b() : sel.a();
		BlockPos min = BlockPos.min(sel.a(), b);
		BlockPos max = BlockPos.max(sel.a(), b).offset(1, 1, 1);
		double[] xs = {min.getX(), max.getX()};
		double[] ys = {min.getY(), max.getY()};
		double[] zs = {min.getZ(), max.getZ()};
		for (double y : ys) {
			for (double z : zs) {
				linea(level, player, min.getX(), y, z, max.getX(), y, z);
			}
		}
		for (double x : xs) {
			for (double z : zs) {
				linea(level, player, x, min.getY(), z, x, max.getY(), z);
			}
		}
		for (double x : xs) {
			for (double y : ys) {
				linea(level, player, x, y, min.getZ(), x, y, max.getZ());
			}
		}
	}

	private static void linea(final ServerLevel level, final ServerPlayer player, double x0, double y0, double z0, double x1, double y1, double z1) {
		int passi = (int) Math.max(1, Math.round(Math.max(Math.abs(x1 - x0), Math.max(Math.abs(y1 - y0), Math.abs(z1 - z0)))));
		for (int i = 0; i <= passi; i++) {
			double t = (double) i / passi;
			level.sendParticles(player, SCINTILLA, true, false, x0 + (x1 - x0) * t, y0 + (y1 - y0) * t, z0 + (z1 - z0) * t, 1, 0, 0, 0, 0);
		}
	}

	private static Copia copia(final ServerLevel level, final BlockPos min, final int w, final int h, final int d) {
		RegistryAccess registries = level.registryAccess();
		BlockState[] stati = new BlockState[w * h * d];
		CompoundTag[] dati = new CompoundTag[w * h * d];
		for (int x = 0; x < w; x++) {
			for (int y = 0; y < h; y++) {
				for (int z = 0; z < d; z++) {
					BlockPos pos = min.offset(x, y, z);
					int i = indice(x, y, z, h, d);
					stati[i] = level.getBlockState(pos);
					BlockEntity be = level.getBlockEntity(pos);
					dati[i] = be != null ? be.saveWithoutMetadata(registries) : null;
				}
			}
		}
		return new Copia(level.dimension(), min, w, h, d, stati, dati);
	}

	private static void piazza(final ServerLevel level, final BlockPos min, final int w, final int h, final int d, final BlockState[] stati, final CompoundTag[] dati) {
		for (int x = 0; x < w; x++) {
			for (int y = 0; y < h; y++) {
				for (int z = 0; z < d; z++) {
					BlockState stato = stati[indice(x, y, z, h, d)];
					if (!stato.isAir()) {
						level.setBlock(min.offset(x, y, z), stato, FLAGS);
					}
				}
			}
		}
		for (int x = 0; x < w; x++) {
			for (int y = 0; y < h; y++) {
				for (int z = 0; z < d; z++) {
					CompoundTag tag = dati[indice(x, y, z, h, d)];
					BlockPos pos = min.offset(x, y, z);
					BlockEntity be = tag != null ? level.getBlockEntity(pos) : null;
					if (be != null) {
						be.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), tag));
						be.setChanged();
						level.sendBlockUpdated(pos, be.getBlockState(), be.getBlockState(), Block.UPDATE_CLIENTS);
					}
				}
			}
		}
	}

	/** Porte, fiori alti e letti non si possono "gonfiare": li rimettiamo interi in fondo al loro spazio. */
	private static boolean speciale(final BlockState stato) {
		return stato.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF) || stato.hasProperty(BlockStateProperties.BED_PART);
	}

	private static void rimettiIntero(final BlockState stato, final int x, final int y, final int z, final BlockState[] nuovi, final int bh, final int bd) {
		if (stato.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF) && stato.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.LOWER) {
			nuovi[indice(2 * x, 2 * y, 2 * z, bh, bd)] = stato;
			nuovi[indice(2 * x, 2 * y + 1, 2 * z, bh, bd)] = stato.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER);
		} else if (stato.hasProperty(BlockStateProperties.BED_PART)
			&& stato.getValue(BlockStateProperties.BED_PART) == BedPart.FOOT
			&& stato.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
			// il letto va dai piedi verso la testa: piedi e testa devono restare vicini
			Direction verso = stato.getValue(BlockStateProperties.HORIZONTAL_FACING);
			int px = 2 * x + (verso.getStepX() > 0 ? 1 : 0);
			int pz = 2 * z + (verso.getStepZ() > 0 ? 1 : 0);
			nuovi[indice(px, 2 * y, pz, bh, bd)] = stato;
			nuovi[indice(px + verso.getStepX(), 2 * y, pz + verso.getStepZ(), bh, bd)] = stato.setValue(BlockStateProperties.BED_PART, BedPart.HEAD);
		}
	}

	/** I bauli doppi diventano tanti bauli singoli. */
	private static BlockState senzaCoppie(final BlockState stato) {
		return stato.hasProperty(BlockStateProperties.CHEST_TYPE) ? stato.setValue(BlockStateProperties.CHEST_TYPE, ChestType.SINGLE) : stato;
	}

	private static int indice(final int x, final int y, final int z, final int h, final int d) {
		return (x * h + y) * d + z;
	}

	/** Se Gattodoro e' li' vicino, dice la sua. */
	static void commenta(final ServerLevel level, final ServerPlayer player, final Frase frase) {
		for (Rotellino robot : level.getEntitiesOfClass(Rotellino.class, new AABB(player.blockPosition()).inflate(16), r -> r.isOwnedBy(player))) {
			if (!robot.staParlando()) {
				robot.diciSalutando(frase, Rotellino.nomeDi(player));
				return;
			}
		}
	}
}
