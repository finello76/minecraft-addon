package it.finello76.minecraft.addon.mare;

import it.finello76.minecraft.addon.nave.PezzoNaveBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Una grande foglia di palma: si attacca al fianco della cima (o del tronco) e si piega in giu' per piu' di un blocco. */
public class FogliaDiPalmaBlock extends PezzoNaveBlock implements Palma.Pezzo {
	public FogliaDiPalmaBlock(final BlockBehaviour.Properties properties) {
		super(Block.box(1, 6, 0, 15, 14, 16), Verso.AL_MURO, properties);
	}

	@Override
	protected InteractionResult useItemOn(final ItemStack stack, final BlockState state, final Level level, final BlockPos pos, final Player player,
		final InteractionHand hand, final BlockHitResult hit) {
		return Palma.conOggetto(stack, hand);
	}

	@Override
	protected InteractionResult useWithoutItem(final BlockState state, final Level level, final BlockPos pos, final Player player, final BlockHitResult hit) {
		return Palma.tocca(level, pos, player);
	}

	@Override
	protected void attack(final BlockState state, final Level level, final BlockPos pos, final Player player) {
		Palma.tocca(level, pos, player);
	}
}
