package it.finello76.minecraft.addon.auto;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.CompoundContainer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/**
 * Portabagagli: un cubo colorato con la serratura che si apre come un baule (27 caselle). Il contenuto viaggia con la
 * macchina. Due portabagagli uguali vicini diventano un baule doppio (54 caselle). FACING = il davanti, verso chi lo piazza.
 */
public class PortabagagliBlock extends PezzoUnibileBlock implements EntityBlock {
	private final ColoreAuto colore;

	public PortabagagliBlock(final ColoreAuto colore, final BlockBehaviour.Properties properties) {
		super(properties);
		this.colore = colore;
		this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(SINISTRA, false).setValue(DESTRA, false));
	}

	public ColoreAuto colore() {
		return this.colore;
	}

	@Override
	protected Direction facingPiazzato(final BlockPlaceContext context) {
		return context.getHorizontalDirection().getOpposite();
	}

	@Override
	public @Nullable BlockEntity newBlockEntity(final BlockPos pos, final BlockState state) {
		return new PortabagagliBlockEntity(pos, state);
	}

	@Override
	protected InteractionResult useWithoutItem(final BlockState state, final Level level, final BlockPos pos, final Player player, final BlockHitResult hitResult) {
		if (level instanceof ServerLevel && level.getBlockEntity(pos) instanceof PortabagagliBlockEntity questo) {
			BlockPos compagno = compagno(level, pos, state);
			if (compagno != null && level.getBlockEntity(compagno) instanceof PortabagagliBlockEntity altro) {
				// baule doppio: la meta' di sinistra sopra, quella di destra sotto
				boolean questoASinistra = compagno.equals(pos.relative(lato(state, true)));
				CompoundContainer doppio = questoASinistra ? new CompoundContainer(questo, altro) : new CompoundContainer(altro, questo);
				player.openMenu(new SimpleMenuProvider(
					(id, inventory, p) -> ChestMenu.sixRows(id, inventory, doppio),
					Component.translatable("container.superpistoni.portabagagli_doppio")
				));
			} else {
				player.openMenu(questo);
			}
			level.playSound(null, pos, SoundEvents.BARREL_OPEN, SoundSource.BLOCKS, 0.6F, 1.2F);
		}
		return InteractionResult.SUCCESS;
	}

	/**
	 * In una fila di portabagagli uniti si fanno le coppie partendo da sinistra (1+2, 3+4...): il compagno di questo
	 * blocco, o null se e' l'ultimo rimasto da solo.
	 */
	private static @Nullable BlockPos compagno(final Level level, final BlockPos pos, final BlockState state) {
		int posizione = 0;
		BlockPos p = pos;
		while (posizione < 32 && level.getBlockState(p).getValue(SINISTRA)) {
			p = p.relative(lato(state, false));
			posizione++;
			if (!(level.getBlockState(p).getBlock() instanceof PortabagagliBlock)) {
				break;
			}
		}
		if (posizione % 2 == 1) {
			return pos.relative(lato(state, false));
		}
		return state.getValue(DESTRA) ? pos.relative(lato(state, true)) : null;
	}

	@Override
	protected boolean hasAnalogOutputSignal(final BlockState state) {
		return true;
	}

	@Override
	protected int getAnalogOutputSignal(final BlockState state, final Level level, final BlockPos pos, final Direction direction) {
		return AbstractContainerMenu.getRedstoneSignalFromBlockEntity(level.getBlockEntity(pos));
	}
}
