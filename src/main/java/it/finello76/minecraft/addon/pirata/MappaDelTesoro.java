package it.finello76.minecraft.addon.pirata;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;

/**
 * La mappa del tesoro che i pirati appendono in casa: una vera mappa di Minecraft, disegnata su pergamena con la forma
 * dell'isola com'e' davvero (128 blocchi intorno al baule), le onde, la rotta tratteggiata e una grande X rossa sul tesoro.
 */
final class MappaDelTesoro {
	private static final int LATO = 128;

	private MappaDelTesoro() {
	}

	/** Appende la mappa in {@code pos}, al muro che sta dall'altra parte di {@code verso}. */
	static void appendi(final ServerLevel level, final BlockPos pos, final Direction verso, final BlockPos baule) {
		ItemStack mappa = new ItemStack(Items.FILLED_MAP);
		MapItemSavedData dati = MapItemSavedData.createFresh(baule.getX(), baule.getZ(), (byte) 0, false, false, level.dimension()).locked();
		disegna(level, dati, baule);
		MapId id = level.getFreeMapId();
		level.setMapData(id, dati);
		mappa.set(DataComponents.MAP_ID, id);
		ItemFrame cornice = new ItemFrame(level, pos, verso);
		cornice.setItem(mappa, false);
		level.addFreshEntity(cornice);
	}

	private static byte colore(final MapColor colore, final MapColor.Brightness luce) {
		return colore.getPackedId(luce);
	}

	private static void disegna(final ServerLevel level, final MapItemSavedData dati, final BlockPos baule) {
		byte mare = colore(MapColor.SAND, MapColor.Brightness.NORMAL);
		byte onda = colore(MapColor.SAND, MapColor.Brightness.LOW);
		byte terra = colore(MapColor.WOOD, MapColor.Brightness.HIGH);
		byte costa = colore(MapColor.COLOR_BROWN, MapColor.Brightness.LOWEST);
		byte rosso = colore(MapColor.COLOR_RED, MapColor.Brightness.HIGH);
		// il tesoro sta proprio in mezzo (la mappa e' bloccata, Minecraft non la ridisegna)
		int angoloX = baule.getX() - LATO / 2;
		int angoloZ = baule.getZ() - LATO / 2;
		boolean[][] asciutto = new boolean[LATO][LATO];
		for (int z = 0; z < LATO; z++) {
			for (int x = 0; x < LATO; x++) {
				LevelChunk chunk = level.getChunkSource().getChunkNow(angoloX + x >> 4, angoloZ + z >> 4);
				if (chunk != null) {
					int y = chunk.getHeight(Heightmap.Types.MOTION_BLOCKING, angoloX + x & 15, angoloZ + z & 15);
					asciutto[z][x] = !chunk.getFluidState(new BlockPos(angoloX + x, y, angoloZ + z)).is(FluidTags.WATER);
				}
			}
		}
		for (int z = 0; z < LATO; z++) {
			for (int x = 0; x < LATO; x++) {
				boolean bordo = x > 0 && asciutto[z][x - 1] != asciutto[z][x] || z > 0 && asciutto[z - 1][x] != asciutto[z][x];
				boolean cornice = x < 3 || z < 3 || x >= LATO - 3 || z >= LATO - 3;
				byte c = cornice || bordo ? costa : asciutto[z][x] ? terra : z % 12 == 0 && (x + z / 12 * 5) % 16 < 5 || z % 12 == 1 && (x + z / 12 * 5) % 16 == 5 ? onda : mare;
				dati.setColor(x, z, c);
			}
		}
		// la rotta tratteggiata, da un angolo fino alla X
		int bx = LATO / 2;
		int bz = LATO / 2;
		int daX = 14;
		int daZ = LATO - 13;
		int passi = 90;
		for (int n = 0; n < passi - 8; n++) {
			if (n % 9 < 5) {
				double t = (double) n / passi;
				double curva = Math.sin(t * Math.PI * 2.0) * 9.0;
				punto(dati, (int) Math.round(daX + (bx - daX) * t + curva), (int) Math.round(daZ + (bz - daZ) * t), costa);
			}
		}
		for (int k = -7; k <= 7; k++) {
			punto(dati, bx + k, bz + k, rosso);
			punto(dati, bx + k, bz - k, rosso);
		}
	}

	private static void punto(final MapItemSavedData dati, final int x, final int z, final byte colore) {
		for (int dz = 0; dz < 2; dz++) {
			for (int dx = 0; dx < 2; dx++) {
				if (x + dx >= 0 && z + dz >= 0 && x + dx < LATO && z + dz < LATO) {
					dati.setColor(x + dx, z + dz, colore);
				}
			}
		}
	}
}
