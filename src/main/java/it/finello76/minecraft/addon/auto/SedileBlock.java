package it.finello76.minecraft.addon.auto;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Sedile della macchina: cuscino, schienale e poggiatesta. FACING = dove guarda chi ci si siede (dove guardi tu quando
 * lo piazzi). Clic destro: ti siedi. Quando la macchina parte, chi e' seduto sui sedili viaggia con lei. Due sedili
 * uguali vicini diventano un divanetto.
 */
public class SedileBlock extends PezzoUnibileBlock {
	/** Altezza della seduta (blocchi). */
	public static final double ALTEZZA = 7.0 / 16.0;

	private final ColoreAuto colore;

	public SedileBlock(final ColoreAuto colore, final BlockBehaviour.Properties properties) {
		super(properties);
		this.colore = colore;
		this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(SINISTRA, false).setValue(DESTRA, false));
	}

	public ColoreAuto colore() {
		return this.colore;
	}

	@Override
	protected Direction facingPiazzato(final BlockPlaceContext context) {
		return context.getHorizontalDirection();
	}

	@Override
	protected VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext context) {
		Direction f = state.getValue(FACING);
		return unisci(scatola(f, 0, 0, 0, 16, 7, 16), scatola(f, 0, 7, 13, 16, 16, 16));
	}

	@Override
	protected InteractionResult useWithoutItem(final BlockState state, final Level level, final BlockPos pos, final Player player, final BlockHitResult hitResult) {
		return PostoSedile.siedi(level, pos, player, state.getValue(FACING));
	}
}
