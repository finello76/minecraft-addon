package it.finello76.minecraft.addon.arredamento;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Lo specchio non conserva niente: serve solo perche' il client possa disegnare i riflessi (SpecchioRenderer). */
public class SpecchioBlockEntity extends BlockEntity {
	public SpecchioBlockEntity(BlockPos pos, BlockState state) {
		super(Arredamento.SPECCHIO_BE, pos, state);
	}
}
