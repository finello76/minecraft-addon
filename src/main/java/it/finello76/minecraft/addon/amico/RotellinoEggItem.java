package it.finello76.minecraft.addon.amico;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PostSpawnProcessor;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;

/**
 * Uovo generatore di Rotellino. A differenza delle uova vanilla il robottino nasce gia' amico di chi usa l'uovo
 * (e ne riprende nome e colore, se l'uovo li ha).
 */
public class RotellinoEggItem extends SpawnEggItem {
	public RotellinoEggItem(final Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult useOn(final UseOnContext context) {
		Level level = context.getLevel();
		if (!(level instanceof ServerLevel serverLevel)) {
			return InteractionResult.SUCCESS;
		}

		ItemStack stack = context.getItemInHand();
		Player player = context.getPlayer();
		BlockPos clicked = context.getClickedPos();
		Direction face = context.getClickedFace();
		BlockPos spawnPos = level.getBlockState(clicked).getCollisionShape(level, clicked).isEmpty() ? clicked : clicked.relative(face);

		PostSpawnProcessor<Rotellino> config = EntityType.<Rotellino>createDefaultStackConfig(level, stack, player)
			.andThen(robot -> robot.nasce(player, stack));
		Rotellino robot = ModAmico.ROTELLINO.spawn(
			serverLevel, config, spawnPos, EntitySpawnReason.SPAWN_ITEM_USE, true, !clicked.equals(spawnPos) && face == Direction.UP
		);
		if (robot == null) {
			return InteractionResult.FAIL;
		}

		stack.consume(1, player);
		level.gameEvent(player, GameEvent.ENTITY_PLACE, spawnPos);
		return InteractionResult.SUCCESS;
	}

	/** Niente nascita sull'acqua: Rotellino nasce solo appoggiato su un blocco. */
	@Override
	public InteractionResult use(final Level level, final Player player, final InteractionHand hand) {
		return InteractionResult.PASS;
	}
}
