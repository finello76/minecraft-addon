package it.finello76.minecraft.addon.block;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;

/**
 * Super colla: per i pistoni (sia quelli normali sia quelli del mod) si comporta come un blocco di slime che
 * si attacca a TUTTO (anche al miele), e una struttura che contiene super colla puo' muovere fino a
 * {@link it.finello76.minecraft.addon.piston.Glue#GLUE_LIMIT} blocchi invece di 12.
 * Tutta la logica sta in {@link it.finello76.minecraft.addon.piston.Glue}.
 */
public class SuperGlueBlock extends Block {
	public SuperGlueBlock(BlockBehaviour.Properties properties) {
		super(properties);
	}
}
