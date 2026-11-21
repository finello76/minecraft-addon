package it.finello76.minecraft.addon.nuvole;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Il cubo delle nuvole: morbido (cadendoci sopra non ci si fa male) e ogni tanto perde un ciuffetto di nuvola dai lati
 * scoperti, cosi' sembra che fluttui. Le classi interne sono la lastra e gli scalini di nuvola, morbidi uguali.
 */
public class NuvolaBlock extends Block {
	public NuvolaBlock(final Properties properties) {
		super(properties);
	}

	@Override
	public void fallOn(final Level level, final BlockState state, final BlockPos pos, final Entity entity, final double fallDistance) {
		atterraggioMorbido(level, entity, fallDistance);
	}

	@Override
	public void animateTick(final BlockState state, final Level level, final BlockPos pos, final RandomSource random) {
		ciuffo(level, pos, random);
	}

	/** Sulle nuvole si atterra senza farsi male. */
	static void atterraggioMorbido(final Level level, final Entity entity, final double fallDistance) {
		entity.causeFallDamage(fallDistance, 0.0F, level.damageSources().fall());
	}

	/** Un ciuffetto di nuvola che si stacca piano piano da un lato scoperto (ogni tanto, non da tutti i blocchi insieme). */
	static void ciuffo(final Level level, final BlockPos pos, final RandomSource random) {
		if (random.nextInt(4) != 0) {
			return;
		}
		Direction lato = Direction.getRandom(random);
		if (lato == Direction.UP || level.getBlockState(pos.relative(lato)).isSolidRender()) {
			return;
		}
		Direction.Axis asse = lato.getAxis();
		double fuori = 0.5 + 0.6 * lato.getAxisDirection().getStep();
		double x = asse == Direction.Axis.X ? fuori : random.nextDouble();
		double y = asse == Direction.Axis.Y ? fuori : random.nextDouble();
		double z = asse == Direction.Axis.Z ? fuori : random.nextDouble();
		double vento = 0.01;
		level.addParticle(ParticleTypes.CLOUD, pos.getX() + x, pos.getY() + y, pos.getZ() + z,
			lato.getStepX() * vento, -0.005, lato.getStepZ() * vento);
	}

	/** Lastra di nuvola. */
	public static class Lastra extends SlabBlock {
		public Lastra(final Properties properties) {
			super(properties);
		}

		@Override
		public void fallOn(final Level level, final BlockState state, final BlockPos pos, final Entity entity, final double fallDistance) {
			atterraggioMorbido(level, entity, fallDistance);
		}
	}

	/** Scalini di nuvola (anche per fare il tetto a punta dei templi). */
	public static class Scalini extends StairBlock {
		public Scalini(final BlockState base, final Properties properties) {
			super(base, properties);
		}

		@Override
		public void fallOn(final Level level, final BlockState state, final BlockPos pos, final Entity entity, final double fallDistance) {
			atterraggioMorbido(level, entity, fallDistance);
		}
	}
}
