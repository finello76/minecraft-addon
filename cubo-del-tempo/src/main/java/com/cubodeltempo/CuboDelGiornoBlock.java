package com.cubodeltempo;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Cubo del Giorno: finche' e' nel mondo e' sempre giorno (il sole si ferma a mezzogiorno).
 * Col tasto destro diventa notte e resta notte finche' non lo si preme di nuovo.
 * Quando lo togli, l'ora torna quella di prima e il tempo riprende a scorrere.
 * Tutta la logica dell'orologio e' in {@link GiornoEterno}; il blocco avvisa quando viene messo, tolto o premuto.
 */
public class CuboDelGiornoBlock extends Block {
	public static final BooleanProperty NOTTE = BooleanProperty.create("notte");

	/** Ogni quanti tick il cubo controlla se deve mostrare il sole o la luna (se ci sono piu' cubi). */
	private static final int CONTROLLO = 10;

	public CuboDelGiornoBlock(BlockBehaviour.Properties properties) {
		super(properties);
		this.registerDefaultState(this.stateDefinition.any().setValue(NOTTE, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(NOTTE);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		boolean notte = context.getLevel() instanceof ServerLevel server && GiornoEterno.notte(server.getServer());
		return this.defaultBlockState().setValue(NOTTE, notte);
	}

	@Override
	protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
		// onPlace arriva anche quando il cubo passa da sole a luna: conta solo quando il cubo e' nuovo
		if (level instanceof ServerLevel server && !oldState.is(this)) {
			boolean eraAttivo = GiornoEterno.stato(server.getServer()).attivo();
			GiornoEterno.cuboMesso(server, pos);
			if (!eraAttivo) {
				effetti(server, pos, false);
			}
		}
		level.scheduleTick(pos, this, CONTROLLO);
	}

	@Override
	protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
		super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
		GiornoEterno.cuboTolto(level, pos);
		if (!GiornoEterno.stato(level.getServer()).attivo()) {
			level.playSound(null, pos, SoundEvents.BELL_RESONATE, SoundSource.BLOCKS, 1.0F, 1.0F);
		}
	}

	@Override
	protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		// se per qualche motivo il cubo non era nella lista (per esempio un mondo copiato), si rimette
		GiornoEterno.cuboMesso(level, pos);
		boolean notte = GiornoEterno.notte(level.getServer());
		if (state.getValue(NOTTE) != notte) {
			level.setBlock(pos, state.setValue(NOTTE, notte), Block.UPDATE_ALL);
		}
		level.scheduleTick(pos, this, CONTROLLO);
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
		if (level instanceof ServerLevel server) {
			boolean notte = GiornoEterno.cambiaGiornoNotte(server, pos);
			server.setBlock(pos, state.setValue(NOTTE, notte), Block.UPDATE_ALL);
			effetti(server, pos, notte);
		}
		return InteractionResult.SUCCESS;
	}

	/** Rintocco di campana e una spruzzata di scintille (giorno) o di stelline (notte). */
	private static void effetti(ServerLevel level, BlockPos pos, boolean notte) {
		double x = pos.getX() + 0.5;
		double y = pos.getY() + 0.5;
		double z = pos.getZ() + 0.5;
		level.playSound(null, pos, SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 1.0F, notte ? 0.7F : 1.4F);
		if (notte) {
			level.sendParticles(ParticleTypes.END_ROD, x, y + 0.3, z, 16, 0.5, 0.5, 0.5, 0.03);
		} else {
			level.sendParticles(ParticleTypes.WAX_ON, x, y + 0.3, z, 25, 0.6, 0.6, 0.6, 0.5);
		}
	}

	/** Solo grafica (nel client): di giorno qualche scintilla dorata che sale, di notte le lucciole. */
	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		double x = pos.getX();
		double y = pos.getY();
		double z = pos.getZ();
		if (state.getValue(NOTTE)) {
			level.addParticle(ParticleTypes.FIREFLY,
				x - 0.5 + random.nextDouble() * 2.0, y + 0.5 + random.nextDouble() * 1.2, z - 0.5 + random.nextDouble() * 2.0, 0.0, 0.0, 0.0);
		} else if (random.nextInt(2) == 0) {
			level.addParticle(ParticleTypes.WAX_ON, x + random.nextDouble(), y + 1.05, z + random.nextDouble(), 0.0, 0.3, 0.0);
		}
	}
}
