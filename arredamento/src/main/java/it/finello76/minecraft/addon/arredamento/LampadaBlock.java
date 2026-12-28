package it.finello76.minecraft.addon.arredamento;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Abat-jour e lampadario: un blocco solo, clic destro per accendere e spegnere. */
public class LampadaBlock extends MobileBlock implements Lampada {
	public LampadaBlock(BlockBehaviour.Properties properties, VoxelShape forma) {
		super(properties, forma);
		registerDefaultState(defaultBlockState().setValue(ACCESA, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(ACCESA);
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
		if (!level.isClientSide()) {
			boolean accesa = !state.getValue(ACCESA);
			Lampada.accendi(level, pos, state, accesa);
			Lampada.click(level, pos, accesa);
		}
		return InteractionResult.SUCCESS;
	}

	// accesa: lucine intorno per una luce piu' forte (vedi LuceDiffusa)
	@Override
	protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
		super.onPlace(state, level, pos, oldState, movedByPiston);
		LuceDiffusa.cambiata(level, pos, oldState, state);
	}

	@Override
	protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
		super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
		if (state.getValue(ACCESA)) {
			LuceDiffusa.tolta(level, pos);
		}
	}
}
