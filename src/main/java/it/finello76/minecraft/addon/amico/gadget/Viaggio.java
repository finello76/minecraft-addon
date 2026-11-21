package it.finello76.minecraft.addon.amico.gadget;

import it.finello76.minecraft.addon.amico.Frase;
import it.finello76.minecraft.addon.amico.Rotellino;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Il viaggio attraverso il Portale Chissadove: la prima volta sceglie un posto a caso lontano (800-2500 blocchi),
 * costruisce li' un portale di ritorno e li collega. Poi si puo' andare e tornare quante volte si vuole.
 */
public final class Viaggio {
	private static final int DISTANZA_MIN = 800;
	private static final int DISTANZA_MAX = 2500;
	private static final int TENTATIVI = 14;
	/** Pausa (in tick) tra un viaggio e l'altro dello stesso giocatore. */
	private static final int PAUSA = 40;

	private record Richiesta(ServerLevel level, UUID player, BlockPos portale) {
	}

	private static final Map<UUID, Long> ULTIMO_VIAGGIO = new HashMap<>();
	private static final List<Richiesta> IN_ATTESA = new ArrayList<>();

	private Viaggio() {
	}

	/** Chiamato dal portale quando un giocatore ci entra: il viaggio parte alla fine del tick. */
	public static void entra(final ServerLevel level, final ServerPlayer player, final BlockPos portale) {
		long now = level.getGameTime();
		Long ultimo = ULTIMO_VIAGGIO.get(player.getUUID());
		if (ultimo != null && now - ultimo < PAUSA) {
			return;
		}
		ULTIMO_VIAGGIO.put(player.getUUID(), now);
		IN_ATTESA.add(new Richiesta(level, player.getUUID(), portale.immutable()));
	}

	static void eseguiInAttesa(final MinecraftServer server) {
		if (IN_ATTESA.isEmpty()) {
			return;
		}
		List<Richiesta> richieste = new ArrayList<>(IN_ATTESA);
		IN_ATTESA.clear();
		for (Richiesta r : richieste) {
			ServerPlayer player = server.getPlayerList().getPlayer(r.player());
			if (player != null && player.level() == r.level() && player.isAlive()) {
				viaggia(r.level(), player, r.portale());
			}
		}
	}

	private static void viaggia(final ServerLevel level, final ServerPlayer player, final BlockPos portale) {
		BlockState stato = level.getBlockState(portale);
		if (!(stato.getBlock() instanceof PortaleBlock blocco) || !(level.getBlockEntity(portale) instanceof PortaleBlockEntity porta)) {
			return;
		}

		BlockPos gemello = porta.getGemello();
		if (blocco.isRitorno()) {
			if (gemello == null || !level.getBlockState(gemello).is(ModGadget.PORTALE_CHISSADOVE)) {
				// il portale di partenza non c'e' piu': questo si spegne
				player.sendOverlayMessage(Component.translatable("superpistoni.portale.spento"));
				level.sendParticles(ParticleTypes.POOF, portale.getX() + 0.5, portale.getY() + 1.0, portale.getZ() + 0.5, 30, 0.3, 0.8, 0.3, 0.02);
				level.setBlock(portale.above(), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
				level.setBlock(portale, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
				return;
			}
			teletrasporta(level, player, gemello, Frase.CASA);
			return;
		}

		if (level.dimension() != Level.OVERWORLD) {
			player.sendOverlayMessage(Component.translatable("superpistoni.portale.solo_mondo"));
			return;
		}

		if (gemello == null || !level.getBlockState(gemello).is(ModGadget.PORTALE_RITORNO)) {
			gemello = costruisciRitorno(level, portale, player.getRandom());
			if (gemello == null) {
				player.sendOverlayMessage(Component.translatable("superpistoni.portale.nessun_posto"));
				return;
			}
			porta.setGemello(gemello);
			if (level.getBlockEntity(gemello) instanceof PortaleBlockEntity ritorno) {
				ritorno.setGemello(portale);
			}
		}
		teletrasporta(level, player, gemello, Frase.PORTALE);
	}

	/** Porta il giocatore (e il suo Gattodoro, se non e' seduto) davanti al portale d'arrivo. */
	private static void teletrasporta(final ServerLevel level, final ServerPlayer player, final BlockPos arrivo, final Frase commento) {
		Direction davanti = level.getBlockState(arrivo).getValue(PortaleBlock.FACING);
		Vec3 dove = puntoDavanti(level, arrivo, davanti);
		List<Rotellino> amici = level.getEntitiesOfClass(Rotellino.class, player.getBoundingBox().inflate(16), r -> r.isOwnedBy(player) && !r.isOrderedToSit());

		effetti(level, player.position());
		player.teleportTo(level, dove.x, dove.y, dove.z, Set.of(), davanti.toYRot(), 0.0F, true);
		player.resetFallDistance();
		Direction lato = davanti.getClockWise();
		for (int i = 0; i < amici.size(); i++) {
			Rotellino robot = amici.get(i);
			robot.teleportTo(dove.x + lato.getStepX() * (1.2 + i), dove.y, dove.z + lato.getStepZ() * (1.2 + i));
			robot.getNavigation().stop();
			if (i == 0) {
				robot.diciSalutando(commento, Rotellino.nomeDi(player));
			}
		}
		effetti(level, dove);
	}

	private static void effetti(final ServerLevel level, final Vec3 pos) {
		level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.PLAYER_TELEPORT, SoundSource.PLAYERS, 1.0F, 1.0F);
		level.sendParticles(ParticleTypes.PORTAL, pos.x, pos.y + 1.0, pos.z, 60, 0.4, 0.8, 0.4, 0.3);
	}

	/** Due blocchi davanti al portale, sul terreno. */
	private static Vec3 puntoDavanti(final ServerLevel level, final BlockPos portale, final Direction davanti) {
		BlockPos base = portale.relative(davanti, 2);
		BlockPos stessoLivello = new BlockPos(base.getX(), portale.getY(), base.getZ());
		if (siPuoStare(level, stessoLivello)) {
			return Vec3.atBottomCenterOf(stessoLivello);
		}
		int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, base.getX(), base.getZ());
		return Vec3.atBottomCenterOf(new BlockPos(base.getX(), y, base.getZ()));
	}

	private static boolean siPuoStare(final ServerLevel level, final BlockPos piedi) {
		BlockState sotto = level.getBlockState(piedi.below());
		return sotto.isFaceSturdy(level, piedi.below(), Direction.UP)
			&& level.getBlockState(piedi).getCollisionShape(level, piedi).isEmpty()
			&& level.getBlockState(piedi.above()).getCollisionShape(level, piedi.above()).isEmpty()
			&& level.getFluidState(piedi).isEmpty();
	}

	/** Cerca un posto asciutto e sicuro lontano dal portale e ci costruisce il portale di ritorno. */
	private static @Nullable BlockPos costruisciRitorno(final ServerLevel level, final BlockPos origine, final RandomSource random) {
		for (int tentativo = 0; tentativo < TENTATIVI; tentativo++) {
			double angolo = random.nextDouble() * Math.PI * 2.0;
			int distanza = DISTANZA_MIN + random.nextInt(DISTANZA_MAX - DISTANZA_MIN);
			int x = origine.getX() + (int) (Math.cos(angolo) * distanza);
			int z = origine.getZ() + (int) (Math.sin(angolo) * distanza);
			if (!level.getWorldBorder().isWithinBounds(x, z)) {
				continue;
			}

			// controllo veloce del bioma (senza generare il terreno): niente mari e fiumi
			Holder<Biome> bioma = level.getUncachedNoiseBiome(x >> 2, level.getSeaLevel() >> 2, z >> 2);
			if (bioma.is(BiomeTags.IS_OCEAN) || bioma.is(BiomeTags.IS_DEEP_OCEAN) || bioma.is(BiomeTags.IS_RIVER)) {
				continue;
			}

			level.getChunk(x >> 4, z >> 4);
			for (int dx = 0; dx <= 8; dx += 4) {
				for (int dz = 0; dz <= 8; dz += 4) {
					BlockPos posto = postoBuono(level, x + dx, z + dz);
					if (posto != null) {
						BlockState portale = ModGadget.PORTALE_RITORNO.defaultBlockState().setValue(PortaleBlock.FACING, Direction.SOUTH);
						level.setBlock(posto.above(), portale.setValue(PortaleBlock.HALF, DoubleBlockHalf.UPPER), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
						level.setBlock(posto, portale.setValue(PortaleBlock.HALF, DoubleBlockHalf.LOWER), Block.UPDATE_ALL);
						return posto;
					}
				}
			}
		}
		return null;
	}

	/** Terreno solido (non foglie o tronchi, non acqua), due blocchi liberi sopra e un posto dove arrivare davanti. */
	private static @Nullable BlockPos postoBuono(final ServerLevel level, final int x, final int z) {
		int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
		BlockPos piedi = new BlockPos(x, y, z);
		BlockState terreno = level.getBlockState(piedi.below());
		if (terreno.is(BlockTags.LEAVES) || terreno.is(BlockTags.LOGS) || !terreno.getFluidState().isEmpty()) {
			return null;
		}
		if (!terreno.isFaceSturdy(level, piedi.below(), Direction.UP) || y + 2 > level.getMaxY()) {
			return null;
		}
		for (BlockPos p : new BlockPos[] {piedi, piedi.above()}) {
			BlockState s = level.getBlockState(p);
			if (!s.canBeReplaced() || !s.getFluidState().isEmpty()) {
				return null;
			}
		}
		// davanti al portale (a sud) ci deve essere un posto dove stare in piedi
		BlockPos arrivo = piedi.south(2);
		return siPuoStare(level, arrivo) || siPuoStare(level, arrivo.above()) || siPuoStare(level, arrivo.below()) ? piedi : null;
	}
}
