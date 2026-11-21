package it.finello76.minecraft.addon.casa;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.util.RandomSource;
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
 * Cubo Casa e Cubo Castello (stesso funzionamento, ognuno con i suoi modelli):
 * <ul>
 *   <li>clic destro: lo lanci, e dove cade nasce la costruzione con la porta girata verso di te (il cubo resta in mano);</li>
 *   <li>accovacciato + clic: cambia il modello (a sorpresa, poi uno per uno);</li>
 *   <li>accovacciato + clic su una costruzione fatta con un cubo: sparisce e il posto torna com'era.</li>
 * </ul>
 */
public class CuboCasaItem extends Item {
	/** Un lancio al secondo. */
	private static final int RICARICA = 20;

	private final List<? extends Modello> modelli;
	/** "superpistoni.casa" o "superpistoni.castello": il prefisso dei testi (a sorpresa, prossima scelta). */
	private final String testi;

	public CuboCasaItem(final List<? extends Modello> modelli, final String testi, final Properties properties) {
		super(properties);
		this.modelli = modelli;
		this.testi = testi;
	}

	public List<? extends Modello> modelli() {
		return this.modelli;
	}

	/** Il modello scelto, oppure null = a sorpresa. */
	public static @Nullable Modello modello(final ItemStack stack) {
		Integer i = stack.get(ModCasa.TIPO_CASA);
		if (i == null || !(stack.getItem() instanceof CuboCasaItem cubo) || i < 0 || i >= cubo.modelli.size()) {
			return null;
		}
		return cubo.modelli.get(i);
	}

	/** Il modello scelto, o uno a caso se e' "a sorpresa". */
	public static @Nullable Modello modelloOCaso(final ItemStack stack, final RandomSource random) {
		Modello m = modello(stack);
		if (m == null && stack.getItem() instanceof CuboCasaItem cubo && !cubo.modelli.isEmpty()) {
			m = cubo.modelli.get(random.nextInt(cubo.modelli.size()));
		}
		return m;
	}

	/** Il cubo giusto (casa o castello) gia' regolato su questo modello. */
	public static ItemStack conTipo(final Modello modello) {
		ItemStack stack = new ItemStack(modello instanceof TipoCastello ? ModCasa.CUBO_CASTELLO : ModCasa.CUBO_CASA);
		CuboCasaItem cubo = (CuboCasaItem) stack.getItem();
		stack.set(ModCasa.TIPO_CASA, cubo.modelli.indexOf(modello));
		return stack;
	}

	/** Un cubo per ogni modello (per l'inventario creativo). */
	public List<ItemStack> varianti() {
		List<ItemStack> lista = new ArrayList<>();
		for (Modello m : this.modelli) {
			lista.add(conTipo(m));
		}
		return lista;
	}

	@Override
	public Component getName(final ItemStack stack) {
		Modello m = modello(stack);
		Component nome = super.getName(stack);
		return m == null ? nome : Component.translatable("superpistoni.casa.nome", nome, m.nome());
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
				this.cambiaTipo(serverPlayer, context.getItemInHand());
			}
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public InteractionResult use(final Level level, final Player player, final InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (player.isSecondaryUseActive()) {
			if (player instanceof ServerPlayer serverPlayer) {
				this.cambiaTipo(serverPlayer, stack);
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

	/** A sorpresa -> primo modello -> secondo -> ... -> a sorpresa. */
	private void cambiaTipo(final ServerPlayer player, final ItemStack stack) {
		Modello attuale = modello(stack);
		int prossimo = attuale == null ? 0 : this.modelli.indexOf(attuale) + 1;
		Component nome;
		if (prossimo >= this.modelli.size()) {
			stack.remove(ModCasa.TIPO_CASA);
			nome = Component.translatable(this.testi + ".tipo.sorpresa");
		} else {
			stack.set(ModCasa.TIPO_CASA, prossimo);
			nome = this.modelli.get(prossimo).nome();
		}
		player.sendOverlayMessage(Component.translatable(this.testi + ".scelta", nome));
		player.level().playSound(null, player.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.0F, 1.2F);
	}
}
