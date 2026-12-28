package it.finello76.minecraft.addon.mare;

import it.finello76.minecraft.addon.auto.Carrozzeria;
import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/**
 * Una palma e' fatta di pezzi che si toccano: tronco, cima e foglie. Toccare un pezzo qualunque scuote la cima, che tiene
 * il conto dei tocchi e al terzo lascia cadere una noce di cocco. Finite le noci, un altro tocco fa cadere la palma.
 */
public final class Palma {
	/** Quanti pezzi si guardano al massimo cercando la cima (una palma normale ne ha una decina). */
	private static final int MAX_PEZZI = 256;

	private Palma() {
	}

	/** Un blocco che fa parte di una palma. */
	public interface Pezzo {
	}

	/** Con un blocco in mano si continua a costruire: il clic lo piazza invece di scuotere la palma. */
	public static InteractionResult conOggetto(final ItemStack stack, final InteractionHand hand) {
		return hand == InteractionHand.MAIN_HAND && !(stack.getItem() instanceof BlockItem) ? InteractionResult.TRY_WITH_EMPTY_HAND : InteractionResult.PASS;
	}

	/** Tocca la palma: niente se il pezzo non e' attaccato a nessuna cima. */
	public static InteractionResult tocca(final Level level, final BlockPos pos, final Player player) {
		BlockPos cima = cercaCima(level, pos);
		if (cima == null) {
			return InteractionResult.PASS;
		}
		if (level instanceof ServerLevel server) {
			CimaDiPalmaBlock.scuoti(server, cima, player);
		}
		return InteractionResult.SUCCESS;
	}

	/** La cima piu' vicina attaccata a questo pezzo (cosi' due palme con le foglie che si toccano restano due palme). */
	public static @Nullable BlockPos cercaCima(final Level level, final BlockPos partenza) {
		Set<BlockPos> visti = new HashSet<>();
		ArrayDeque<BlockPos> coda = new ArrayDeque<>();
		visti.add(partenza.immutable());
		coda.add(partenza.immutable());
		while (!coda.isEmpty()) {
			BlockPos p = coda.poll();
			BlockState stato = level.getBlockState(p);
			if (!(stato.getBlock() instanceof Pezzo)) {
				continue;
			}
			if (stato.getBlock() instanceof CimaDiPalmaBlock) {
				return p;
			}
			// anche in diagonale, cosi' si possono fare i tronchi storti
			for (BlockPos vicino : BlockPos.betweenClosed(p.offset(-1, -1, -1), p.offset(1, 1, 1))) {
				if (visti.size() < MAX_PEZZI && level.getBlockState(vicino).getBlock() instanceof Pezzo && visti.add(vicino.immutable())) {
					coda.add(vicino.immutable());
				}
			}
		}
		return null;
	}

	/** Quanto lontano dalla cima, in orizzontale, puo' stare un pezzo della stessa palma (per i tronchi storti). */
	private static final int LARGHEZZA = 4;

	/** I pezzi che cadono con questa cima: non quelli piu' vicini a un'altra palma, ne' i tronchi coricati (sono costruzioni). */
	static List<BlockPos> pezzi(final Level level, final BlockPos cima) {
		Set<BlockPos> visti = new LinkedHashSet<>();
		ArrayDeque<BlockPos> coda = new ArrayDeque<>();
		visti.add(cima);
		coda.add(cima);
		while (!coda.isEmpty()) {
			BlockPos p = coda.poll();
			for (BlockPos vicino : BlockPos.betweenClosed(p.offset(-1, -1, -1), p.offset(1, 1, 1))) {
				BlockState stato = level.getBlockState(vicino);
				if (visti.size() < MAX_PEZZI && stato.getBlock() instanceof Pezzo && !(stato.getBlock() instanceof CimaDiPalmaBlock)
					&& !(stato.getBlock() instanceof TroncoDiPalmaBlock && stato.getValue(TroncoDiPalmaBlock.AXIS) != Direction.Axis.Y)
					&& Math.abs(vicino.getX() - cima.getX()) <= LARGHEZZA && Math.abs(vicino.getZ() - cima.getZ()) <= LARGHEZZA
					&& !visti.contains(vicino) && cima.equals(cercaCima(level, vicino))) {
					visti.add(vicino.immutable());
					coda.add(vicino.immutable());
				}
			}
		}
		return List.copyOf(visti);
	}

	/** La palma si rovescia dalla parte opposta al giocatore: i blocchi spariscono e al loro posto cade {@link PalmaCheCade}. */
	static void faiCadere(final ServerLevel level, final BlockPos cima, final Player player) {
		List<BlockPos> pezzi = pezzi(level, cima);
		BlockPos base = pezzi.stream().min(Comparator.comparingInt(BlockPos::getY)).orElse(cima);
		PalmaCheCade palma = new PalmaCheCade(ModMare.PALMA_CHE_CADE, level);
		double dx = base.getX() + 0.5 - player.getX();
		double dz = base.getZ() + 0.5 - player.getZ();
		palma.snapTo(base.getX() + 0.5, base.getY(), base.getZ() + 0.5, (float) Math.toDegrees(Math.atan2(-dx, dz)), 0.0F);
		palma.setPezzi(new Carrozzeria(pezzi.stream().map(p -> new Carrozzeria.Pezzo(p.getX() - base.getX(), p.getY() - base.getY(), p.getZ() - base.getZ(),
			level.getBlockState(p))).toList()));
		for (BlockPos p : pezzi) {
			level.removeBlock(p, false);
		}
		level.addFreshEntity(palma);
		level.playSound(null, base, SoundEvents.WOOD_BREAK, SoundSource.BLOCKS, 1.5F, 0.5F);
	}
}

