package it.finello76.minecraft.addon.casa;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/**
 * Cubo Casa:
 * <ul>
 *   <li>clic destro: lo lanci, e dove cade nasce una casa con la porta girata verso di te (il cubo resta in mano);</li>
 *   <li>accovacciato + clic: cambia il tipo di casa (a sorpresa, baita, mattoni, ...);</li>
 *   <li>accovacciato + clic su una casa fatta con il cubo: la casa sparisce e il posto torna com'era.</li>
 * </ul>
 */
public class CuboCasaItem extends Item {
	/** Un lancio al secondo. */
	private static final int RICARICA = 20;

	public CuboCasaItem(final Properties properties) {
		super(properties);
	}

	/** Il tipo di casa scelto, oppure null = a sorpresa. */
	public static @Nullable TipoCasa tipo(final ItemStack stack) {
		Integer i = stack.get(ModCasa.TIPO_CASA);
		TipoCasa[] tipi = TipoCasa.values();
		return i == null || i < 0 || i >= tipi.length ? null : tipi[i];
	}

	public static ItemStack conTipo(final @Nullable TipoCasa tipo) {
		ItemStack stack = new ItemStack(ModCasa.CUBO_CASA);
		if (tipo != null) {
			stack.set(ModCasa.TIPO_CASA, tipo.ordinal());
		}
		return stack;
	}

	/** Un cubo per ogni tipo di casa (per l'inventario creativo). */
	public static List<ItemStack> varianti() {
		List<ItemStack> lista = new ArrayList<>();
		for (TipoCasa tipo : TipoCasa.values()) {
			lista.add(conTipo(tipo));
		}
		return lista;
	}

	@Override
	public Component getName(final ItemStack stack) {
		TipoCasa tipo = tipo(stack);
		Component nome = super.getName(stack);
		return tipo == null ? nome : Component.translatable("superpistoni.casa.nome", nome, tipo.nome());
	}

	@Override
	public InteractionResult useOn(final UseOnContext context) {
		Player player = context.getPlayer();
		if (player == null || !player.isSecondaryUseActive()) {
			// senza accovacciarsi il cubo si lancia (ci pensa use)
			return InteractionResult.PASS;
		}
		if (context.getLevel() instanceof ServerLevel level && player instanceof ServerPlayer serverPlayer) {
			if (!Cantiere.demolisci(level, serverPlayer, context.getClickedPos(), false)) {
				cambiaTipo(serverPlayer, context.getItemInHand());
			}
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public InteractionResult use(final Level level, final Player player, final InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (player.isSecondaryUseActive()) {
			if (player instanceof ServerPlayer serverPlayer) {
				cambiaTipo(serverPlayer, stack);
			}
			return InteractionResult.SUCCESS;
		}

		level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.SNOWBALL_THROW, SoundSource.NEUTRAL, 0.6F, 0.4F / (level.getRandom().nextFloat() * 0.4F + 0.8F));
		if (level instanceof ServerLevel serverLevel) {
			Projectile.spawnProjectileFromRotation(CuboCasaLanciato::new, serverLevel, stack, player, 0.0F, 1.2F, 0.5F);
		}
		player.getCooldowns().addCooldown(stack, RICARICA);
		player.awardStat(Stats.ITEM_USED.get(this));
		return InteractionResult.SUCCESS;
	}

	/** A sorpresa -> baita -> mattoni -> ... -> a sorpresa. */
	private static void cambiaTipo(final ServerPlayer player, final ItemStack stack) {
		TipoCasa attuale = tipo(stack);
		int prossimo = attuale == null ? 0 : attuale.ordinal() + 1;
		Component nome;
		if (prossimo >= TipoCasa.values().length) {
			stack.remove(ModCasa.TIPO_CASA);
			nome = Component.translatable("superpistoni.casa.tipo.sorpresa");
		} else {
			stack.set(ModCasa.TIPO_CASA, prossimo);
			nome = TipoCasa.values()[prossimo].nome();
		}
		player.sendOverlayMessage(Component.translatable("superpistoni.casa.scelta", nome));
		player.level().playSound(null, player.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.0F, 1.2F);
	}
}
