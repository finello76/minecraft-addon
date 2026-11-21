package it.finello76.minecraft.addon.client.amico;

import it.finello76.minecraft.addon.amico.gadget.ModGadget;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;

/**
 * Il volo con il Cappello a elica, calcolato sul client (il movimento del giocatore lo decide il client):
 * <ul>
 *   <li>tieni premuto salto: l'elica spinge verso l'alto, accelerando un po' alla volta</li>
 *   <li>lasci salto: scendi planando piano, con l'inerzia (accovacciato scendi piu' in fretta)</li>
 *   <li>avanti/indietro/di lato: l'elica aiuta a spostarsi in aria</li>
 * </ul>
 * Non e' il volo della creativa: niente stare fermi a mezz'aria senza fare niente.
 */
public final class VoloElica {
	private static final double SPINTA = 0.11;
	private static final double SALITA_MAX = 0.38;
	private static final double DISCESA_PLANATA = -0.16;
	private static final double DISCESA_VELOCE = -0.5;
	private static final double SPINTA_ORIZZONTALE = 0.022;
	private static final double VELOCITA_MAX = 0.55;

	private VoloElica() {
	}

	public static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(VoloElica::tick);
	}

	private static void tick(final Minecraft minecraft) {
		LocalPlayer player = minecraft.player;
		if (player == null || minecraft.isPaused() || !ModGadget.indossaCappello(player)) {
			return;
		}
		if (player.onGround() || player.isInWater() || player.isInLava() || player.isPassenger() || player.isSpectator()
			|| player.getAbilities().flying || player.isFallFlying()) {
			return;
		}

		Vec3 v = player.getDeltaMovement();
		double vy = v.y;
		boolean su = minecraft.options.keyJump.isDown();
		if (su) {
			vy = Math.min(vy + SPINTA, SALITA_MAX);
		} else {
			double limite = minecraft.options.keyShift.isDown() ? DISCESA_VELOCE : DISCESA_PLANATA;
			if (vy < limite) {
				vy += (limite - vy) * 0.35;
			}
		}

		// spinta orizzontale nella direzione in cui ti muovi
		Vec2 mossa = player.input.getMoveVector();
		double vx = v.x;
		double vz = v.z;
		if (mossa.lengthSquared() > 0.0F) {
			float yaw = player.getYRot() * Mth.DEG_TO_RAD;
			double avantiX = -Mth.sin(yaw);
			double avantiZ = Mth.cos(yaw);
			double sinistraX = Mth.cos(yaw);
			double sinistraZ = Mth.sin(yaw);
			vx += (avantiX * mossa.y + sinistraX * mossa.x) * SPINTA_ORIZZONTALE;
			vz += (avantiZ * mossa.y + sinistraZ * mossa.x) * SPINTA_ORIZZONTALE;
			double velocita = Math.sqrt(vx * vx + vz * vz);
			if (velocita > VELOCITA_MAX) {
				vx *= VELOCITA_MAX / velocita;
				vz *= VELOCITA_MAX / velocita;
			}
		}

		player.setDeltaMovement(vx, vy, vz);

		// il frullio dell'elica mentre spinge
		if (su && player.tickCount % 6 == 0) {
			player.playSound(SoundEvents.PHANTOM_FLAP, 0.2F, 1.9F);
		}
	}
}
