package it.finello76.minecraft.addon.block;

import it.finello76.minecraft.addon.piston.Elevator;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/**
 * Piano dell'ascensore: va nella parete del vano, 1 blocco sopra la cabina quando e' ferma a quel piano.
 * Chiama la cabina quando riceve un segnale redstone (pulsante, leva, piastra...) o quando ci clicchi sopra.
 * Resta acceso finche' la cabina non arriva.
 */
public class ElevatorFloorBlock extends Block {
	public static final BooleanProperty CALLED = BooleanProperty.create("chiamata");
	public static final BooleanProperty POWERED = BlockStateProperties.POWERED;

	public ElevatorFloorBlock(BlockBehaviour.Properties properties) {
		super(properties);
		this.registerDefaultState(this.stateDefinition.any().setValue(CALLED, false).setValue(POWERED, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(CALLED, POWERED);
	}

	@Override
	protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, @Nullable Orientation orientation, boolean movedByPiston) {
		if (!(level instanceof ServerLevel serverLevel)) {
			return;
		}
		boolean powered = level.hasNeighborSignal(pos);
		if (powered != state.getValue(POWERED)) {
			level.setBlock(pos, state.setValue(POWERED, powered), Block.UPDATE_CLIENTS);
			if (powered) {
				Elevator.call(serverLevel, pos);
			}
		}
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
		if (level instanceof ServerLevel serverLevel) {
			Elevator.call(serverLevel, pos);
		}
		return InteractionResult.SUCCESS;
	}
}
