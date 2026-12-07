package it.finello76.minecraft.addon.natale;

import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.animal.equine.Horse;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * La renna: e' un cavallo (si cavalca, si sella, si addomestica, mangia come un cavallo) con le corna e il pelo da
 * renna. Col guinzaglio si lega a un'altra renna (sneak + click sull'altra renna mentre la tieni al guinzaglio) o alla
 * slitta (sneak + click sulla slitta): le renne legate alla slitta, direttamente o una dietro l'altra, si mettono in
 * fila a due a due davanti alla slitta e volano con lei.
 */
public class Renna extends Horse {
	/** Dove sta nella fila davanti alla slitta (calcolato a ogni tick, su server e client). */
	private @Nullable Slitta slittaAttaccata;

	public Renna(final EntityType<? extends Horse> type, final Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createRennaAttributes() {
		return AbstractHorse.createBaseHorseAttributes().add(Attributes.MOVEMENT_SPEED, 0.25);
	}

	@Override
	public void tick() {
		super.tick();
		this.slittaAttaccata = this.isVehicle() || this.isPassenger() ? null : cercaSlitta();
		if (this.slittaAttaccata != null) {
			Slitta s = this.slittaAttaccata;
			List<Renna> squadra = s.squadra();
			int i = squadra.indexOf(this);
			if (i >= 0) {
				Vec3 posto = s.postoRenna(i, squadra.size());
				this.setPos(posto);
				this.setDeltaMovement(Vec3.ZERO);
				this.setYRot(s.getYRot());
				this.setYBodyRot(s.getYRot());
				this.setYHeadRot(s.getYRot());
				this.resetFallDistance();
				this.setNoGravity(true);
				this.getNavigation().stop();
				return;
			}
		}
		if (this.isNoGravity()) {
			this.setNoGravity(false);
		}
	}

	/** La slitta in fondo alla catena di guinzagli (renna legata a renna legata a ... slitta), se c'e'. */
	public @Nullable Slitta cercaSlitta() {
		Entity capo = this.getLeashHolder();
		for (int i = 0; i < 32 && capo instanceof Renna r; i++) {
			capo = r.getLeashHolder();
		}
		return capo instanceof Slitta s && !s.isRemoved() ? s : null;
	}

	public boolean attaccataAllaSlitta() {
		return this.slittaAttaccata != null;
	}

	/** Attaccata alla slitta non soffoca e non cade, anche se il suo posto nella fila e' dentro un albero. */
	@Override
	public boolean isInWall() {
		return this.cercaSlitta() == null && super.isInWall();
	}

	/** Con un click (anche senza Shift) le renne che tieni al guinzaglio si legano a questa. */
	@Override
	public net.minecraft.world.InteractionResult interact(final net.minecraft.world.entity.player.Player player,
		final net.minecraft.world.InteractionHand hand, final Vec3 location) {
		if (!this.isBaby() && this.isAlive() && Slitta.attaccaRenne(this, player)) {
			return net.minecraft.world.InteractionResult.SUCCESS;
		}
		return super.interact(player, hand, location);
	}

	/** Anche col clic sinistro: le renne al guinzaglio si legano a questa invece di colpirla. */
	@Override
	public boolean skipAttackInteraction(final Entity source) {
		if (source instanceof net.minecraft.world.entity.player.Player player && !this.isBaby() && Slitta.attaccaRenne(this, player)) {
			return true;
		}
		return super.skipAttackInteraction(source);
	}

	@Override
	public double leashSnapDistance() {
		return 24.0;
	}

	@Override
	public boolean canMate(final Animal partner) {
		return partner != this && partner instanceof Renna r && this.canParent() && r.canParent();
	}

	@Override
	public @Nullable AgeableMob getBreedOffspring(final ServerLevel level, final AgeableMob partner) {
		Renna piccola = ModNatale.RENNA.create(level, EntitySpawnReason.BREEDING);
		if (piccola != null && partner instanceof AbstractHorse altro) {
			this.setOffspringAttributes(altro, piccola);
		}
		return piccola;
	}

	/** Le renne "grugniscono": il verso del cavallo, piu' basso. */
	@Override
	public float getVoicePitch() {
		return super.getVoicePitch() * 0.75F;
	}
}
