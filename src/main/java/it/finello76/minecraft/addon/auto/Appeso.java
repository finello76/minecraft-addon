package it.finello76.minecraft.addon.auto;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntitySpawnRequest;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.decoration.painting.Painting;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Una cornice (anche luminosa) o un quadro appeso a una macchina o a una nave in viaggio.
 * <p>
 * x, y, z sono il blocco dove sta, nel "sistema della macchina" come i pezzi della {@link Carrozzeria}; {@code dati} e'
 * la cornice salvata (con dentro l'oggetto), gia' girata come la macchina che guarda verso sud.
 */
public record Appeso(float x, int y, float z, CompoundTag dati) {
	public static final Codec<Appeso> CODEC = RecordCodecBuilder.create(i -> i.group(
		Codec.FLOAT.fieldOf("x").forGetter(Appeso::x),
		Codec.INT.fieldOf("y").forGetter(Appeso::y),
		Codec.FLOAT.fieldOf("z").forGetter(Appeso::z),
		CompoundTag.CODEC.fieldOf("dati").forGetter(Appeso::dati)
	).apply(i, Appeso::new));

	public static final StreamCodec<ByteBuf, Appeso> STREAM_CODEC = StreamCodec.composite(
		ByteBufCodecs.FLOAT, Appeso::x,
		ByteBufCodecs.VAR_INT, Appeso::y,
		ByteBufCodecs.FLOAT, Appeso::z,
		ByteBufCodecs.TRUSTED_COMPOUND_TAG, Appeso::dati,
		Appeso::new
	);

	private static final EntitySpawnRequest CARICA = new EntitySpawnRequest(EntitySpawnReason.LOAD, true);

	/** Si puo' portare in viaggio? Solo cornici e quadri (non i nodi dei guinzagli). */
	public static boolean siPorta(final Entity entity) {
		return entity instanceof ItemFrame || entity instanceof Painting;
	}

	/**
	 * Le cornici e i quadri appesi ai blocchi che partono: li toglie dal mondo (senza farli cadere) e li restituisce nel
	 * sistema della macchina. {@code yaw} e {@code versoSud} sono quelli usati per i blocchi, {@code base} e' l'altezza
	 * del pezzo con y=0.
	 */
	public static List<Appeso> raccogli(final ServerLevel level, final Set<BlockPos> blocchi, final double perX, final double perZ,
		final int base, final float yaw, final Rotation versoSud) {
		int minX = Integer.MAX_VALUE;
		int minY = Integer.MAX_VALUE;
		int minZ = Integer.MAX_VALUE;
		int maxX = Integer.MIN_VALUE;
		int maxY = Integer.MIN_VALUE;
		int maxZ = Integer.MIN_VALUE;
		for (BlockPos pos : blocchi) {
			minX = Math.min(minX, pos.getX());
			minY = Math.min(minY, pos.getY());
			minZ = Math.min(minZ, pos.getZ());
			maxX = Math.max(maxX, pos.getX());
			maxY = Math.max(maxY, pos.getY());
			maxZ = Math.max(maxZ, pos.getZ());
		}
		List<Appeso> appesi = new ArrayList<>();
		if (blocchi.isEmpty()) {
			return appesi;
		}
		AABB zona = new AABB(minX - 1, minY - 1, minZ - 1, maxX + 2, maxY + 2, maxZ + 2);
		for (HangingEntity appeso : level.getEntitiesOfClass(HangingEntity.class, zona, e -> siPorta(e) && e.isAlive())) {
			if (!attaccato(appeso, blocchi)) {
				continue;
			}
			CompoundTag dati = salva(level, appeso);
			Entity girato = dati == null ? null : crea(level, dati);
			if (girato == null) {
				continue;
			}
			girato.rotate(versoSud);
			dati = salva(level, girato);
			if (dati == null) {
				continue;
			}
			dati.remove("UUID"); // quando si riappende e' una cornice nuova (la posizione salvata si cambia quando si riappende)
			BlockPos pos = appeso.getPos();
			Vec3 locale = new Vec3(pos.getX() + 0.5 - perX, 0.0, pos.getZ() + 0.5 - perZ).yRot((float) Math.toRadians(yaw));
			appesi.add(new Appeso(Math.round(locale.x * 2.0) / 2.0F, pos.getY() - base, Math.round(locale.z * 2.0) / 2.0F, dati));
			appeso.discard();
		}
		return appesi;
	}

	/** E' appeso (anche solo in parte, per i quadri grandi) a uno dei blocchi? */
	private static boolean attaccato(final HangingEntity appeso, final Set<BlockPos> blocchi) {
		AABB sostegno = appeso.getBoundingBox().move(appeso.getDirection().getUnitVec3().scale(-0.5)).deflate(1.0E-7);
		for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(sostegno.minX, sostegno.minY, sostegno.minZ),
			BlockPos.containing(sostegno.maxX, sostegno.maxY, sostegno.maxZ))) {
			if (blocchi.contains(pos)) {
				return true;
			}
		}
		return false;
	}

	private static @Nullable CompoundTag salva(final Level level, final Entity entity) {
		TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
		return entity.save(output) ? output.buildResult() : null;
	}

	/** La cornice di questi dati (non ancora nel mondo). */
	public @Nullable Entity crea(final Level level) {
		return crea(level, this.dati);
	}

	private static @Nullable Entity crea(final Level level, final CompoundTag dati) {
		return EntityType.create(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), dati), level, CARICA).orElse(null);
	}

	/** Riappende la cornice nel mondo, nel blocco {@code pos}, girata come la macchina parcheggiata. */
	public void riappendi(final ServerLevel level, final BlockPos pos, final Rotation rotazione) {
		Entity entity = this.crea(level);
		if (entity == null) {
			return;
		}
		entity.rotate(rotazione);
		entity.setPos(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
		level.addFreshEntity(entity);
	}
}
