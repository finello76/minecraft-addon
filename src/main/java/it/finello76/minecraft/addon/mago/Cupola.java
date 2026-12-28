package it.finello76.minecraft.addon.mago;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CactusBlock;
import net.minecraft.world.level.block.CarpetBlock;
import net.minecraft.world.level.block.CraftingTableBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.PathBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.MudBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.NoteBlock;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.SoulSandBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.StemBlock;
import net.minecraft.world.level.block.TntBlock;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * La magia del bastone: intorno a chi lo tiene in mano si alzano i cubi del terreno (un anello, sotto i piedi resta) e
 * tutti gli ostacoli, che vanno a formare una cupola che cammina con lui. Quando si allontana, ogni cubo torna da solo al
 * suo posto (vedi {@link CuboFluttuanteBlockEntity}). Le cose delicate non si muovono: contenitori, letti, porte, redstone,
 * acqua, campi coltivati, le macchine e gli ascensori di questo mod, e quello a cui sono attaccate.
 */
public final class Cupola {
	/** Quanto lontano arriva la magia (blocchi). */
	public static final double RAGGIO = 4.6;
	/** I cubi gia' in aria cadono un po' piu' in la', cosi' sul bordo non ballano su e giu'. */
	private static final double RAGGIO_CADUTA = RAGGIO + 0.7;
	/** Il terreno sotto i piedi: qui non si alza... */
	private static final double PIEDI = 2.6;
	/** ...e se era alzato torna giu', in tempo per camminarci sopra. */
	private static final double PIEDI_CADUTA = 2.2;
	/** Quanto piu' in basso dei piedi si prende ancora il terreno (discese, buche). */
	private static final int SOTTO = 4;

	/** Cambia il blocco e basta: niente oggetti che cadono, torce che si staccano, sabbia che frana. */
	static final int SENZA_EFFETTI = Block.UPDATE_CLIENTS | Block.UPDATE_SKIP_ALL_SIDEEFFECTS;

	private static final DustParticleOptions SCINTILLA = new DustParticleOptions(0x5CC8FF, 0.7F);
	private static final Map<UUID, Vec3> PRIMA = new HashMap<>();

	private Cupola() {
	}

	/** Il bastone e' in mano e la magia puo' funzionare (non da spettatori, ne' guidando macchine, navi o slitta). */
	public static boolean attiva(final ServerPlayer player) {
		return player.isAlive() && !player.isSpectator() && player.mayBuild()
			&& (player.getMainHandItem().is(ModMago.BASTONE_MAGICO) || player.getOffhandItem().is(ModMago.BASTONE_MAGICO))
			&& player.getRootVehicle() instanceof LivingEntity;
	}

	static void tick(final MinecraftServer server) {
		List<ServerPlayer> players = server.getPlayerList().getPlayers();
		for (ServerPlayer player : players) {
			if (attiva(player)) {
				alza(player);
			} else {
				PRIMA.remove(player.getUUID());
			}
		}
		if (PRIMA.size() > players.size()) {
			PRIMA.keySet().removeIf(id -> server.getPlayerList().getPlayer(id) == null);
		}
	}

	/** Il primo strato di blocchi che per il mago e' un ostacolo; quelli piu' bassi sono terreno. */
	private static int livelloPiedi(final Entity chi) {
		return Mth.floor(chi.getY() + 0.55);
	}

	/** Un cubo gia' in aria deve restarci? */
	static boolean resta(final ServerPlayer player, final BlockPos pos) {
		Entity chi = player.getRootVehicle();
		double dx = pos.getX() + 0.5 - chi.getX();
		double dy = pos.getY() + 0.5 - chi.getY();
		double dz = pos.getZ() + 0.5 - chi.getZ();
		double piano = dx * dx + dz * dz;
		if (piano + dy * dy > RAGGIO_CADUTA * RAGGIO_CADUTA) {
			return false;
		}
		return pos.getY() >= livelloPiedi(chi) || piano >= PIEDI_CADUTA * PIEDI_CADUTA;
	}

	private record Alzata(BlockPos pos, BlockState stato, boolean ostacolo, int carico) {
	}

	private static void alza(final ServerPlayer player) {
		ServerLevel level = player.level();
		Entity chi = player.getRootVehicle();
		Vec3 qui = chi.position();
		Vec3 prima = PRIMA.put(player.getUUID(), qui);
		Vec3 passo = prima == null ? Vec3.ZERO : qui.subtract(prima).multiply(1.0, 0.0, 1.0);
		boolean cammina = passo.lengthSqr() > 0.0025;
		Vec3 verso = cammina ? passo.normalize() : Vec3.ZERO;

		int base = livelloPiedi(chi);
		int r = Mth.ceil(RAGGIO);
		BlockPos centro = BlockPos.containing(qui.x, base, qui.z);
		AABB zona = new AABB(centro).inflate(r + 1);
		List<AABB> appesi = level.getEntitiesOfClass(HangingEntity.class, zona).stream().map(e -> e.getBoundingBox().inflate(0.2)).toList();
		List<Alzata> daAlzare = new ArrayList<>();

		for (BlockPos pos : BlockPos.betweenClosed(centro.offset(-r, -SOTTO, -r), centro.offset(r, r, r))) {
			double dx = pos.getX() + 0.5 - qui.x;
			double dy = pos.getY() + 0.5 - qui.y;
			double dz = pos.getZ() + 0.5 - qui.z;
			double piano = dx * dx + dz * dz;
			if (piano + dy * dy > RAGGIO * RAGGIO) {
				continue;
			}
			boolean ostacolo = pos.getY() >= base;
			if (!ostacolo && piano < PIEDI * PIEDI) {
				continue;
			}
			BlockState stato = level.getBlockState(pos);
			if (stato.isAir()) {
				continue;
			}
			if (stato.is(ModMago.CUBO_FLUTTUANTE)) {
				if (level.getBlockEntity(pos) instanceof CuboFluttuanteBlockEntity cubo && !cubo.su() && !dietro(cammina, verso, dx, dz)) {
					cubo.riprendi(player.getUUID());
				}
				continue;
			}
			boolean carico = eCarico(stato);
			if (!carico && !eSollevabile(level, pos, stato)) {
				continue;
			}
			// il terreno alle spalle di chi cammina non si rialza: li' il mago e' gia' passato
			if (!ostacolo && (dietro(cammina, verso, dx, dz) || !carico && !scoperto(level, pos))) {
				continue;
			}
			if (!level.mayInteract(player, pos) || !carico && trattenuto(level, pos)) {
				continue;
			}
			AABB cella = new AABB(pos);
			if (appesi.stream().anyMatch(cella::intersects)) {
				continue;
			}
			int sopra = carico ? appoggio(level, pos) : 0;
			daAlzare.add(new Alzata(pos.immutable(), stato, pos.getY() - sopra >= base, sopra));
		}

		for (Alzata a : daAlzare) {
			level.setBlock(a.pos, ModMago.CUBO_FLUTTUANTE.defaultBlockState(), SENZA_EFFETTI);
			if (level.getBlockEntity(a.pos) instanceof CuboFluttuanteBlockEntity cubo) {
				cubo.solleva(a.stato, player.getUUID(), a.ostacolo, a.carico);
			}
		}
		effetti(level, player, !daAlzare.isEmpty());
	}

	private static boolean dietro(final boolean cammina, final Vec3 verso, final double dx, final double dz) {
		return cammina && dx * verso.x + dz * verso.z < 0.0;
	}

	/** Un tintinnio quando si alzano i cubi e qualche scintilla azzurra sulla cupola. */
	private static void effetti(final ServerLevel level, final ServerPlayer player, final boolean alzati) {
		RandomSource random = level.getRandom();
		if (alzati && player.tickCount % 6 == 0) {
			level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.5F, 0.7F + random.nextFloat() * 0.6F);
		}
		if (player.tickCount % 3 == 0) {
			double giro = random.nextDouble() * Math.PI * 2.0;
			double alto = random.nextDouble();
			double largo = Math.sqrt(1.0 - alto * alto) * RAGGIO;
			level.sendParticles(SCINTILLA, player.getX() + Math.cos(giro) * largo, player.getY() + 0.3 + alto * RAGGIO,
				player.getZ() + Math.sin(giro) * largo, 1, 0.0, 0.0, 0.0, 0.0);
		}
	}

	/** Il terreno si alza solo se si vede il suo sopra: aria o piante, anche se le piante sono gia' in volo. */
	private static boolean scoperto(final Level level, final BlockPos pos) {
		BlockPos sopra = pos.above();
		BlockState stato = level.getBlockState(sopra);
		if (stato.is(ModMago.CUBO_FLUTTUANTE)) {
			return level.getBlockEntity(sopra) instanceof CuboFluttuanteBlockEntity cubo && cubo.carico() > 0;
		}
		return stato.isAir() || eCarico(stato) || !stato.isCollisionShapeFullBlock(level, sopra);
	}

	/** Piante, neve e tappeti: volano appoggiati al loro cubo. I campi coltivati invece no, restano fermi. */
	public static boolean eCarico(final BlockState stato) {
		Block block = stato.getBlock();
		return (block instanceof VegetationBlock && !(block instanceof CropBlock || block instanceof StemBlock || block instanceof NetherWartBlock)
			|| block instanceof SnowLayerBlock || block instanceof CarpetBlock)
			&& stato.getFluidState().isEmpty() && !stato.hasBlockEntity();
	}

	private static int appoggio(final Level level, final BlockPos pos) {
		BlockState sotto = level.getBlockState(pos.below());
		boolean doppia = eCarico(sotto) || level.getBlockEntity(pos.below()) instanceof CuboFluttuanteBlockEntity cubo && cubo.carico() > 0;
		return doppia ? 2 : 1;
	}

	/** I cubi veri e propri, piu' scale, lastre, muretti, staccionate, vetri e foglie. */
	public static boolean eSollevabile(final Level level, final BlockPos pos, final BlockState stato) {
		if (stato.isAir() || stato.hasBlockEntity() || !stato.getFluidState().isEmpty() || stato.getDestroySpeed(level, pos) < 0.0F
			|| stato.isSignalSource() || PoiTypes.hasPoi(stato)) {
			return false;
		}
		Block block = stato.getBlock();
		if (block instanceof PistonBaseBlock || block instanceof TntBlock || block instanceof RedstoneLampBlock || block instanceof NoteBlock
			|| block instanceof CraftingTableBlock) {
			return false;
		}
		String mod = BuiltInRegistries.BLOCK.getKey(block).getNamespace();
		if (mod.equals("superpistoni") || mod.equals("cubodeltempo")) {
			return false;
		}
		return block instanceof StairBlock || block instanceof SlabBlock || block instanceof WallBlock || block instanceof FenceBlock
			|| block instanceof IronBarsBlock || block instanceof LeavesBlock || block instanceof PathBlock || block instanceof CactusBlock
			|| block instanceof SoulSandBlock || block instanceof MudBlock
			|| mod.equals("lastreverticali")
			|| stato.isCollisionShapeFullBlock(level, pos);
	}

	/** Tiene su qualcosa di delicato (un baule, una porta, una torcia) o l'acqua: questo cubo deve restare dov'e'. */
	private static boolean trattenuto(final Level level, final BlockPos pos) {
		for (Direction lato : Direction.values()) {
			BlockPos vicino = pos.relative(lato);
			BlockState stato = level.getBlockState(vicino);
			if (stato.isAir() || stato.is(ModMago.CUBO_FLUTTUANTE) || eCarico(stato) || eSollevabile(level, vicino, stato)) {
				continue;
			}
			if (!stato.getFluidState().isEmpty() || lato == Direction.UP || !stato.isCollisionShapeFullBlock(level, vicino)) {
				return true;
			}
		}
		return false;
	}
}
