package it.finello76.minecraft.addon.piston;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.PushReaction;
import org.jspecify.annotations.Nullable;

/**
 * Copia del {@code PistonStructureResolver} vanilla (Minecraft 26.3) con in piu':
 * <ul>
 *   <li>la super colla (si attacca a tutto e alza il limite da 12 a 64 blocchi);</li>
 *   <li>la modalita' "delicata": torce, redstone, leve, binari... appoggiati ai blocchi spostati vengono
 *       spostati insieme a loro invece di rompersi.</li>
 * </ul>
 */
public class SuperStructureResolver {
	/** Numero massimo di oggetti "appoggiati" che il pistone delicato si porta dietro in una spinta. */
	private static final int MAX_ATTACHED = 64;

	private final Level level;
	/** Posizione del pistone; null se il blocco si sposta da solo ({@link #forStickyCube}). */
	private final @Nullable BlockPos pistonPos;
	private final boolean extending;
	private final BlockPos startPos;
	private final Direction pushDirection;
	private final Direction pistonDirection;
	private final boolean gentle;
	/** Ascensore: la colla attacca solo cabina/colla/slime/miele, non le pareti o il pavimento. */
	private final boolean platformOnly;
	/** Cubo appiccicoso che si sposta da solo (null negli altri casi) e la sua faccia appiccicosa. */
	private final @Nullable BlockPos cubePos;
	private final @Nullable Direction cubeFront;
	private final List<BlockPos> toPush = new ArrayList<>();
	private final List<BlockPos> toDestroy = new ArrayList<>();
	private final List<BlockPos> attached = new ArrayList<>();
	private int limit = Glue.NORMAL_LIMIT;

	public SuperStructureResolver(Level level, BlockPos pistonPos, Direction direction, boolean extending, boolean gentle) {
		this(level, pistonPos, direction, extending, gentle, false);
	}

	public SuperStructureResolver(
		Level level, BlockPos pistonPos, Direction direction, boolean extending, boolean gentle, boolean platformOnly
	) {
		this.cubePos = null;
		this.cubeFront = null;
		this.platformOnly = platformOnly;
		this.level = level;
		this.pistonPos = pistonPos;
		this.pistonDirection = direction;
		this.extending = extending;
		this.gentle = gentle;
		if (extending) {
			this.pushDirection = direction;
			this.startPos = pistonPos.relative(direction);
		} else {
			this.pushDirection = direction.getOpposite();
			this.startPos = pistonPos.relative(direction, 2);
		}
	}

	/**
	 * Cubo appiccicoso che si sposta da solo di un blocco in {@code direction}: non c'e' un pistone dietro di lui.
	 * Si porta dietro il blocco davanti alla faccia {@code front} e la colla, lo slime o il miele che lo toccano.
	 */
	public static SuperStructureResolver forStickyCube(Level level, BlockPos cubePos, Direction front, Direction direction) {
		return new SuperStructureResolver(level, cubePos, front, direction);
	}

	private SuperStructureResolver(Level level, BlockPos cubePos, Direction cubeFront, Direction direction) {
		this.level = level;
		this.pistonPos = null;
		this.pistonDirection = direction;
		this.pushDirection = direction;
		this.extending = true;
		this.startPos = cubePos;
		this.gentle = true;
		this.platformOnly = false;
		this.cubePos = cubePos;
		this.cubeFront = cubeFront;
	}

	public boolean resolve() {
		this.attached.clear();
		if (this.gentle && this.resolveRider()) {
			return true;
		}

		this.limit = Glue.NORMAL_LIMIT;
		boolean ok = this.resolveOnce();
		if (!ok) {
			// Secondo tentativo con il limite alto: valido solo se nella struttura c'e' della super colla.
			this.limit = Glue.GLUE_LIMIT;
			ok = this.resolveOnce() && Glue.containsGlue(this.level, this.toPush);
			this.limit = Glue.NORMAL_LIMIT;
		}

		if (!ok) {
			return false;
		}

		if (this.gentle) {
			this.collectAttachments();
		}

		return true;
	}

	// ---------------------------------------------------------------- logica vanilla

	private boolean resolveOnce() {
		this.toPush.clear();
		this.toDestroy.clear();
		BlockState nextState = this.level.getBlockState(this.startPos);
		if (!isPushable(nextState, this.level, this.startPos, this.pushDirection, false, this.pistonDirection)) {
			if (this.extending && nextState.getPistonPushReaction() == PushReaction.POPPED) {
				this.toDestroy.add(this.startPos);
				return true;
			}
			return false;
		}

		if (!this.addBlockLine(this.startPos, this.pushDirection)) {
			return false;
		}

		for (int i = 0; i < this.toPush.size(); i++) {
			BlockPos pos = this.toPush.get(i);
			if (this.isSticky(pos) && !this.addBranchingBlocks(pos)) {
				return false;
			}
		}

		return true;
	}

	private boolean addBlockLine(BlockPos start, Direction direction) {
		BlockState nextState = this.level.getBlockState(start);
		if (nextState.isAir()) {
			return true;
		}
		if (!isPushable(nextState, this.level, start, this.pushDirection, false, direction)) {
			return true;
		}
		if (start.equals(this.pistonPos)) {
			return true;
		}
		if (this.toPush.contains(start)) {
			return true;
		}

		int blockCount = 1;
		if (blockCount + this.toPush.size() > this.limit) {
			return false;
		}

		// Ascensore che scende: la colonna di blocchi appoggiata sopra la piattaforma viene portata giu' tutta
		// (in salita la spinge gia' la logica normale qui sotto). Pareti e pavimento non sono "sopra", quindi restano.
		boolean carryLoad = this.carriesLoadOnTop();
		while (carryLoad || this.isSticky(start.relative(this.pushDirection.getOpposite(), blockCount - 1))) {
			BlockPos previousPos = start.relative(this.pushDirection.getOpposite(), blockCount - 1);
			BlockPos pos = start.relative(this.pushDirection.getOpposite(), blockCount);
			BlockState previousState = nextState;
			nextState = this.level.getBlockState(pos);
			if (nextState.isAir()
				|| carryLoad && this.toPush.contains(pos)
				|| !carryLoad && !this.canStick(previousPos, previousState, pos, nextState)
				|| !isPushable(nextState, this.level, pos, this.pushDirection, false, this.pushDirection.getOpposite())
				|| pos.equals(this.pistonPos)) {
				break;
			}

			if (++blockCount + this.toPush.size() > this.limit) {
				return false;
			}
		}

		int blocksAdded = 0;
		for (int i = blockCount - 1; i >= 0; i--) {
			this.toPush.add(start.relative(this.pushDirection.getOpposite(), i));
			blocksAdded++;
		}

		int i = 1;
		while (true) {
			BlockPos pos = start.relative(this.pushDirection, i);
			int collisionPos = this.toPush.indexOf(pos);
			if (collisionPos > -1) {
				this.reorderListAtCollision(blocksAdded, collisionPos);
				for (int j = 0; j <= collisionPos + blocksAdded; j++) {
					BlockPos blockPos = this.toPush.get(j);
					if (this.isSticky(blockPos) && !this.addBranchingBlocks(blockPos)) {
						return false;
					}
				}
				return true;
			}

			nextState = this.level.getBlockState(pos);
			if (nextState.isAir()) {
				return true;
			}
			if (!isPushable(nextState, this.level, pos, this.pushDirection, true, this.pushDirection) || pos.equals(this.pistonPos)) {
				return false;
			}
			if (nextState.getPistonPushReaction() == PushReaction.POPPED) {
				this.toDestroy.add(pos);
				return true;
			}
			if (this.toPush.size() >= this.limit) {
				return false;
			}

			this.toPush.add(pos);
			blocksAdded++;
			i++;
		}
	}

	private void reorderListAtCollision(int blocksAdded, int collisionPos) {
		List<BlockPos> head = new ArrayList<>(this.toPush.subList(0, collisionPos));
		List<BlockPos> lastLineAdded = new ArrayList<>(this.toPush.subList(this.toPush.size() - blocksAdded, this.toPush.size()));
		List<BlockPos> collisionToLine = new ArrayList<>(this.toPush.subList(collisionPos, this.toPush.size() - blocksAdded));
		this.toPush.clear();
		this.toPush.addAll(head);
		this.toPush.addAll(lastLineAdded);
		this.toPush.addAll(collisionToLine);
	}

	private boolean addBranchingBlocks(BlockPos fromPos) {
		BlockState fromState = this.level.getBlockState(fromPos);
		for (Direction direction : Direction.values()) {
			if (direction.getAxis() != this.pushDirection.getAxis()) {
				BlockPos neighbourPos = fromPos.relative(direction);
				BlockState neighbourState = this.level.getBlockState(neighbourPos);
				boolean sticks = this.canStick(neighbourPos, neighbourState, fromPos, fromState)
					|| this.platformOnly && Glue.isSticky(fromState) && Elevator.hasButtonOnTop(this.level, neighbourPos);
				if (sticks && !this.addBlockLine(neighbourPos, direction)) {
					return false;
				}
			}
		}
		return true;
	}

	/** Piattaforma dell'ascensore che scende: i blocchi appoggiati sopra vengono tirati giu' con lei. */
	private boolean carriesLoadOnTop() {
		return this.platformOnly && this.pushDirection == Direction.DOWN;
	}

	private boolean isSticky(BlockPos pos) {
		return pos.equals(this.cubePos) || Glue.isSticky(this.level.getBlockState(pos));
	}

	private boolean canStick(BlockPos posA, BlockState a, BlockPos posB, BlockState b) {
		if (posA.equals(this.cubePos)) {
			return this.sticksToCube(posB, b);
		}
		if (posB.equals(this.cubePos)) {
			return this.sticksToCube(posA, a);
		}
		return this.platformOnly ? Glue.canStickOnPlatform(a, b) : Glue.canStickToEachOther(a, b);
	}

	/** Il cubo tira solo il blocco davanti alla faccia verde (non pareti e pavimento), piu' colla, slime e miele da ogni lato. */
	private boolean sticksToCube(BlockPos pos, BlockState state) {
		return pos.equals(this.cubePos.relative(this.cubeFront)) || Glue.isSticky(state) && !Glue.isCabin(state);
	}

	/** Come {@link PistonBaseBlock#isPushable}, che (tramite mixin) sa gia' che i super pistoni estesi non si muovono. */
	public static boolean isPushable(BlockState state, Level level, BlockPos pos, Direction direction, boolean allowDestroyable, Direction connectionDirection) {
		return PistonBaseBlock.isPushable(state, level, pos, direction, allowDestroyable, connectionDirection);
	}

	// ---------------------------------------------------------------- modalita' delicata

	/**
	 * Oggetto fragile appoggiato direttamente sulla faccia del pistone (es. torcia sopra un pistone rivolto in alto):
	 * quando il pistone si estende l'oggetto viene sollevato dalla testa, quando si ritrae torna sulla base.
	 * Se non c'e' posto dove metterlo si comporta come il pistone normale.
	 */
	private boolean resolveRider() {
		BlockState state = this.level.getBlockState(this.startPos);
		if (!Attachments.isFragile(state, this.level, this.startPos)) {
			return false;
		}
		Direction supportDir = Attachments.supportDirection(state);
		// estende: l'oggetto e' attaccato alla base; ritrae: e' attaccato alla testa (tra lui e la base)
		BlockPos expectedSupport = this.extending ? this.pistonPos : this.pistonPos.relative(this.pistonDirection);
		if (supportDir == null || !this.startPos.relative(supportDir).equals(expectedSupport)) {
			return false;
		}

		this.toPush.clear();
		this.toDestroy.clear();
		BlockPos dest = this.startPos.relative(this.pushDirection);
		if (!this.canMoveInto(dest, Set.of(), Set.of())) {
			return false;
		}
		this.attached.add(this.startPos);
		if (!this.level.getBlockState(dest).isAir()) {
			this.toDestroy.add(dest);
		}
		return true;
	}

	/** Usato quando il pistone si ritrae: c'e' un oggetto fragile attaccato alla testa da riportare sulla base? */
	public static boolean hasRiderOnHead(Level level, BlockPos pistonPos, Direction direction) {
		BlockPos riderPos = pistonPos.relative(direction, 2);
		BlockState state = level.getBlockState(riderPos);
		if (!Attachments.isFragile(state, level, riderPos)) {
			return false;
		}
		Direction supportDir = Attachments.supportDirection(state);
		return supportDir != null && riderPos.relative(supportDir).equals(pistonPos.relative(direction));
	}

	/**
	 * Cerca gli oggetti "fragili" (torce, polvere di redstone, ripetitori, leve, pulsanti, binari, fiori...) che
	 * sono appoggiati ai blocchi spostati e li aggiunge alla lista {@link #attached}, cosi' vengono spostati
	 * insieme al loro supporto invece di rompersi. Se un oggetto non ha spazio dove andare, si comporta come in vanilla.
	 */
	private void collectAttachments() {
		Set<BlockPos> moving = new HashSet<>(this.toPush);
		List<BlockPos> candidates = new ArrayList<>();
		Map<BlockPos, BlockPos> supportOf = new HashMap<>();
		Set<BlockPos> seen = new HashSet<>(this.toPush);
		Deque<BlockPos> queue = new ArrayDeque<>(this.toPush);

		while (!queue.isEmpty() && candidates.size() < MAX_ATTACHED) {
			BlockPos support = queue.poll();
			for (Direction dir : Direction.values()) {
				BlockPos pos = support.relative(dir);
				if (seen.contains(pos) || pos.equals(this.pistonPos)) {
					continue;
				}
				BlockState state = this.level.getBlockState(pos);
				if (!Attachments.isFragile(state, this.level, pos)) {
					continue;
				}
				Direction supportDir = Attachments.supportDirection(state);
				if (supportDir == null || !pos.relative(supportDir).equals(support)) {
					continue;
				}
				seen.add(pos);
				candidates.add(pos);
				supportOf.put(pos, support);
				queue.add(pos);
				if (candidates.size() >= MAX_ATTACHED) {
					break;
				}
			}
		}

		if (candidates.isEmpty()) {
			return;
		}

		// Tiene solo gli oggetti che hanno un posto libero dove arrivare e il cui supporto si muove davvero.
		Set<BlockPos> accepted = new LinkedHashSet<>(candidates);
		boolean changed = true;
		while (changed) {
			changed = false;
			Iterator<BlockPos> it = accepted.iterator();
			while (it.hasNext()) {
				BlockPos pos = it.next();
				BlockPos support = supportOf.get(pos);
				boolean supportMoves = moving.contains(support) || accepted.contains(support);
				if (!supportMoves || !this.canMoveInto(pos.relative(this.pushDirection), moving, accepted)) {
					it.remove();
					changed = true;
				}
			}
		}

		for (BlockPos pos : candidates) {
			if (accepted.contains(pos)) {
				this.attached.add(pos);
				this.toDestroy.remove(pos);
			}
		}

		// Erba, neve, fiori... che occupano il posto dove arriva un oggetto spostato vengono rotti (come fa il pistone vanilla).
		for (BlockPos pos : this.attached) {
			BlockPos dest = pos.relative(this.pushDirection);
			if (!moving.contains(dest) && !accepted.contains(dest) && !this.toDestroy.contains(dest) && !this.level.getBlockState(dest).isAir()) {
				this.toDestroy.add(dest);
			}
		}
	}

	private boolean canMoveInto(BlockPos dest, Set<BlockPos> moving, Set<BlockPos> accepted) {
		if (dest.equals(this.pistonPos)) {
			return false;
		}
		if (dest.getY() < this.level.getMinY() || dest.getY() > this.level.getMaxY() || !this.level.getWorldBorder().isWithinBounds(dest)) {
			return false;
		}
		if (moving.contains(dest) || accepted.contains(dest) || this.toDestroy.contains(dest)) {
			return true;
		}
		BlockState state = this.level.getBlockState(dest);
		if (state.isAir()) {
			return true;
		}
		if (state.hasBlockEntity()) {
			return false;
		}
		return state.canBeReplaced() || state.getPistonPushReaction() == PushReaction.POPPED;
	}

	// ---------------------------------------------------------------- risultati

	public Direction getPushDirection() {
		return this.pushDirection;
	}

	public Direction getPistonDirection() {
		return this.pistonDirection;
	}

	public boolean isExtending() {
		return this.extending;
	}

	public List<BlockPos> getToPush() {
		return this.toPush;
	}

	public List<BlockPos> getToDestroy() {
		return this.toDestroy;
	}

	/** Oggetti appoggiati spostati dal pistone delicato, in ordine "prima il supporto, poi l'oggetto". */
	public List<BlockPos> getAttached() {
		return this.attached;
	}

	/** Tutte le posizioni lette o modificate da questa spinta (blocchi spostati + rotti). */
	public Set<BlockPos> touchedPositions() {
		Set<BlockPos> set = new HashSet<>(this.toPush);
		set.addAll(this.attached);
		set.addAll(this.toDestroy);
		return set;
	}

	public List<BlockPos> movingPositions() {
		List<BlockPos> list = new ArrayList<>(this.toPush);
		list.addAll(this.attached);
		return list;
	}

	/**
	 * Controlla che piu' bracci dello stesso pistone non si pestino i piedi: nessun blocco puo' essere spostato
	 * da due bracci e due blocchi non possono finire nella stessa posizione.
	 *
	 * @param heads posizioni in cui compariranno le teste dei bracci (una per resolver, nello stesso ordine), o vuoto
	 */
	public static boolean compatible(List<SuperStructureResolver> resolvers, List<BlockPos> heads) {
		Map<BlockPos, SuperStructureResolver> claimed = new HashMap<>();
		for (SuperStructureResolver r : resolvers) {
			for (BlockPos pos : r.touchedPositions()) {
				if (claimed.putIfAbsent(pos, r) != null) {
					return false;
				}
			}
		}

		Set<BlockPos> destinations = new HashSet<>();
		for (int i = 0; i < heads.size(); i++) {
			BlockPos head = heads.get(i);
			SuperStructureResolver owner = claimed.get(head);
			if (!destinations.add(head) || owner != null && owner != resolvers.get(i)) {
				return false;
			}
		}

		for (SuperStructureResolver r : resolvers) {
			for (BlockPos pos : r.movingPositions()) {
				BlockPos dest = pos.relative(r.getPushDirection());
				SuperStructureResolver owner = claimed.get(dest);
				if (!destinations.add(dest) || owner != null && owner != r) {
					return false;
				}
			}
		}

		return true;
	}
}
