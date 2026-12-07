package it.finello76.minecraft.addon.arredamento;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/** L'albero di Natale gia' addobbato (palline, lucine che lampeggiano, stella in cima). Alto 3 blocchi, fa luce. */
public class AlberoDiNataleBlock extends TriploBlock {
	public AlberoDiNataleBlock(BlockBehaviour.Properties properties) {
		super(properties, Block.box(1, 0, 1, 15, 16, 15), Block.box(2, 0, 2, 14, 16, 14), Block.box(5, 0, 5, 11, 16, 11));
	}

	@Override
	public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
		// in creativa, rompendo un pezzo alto non deve uscire l'albero dal pezzo basso
		if (!level.isClientSide() && player.preventsBlockDrops() && state.getValue(PARTE) > 0) {
			BlockPos sotto = basso(state, pos);
			if (level.getBlockState(sotto).is(this)) {
				level.setBlock(sotto, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
			}
		}
		return super.playerWillDestroy(level, pos, state, player);
	}
}
