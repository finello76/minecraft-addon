package it.finello76.minecraft.addon.arredamento;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/**
 * Pacco regalo col fiocco. Ogni pacco piazzato ha una carta di colore diverso. Clic destro = lo apri: al suo posto
 * compare il regalo (mattoncini, orsacchiotto, bambola, macchinina, pappagallo di peluche o matite colorate, girato verso di te) oppure saltano fuori 3 adesivi.
 */
public class RegaloBlock extends MobileBlock {
	public static final int CARTE = 4;
	public static final IntegerProperty CARTA = IntegerProperty.create("carta", 0, CARTE - 1);
	/** Che regalo c'e' dentro: 0 mattoncini, 1 orsacchiotto, 2 bambola, 3 adesivi, 4 macchinina, 5 pappagallo, 6 matite. */
	public static final int REGALI = 7;

	public RegaloBlock(BlockBehaviour.Properties properties) {
		super(properties, Block.box(2, 0, 2, 14, 15, 14));
		registerDefaultState(defaultBlockState().setValue(CARTA, 0));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(CARTA);
	}

	@Override
	public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
		BlockState s = super.getStateForPlacement(context);
		return s == null ? null : s.setValue(CARTA, context.getLevel().getRandom().nextInt(CARTE));
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
		if (level instanceof ServerLevel server) {
			int quale = apri(server, pos, state, server.getRandom().nextInt(REGALI));
			player.sendOverlayMessage(Component.translatable(Arredamento.MOD_ID + ".regalo." + quale));
		}
		return InteractionResult.SUCCESS;
	}

	/** Apre il pacco e ci mette il regalo numero {@code quale}; lo restituisce. */
	public static int apri(ServerLevel level, BlockPos pos, BlockState pacco, int quale) {
		RandomSource r = level.getRandom();
		// la carta che si strappa
		level.levelEvent(2001, pos, Block.getId(pacco));
		level.playSound(null, pos, SoundEvents.BOOK_PAGE_TURN, SoundSource.BLOCKS, 1.0F, 0.8F);
		level.playSound(null, pos, SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 0.5F, 1.6F);
		level.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5, 12, 0.4, 0.4, 0.4, 0.0);

		BlockState regalo = switch (quale) {
			case 0 -> {
				List<Block> colori = List.copyOf(Arredamento.MATTONCINI.values());
				yield colori.get(r.nextInt(colori.size())).defaultBlockState();
			}
			case 1 -> Arredamento.ORSACCHIOTTO.defaultBlockState();
			case 2 -> Arredamento.BAMBOLA.defaultBlockState();
			case 4 -> Arredamento.MACCHININA.defaultBlockState();
			case 5 -> Arredamento.PAPPAGALLO.defaultBlockState();
			case 6 -> Arredamento.MATITE.defaultBlockState();
			default -> null;
		};
		if (regalo != null) {
			level.setBlock(pos, regalo.setValue(FACING, pacco.getValue(FACING)), Block.UPDATE_ALL);
		} else {
			level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
			List<Block> adesivi = List.copyOf(Arredamento.ADESIVI.values());
			for (int i = 0; i < 3; i++) {
				Block.popResource(level, pos, new ItemStack(adesivi.get(r.nextInt(adesivi.size()))));
			}
		}
		return quale;
	}
}
