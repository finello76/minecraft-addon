package it.finello76.minecraft.addon.nave;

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

/** Uovo della scimmietta: nasce gia' amica di chi usa l'uovo (come Gattodoro). */
public class ScimmiaEggItem extends SpawnEggItem {
	public ScimmiaEggItem(final Properties properties) {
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

		PostSpawnProcessor<Scimmia> config = EntityType.<Scimmia>createDefaultStackConfig(level, stack, player).andThen(s -> s.nasce(player));
		Scimmia scimmia = ModNave.SCIMMIA.spawn(serverLevel, config, spawnPos, EntitySpawnReason.SPAWN_ITEM_USE, true,
			!clicked.equals(spawnPos) && face == Direction.UP);
		if (scimmia == null) {
			return InteractionResult.FAIL;
		}
		stack.consume(1, player);
		level.gameEvent(player, GameEvent.ENTITY_PLACE, spawnPos);
		return InteractionResult.SUCCESS;
	}

	@Override
	public InteractionResult use(final Level level, final Player player, final InteractionHand hand) {
		return InteractionResult.PASS;
	}
}
