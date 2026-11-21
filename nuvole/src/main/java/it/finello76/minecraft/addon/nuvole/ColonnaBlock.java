package it.finello76.minecraft.addon.nuvole;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Un pezzo di colonna greca di marmo. Una colonna si fa impilando: base, tanti fusti, capitello. Sopra ai capitelli va la
 * trabeazione. Le forme qui corrispondono ai modelli scritti da tools/GenNuvole.java (se cambi uno, cambia anche l'altro).
 */
public class ColonnaBlock extends Block {
	public enum Pezzo {
		BASE, FUSTO, CAPITELLO
	}

	private final VoxelShape forma;

	public ColonnaBlock(final Pezzo pezzo, final Properties properties) {
		super(properties);
		this.forma = forma(pezzo);
	}

	public static VoxelShape forma(final Pezzo pezzo) {
		return switch (pezzo) {
			// plinto quadrato + toro rotondo + inizio del fusto
			case BASE -> Shapes.or(Block.box(0, 0, 0, 16, 4, 16), tondo(1, 4, 7), tondo(2, 7, 16));
			// fusto rotondo (diametro 12) con le scanalature disegnate nella texture
			case FUSTO -> tondo(2, 0, 16);
			// collarino del fusto + echino che si allarga + abaco quadrato con le volute
			case CAPITELLO -> Shapes.or(tondo(2, 0, 6), tondo(1, 6, 10), Block.box(0, 10, 0, 16, 16, 16));
		};
	}

	/** Un "cilindro" fatto con 3 scatole a croce: margine m dal bordo del blocco, da y1 a y2. */
	private static VoxelShape tondo(final double m, final double y1, final double y2) {
		return Shapes.or(
			Block.box(m + 1, y1, m + 1, 16 - m - 1, y2, 16 - m - 1),
			Block.box(m, y1, m + 2, 16 - m, y2, 16 - m - 2),
			Block.box(m + 2, y1, m, 16 - m - 2, y2, 16 - m));
	}

	@Override
	protected VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext context) {
		return this.forma;
	}
}
