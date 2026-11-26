package it.finello76.minecraft.addon.arredamento;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.Shapes;
import org.jspecify.annotations.Nullable;

/**
 * Lavatrice, come quella vera: clic sullo sportello (l'oblo') per aprirlo e chiuderlo, clic con un vestito in mano per
 * metterlo dentro, clic sul pannello dei comandi in alto per accenderla e spegnerla. Parte solo con lo sportello chiuso e
 * mentre gira lo sportello resta bloccato; finito il lavaggio suona e si spegne da sola. Accovacciato a mani vuote, con lo
 * sportello aperto, riprendi i panni.
 */
public class LavatriceBlock extends MobileBlock implements EntityBlock {
	public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
	public static final BooleanProperty ACCESA = BooleanProperty.create("accesa");
	/** Dentro ci sono dei panni (si vedono dall'oblo'). */
	public static final BooleanProperty PANNI = BooleanProperty.create("panni");

	/** Il pannello dei comandi e' la fascia in alto, da qui in su (in sedicesimi di blocco). */
	private static final double PANNELLO = 12 / 16.0;

	public LavatriceBlock(BlockBehaviour.Properties properties) {
		super(properties, Shapes.block());
		registerDefaultState(defaultBlockState().setValue(OPEN, false).setValue(ACCESA, false).setValue(PANNI, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(OPEN, ACCESA, PANNI);
	}

	/** Si lava tutto quello che si indossa: magliette, pantaloni, calzini, ma anche elmi e stivali. */
	public static boolean siLava(ItemStack stack) {
		Equippable e = stack.get(DataComponents.EQUIPPABLE);
		return e != null && e.slot().getType() == EquipmentSlot.Type.HUMANOID_ARMOR;
	}

	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
		if (!siLava(stack) || sulPannello(pos, hit) || !(level.getBlockEntity(pos) instanceof LavatriceBlockEntity lavatrice)) {
			return InteractionResult.TRY_WITH_EMPTY_HAND;
		}
		if (level.isClientSide()) {
			return InteractionResult.SUCCESS;
		}
		if (state.getValue(ACCESA)) {
			player.sendOverlayMessage(Component.translatable("arredamento.lavatrice.sta_lavando"));
			return InteractionResult.CONSUME;
		}
		if (!lavatrice.metti(stack, player)) {
			player.sendOverlayMessage(Component.translatable("arredamento.lavatrice.piena"));
			return InteractionResult.CONSUME;
		}
		// per mettere i panni lo sportello si apre
		if (!state.getValue(OPEN)) {
			level.playSound(null, pos, SoundEvents.IRON_TRAPDOOR_OPEN, SoundSource.BLOCKS, 0.7F, 1.3F);
		}
		level.setBlock(pos, state.setValue(OPEN, true).setValue(PANNI, true), Block.UPDATE_ALL);
		level.playSound(null, pos, SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 0.8F, 1.0F);
		return InteractionResult.SUCCESS;
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (level.isClientSide()) {
			return InteractionResult.SUCCESS;
		}
		if (sulPannello(pos, hit)) {
			pulsante(level, pos, state, player);
			return InteractionResult.SUCCESS;
		}
		if (state.getValue(ACCESA)) {
			player.sendOverlayMessage(Component.translatable("arredamento.lavatrice.sta_lavando"));
			return InteractionResult.SUCCESS;
		}
		if (player.isShiftKeyDown() && state.getValue(OPEN) && level.getBlockEntity(pos) instanceof LavatriceBlockEntity lavatrice && !lavatrice.vuota()) {
			for (ItemStack s : lavatrice.riprendi()) {
				if (!player.getInventory().add(s)) {
					Containers.dropItemStack(level, player.getX(), player.getY(), player.getZ(), s);
				}
			}
			level.setBlock(pos, state.setValue(PANNI, false), Block.UPDATE_ALL);
			level.playSound(null, pos, SoundEvents.WOOL_BREAK, SoundSource.BLOCKS, 0.8F, 1.0F);
			return InteractionResult.SUCCESS;
		}
		boolean apri = !state.getValue(OPEN);
		level.setBlock(pos, state.setValue(OPEN, apri), Block.UPDATE_ALL);
		level.playSound(null, pos, apri ? SoundEvents.IRON_TRAPDOOR_OPEN : SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 0.7F, 1.3F);
		return InteractionResult.SUCCESS;
	}

	private static boolean sulPannello(BlockPos pos, BlockHitResult hit) {
		return hit.getLocation().y - pos.getY() >= PANNELLO;
	}

	/** Il pulsante sul pannello: accende (solo a sportello chiuso) o spegne. */
	public static void pulsante(Level level, BlockPos pos, BlockState state, @Nullable Player player) {
		if (state.getValue(ACCESA)) {
			level.setBlock(pos, state.setValue(ACCESA, false), Block.UPDATE_ALL);
			level.playSound(null, pos, SoundEvents.STONE_BUTTON_CLICK_OFF, SoundSource.BLOCKS, 0.6F, 0.9F);
			return;
		}
		if (state.getValue(OPEN)) {
			if (player != null) {
				player.sendOverlayMessage(Component.translatable("arredamento.lavatrice.chiudi_sportello"));
			}
			return;
		}
		if (level.getBlockEntity(pos) instanceof LavatriceBlockEntity lavatrice) {
			lavatrice.avvia();
		}
		level.setBlock(pos, state.setValue(ACCESA, true), Block.UPDATE_ALL);
		level.playSound(null, pos, SoundEvents.STONE_BUTTON_CLICK_ON, SoundSource.BLOCKS, 0.6F, 1.1F);
		level.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 0.6F, 1.0F);
	}

	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		if (!state.getValue(ACCESA)) {
			return;
		}
		if (random.nextInt(4) == 0) {
			// il rumore dell'acqua che gira
			level.playLocalSound(pos, SoundEvents.BREWING_STAND_BREW, SoundSource.BLOCKS, 0.35F, 0.6F + random.nextFloat() * 0.3F, false);
		}
		if (random.nextInt(3) == 0) {
			// bollicine di sapone davanti all'oblo'
			Direction d = state.getValue(FACING);
			double lato = (random.nextDouble() - 0.5) * 0.5;
			double x = pos.getX() + 0.5 + d.getStepX() * 0.55 + d.getStepZ() * lato;
			double z = pos.getZ() + 0.5 + d.getStepZ() * 0.55 + d.getStepX() * lato;
			level.addParticle(ParticleTypes.BUBBLE_POP, x, pos.getY() + 0.25 + random.nextDouble() * 0.4, z, 0, 0.02, 0);
		}
	}

	@Override
	public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new LavatriceBlockEntity(pos, state);
	}

	@Override
	@SuppressWarnings("unchecked")
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		if (!(level instanceof ServerLevel server) || type != Arredamento.LAVATRICE_BE || !state.getValue(ACCESA)) {
			return null;
		}
		return (BlockEntityTicker<T>) (BlockEntityTicker<LavatriceBlockEntity>) (l, p, s, be) -> LavatriceBlockEntity.lava(server, p, s, be);
	}
}
