package it.finello76.minecraft.addon.amico.gadget;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/**
 * Pompa Gonfiacubi:
 * <ul>
 *   <li>clic destro su un blocco: segna un angolo (il primo, poi il secondo)</li>
 *   <li>clic destro nell'aria: gonfia la zona segnata, ogni cubo diventa 2x2x2</li>
 *   <li>accovacciato + clic destro: annulla l'ultima gonfiata</li>
 * </ul>
 */
public class PompaGonfiacubiItem extends Item {
	/** false = Pompa Gonfiacubi (raddoppia), true = Pompa Sgonfiacubi (dimezza). La zona segnata e l'annulla sono in comune. */
	private final boolean sgonfia;

	public PompaGonfiacubiItem(final Properties properties) {
		this(false, properties);
	}

	public PompaGonfiacubiItem(final boolean sgonfia, final Properties properties) {
		super(properties);
		this.sgonfia = sgonfia;
	}

	@Override
	public InteractionResult useOn(final UseOnContext context) {
		Player player = context.getPlayer();
		if (player == null) {
			return InteractionResult.PASS;
		}

		if (context.getLevel() instanceof ServerLevel level && player instanceof ServerPlayer serverPlayer) {
			if (player.isSecondaryUseActive()) {
				Gonfiatore.annulla(level, serverPlayer);
			} else {
				Gonfiatore.segnaAngolo(level, serverPlayer, context.getClickedPos());
			}
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public InteractionResult use(final Level level, final Player player, final InteractionHand hand) {
		if (level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer) {
			if (player.isSecondaryUseActive()) {
				Gonfiatore.annulla(serverLevel, serverPlayer);
			} else if (this.sgonfia) {
				Gonfiatore.sgonfia(serverLevel, serverPlayer);
			} else {
				Gonfiatore.gonfia(serverLevel, serverPlayer);
			}
		}
		return InteractionResult.SUCCESS;
	}

	/** Finche' la pompa e' in mano, la zona segnata brilla. */
	@Override
	public void inventoryTick(final ItemStack itemStack, final ServerLevel level, final Entity owner, final @Nullable EquipmentSlot slot) {
		if ((slot == EquipmentSlot.MAINHAND || slot == EquipmentSlot.OFFHAND) && owner instanceof ServerPlayer player && level.getGameTime() % 10 == 0) {
			Gonfiatore.mostraSelezione(level, player);
		}
	}
}
