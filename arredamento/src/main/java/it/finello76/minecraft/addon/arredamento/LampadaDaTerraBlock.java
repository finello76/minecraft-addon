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
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.BlockHitResult;

/** Lampada da terra alta 2 blocchi: palo sotto, paralume sopra (la luce esce da sopra). */
public class LampadaDaTerraBlock extends DoppioBlock implements Lampada {
	public LampadaDaTerraBlock(BlockBehaviour.Properties properties) {
		super(properties,
			net.minecraft.world.phys.shapes.Shapes.or(Block.box(4, 0, 4, 12, 2, 12), Block.box(7, 2, 7, 9, 16, 9)),
			net.minecraft.world.phys.shapes.Shapes.or(Block.box(7, 0, 7, 9, 6, 9), Block.box(3, 6, 3, 13, 15, 13)));
		registerDefaultState(defaultBlockState().setValue(ACCESA, false));
	}

	/** Solo il paralume (meta' alta) fa luce. */
	public static int luce(BlockState state) {
		return state.getValue(HALF) == DoubleBlockHalf.UPPER ? Lampada.luce(state) : 0;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(ACCESA);
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
		if (!level.isClientSide()) {
			BlockPos basso = basso(state, pos);
			BlockState s = level.getBlockState(basso);
			if (s.is(this)) {
				boolean accesa = !s.getValue(ACCESA);
				Lampada.accendi(level, basso, s, accesa); // la meta' alta copia da sola
				Lampada.click(level, pos, accesa);
			}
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
			LuceDiffusa.tolta(level, basso(state, pos).above());
		}
	}
}
