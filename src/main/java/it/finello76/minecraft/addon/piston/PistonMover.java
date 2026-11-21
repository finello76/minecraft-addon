package it.finello76.minecraft.addon.piston;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.piston.MovingPistonBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.PistonType;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.redstone.ExperimentalRedstoneUtils;
import net.minecraft.world.level.redstone.Orientation;
import org.jspecify.annotations.Nullable;

/**
 * Esegue lo spostamento calcolato da uno o piu' {@link SuperStructureResolver} (uno per braccio).
 * E' la versione "multi-braccio" di {@code PistonBaseBlock.moveBlocks} di Minecraft 26.3.
 */
public final class PistonMover {
	private PistonMover() {
	}

	/**
	 * @param headFactory se estende: crea lo stato della testa per ogni direzione di braccio; se ritrae: null
	 * @param headBlock   blocco della testa (per gli aggiornamenti ai vicini), null se non ci sono teste
	 * @param elevator    true se a muoversi e' l'ascensore (chi sta sopra viene portato anche in discesa)
	 */
	public static void move(
		Level level,
		BlockPos pistonPos,
		List<SuperStructureResolver> resolvers,
		boolean extending,
		@Nullable Function<Direction, BlockState> headFactory,
		@Nullable Block headBlock,
		boolean elevator
	) {
		Map<BlockPos, BlockState> original = new HashMap<>();
		Map<BlockPos, BlockState> deleteAfterMove = new HashMap<>();
		for (SuperStructureResolver r : resolvers) {
			for (BlockPos pos : r.movingPositions()) {
				BlockState state = level.getBlockState(pos);
				original.put(pos, state);
				deleteAfterMove.put(pos, state);
			}
		}

		// 0) toglie "in silenzio" gli oggetti appoggiati che viaggiano col pistone delicato (flag 82 = niente
		//    aggiornamenti di forma): altrimenti, quando il blocco sotto diventa "in movimento", l'oggetto si
		//    staccherebbe e cadrebbe come oggetto (oltre a essere spostato = duplicato).
		for (SuperStructureResolver r : resolvers) {
			List<BlockPos> attached = r.getAttached();
			for (int i = attached.size() - 1; i >= 0; i--) {
				level.setBlock(attached.get(i), Blocks.AIR.defaultBlockState(), 82);
			}
		}

		// 1) rompe i blocchi fragili sulla strada (come il pistone vanilla)
		List<BlockPos> destroyedPos = new ArrayList<>();
		List<BlockState> destroyedState = new ArrayList<>();
		List<Orientation> destroyedOrientation = new ArrayList<>();
		for (SuperStructureResolver r : resolvers) {
			Orientation orientation = ExperimentalRedstoneUtils.initialOrientation(level, r.getPushDirection(), null);
			List<BlockPos> toDestroy = r.getToDestroy();
			for (int i = toDestroy.size() - 1; i >= 0; i--) {
				BlockPos pos = toDestroy.get(i);
				BlockState state = level.getBlockState(pos);
				BlockEntity blockEntity = state.hasBlockEntity() ? level.getBlockEntity(pos) : null;
				Block.dropResources(state, level, pos, blockEntity);
				if (!state.is(BlockTags.FIRE) && level.isClientSide()) {
					level.levelEvent(2001, pos, Block.getId(state));
				}
				level.setBlock(pos, Blocks.AIR.defaultBlockState(), 18);
				level.gameEvent(GameEvent.BLOCK_DESTROY, pos, GameEvent.Context.of(state));
				destroyedPos.add(pos);
				destroyedState.add(state);
				destroyedOrientation.add(orientation);
			}
		}

		// 2) mette i blocchi "in movimento" nella posizione di arrivo: prima i blocchi spinti, poi le teste,
		//    infine gli oggetti appoggiati. Le animazioni finiscono nello stesso ordine, quindi il supporto
		//    (blocco o testa) torna un blocco vero prima dell'oggetto che ci sta sopra, che cosi' non si stacca.
		for (SuperStructureResolver r : resolvers) {
			List<BlockPos> toPush = r.getToPush();
			for (int i = toPush.size() - 1; i >= 0; i--) {
				placeMoving(level, toPush.get(i), original.get(toPush.get(i)), r, extending, elevator, deleteAfterMove);
			}
		}

		if (extending && headFactory != null) {
			for (SuperStructureResolver r : resolvers) {
				Direction direction = r.getPistonDirection();
				BlockPos armPos = pistonPos.relative(direction);
				BlockState moving = Blocks.MOVING_PISTON
					.defaultBlockState()
					.setValue(MovingPistonBlock.FACING, direction)
					.setValue(MovingPistonBlock.TYPE, PistonType.STICKY);
				deleteAfterMove.remove(armPos);
				level.setBlock(armPos, moving, 324);
				level.setBlockEntity(MovingPistonBlock.newMovingBlockEntity(armPos, moving, headFactory.apply(direction), direction, true, true));
			}
		}

		for (SuperStructureResolver r : resolvers) {
			for (BlockPos pos : r.getAttached()) {
				placeMoving(level, pos, original.get(pos), r, extending, elevator, deleteAfterMove);
			}
		}

		// 4) svuota le posizioni lasciate libere
		BlockState air = Blocks.AIR.defaultBlockState();
		for (BlockPos pos : deleteAfterMove.keySet()) {
			level.setBlock(pos, air, 82);
		}
		for (Map.Entry<BlockPos, BlockState> entry : deleteAfterMove.entrySet()) {
			BlockPos pos = entry.getKey();
			entry.getValue().updateIndirectNeighbourShapes(level, pos, 2);
			air.updateNeighbourShapes(level, pos, 2);
			air.updateIndirectNeighbourShapes(level, pos, 2);
		}

		// 5) avvisa i vicini
		for (int i = 0; i < destroyedPos.size(); i++) {
			BlockPos pos = destroyedPos.get(i);
			BlockState state = destroyedState.get(i);
			if (level instanceof ServerLevel serverLevel) {
				state.affectNeighborsAfterRemoval(serverLevel, pos, false);
			}
			state.updateIndirectNeighbourShapes(level, pos, 2);
			level.updateNeighborsAt(pos, state.getBlock(), destroyedOrientation.get(i));
		}
		for (SuperStructureResolver r : resolvers) {
			Orientation orientation = ExperimentalRedstoneUtils.initialOrientation(level, r.getPushDirection(), null);
			for (BlockPos pos : r.movingPositions()) {
				level.updateNeighborsAt(pos, original.get(pos).getBlock(), orientation);
			}
			if (extending && headBlock != null) {
				level.updateNeighborsAt(pistonPos.relative(r.getPistonDirection()), headBlock, orientation);
			}
		}
	}

	private static void placeMoving(
		Level level,
		BlockPos from,
		BlockState movedState,
		SuperStructureResolver r,
		boolean extending,
		boolean elevator,
		Map<BlockPos, BlockState> deleteAfterMove
	) {
		BlockPos dest = from.relative(r.getPushDirection());
		deleteAfterMove.remove(dest);
		BlockState moving = Blocks.MOVING_PISTON.defaultBlockState().setValue(MovingPistonBlock.FACING, r.getPistonDirection());
		level.setBlock(dest, moving, 324);
		BlockEntity blockEntity = MovingPistonBlock.newMovingBlockEntity(dest, moving, movedState, r.getPistonDirection(), extending, false);
		if (elevator) {
			((ElevatorMovingBlock) blockEntity).superpistoni$setElevator(true);
		}
		level.setBlockEntity(blockEntity);
	}
}
