package it.finello76.minecraft.addon.arredamento;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.Shapes;

/**
 * Il trono del re: alto 2 blocchi, d'oro col cuscino di velluto rosso. Quando il re si siede suonano le trombe
 * (ta-ta-ta-taaa) e volano scintille d'oro; da seduto, un altro clic fa suonare di nuovo la fanfara.
 */
public class TronoBlock extends DoppioBlock implements Sedile {
	/** A che nota e' la fanfara: 0 = in silenzio, poi 1..NOTE. Sta nella meta' bassa (quella alta la copia). */
	public static final int NOTE = 4;
	public static final IntegerProperty SQUILLO = IntegerProperty.create("squillo", 0, NOTE);

	/** Altezza delle note (le trombe dei blocchi musicali): sol, sol, sol e poi l'accordo sol-do-mi. */
	private static final float SOL = (float) Math.pow(2, 1 / 12.0);
	private static final float[] ACCORDO = { SOL, (float) Math.pow(2, 6 / 12.0), (float) Math.pow(2, 10 / 12.0) };
	/** Tick fra una nota e l'altra. */
	private static final int PAUSA = 3;

	public TronoBlock(BlockBehaviour.Properties properties) {
		// deve restare simile alle scatole di tools/GenSalotto.java (davanti a nord, schienale a sud)
		super(properties,
			Shapes.or(Block.box(0, 0, 0, 16, 9, 16), Block.box(0, 9, 0, 2, 14, 13), Block.box(14, 9, 0, 16, 14, 13), Block.box(0, 9, 13, 16, 16, 16)),
			Block.box(0, 0, 13, 16, 16, 16));
		registerDefaultState(defaultBlockState().setValue(SQUILLO, 0));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(SQUILLO);
	}

	@Override
	public double altezzaSeduta() {
		return 0.5625;
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
		BlockPos basso = basso(state, pos);
		Direction davanti = state.getValue(FACING);
		if (Seduta.sedutoSu(player, basso)) {
			if (level instanceof ServerLevel server) {
				fanfara(server, basso);
			}
			return InteractionResult.SUCCESS;
		}
		InteractionResult r = Seduta.siedi(level, basso, player, altezzaSeduta(), davanti);
		if (level instanceof ServerLevel server && Seduta.sedutoSu(player, basso)) {
			fanfara(server, basso);
		}
		return r;
	}

	/** Fa partire la fanfara dal trono che ha la meta' bassa in {@code basso} (se non sta gia' suonando). */
	public static void fanfara(ServerLevel level, BlockPos basso) {
		BlockState s = level.getBlockState(basso);
		if (s.getBlock() instanceof TronoBlock trono && s.getValue(SQUILLO) == 0) {
			level.setBlock(basso, s.setValue(SQUILLO, 1), Block.UPDATE_ALL);
			level.scheduleTick(basso, trono, 1);
		}
	}

	@Override
	protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		int n = state.getValue(SQUILLO);
		if (n == 0 || state.getValue(HALF) != DoubleBlockHalf.LOWER) {
			return;
		}
		if (n < NOTE) {
			suona(level, pos, SOL, n == 1 ? 1.0F : 0.8F);
			level.setBlock(pos, state.setValue(SQUILLO, n + 1), Block.UPDATE_ALL);
			level.scheduleTick(pos, this, PAUSA);
		} else {
			for (float nota : ACCORDO) {
				suona(level, pos, nota, 1.0F);
			}
			level.playSound(null, pos, SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 0.6F, 1.0F);
			double x = pos.getX() + 0.5, y = pos.getY() + 1.6, z = pos.getZ() + 0.5;
			level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, x, y, z, 40, 0.5, 0.6, 0.5, 0.25);
			level.sendParticles(ParticleTypes.WAX_ON, x, y + 0.4, z, 20, 0.6, 0.5, 0.6, 0.1);
			level.setBlock(pos, state.setValue(SQUILLO, 0), Block.UPDATE_ALL);
		}
	}

	private static void suona(ServerLevel level, BlockPos pos, float altezza, float volume) {
		level.playSound(null, pos, SoundEvents.NOTE_BLOCK_TRUMPET.value(), SoundSource.BLOCKS, 2.0F * volume, altezza);
	}
}
