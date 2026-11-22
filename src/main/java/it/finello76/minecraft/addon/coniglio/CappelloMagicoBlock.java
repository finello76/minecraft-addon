package it.finello76.minecraft.addon.coniglio;

import java.util.Comparator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * Il cappello a cilindro del Coniglio Magichino, appoggiato per terra a testa in giu'.
 * Appena lo metti (o quando ci fai clic sopra) il Coniglio Magichino piu' vicino corre a fare una magia.
 */
public class CappelloMagicoBlock extends Block {
	/** Fin dove il coniglio sente che lo chiami. */
	public static final double DISTANZA_CHIAMATA = 24.0;

	private static final VoxelShape FORMA = Shapes.or(Block.box(3.0, 0.0, 3.0, 13.0, 9.0, 13.0), Block.box(1.0, 9.0, 1.0, 15.0, 10.0, 15.0));
	/** Scintilline viola chiaro che ogni tanto escono dal cappello. */
	private static final DustParticleOptions SCINTILLA = new DustParticleOptions(0xD9B8FF, 0.6F);

	public CappelloMagicoBlock(final Properties properties) {
		super(properties);
	}

	@Override
	protected VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext context) {
		return FORMA;
	}

	@Override
	protected boolean canSurvive(final BlockState state, final LevelReader level, final BlockPos pos) {
		return Block.canSupportCenter(level, pos.below(), Direction.UP);
	}

	@Override
	protected BlockState updateShape(
		final BlockState state,
		final LevelReader level,
		final ScheduledTickAccess ticks,
		final BlockPos pos,
		final Direction directionToNeighbour,
		final BlockPos neighbourPos,
		final BlockState neighbourState,
		final RandomSource random
	) {
		return directionToNeighbour == Direction.DOWN && !this.canSurvive(state, level, pos)
			? Blocks.AIR.defaultBlockState()
			: super.updateShape(state, level, ticks, pos, directionToNeighbour, neighbourPos, neighbourState, random);
	}

	/** Messo per terra: il coniglio arriva a fare la magia. */
	@Override
	public void setPlacedBy(final Level level, final BlockPos pos, final BlockState state, final @Nullable LivingEntity by, final ItemStack itemStack) {
		super.setPlacedBy(level, pos, state, by, itemStack);
		if (level instanceof ServerLevel serverLevel) {
			chiamaConiglio(serverLevel, pos, by instanceof Player player ? player : null);
		}
	}

	/** Clic sul cappello per terra: un'altra magia! */
	@Override
	protected InteractionResult useWithoutItem(final BlockState state, final Level level, final BlockPos pos, final Player player, final BlockHitResult hitResult) {
		if (level instanceof ServerLevel serverLevel && chiamaConiglio(serverLevel, pos, player) == null) {
			player.sendOverlayMessage(Component.translatable("block.superpistoni.cappello_magico.nessun_coniglio"));
		}
		return InteractionResult.SUCCESS;
	}

	/**
	 * Chiama il Coniglio Magichino piu' vicino (meglio se e' amico di chi ha messo il cappello) che non sta gia' facendo una magia.
	 *
	 * @return il coniglio che arriva, oppure {@code null} se qui vicino non ce n'e' nessuno libero
	 */
	public static @Nullable ConiglioMagichino chiamaConiglio(final ServerLevel level, final BlockPos pos, final @Nullable Player player) {
		ConiglioMagichino coniglio = level.getEntitiesOfClass(
				ConiglioMagichino.class, new AABB(pos).inflate(DISTANZA_CHIAMATA), c -> c.isAlive() && c.puoFareMagia()
			)
			.stream()
			.min(Comparator.<ConiglioMagichino>comparingInt(c -> player != null && c.isOwnedBy(player) ? 0 : 1).thenComparingDouble(c -> c.distanceToSqr(Vec3.atCenterOf(pos))))
			.orElse(null);
		if (coniglio != null) {
			coniglio.vaiAlCappello(pos);
		}
		return coniglio;
	}

	@Override
	public void animateTick(final BlockState state, final Level level, final BlockPos pos, final RandomSource random) {
		if (random.nextInt(3) == 0) {
			double x = pos.getX() + 0.3 + random.nextDouble() * 0.4;
			double z = pos.getZ() + 0.3 + random.nextDouble() * 0.4;
			level.addParticle(SCINTILLA, x, pos.getY() + 0.62, z, 0.0, 0.02, 0.0);
		}
	}
}
