package it.finello76.minecraft.addon.coniglio;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Le sorprese che escono dal cappello magico. */
public final class Magia {
	/** Che cosa esce dal cappello; il peso dice quanto spesso (gli animali sono i piu' frequenti). */
	public enum Sorpresa {
		ANIMALE(42),
		FIORI(16),
		GIARDINO(12),
		DOLCI(14),
		TESORO(6),
		OPS(10);

		final int peso;

		Sorpresa(final int peso) {
			this.peso = peso;
		}
	}

	/** Quello che il coniglio dice dopo la magia. */
	public record Risultato(Sorpresa sorpresa, FraseConiglio frase, Object... args) {
	}

	/** Gli animali buoni che possono saltare fuori dal cappello (anche quelli grandi: e' una magia!). */
	public static final List<EntityType<? extends Animal>> ANIMALI = List.of(
		EntityTypes.PIG,
		EntityTypes.COW,
		EntityTypes.SHEEP,
		EntityTypes.CHICKEN,
		EntityTypes.RABBIT,
		EntityTypes.CAT,
		EntityTypes.PARROT,
		EntityTypes.FROG,
		EntityTypes.HORSE,
		EntityTypes.DONKEY,
		EntityTypes.LLAMA,
		EntityTypes.PANDA,
		EntityTypes.TURTLE,
		EntityTypes.ARMADILLO,
		EntityTypes.MOOSHROOM,
		EntityTypes.SNIFFER,
		EntityTypes.CAMEL
	);

	private static final List<Item> FIORI = List.of(
		Items.POPPY,
		Items.DANDELION,
		Items.BLUE_ORCHID,
		Items.ALLIUM,
		Items.AZURE_BLUET,
		Items.RED_TULIP,
		Items.ORANGE_TULIP,
		Items.WHITE_TULIP,
		Items.PINK_TULIP,
		Items.OXEYE_DAISY,
		Items.CORNFLOWER,
		Items.LILY_OF_THE_VALLEY
	);

	private static final List<Block> FIORI_PIANTATI = List.of(
		Blocks.POPPY,
		Blocks.DANDELION,
		Blocks.BLUE_ORCHID,
		Blocks.ALLIUM,
		Blocks.AZURE_BLUET,
		Blocks.RED_TULIP,
		Blocks.ORANGE_TULIP,
		Blocks.WHITE_TULIP,
		Blocks.PINK_TULIP,
		Blocks.OXEYE_DAISY,
		Blocks.CORNFLOWER,
		Blocks.LILY_OF_THE_VALLEY
	);

	private static final List<Item> DOLCETTI = List.of(Items.CAKE, Items.PUMPKIN_PIE, Items.APPLE, Items.SWEET_BERRIES);
	private static final List<Item> TESORI = List.of(Items.DIAMOND, Items.EMERALD, Items.GOLD_INGOT);

	/** Oltre questo numero di animali vicino al cappello non ne escono altri (per non riempire il mondo). */
	private static final int TROPPI_ANIMALI = 30;

	private Magia() {
	}

	/** Sceglie a caso che cosa far uscire dal cappello. */
	public static Sorpresa sceglie(final ServerLevel level, final BlockPos cappello, final RandomSource random) {
		boolean troppiAnimali = level.getEntitiesOfClass(Animal.class, new AABB(cappello).inflate(16.0)).size() >= TROPPI_ANIMALI;
		int totale = 0;
		for (Sorpresa s : Sorpresa.values()) {
			totale += s == Sorpresa.ANIMALE && troppiAnimali ? 0 : s.peso;
		}
		int n = random.nextInt(totale);
		for (Sorpresa s : Sorpresa.values()) {
			if (s == Sorpresa.ANIMALE && troppiAnimali) {
				continue;
			}
			n -= s.peso;
			if (n < 0) {
				return s;
			}
		}
		return Sorpresa.FIORI;
	}

	/** Fa uscire la sorpresa dal cappello in {@code cappello}. */
	public static Risultato esegui(final ServerLevel level, final BlockPos cappello, final Sorpresa sorpresa) {
		RandomSource random = level.getRandom();
		Vec3 bocca = new Vec3(cappello.getX() + 0.5, cappello.getY() + 0.7, cappello.getZ() + 0.5);

		// il "puff" della magia, uguale per tutte le sorprese
		level.sendParticles(ParticleTypes.POOF, bocca.x, bocca.y + 0.2, bocca.z, 18, 0.25, 0.25, 0.25, 0.03);
		level.sendParticles(ParticleTypes.END_ROD, bocca.x, bocca.y + 0.3, bocca.z, 14, 0.2, 0.3, 0.2, 0.08);
		level.playSound(null, cappello, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 1.5F, 1.2F);

		return switch (sorpresa) {
			case ANIMALE -> animale(level, cappello, bocca, random);
			case FIORI -> fiori(level, bocca, random);
			case GIARDINO -> giardino(level, cappello, bocca, random);
			case DOLCI -> dolci(level, bocca, random);
			case TESORO -> tesoro(level, bocca, random);
			case OPS -> ops(level, cappello, bocca);
		};
	}

	private static Risultato animale(final ServerLevel level, final BlockPos cappello, final Vec3 bocca, final RandomSource random) {
		// solo gli animali che stanno nello spazio sopra il cappello (niente cammelli in una stanzetta)
		List<EntityType<? extends Animal>> possibili = new ArrayList<>();
		for (EntityType<? extends Animal> tipo : ANIMALI) {
			if (level.noCollision(tipo.getSpawnAABB(bocca.x, cappello.getY() + 1.0, bocca.z))) {
				possibili.add(tipo);
			}
		}
		if (possibili.isEmpty()) {
			return fiori(level, bocca, random);
		}

		EntityType<? extends Animal> tipo = possibili.get(random.nextInt(possibili.size()));
		Animal animale = tipo.create(level, EntitySpawnReason.MOB_SUMMONED);
		if (animale == null) {
			return fiori(level, bocca, random);
		}

		animale.snapTo(bocca.x, cappello.getY() + 1.0, bocca.z, random.nextFloat() * 360.0F, 0.0F);
		animale.finalizeSpawn(level, level.getCurrentDifficultyAt(cappello), EntitySpawnReason.MOB_SUMMONED, null);
		if (random.nextInt(10) < 3) {
			animale.setAge(AgeableMob.BABY_START_AGE);
		}
		// salta fuori dal cappello con un balzo
		animale.setDeltaMovement((random.nextDouble() - 0.5) * 0.2, 0.45, (random.nextDouble() - 0.5) * 0.2);
		level.addFreshEntity(animale);
		level.sendParticles(ParticleTypes.HEART, animale.getX(), animale.getY() + animale.getBbHeight() + 0.2, animale.getZ(), 4, 0.3, 0.2, 0.3, 0.0);
		level.playSound(null, cappello, SoundEvents.PLAYER_LEVELUP, SoundSource.NEUTRAL, 0.5F, 1.6F);

		if (tipo == EntityTypes.RABBIT) {
			return new Risultato(Sorpresa.ANIMALE, FraseConiglio.CUGINO);
		}
		return new Risultato(Sorpresa.ANIMALE, FraseConiglio.ANIMALE, tipo.getDescription());
	}

	private static Risultato fiori(final ServerLevel level, final Vec3 bocca, final RandomSource random) {
		int quanti = 7 + random.nextInt(4);
		for (int i = 0; i < quanti; i++) {
			lancia(level, bocca, new ItemStack(FIORI.get(random.nextInt(FIORI.size()))), random);
		}
		level.sendParticles(ParticleTypes.HAPPY_VILLAGER, bocca.x, bocca.y + 0.5, bocca.z, 12, 0.5, 0.4, 0.5, 0.0);
		return new Risultato(Sorpresa.FIORI, FraseConiglio.FIORI);
	}

	/** Intorno al cappello, sull'erba, spuntano i fiori. Se non c'e' posto, escono dal cappello. */
	private static Risultato giardino(final ServerLevel level, final BlockPos cappello, final Vec3 bocca, final RandomSource random) {
		int piantati = 0;
		for (BlockPos p : BlockPos.betweenClosed(cappello.offset(-3, -1, -3), cappello.offset(3, 1, 3))) {
			if (p.equals(cappello) || p.distSqr(cappello) > 12.0 || random.nextInt(10) >= 6) {
				continue;
			}
			BlockState fiore = FIORI_PIANTATI.get(random.nextInt(FIORI_PIANTATI.size())).defaultBlockState();
			BlockState qui = level.getBlockState(p);
			if ((qui.isAir() || qui.is(Blocks.SHORT_GRASS)) && fiore.canSurvive(level, p)) {
				BlockPos fisso = p.immutable();
				level.setBlockAndUpdate(fisso, fiore);
				level.sendParticles(ParticleTypes.HAPPY_VILLAGER, fisso.getX() + 0.5, fisso.getY() + 0.4, fisso.getZ() + 0.5, 3, 0.25, 0.2, 0.25, 0.0);
				piantati++;
			}
		}
		if (piantati == 0) {
			return fiori(level, bocca, random);
		}
		return new Risultato(Sorpresa.GIARDINO, FraseConiglio.GIARDINO);
	}

	private static Risultato dolci(final ServerLevel level, final Vec3 bocca, final RandomSource random) {
		lancia(level, bocca, new ItemStack(Items.COOKIE, 3 + random.nextInt(3)), random);
		lancia(level, bocca, new ItemStack(DOLCETTI.get(random.nextInt(DOLCETTI.size()))), random);
		return new Risultato(Sorpresa.DOLCI, FraseConiglio.DOLCI);
	}

	private static Risultato tesoro(final ServerLevel level, final Vec3 bocca, final RandomSource random) {
		ItemStack tesoro = new ItemStack(TESORI.get(random.nextInt(TESORI.size())));
		lancia(level, bocca, tesoro, random);
		level.sendParticles(ParticleTypes.WAX_OFF, bocca.x, bocca.y + 0.6, bocca.z, 16, 0.4, 0.5, 0.4, 0.5);
		level.playSound(null, BlockPos.containing(bocca), SoundEvents.PLAYER_LEVELUP, SoundSource.NEUTRAL, 0.6F, 1.0F);
		return new Risultato(Sorpresa.TESORO, FraseConiglio.TESORO, tesoro.getHoverName());
	}

	/** La magia non riesce: solo una nuvoletta di fumo. */
	private static Risultato ops(final ServerLevel level, final BlockPos cappello, final Vec3 bocca) {
		level.sendParticles(ParticleTypes.LARGE_SMOKE, bocca.x, bocca.y + 0.3, bocca.z, 16, 0.2, 0.3, 0.2, 0.03);
		level.playSound(null, cappello, SoundEvents.FIRE_EXTINGUISH, SoundSource.NEUTRAL, 0.6F, 1.4F);
		return new Risultato(Sorpresa.OPS, FraseConiglio.OPS);
	}

	/** Un oggetto che salta fuori dal cappello e ricade li' intorno. */
	private static void lancia(final ServerLevel level, final Vec3 bocca, final ItemStack stack, final RandomSource random) {
		ItemEntity item = new ItemEntity(level, bocca.x, bocca.y, bocca.z, stack);
		double angolo = random.nextDouble() * Math.PI * 2.0;
		double forza = 0.06 + random.nextDouble() * 0.1;
		item.setDeltaMovement(Math.cos(angolo) * forza, 0.35 + random.nextDouble() * 0.15, Math.sin(angolo) * forza);
		item.setPickUpDelay(10);
		level.addFreshEntity(item);
	}

	/** Per i test: tutti gli oggetti e gli animali che possono uscire, per riconoscerli. */
	public static boolean eSorpresa(final Entity entity) {
		if (entity instanceof ItemEntity item) {
			ItemStack s = item.getItem();
			return FIORI.stream().anyMatch(s::is) || DOLCETTI.stream().anyMatch(s::is) || TESORI.stream().anyMatch(s::is) || s.is(Items.COOKIE);
		}
		return ANIMALI.contains(entity.getType());
	}
}
