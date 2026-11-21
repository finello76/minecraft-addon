package com.cubodeltempo;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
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
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Cubo del Tempo: mostra che tempo fa (sole, luna, pioggia, temporale, neve) e, col tasto destro,
 * cambia il tempo del mondo. Ogni mezzo secondo ricontrolla il tempo, cosi' se cambia da solo il cubo si aggiorna.
 * Un comparatore attaccato al cubo da' un segnale da 1 (sole) a 5 (neve).
 */
public class CuboDelTempoBlock extends Block {
	public static final EnumProperty<Meteo> METEO = EnumProperty.create("meteo", Meteo.class);

	/** Ogni quanti tick il cubo ricontrolla il tempo (20 tick = 1 secondo). */
	private static final int CONTROLLO = 10;

	public CuboDelTempoBlock(BlockBehaviour.Properties properties) {
		super(properties);
		this.registerDefaultState(this.stateDefinition.any().setValue(METEO, Meteo.SOLE));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(METEO);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return this.defaultBlockState().setValue(METEO, MeteoGlobale.attuale(context.getLevel()));
	}

	@Override
	protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
		// se un controllo e' gia' in programma, Minecraft non ne aggiunge un secondo
		level.scheduleTick(pos, this, CONTROLLO);
	}

	@Override
	protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		Meteo ora = MeteoGlobale.attuale(level);
		if (state.getValue(METEO) != ora) {
			level.setBlock(pos, state.setValue(METEO, ora), Block.UPDATE_ALL);
		}
		level.scheduleTick(pos, this, CONTROLLO);
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
		if (level instanceof ServerLevel server) {
			MeteoGlobale.imposta(server, state.getValue(METEO).prossimo());
			Meteo ora = MeteoGlobale.attuale(server);
			server.setBlock(pos, state.setValue(METEO, ora), Block.UPDATE_ALL);
			player.sendOverlayMessage(Component.translatable("messaggio.cubodeltempo.tempo", Component.translatable(ora.chiaveNome())));
			effetti(server, pos, ora);
		}
		return InteractionResult.SUCCESS;
	}

	/** Suono e una "spruzzata" di particelle quando si cambia il tempo. */
	private static void effetti(ServerLevel level, BlockPos pos, Meteo meteo) {
		double x = pos.getX() + 0.5;
		double y = pos.getY() + 0.5;
		double z = pos.getZ() + 0.5;
		switch (meteo) {
			case SOLE -> {
				level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.5F, 1.2F);
				level.sendParticles(ParticleTypes.WAX_ON, x, y + 0.3, z, 25, 0.6, 0.6, 0.6, 0.5);
			}
			case LUNA -> {
				level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.5F, 0.6F);
				level.sendParticles(ParticleTypes.END_ROD, x, y + 0.3, z, 12, 0.5, 0.5, 0.5, 0.02);
			}
			case PIOGGIA -> {
				level.playSound(null, pos, SoundEvents.WEATHER_RAIN, SoundSource.BLOCKS, 0.8F, 1.0F);
				level.sendParticles(ParticleTypes.SPLASH, x, y + 0.6, z, 40, 0.5, 0.2, 0.5, 0.1);
			}
			case TEMPORALE -> {
				level.playSound(null, pos, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.WEATHER, 0.5F, 1.4F);
				level.sendParticles(ParticleTypes.ELECTRIC_SPARK, x, y, z, 30, 0.6, 0.6, 0.6, 0.3);
			}
			case NEVE -> {
				level.playSound(null, pos, SoundEvents.POWDER_SNOW_STEP, SoundSource.BLOCKS, 1.0F, 1.0F);
				level.sendParticles(ParticleTypes.SNOWFLAKE, x, y + 0.6, z, 40, 0.6, 0.4, 0.6, 0.02);
			}
		}
	}

	/** Particelle intorno al cubo (solo grafica, nel client): fiocchi di neve, gocce, scintille, lucciole. */
	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		double x = pos.getX();
		double y = pos.getY();
		double z = pos.getZ();
		switch (state.getValue(METEO)) {
			case NEVE -> {
				for (int i = 0; i < 8; i++) {
					level.addParticle(ParticleTypes.SNOWFLAKE,
						x - 0.3 + random.nextDouble() * 1.6, y + 1.1 + random.nextDouble() * 0.9, z - 0.3 + random.nextDouble() * 1.6,
						(random.nextDouble() - 0.5) * 0.02, -0.03, (random.nextDouble() - 0.5) * 0.02);
				}
			}
			case PIOGGIA -> {
				for (int i = 0; i < 6; i++) {
					level.addParticle(ParticleTypes.FALLING_WATER,
						x + random.nextDouble(), y + 1.3 + random.nextDouble() * 0.6, z + random.nextDouble(), 0.0, 0.0, 0.0);
				}
			}
			case TEMPORALE -> {
				for (int i = 0; i < 4; i++) {
					level.addParticle(ParticleTypes.FALLING_WATER,
						x + random.nextDouble(), y + 1.3 + random.nextDouble() * 0.6, z + random.nextDouble(), 0.0, 0.0, 0.0);
				}
				for (int i = 0; i < 2; i++) {
					level.addParticle(ParticleTypes.ELECTRIC_SPARK,
						x - 0.1 + random.nextDouble() * 1.2, y + random.nextDouble() * 1.1, z - 0.1 + random.nextDouble() * 1.2,
						(random.nextDouble() - 0.5) * 0.3, (random.nextDouble() - 0.5) * 0.3, (random.nextDouble() - 0.5) * 0.3);
				}
			}
			case SOLE -> {
				for (int i = 0; i < 2; i++) {
					level.addParticle(ParticleTypes.WAX_ON,
						x + random.nextDouble(), y + 1.05, z + random.nextDouble(), 0.0, 0.3, 0.0);
				}
			}
			case LUNA -> level.addParticle(ParticleTypes.FIREFLY,
				x - 0.5 + random.nextDouble() * 2.0, y + 0.5 + random.nextDouble() * 1.2, z - 0.5 + random.nextDouble() * 2.0, 0.0, 0.0, 0.0);
		}
	}

	@Override
	protected boolean hasAnalogOutputSignal(BlockState state) {
		return true;
	}

	@Override
	protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
		return state.getValue(METEO).segnale();
	}
}
