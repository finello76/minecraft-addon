package it.finello76.minecraft.addon.arredamento;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/**
 * Interruttore della luce da muro: accende (o spegne) tutte le lampade della stanza, cioe' quelle entro {@link #RAGGIO}
 * blocchi di lato e {@link #RAGGIO_SU} in altezza. La levetta su = luci accese.
 */
public class InterruttoreBlock extends MobileBlock {
	public static final int RAGGIO = 8;
	public static final int RAGGIO_SU = 4;

	public InterruttoreBlock(BlockBehaviour.Properties properties) {
		super(properties, Block.box(5, 4, 15, 11, 12, 16));
		registerDefaultState(defaultBlockState().setValue(Lampada.ACCESA, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(Lampada.ACCESA);
	}

	@Override
	public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
		// si attacca al muro cliccato; cliccando per terra guarda verso di te
		Direction faccia = context.getClickedFace();
		Direction verso = faccia.getAxis().isHorizontal() ? faccia : context.getHorizontalDirection().getOpposite();
		return defaultBlockState().setValue(FACING, verso);
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
		if (!level.isClientSide()) {
			boolean accese = !state.getValue(Lampada.ACCESA);
			level.setBlock(pos, state.setValue(Lampada.ACCESA, accese), Block.UPDATE_ALL);
			Lampada.click(level, pos, accese);
			accendiStanza(level, pos, accese);
		}
		return InteractionResult.SUCCESS;
	}

	/** Accende o spegne tutte le lampade vicine; restituisce quante ne ha cambiate. */
	public static int accendiStanza(Level level, BlockPos centro, boolean accese) {
		int cambiate = 0;
		for (BlockPos p : BlockPos.betweenClosed(centro.offset(-RAGGIO, -RAGGIO_SU, -RAGGIO), centro.offset(RAGGIO, RAGGIO_SU, RAGGIO))) {
			BlockState s = level.getBlockState(p);
			if (s.getBlock() instanceof Lampada && s.getValue(Lampada.ACCESA) != accese) {
				Lampada.accendi(level, p.immutable(), s, accese);
				cambiate++;
			}
		}
		return cambiate;
	}
}
