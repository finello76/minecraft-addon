package it.finello76.minecraft.addon.mixin;

import it.finello76.minecraft.addon.auto.Automobile;
import net.minecraft.network.protocol.game.ServerboundMoveVehiclePacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.Entity;
import net.minecraft.core.PositionAndRotation;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Le macchine hanno una collisione fatta di tante scatole (una per blocco) che il controllo "anti-trucco" di Minecraft
 * sui veicoli non conosce: rifiuterebbe i movimenti buoni e la macchina andrebbe a scatti. Per le macchine il server si
 * fida della posizione mandata da chi guida (come succede in giocatore singolo).
 */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerGamePacketListenerImplMixin {
	@Shadow
	public ServerPlayer player;

	@Shadow
	private boolean updateAwaitingTeleport() {
		throw new AssertionError();
	}

	@Shadow
	public abstract boolean hasClientLoaded();

	@Inject(
		method = "handleMoveVehicle",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/server/level/ServerLevel;)V",
			shift = At.Shift.AFTER
		),
		cancellable = true
	)
	private void superpistoni$muoviAutomobile(final ServerboundMoveVehiclePacket packet, final CallbackInfo ci) {
		Entity vehicle = this.player.getRootVehicle();
		if (!(vehicle instanceof Automobile || vehicle instanceof it.finello76.minecraft.addon.natale.Slitta) || vehicle.getControllingPassenger() != this.player) {
			return;
		}
		ci.cancel();
		PositionAndRotation verso = packet.movingTo();
		Vec3 pos = verso.position();
		if (!Double.isFinite(pos.x) || !Double.isFinite(pos.y) || !Double.isFinite(pos.z) || !Float.isFinite(verso.yRot())) {
			return;
		}
		if (this.updateAwaitingTeleport() || !this.hasClientLoaded()) {
			return;
		}
		if (pos.distanceToSqr(vehicle.position()) > 100.0) {
			return; // troppo lontano: pacchetto vecchio o sbagliato
		}
		vehicle.absSnapTo(pos.x, pos.y, pos.z, verso.yRot(), verso.xRot());
		vehicle.setOnGround(packet.onGround());
		this.player.level().getChunkSource().move(this.player);
	}
}
