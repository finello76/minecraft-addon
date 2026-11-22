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
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import org.jspecify.annotations.Nullable;

/**
 * Timbro Copiaincolla:
 * <ul>
 *   <li>accovacciato + clic destro su un blocco: primo angolo, poi secondo angolo = la zona viene copiata</li>
 *   <li>clic destro su un blocco: incolla la copia da li', davanti a te (gira con te)</li>
 *   <li>accovacciato + clic destro nell'aria: annulla l'ultima incollata</li>
 *   <li>clic destro nell'aria: dice cosa c'e' in memoria</li>
 * </ul>
 * Se non hai ancora copiato niente, anche il clic normale segna gli angoli.
 */
public class TimbroItem extends Item {
	public TimbroItem(final Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult useOn(final UseOnContext context) {
		if (context.getLevel() instanceof ServerLevel level && context.getPlayer() instanceof ServerPlayer player) {
			if (player.isSecondaryUseActive() || !Timbro.haAppunti(player)) {
				Timbro.segnaAngolo(level, player, context.getClickedPos());
			} else {
				Timbro.incolla(level, player, context.getClickedPos());
			}
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public InteractionResult use(final Level level, final Player player, final InteractionHand hand) {
		if (level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer) {
			if (player.isSecondaryUseActive()) {
				Timbro.annulla(serverLevel, serverPlayer);
			} else {
				Timbro.info(serverPlayer);
			}
		}
		return InteractionResult.SUCCESS;
	}

	/** In mano: mostra il primo angolo e l'anteprima di dove finira' la copia. */
	@Override
	public void inventoryTick(final ItemStack itemStack, final ServerLevel level, final Entity owner, final @Nullable EquipmentSlot slot) {
		if ((slot == EquipmentSlot.MAINHAND || slot == EquipmentSlot.OFFHAND) && owner instanceof ServerPlayer player && level.getGameTime() % 10 == 0) {
			HitResult hit = player.pick(player.blockInteractionRange(), 1.0F, false);
			Timbro.mostra(level, player, hit instanceof BlockHitResult block && hit.getType() == HitResult.Type.BLOCK ? block.getBlockPos() : null);
		}
	}
}
