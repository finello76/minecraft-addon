package it.finello76.minecraft.addon.pirata;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Un mucchio di monete (d'oro, di bronzo o di rame): si piazza per bellezza, e nel baule del tesoro vale quante monete ci sono. */
public class BloccoDiMoneteBlock extends Block {
	private final Valuta valuta;
	private final int monete;
	private final VoxelShape forma;

	public BloccoDiMoneteBlock(final Valuta valuta, final int monete, final VoxelShape forma, final BlockBehaviour.Properties properties) {
		super(properties);
		this.valuta = valuta;
		this.monete = monete;
		this.forma = forma;
	}

	public Valuta valuta() {
		return this.valuta;
	}

	public int monete() {
		return this.monete;
	}

	@Override
	protected VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext context) {
		return this.forma;
	}
}
