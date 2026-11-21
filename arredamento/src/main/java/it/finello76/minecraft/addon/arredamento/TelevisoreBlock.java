package it.finello76.minecraft.addon.arredamento;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.Shapes;

/** Televisore: ogni clic destro cambia canale (0 = spenta). Lo schermo e' animato e fa un po' di luce. */
public class TelevisoreBlock extends MobileBlock {
	public static final int CANALI = 4;
	public static final IntegerProperty CANALE = IntegerProperty.create("canale", 0, CANALI);

	public TelevisoreBlock(BlockBehaviour.Properties properties) {
		super(properties, Shapes.or(Block.box(4, 0, 6, 12, 1, 11), Block.box(7, 1, 8, 9, 3, 10), Block.box(0, 3, 7, 16, 14, 10)));
		registerDefaultState(defaultBlockState().setValue(CANALE, 0));
	}

	public static int luce(BlockState state) {
		return state.getValue(CANALE) > 0 ? 8 : 0;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(CANALE);
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
		if (!level.isClientSide()) {
			// accovacciato: spegne subito
			int canale = player.isShiftKeyDown() ? 0 : (state.getValue(CANALE) + 1) % (CANALI + 1);
			level.setBlock(pos, state.setValue(CANALE, canale), Block.UPDATE_ALL);
			level.playSound(null, pos, SoundEvents.STONE_BUTTON_CLICK_ON, SoundSource.BLOCKS, 0.4F, canale == 0 ? 0.7F : 1.5F);
		}
		return InteractionResult.SUCCESS;
	}
}
