package it.finello76.minecraft.addon.natale;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * I regali: quelli che fanno gli elfi sono i pacchi e i giocattoli del mod "arredamento" (riconosciuti dal nome, cosi'
 * non serve che ci sia per forza), e Babbo Natale li mette accanto al letto dei bambini.
 */
public final class Regali {
	/** Che cosa costruiscono gli elfi (piu' volte = piu' probabile). */
	private static final String[] GIOCATTOLI = {
		"pacco_regalo", "pacco_regalo", "pacco_regalo", "pacco_regalo", "orsacchiotto", "bambola", "pappagallo_di_peluche",
		"matite_colorate", "macchinina", "mattoncino_rosso", "mattoncino_blu", "mattoncino_giallo", "mattoncino_verde"
	};

	private Regali() {
	}

	/** Un giocattolo nuovo fatto da un elfo. Senza il mod dell'arredamento: un biscotto. */
	public static ItemStack giocattoloACaso(final RandomSource random) {
		String nome = GIOCATTOLI[random.nextInt(GIOCATTOLI.length)];
		Item item = BuiltInRegistries.ITEM.getOptional(Identifier.fromNamespaceAndPath("arredamento", nome)).orElse(Items.COOKIE);
		return new ItemStack(item);
	}

	/** I posti liberi accanto al letto (pavimento sotto, aria per i piedi e la testa), dal piu' vicino. */
	public static List<BlockPos> postiAccantoAlLetto(final ServerLevel level, final BlockPos testa) {
		List<BlockPos> letto = new ArrayList<>(List.of(testa));
		BlockState stato = level.getBlockState(testa);
		if (stato.getBlock() instanceof BedBlock) {
			Direction verso = stato.getValue(BedBlock.FACING);
			letto.add(testa.relative(verso.getOpposite()));
		}
		List<BlockPos> posti = new ArrayList<>();
		for (BlockPos pezzo : letto) {
			for (int dx = -1; dx <= 1; dx++) {
				for (int dz = -1; dz <= 1; dz++) {
					BlockPos p = pezzo.offset(dx, 0, dz);
					if (!letto.contains(p) && !posti.contains(p) && libero(level, p)) {
						posti.add(p);
					}
				}
			}
		}
		Vec3 centro = Vec3.atCenterOf(testa);
		posti.sort(Comparator.comparingDouble(p -> Vec3.atCenterOf(p).distanceToSqr(centro)));
		return posti;
	}

	private static boolean libero(final ServerLevel level, final BlockPos p) {
		return level.getBlockState(p).canBeReplaced() && level.getBlockState(p).getFluidState().isEmpty()
			&& level.getBlockState(p.above()).getCollisionShape(level, p.above()).isEmpty()
			&& level.getBlockState(p.below()).isFaceSturdy(level, p.below(), Direction.UP);
	}

	/** Mette il regalo in {@code posto}: i blocchi (pacchi, giocattoli) si appoggiano per terra, il resto si lascia li'. */
	public static void metti(final ServerLevel level, final BlockPos posto, final ItemStack regalo) {
		if (regalo.getItem() instanceof BlockItem blocco) {
			BlockHitResult hit = new BlockHitResult(Vec3.atBottomCenterOf(posto), Direction.UP, posto.below(), false);
			if (blocco.place(new BlockPlaceContext(level, null, InteractionHand.MAIN_HAND, regalo, hit)).consumesAction()) {
				return;
			}
		}
		if (!regalo.isEmpty()) {
			ItemEntity e = new ItemEntity(level, posto.getX() + 0.5, posto.getY() + 0.2, posto.getZ() + 0.5, regalo, 0.0, 0.1, 0.0);
			e.setPickUpDelay(10);
			level.addFreshEntity(e);
		}
	}
}
