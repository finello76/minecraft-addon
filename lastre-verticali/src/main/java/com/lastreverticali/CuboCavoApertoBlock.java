package com.lastreverticali;

import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Il cubo cavo senza una parete: l'entrata. FACING = il lato aperto, che quando si piazza guarda verso il giocatore.
 * Su due cubi uno sopra l'altro si attacca una porta di legno di Minecraft, che sta proprio nel buco: meta' in ogni cubo.
 */
public class CuboCavoApertoBlock extends CuboCavoBlock {
	public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;

	public static final EnumProperty<TipoPorta> PORTA = EnumProperty.create("porta", TipoPorta.class);
	public static final EnumProperty<DoubleBlockHalf> META = BlockStateProperties.DOUBLE_BLOCK_HALF;
	public static final BooleanProperty OPEN = BlockStateProperties.OPEN;

	/** La porta chiusa, sul lato aperto. Quella aperta gira verso fuori e non ferma nessuno. */
	private static final Map<Direction, VoxelShape> PORTA_CHIUSA = Shapes.rotateHorizontal(Block.box(0, 0, 0, 16, 16, 3));

	/** Aperto a nord, poi ruotato per gli altri lati. */
	private static final Map<Direction, VoxelShape> PARETI = aperte(SPESSORE);
	private static final Map<Direction, VoxelShape> URTO = aperte(SPESSORE_URTO);

	private static Map<Direction, VoxelShape> aperte(double s) {
		return Shapes.rotateHorizontal(Shapes.or(Block.box(0, 0, 16 - s, 16, 16, 16), Block.box(0, 0, 0, s, 16, 16), Block.box(16 - s, 0, 0, 16, 16, 16)));
	}

	public CuboCavoApertoBlock(BlockBehaviour.Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH)
			.setValue(PORTA, TipoPorta.NESSUNA).setValue(META, DoubleBlockHalf.LOWER).setValue(OPEN, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(FACING, PORTA, META, OPEN);
	}

	@Override
	protected VoxelShape pareti(BlockState state) {
		return PARETI.get(state.getValue(FACING));
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		VoxelShape forma = super.getShape(state, level, pos, context);
		return portaChiusa(state) ? Shapes.or(forma, PORTA_CHIUSA.get(state.getValue(FACING))) : forma;
	}

	@Override
	protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		VoxelShape pareti = urto(state);
		return portaChiusa(state) ? Shapes.or(pareti, PORTA_CHIUSA.get(state.getValue(FACING))) : pareti;
	}

	private static boolean portaChiusa(BlockState state) {
		return state.getValue(PORTA) != TipoPorta.NESSUNA && !state.getValue(OPEN);
	}

	/** Clic con una porta di legno in mano: si attacca al buco, se i cubi con entrata sono due uno sopra l'altro. */
	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
		TipoPorta tipo = TipoPorta.di(stack);
		if (tipo == TipoPorta.NESSUNA || state.getValue(PORTA) != TipoPorta.NESSUNA) {
			return super.useItemOn(stack, state, level, pos, player, hand, hit);
		}

		BlockPos sotto;
		if (senzaPorta(level.getBlockState(pos.above()), state)) {
			sotto = pos;
		} else if (senzaPorta(level.getBlockState(pos.below()), state)) {
			sotto = pos.below();
		} else {
			if (!level.isClientSide()) {
				player.sendOverlayMessage(Component.translatable("lastreverticali.porta.servono_due"));
			}
			return InteractionResult.FAIL;
		}

		level.setBlock(sotto, level.getBlockState(sotto).setValue(PORTA, tipo).setValue(META, DoubleBlockHalf.LOWER).setValue(OPEN, false), Block.UPDATE_ALL);
		level.setBlock(sotto.above(), level.getBlockState(sotto.above()).setValue(PORTA, tipo).setValue(META, DoubleBlockHalf.UPPER).setValue(OPEN, false), Block.UPDATE_ALL);
		var suono = tipo.porta().defaultBlockState().getSoundType();
		level.playSound(player, pos, suono.getPlaceSound(), SoundSource.BLOCKS, (suono.getVolume() + 1.0F) / 2.0F, suono.getPitch() * 0.8F);
		level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
		stack.consume(1, player);
		return InteractionResult.SUCCESS;
	}

	/** Clic su un cubo con la porta, da fuori o da dentro: si apre e si chiude. */
	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		TipoPorta tipo = state.getValue(PORTA);
		if (tipo == TipoPorta.NESSUNA) {
			return InteractionResult.PASS;
		}

		boolean apri = !state.getValue(OPEN);
		level.setBlock(pos, state.setValue(OPEN, apri), Block.UPDATE_ALL);
		BlockPos altra = altraMeta(state, pos);
		if (stessaPorta(level.getBlockState(altra), state)) {
			level.setBlock(altra, level.getBlockState(altra).setValue(OPEN, apri), Block.UPDATE_ALL);
		}
		var suoni = tipo.porta().type();
		level.playSound(player, pos, apri ? suoni.doorOpen() : suoni.doorClose(), SoundSource.BLOCKS, 1.0F, level.getRandom().nextFloat() * 0.1F + 0.9F);
		level.gameEvent(player, apri ? GameEvent.BLOCK_OPEN : GameEvent.BLOCK_CLOSE, pos);
		return InteractionResult.SUCCESS;
	}

	private static boolean senzaPorta(BlockState altro, BlockState questo) {
		return altro.getBlock() instanceof CuboCavoApertoBlock && altro.getValue(PORTA) == TipoPorta.NESSUNA && altro.getValue(FACING) == questo.getValue(FACING);
	}

	private static BlockPos altraMeta(BlockState state, BlockPos pos) {
		return state.getValue(META) == DoubleBlockHalf.LOWER ? pos.above() : pos.below();
	}

	private static boolean stessaPorta(BlockState altro, BlockState questo) {
		return altro.getBlock() instanceof CuboCavoApertoBlock && altro.getValue(PORTA) == questo.getValue(PORTA)
			&& altro.getValue(META) != questo.getValue(META) && altro.getValue(FACING) == questo.getValue(FACING);
	}

	/** Se si rompe uno dei due cubi, quello che resta perde la sua mezza porta e la porta cade a terra intera. */
	@Override
	protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
		Direction directionToNeighbour, BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
		if (state.getValue(PORTA) != TipoPorta.NESSUNA && neighbourPos.equals(altraMeta(state, pos)) && !stessaPorta(neighbourState, state)) {
			ticks.scheduleTick(pos, this, 1);
		}
		return super.updateShape(state, level, ticks, pos, directionToNeighbour, neighbourPos, neighbourState, random);
	}

	@Override
	protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		TipoPorta tipo = state.getValue(PORTA);
		if (tipo != TipoPorta.NESSUNA && !stessaPorta(level.getBlockState(altraMeta(state, pos)), state)) {
			level.setBlock(pos, state.setValue(PORTA, TipoPorta.NESSUNA).setValue(META, DoubleBlockHalf.LOWER).setValue(OPEN, false), Block.UPDATE_ALL);
			popResource(level, pos, new ItemStack(tipo.porta()));
		}
	}

	@Override
	protected VoxelShape urto(BlockState state) {
		return URTO.get(state.getValue(FACING));
	}

	/** L'entrata guarda il giocatore; ma sopra o sotto un altro cubo con entrata si gira come quello, cosi' il passaggio e' alto due. */
	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		Direction verso = context.getHorizontalDirection().getOpposite();
		for (BlockPos vicino : new BlockPos[] { context.getClickedPos().below(), context.getClickedPos().above() }) {
			BlockState altro = context.getLevel().getBlockState(vicino);
			if (altro.getBlock() instanceof CuboCavoApertoBlock) {
				verso = altro.getValue(FACING);
				break;
			}
		}
		return super.getStateForPlacement(context).setValue(FACING, verso);
	}

	@Override
	protected BlockState rotate(BlockState state, Rotation rotation) {
		return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
	}

	@Override
	protected BlockState mirror(BlockState state, Mirror mirror) {
		return state.rotate(mirror.getRotation(state.getValue(FACING)));
	}
}
