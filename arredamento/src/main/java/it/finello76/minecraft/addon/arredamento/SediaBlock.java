package it.finello76.minecraft.addon.arredamento;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Sedia: clic destro per sedersi, accovacciati per alzarti. Lo schienale sta dietro (a sud nel modello). */
public class SediaBlock extends MobileBlock implements Sedile {
	/** Deve restare uguale alle scatole del modello in tools/GenArredamento.java (le gambe bastano come seduta). */
	static final VoxelShape FORMA = Shapes.or(
		Block.box(2, 0, 2, 14, 10, 14),
		Block.box(2, 10, 12, 14, 16, 14));

	public SediaBlock(BlockBehaviour.Properties properties) {
		super(properties, FORMA);
	}

	@Override
	public double altezzaSeduta() {
		return 0.6;
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
		return Seduta.siedi(level, pos, player, altezzaSeduta(), state.getValue(FACING));
	}
}
