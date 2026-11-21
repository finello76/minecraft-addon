package it.finello76.minecraft.addon.piston;

import it.finello76.minecraft.addon.block.ElevatorButtonBlock;
import it.finello76.minecraft.addon.block.ElevatorCabinBlock;
import it.finello76.minecraft.addon.block.ElevatorCabinBlock.Motion;
import it.finello76.minecraft.addon.block.ElevatorFloorBlock;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * Logica dell'ascensore a piani.
 * <ul>
 *   <li>La <b>cabina</b> e' il blocco su cui stai in piedi; si porta dietro quello che ci incolli con la super colla
 *       e gli oggetti appoggiati (pulsanti, torce...).</li>
 *   <li>Un <b>piano</b> e' un blocco "Piano ascensore" messo nella parete del vano, all'altezza delle gambe di chi sta
 *       sulla cabina (1 blocco sopra la cabina) e a non piu' di 2 blocchi di distanza in orizzontale.</li>
 * </ul>
 */
public final class Elevator {
	/** Distanza orizzontale massima tra la colonna della cabina e i blocchi Piano. */
	public static final int FLOOR_RADIUS = 2;
	/** Distanza verticale massima che l'ascensore percorre / in cui cerca piani e cabine. */
	public static final int MAX_DISTANCE = 64;
	/** I pulsanti Su/Giu' comandano la cabina che sta entro questa distanza. */
	public static final int BUTTON_RADIUS = 3;
	/** Pausa (in tick) prima di ripartire verso un'altra chiamata. */
	public static final int PAUSE_BETWEEN_CALLS = 30;

	private Elevator() {
	}

	// ---------------------------------------------------------------- ricerca piani e cabine

	/** Blocchi Piano che corrispondono alla posizione della cabina (all'altezza delle gambe, y + 1). */
	public static List<BlockPos> floorsAt(Level level, BlockPos cabinPos) {
		List<BlockPos> floors = new ArrayList<>();
		BlockPos center = cabinPos.above();
		for (int dx = -FLOOR_RADIUS; dx <= FLOOR_RADIUS; dx++) {
			for (int dz = -FLOOR_RADIUS; dz <= FLOOR_RADIUS; dz++) {
				BlockPos pos = center.offset(dx, 0, dz);
				if (level.getBlockState(pos).getBlock() instanceof ElevatorFloorBlock) {
					floors.add(pos);
				}
			}
		}
		return floors;
	}

	public static boolean hasFloorAhead(Level level, BlockPos cabinPos, Direction direction) {
		for (int i = 1; i <= MAX_DISTANCE; i++) {
			BlockPos pos = cabinPos.relative(direction, i);
			if (pos.getY() < level.getMinY() || pos.getY() > level.getMaxY()) {
				return false;
			}
			if (!floorsAt(level, pos).isEmpty()) {
				return true;
			}
		}
		return false;
	}

	/** Piano chiamato piu' vicino lungo il vano (o null). */
	public static @Nullable BlockPos nearestCalledFloor(Level level, BlockPos cabinPos) {
		for (int i = 1; i <= MAX_DISTANCE; i++) {
			for (Direction direction : new Direction[] {Direction.UP, Direction.DOWN}) {
				for (BlockPos floor : floorsAt(level, cabinPos.relative(direction, i))) {
					if (level.getBlockState(floor).getValue(ElevatorFloorBlock.CALLED)) {
						return floor;
					}
				}
			}
		}
		return null;
	}

	/** Cabina piu' vicina a {@code center}, cercando in orizzontale entro {@code radius} e in verticale entro {@code vertical}. */
	public static @Nullable BlockPos findCabin(Level level, BlockPos center, int radius, int vertical) {
		BlockPos best = null;
		double bestDistance = Double.MAX_VALUE;
		int minY = Math.max(level.getMinY(), center.getY() - vertical);
		int maxY = Math.min(level.getMaxY(), center.getY() + vertical);
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int y = minY; y <= maxY; y++) {
			for (int dx = -radius; dx <= radius; dx++) {
				for (int dz = -radius; dz <= radius; dz++) {
					pos.set(center.getX() + dx, y, center.getZ() + dz);
					if (level.getBlockState(pos).getBlock() instanceof ElevatorCabinBlock) {
						double distance = pos.distSqr(center);
						if (distance < bestDistance) {
							bestDistance = distance;
							best = pos.immutable();
						}
					}
				}
			}
		}
		return best;
	}

	// ---------------------------------------------------------------- comandi

	/** Un blocco Piano chiama la cabina al suo piano. */
	public static void call(ServerLevel level, BlockPos floorPos) {
		BlockPos cabin = findCabin(level, floorPos.below(), FLOOR_RADIUS, MAX_DISTANCE);
		if (cabin == null) {
			return;
		}
		int targetY = floorPos.getY() - 1;
		if (cabin.getY() == targetY) {
			// la cabina e' gia' qui
			level.playSound(null, floorPos, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.BLOCKS, 0.6F, 1.5F);
			return;
		}

		BlockState floor = level.getBlockState(floorPos);
		level.setBlock(floorPos, floor.setValue(ElevatorFloorBlock.CALLED, true), 3);
		start(level, cabin, targetY > cabin.getY() ? Direction.UP : Direction.DOWN, false, 1);
	}

	/** Pulsante Su o Giu': la cabina vicina va al piano successivo in quella direzione. */
	public static void pressDirectionButton(ServerLevel level, BlockPos buttonPos, Direction direction) {
		BlockPos cabin = findCabin(level, buttonPos, BUTTON_RADIUS, BUTTON_RADIUS);
		if (cabin == null) {
			return;
		}
		BlockState state = level.getBlockState(cabin);
		if (state.getValue(ElevatorCabinBlock.MOTION) != Motion.STOPPED) {
			return;
		}
		if (!hasFloorAhead(level, cabin, direction)) {
			level.playSound(null, buttonPos, SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.BLOCKS, 0.6F, 0.6F);
			return;
		}
		start(level, cabin, direction, true, 1);
	}

	/**
	 * Fa partire la cabina (se e' ferma).
	 *
	 * @param nextFloor true = si ferma al primo piano che incontra; false = si ferma solo ai piani chiamati
	 */
	public static void start(ServerLevel level, BlockPos cabinPos, Direction direction, boolean nextFloor, int delay) {
		BlockState state = level.getBlockState(cabinPos);
		if (!(state.getBlock() instanceof ElevatorCabinBlock) || state.getValue(ElevatorCabinBlock.MOTION) != Motion.STOPPED) {
			return; // se sta gia' viaggiando, le chiamate vengono servite quando arriva
		}
		level.setBlock(
			cabinPos,
			state.setValue(ElevatorCabinBlock.MOTION, direction == Direction.UP ? Motion.UP : Motion.DOWN)
				.setValue(ElevatorCabinBlock.NEXT_FLOOR, nextFloor)
				.setValue(ElevatorCabinBlock.DEPARTING, true),
			3
		);
		level.scheduleTick(cabinPos, state.getBlock(), delay);
	}

	/** Spegne le chiamate di tutti i piani del vano (quando la cabina resta bloccata). */
	public static void clearCalls(ServerLevel level, BlockPos cabinPos) {
		for (int i = -MAX_DISTANCE; i <= MAX_DISTANCE; i++) {
			BlockPos pos = cabinPos.above(i);
			if (pos.getY() < level.getMinY() || pos.getY() > level.getMaxY()) {
				continue;
			}
			for (BlockPos floor : floorsAt(level, pos)) {
				BlockState state = level.getBlockState(floor);
				if (state.getValue(ElevatorFloorBlock.CALLED)) {
					level.setBlock(floor, state.setValue(ElevatorFloorBlock.CALLED, false), 3);
				}
			}
		}
	}

	// ---------------------------------------------------------------- movimento

	/**
	 * Calcola lo spostamento di un blocco della cabina (e di cio' che e' incollato/appoggiato).
	 * Restituisce null se la strada e' bloccata: l'ascensore non spinge e non rompe mai blocchi che non gli appartengono.
	 */
	public static @Nullable SuperStructureResolver planStep(Level level, BlockPos cabinPos, Direction direction) {
		if (direction == Direction.UP) {
			// dopo lo spostamento chi sta sulla cabina deve avere 2 blocchi liberi
			for (int i = 2; i <= 3; i++) {
				BlockPos pos = cabinPos.above(i);
				if (!level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()) {
					return null;
				}
			}
		}

		SuperStructureResolver resolver = new SuperStructureResolver(level, cabinPos.relative(direction.getOpposite()), direction, true, true, true);
		if (!resolver.resolve()) {
			return null;
		}
		for (BlockPos pos : resolver.getToDestroy()) {
			if (!level.getBlockState(pos).canBeReplaced()) {
				return null;
			}
		}
		if (!onlyGluedBlocks(level, cabinPos, resolver.getToPush())) {
			return null;
		}
		return direction != Direction.UP || loadHasHeadroom(level, resolver.getToPush()) ? resolver : null;
	}

	/**
	 * In salita il carico non deve mai arrivare a toccare un blocco sopra di lui (soffitto, tetto del vano...):
	 * se toccasse, al viaggio dopo non si potrebbe piu' distinguere il carico dal soffitto, e la piattaforma si
	 * porterebbe via anche quello. Quindi sopra ogni colonna serve 1 blocco libero anche dopo lo spostamento.
	 */
	private static boolean loadHasHeadroom(Level level, List<BlockPos> toPush) {
		Set<BlockPos> moving = new HashSet<>(toPush);
		for (BlockPos pos : toPush) {
			if (moving.contains(pos.above()) || moving.contains(pos.above(2))) {
				continue;
			}
			BlockPos above = pos.above(2);
			if (!level.getBlockState(above).getCollisionShape(level, above).isEmpty()) {
				return false;
			}
		}
		return true;
	}

	/**
	 * Tutti i blocchi spostati devono essere la cabina, attaccati a lei con colla/slime/miele, oppure appoggiati
	 * sopra la piattaforma (il "carico": anche colonne di piu' blocchi). Niente "spinte" di blocchi trovati per strada.
	 * Sopra la cabina invece non si porta niente: e' il posto dove si sta in piedi.
	 */
	private static boolean onlyGluedBlocks(Level level, BlockPos cabinPos, List<BlockPos> toPush) {
		Set<BlockPos> remaining = new HashSet<>(toPush);
		if (!remaining.remove(cabinPos)) {
			return false;
		}
		Deque<BlockPos> queue = new ArrayDeque<>();
		queue.add(cabinPos);
		while (!queue.isEmpty()) {
			BlockPos pos = queue.poll();
			BlockState state = level.getBlockState(pos);
			for (Direction direction : Direction.values()) {
				BlockPos next = pos.relative(direction);
				boolean sticks = Glue.canStickOnPlatform(state, level.getBlockState(next))
					|| Glue.isSticky(state) && hasButtonOnTop(level, next)
					|| direction == Direction.UP && !pos.equals(cabinPos);
				if (remaining.contains(next) && sticks) {
					remaining.remove(next);
					queue.add(next);
				}
			}
		}
		return remaining.isEmpty();
	}

	/**
	 * Un blocco qualsiasi (legno, pietra...) che tocca la piattaforma e ha sopra un Pulsante Su/Giu' fa parte della
	 * piattaforma: cosi' il pulsante viaggia con la cabina anche senza super colla. Le pareti non hanno pulsanti
	 * appoggiati sopra, quindi restano ferme.
	 */
	public static boolean hasButtonOnTop(Level level, BlockPos pos) {
		BlockState above = level.getBlockState(pos.above());
		return above.getBlock() instanceof ElevatorButtonBlock && above.getValue(ElevatorButtonBlock.FACE) == AttachFace.FLOOR;
	}

	/** Chiamato a ogni tick dai blocchi dell'ascensore che scendono: chi ci sta sopra scende con loro. */
	public static void carryRidersDown(Level level, BlockPos pos, BlockState movedState, float progress, float step) {
		VoxelShape shape = movedState.getCollisionShape(level, pos);
		if (shape.isEmpty()) {
			return;
		}
		double top = pos.getY() + shape.max(Direction.Axis.Y) + (1.0 - progress);
		double previousTop = top + step;
		AABB area = new AABB(pos.getX(), top - 0.01, pos.getZ(), pos.getX() + 1, previousTop + 0.5, pos.getZ() + 1);
		for (Entity entity : level.getEntities((Entity) null, area, Elevator::canRide)) {
			double gap = entity.getBoundingBox().minY - top;
			if (gap > 0.0 && entity.getBoundingBox().minY <= previousTop + 0.3) {
				entity.move(MoverType.PISTON, new Vec3(0.0, -gap, 0.0));
				entity.resetFallDistance();
			}
		}
	}

	private static boolean canRide(Entity entity) {
		return !entity.isSpectator() && !entity.noPhysics && entity.getPistonPushReaction() != PushReaction.IGNORE_ENTITY;
	}
}
