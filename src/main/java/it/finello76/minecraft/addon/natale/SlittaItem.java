package it.finello76.minecraft.addon.natale;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;

/** La slitta in mano: click su un blocco e la slitta si mette li', girata come guardi tu. */
public class SlittaItem extends Item {
	public SlittaItem(final Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult useOn(final UseOnContext context) {
		Level level = context.getLevel();
		if (!(level instanceof ServerLevel server)) {
			return InteractionResult.SUCCESS;
		}
		BlockPos pos = context.getClickedPos().relative(context.getClickedFace());
		Slitta slitta = ModNatale.SLITTA.create(server, EntitySpawnReason.SPAWN_ITEM_USE);
		if (slitta == null) {
			return InteractionResult.FAIL;
		}
		Player player = context.getPlayer();
		float yRot = player != null ? player.getYRot() : 0.0F;
		slitta.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, yRot, 0.0F);
		if (!level.noCollision(slitta, slitta.getBoundingBox())) {
			return InteractionResult.FAIL;
		}
		server.addFreshEntity(slitta);
		level.gameEvent(player, GameEvent.ENTITY_PLACE, pos);
		context.getItemInHand().consume(1, player);
		return InteractionResult.SUCCESS;
	}
}
