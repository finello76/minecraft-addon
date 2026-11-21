package it.finello76.minecraft.addon.block;

import it.finello76.minecraft.addon.piston.Elevator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import org.jspecify.annotations.Nullable;

/**
 * Pulsante Su / Pulsante Giu': mandano la cabina vicina (entro 3 blocchi) al piano successivo sopra o sotto.
 * Si possono attaccare alla piattaforma della cabina (viaggiano con lei) oppure alla parete di ogni piano.
 */
public class ElevatorButtonBlock extends ButtonBlock {
	private final Direction direction;

	public ElevatorButtonBlock(Direction direction, BlockBehaviour.Properties properties) {
		super(BlockSetType.STONE, 20, properties);
		this.direction = direction;
	}

	@Override
	public void press(BlockState state, Level level, BlockPos pos, @Nullable Player player) {
		super.press(state, level, pos, player);
		if (level instanceof ServerLevel serverLevel) {
			Elevator.pressDirectionButton(serverLevel, pos, this.direction);
		}
	}

	@Override
	protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
		super.onPlace(state, level, pos, oldState, movedByPiston);
		// se viaggia con la cabina mentre e' premuto, il "rilascio" programmato resterebbe al piano di partenza
		if (!level.isClientSide() && movedByPiston && state.getValue(POWERED)) {
			level.scheduleTick(pos, this, 10);
		}
	}
}
