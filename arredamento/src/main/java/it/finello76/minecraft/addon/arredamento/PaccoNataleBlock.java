package it.finello76.minecraft.addon.arredamento;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Pacco postale di cartone alto 3 blocchi con l'etichetta della posta. Quando lo rompi (in qualunque pezzo), al suo
 * posto c'e' un albero di Natale gia' addobbato. Il pacco in se' non lascia niente: il regalo e' l'albero.
 */
public class PaccoNataleBlock extends TriploBlock {
	public PaccoNataleBlock(BlockBehaviour.Properties properties) {
		super(properties);
	}

	@Override
	public void destroy(LevelAccessor level, BlockPos pos, BlockState state) {
		super.destroy(level, pos, state);
		if (level instanceof ServerLevel server) {
			apri(server, basso(state, pos), state);
		}
	}

	/** Al posto del pacco (gia' tolto) mette l'albero, girato come il pacco. */
	public static boolean apri(ServerLevel level, BlockPos basso, BlockState pacco) {
		boolean fatto = TriploBlock.costruisci(level, basso,
			Arredamento.ALBERO_DI_NATALE.defaultBlockState().setValue(FACING, pacco.getValue(FACING)));
		if (fatto) {
			level.playSound(null, basso.above(), SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 0.8F, 1.2F);
			level.playSound(null, basso.above(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.5F, 1.0F);
			level.sendParticles(ParticleTypes.HAPPY_VILLAGER, basso.getX() + 0.5, basso.getY() + 1.5, basso.getZ() + 0.5, 30, 0.8, 1.2, 0.8, 0.0);
			level.sendParticles(ParticleTypes.SNOWFLAKE, basso.getX() + 0.5, basso.getY() + 2.5, basso.getZ() + 0.5, 25, 0.8, 1.0, 0.8, 0.02);
		}
		return fatto;
	}
}
