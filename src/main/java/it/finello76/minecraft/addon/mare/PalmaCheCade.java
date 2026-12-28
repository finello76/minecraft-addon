package it.finello76.minecraft.addon.mare;

import it.finello76.minecraft.addon.auto.Automobile;
import it.finello76.minecraft.addon.auto.Carrozzeria;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * La palma rimasta senza noci mentre cade: tiene i suoi blocchi e si rovescia dalla parte dove guarda (yRot), girando
 * attorno alla base del tronco. Arrivata a terra lascia i pezzi lungo la caduta, da raccogliere. Non fa male a nessuno.
 */
public class PalmaCheCade extends Entity {
	/** Quanto ci mette ad arrivare a terra, in tick. */
	public static final int DURATA = 28;
	private static final EntityDataAccessor<Carrozzeria> PEZZI = SynchedEntityData.defineId(PalmaCheCade.class, Automobile.SERIALIZER);

	public PalmaCheCade(final EntityType<? extends PalmaCheCade> type, final Level level) {
		super(type, level);
		this.noPhysics = true;
		this.setNoGravity(true);
	}

	@Override
	protected void defineSynchedData(final SynchedEntityData.Builder builder) {
		builder.define(PEZZI, Carrozzeria.VUOTA);
	}

	/** I blocchi della palma: x e z del centro e y del fondo, rispetto alla base del tronco. */
	public Carrozzeria getPezzi() {
		return this.entityData.get(PEZZI);
	}

	public void setPezzi(final Carrozzeria pezzi) {
		this.entityData.set(PEZZI, pezzi);
	}

	/** Da che parte cade. */
	public Vec3 verso() {
		float giro = this.getYRot() * Mth.DEG_TO_RAD;
		return new Vec3(-Mth.sin(giro), 0, Mth.cos(giro));
	}

	/** Quanto e' inclinata, in gradi: parte piano e accelera, fino a 90. */
	public float inclinazione(final float partialTicks) {
		float t = Math.min((this.tickCount + partialTicks) / DURATA, 1.0F);
		return 90.0F * t * t;
	}

	@Override
	public void tick() {
		super.tick();
		if (this.level() instanceof ServerLevel level && this.tickCount >= DURATA) {
			this.arrivaATerra(level);
			this.discard();
		}
	}

	private void arrivaATerra(final ServerLevel level) {
		Vec3 verso = this.verso();
		for (Carrozzeria.Pezzo p : this.getPezzi().pezzi()) {
			// sdraiata: l'altezza diventa distanza dalla base
			double avanti = p.x() * verso.x + p.z() * verso.z;
			double lungo = p.y() + 0.5 - avanti;
			Vec3 punto = new Vec3(this.getX() + p.x() + verso.x * lungo, this.getY() + Math.max(0.2, -avanti), this.getZ() + p.z() + verso.z * lungo);
			BlockPos casella = BlockPos.containing(punto);
			if (!level.getBlockState(casella).getCollisionShape(level, casella).isEmpty()) {
				punto = this.position().add(0, 0.2, 0); // li' c'e' un muro: il pezzo resta alla base
				casella = this.blockPosition();
			}
			level.levelEvent(2001, casella, Block.getId(p.stato())); // rumore e schegge
			ItemEntity pezzo = new ItemEntity(level, punto.x, punto.y, punto.z, new ItemStack(p.stato().getBlock()));
			pezzo.setDefaultPickUpDelay();
			level.addFreshEntity(pezzo);
		}
	}

	@Override
	public boolean hurtServer(final ServerLevel level, final DamageSource source, final float damage) {
		return false;
	}

	@Override
	protected void readAdditionalSaveData(final ValueInput input) {
		this.setPezzi(input.read("Pezzi", Carrozzeria.CODEC).orElse(Carrozzeria.VUOTA));
	}

	@Override
	protected void addAdditionalSaveData(final ValueOutput output) {
		output.store("Pezzi", Carrozzeria.CODEC, this.getPezzi());
	}
}
