package it.finello76.minecraft.addon.pirata;

import it.finello76.minecraft.addon.nave.Nave;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** La caccia al tesoro: chi trova il baule con le monete, e che cosa succede quando lo trova. */
public final class Tesoro {
	/** Da quanto lontano la ciurma vede il baule dalla nave. */
	public static final int VISTA_DAL_MARE = 40;
	/** Da quanto lontano lo vede un pirata a piedi (poi ci va camminando). */
	public static final int VISTA_A_PIEDI = 120;
	/** Quanto ci si deve avvicinare (di lato) per dire che e' trovato: il baule puo' anche stare in alto, su un muro. */
	public static final int VICINO = 8;

	private Tesoro() {
	}

	/** I bauli in vista che aspettano i pirati, dal piu' vicino. Un baule sepolto o dentro una casa non si vede. */
	private static List<BauleDelTesoroBlockEntity> inVista(final ServerLevel level, final BlockPos centro, final int raggio, final int altezza) {
		List<BauleDelTesoroBlockEntity> bauli = new ArrayList<>();
		for (BlockPos pos : Ciurma.cerca(level, centro, raggio, altezza, s -> s.is(ModPirati.BAULE_DEL_TESORO))) {
			if (level.getBlockEntity(pos) instanceof BauleDelTesoroBlockEntity baule && alloScoperto(level, pos)) {
				bauli.add(baule);
			}
		}
		return bauli;
	}

	private static boolean alloScoperto(final ServerLevel level, final BlockPos pos) {
		for (int y = 1; y <= 32; y++) {
			if (!level.getBlockState(pos.above(y)).is(net.minecraft.tags.BlockTags.LEAVES) && !level.getBlockState(pos.above(y)).getCollisionShape(level, pos.above(y)).isEmpty()) {
				return false;
			}
		}
		return true;
	}

	/** Un tesoro mai trovato verso cui far rotta (null: non ce ne sono intorno). */
	public static @Nullable BlockPos daCercare(final ServerLevel level, final BlockPos centro, final int raggio, final RandomSource caso) {
		List<BauleDelTesoroBlockEntity> bauli = inVista(level, centro, raggio, 32);
		bauli.removeIf(b -> !b.pronto(level) || b.trovato() && abitato(level, b.getBlockPos()));
		return bauli.isEmpty() ? null : bauli.get(caso.nextInt(bauli.size())).getBlockPos();
	}

	/** Dalla nave: "Tesoro in vista!". Tutti giu' tranne chi sta al timone, che riporta la nave all'ormeggio e poi li raggiunge. */
	public static void avvista(final ServerLevel level, final Nave nave, final List<Pirata> aBordo) {
		if (aBordo.isEmpty()) {
			return;
		}
		for (BauleDelTesoroBlockEntity baule : inVista(level, nave.blockPosition(), VISTA_DAL_MARE, 24)) {
			if (!baule.pronto(level) || baule.trovato() && abitato(level, baule.getBlockPos())) {
				continue;
			}
			if (nave.siAvvicina(baule.getBlockPos())) {
				return; // tra poco ci passa piu' vicino
			}
			Vec3 timone = nave.position().add(nave.ruota(nave.posti().getFirst().x(), nave.posti().getFirst().y(), nave.posti().getFirst().z(), nave.getYRot()));
			Pirata timoniere = aBordo.stream().min(Comparator.comparingDouble(p -> p.distanceToSqr(timone))).orElseThrow();
			if (!baule.progetta(level)) {
				// li' non c'e' posto per costruire: scendono a prendere le monete e le portano a casa
				scendonoAPrenderlo(level, nave, baule, aBordo, timoniere);
				return;
			}
			festa(level, baule, baule.moneteInTutto(), "pirata.tesoro.trovato");
			for (Pirata p : aBordo) {
				p.traslocaAlTesoro(level, baule.getBlockPos(), p != timoniere);
			}
			return;
		}
	}

	/** Vicino a questo baule abita gia' qualche pirata. */
	private static boolean abitato(final ServerLevel level, final BlockPos pos) {
		return !level.getEntitiesOfClass(Pirata.class, new net.minecraft.world.phys.AABB(pos).inflate(320.0), p -> pos.equals(p.tesoro())).isEmpty();
	}

	/** Quanto dura la sosta davanti a un isolotto, quando le monete passano di mano e quando si torna a bordo (tick alla fine). */
	private static final int SOSTA = 150;
	private static final int PRENDONO = 70;
	private static final int RISALGONO = 35;

	/** La nave si ferma e saltano giu' tutti (il timoniere resta a bordo, se non e' da solo). */
	private static void scendonoAPrenderlo(final ServerLevel level, final Nave nave, final BauleDelTesoroBlockEntity baule, final List<Pirata> aBordo, final Pirata timoniere) {
		BlockPos pos = baule.getBlockPos();
		nave.sosta(SOSTA);
		avvisa(level, pos, 320.0, Component.translatable("pirata.tesoro.scendono"));
		for (Pirata p : aBordo) {
			if (p != timoniere || aBordo.size() == 1) {
				p.sbarcaPerIlTesoro(level, pos, SOSTA + 40);
			}
		}
	}

	/** Un tick della sosta: a un certo punto le monete passano dal baule alla nave, poi tornano tutti a bordo e si riparte. */
	public static void sosta(final ServerLevel level, final Nave nave, final int manca) {
		if (manca != PRENDONO && manca != RISALGONO && manca != 0) {
			return;
		}
		List<Pirata> aTerra = level.getEntitiesOfClass(Pirata.class, nave.getBoundingBox().inflate(64.0), p -> p.inMissione() && !p.isPassenger() && nave.postoSulPonte(p) != null);
		if (manca == PRENDONO) {
			for (Pirata p : aTerra) {
				BlockPos pos = p.bottinoDaPrendere();
				if (pos != null && level.getBlockEntity(pos) instanceof BauleDelTesoroBlockEntity baule && baule.casa() == null) {
					int monete = baule.moneteInTutto();
					if (monete > 0) {
						nave.bottino().addAll(baule.svuota());
						festa(level, baule, monete, "pirata.tesoro.preso");
					}
					break;
				}
			}
		}
		for (Pirata p : aTerra) {
			if (manca == RISALGONO) {
				p.saltaABordo(nave.postoSulPonte(p));
			} else if (manca == 0) {
				p.fineMissione();
				p.startRiding(nave, true, true);
			}
		}
	}

	/** La nave e' tornata: le monete vanno nel baule di casa (se non ce l'hanno, ne mettono uno vicino a dove abitano). */
	public static void portaACasa(final ServerLevel level, final Nave nave) {
		List<Pirata> ciurma = new ArrayList<>();
		nave.getPassengers().forEach(p -> {
			if (p instanceof Pirata pirata) {
				ciurma.add(pirata);
			}
		});
		BauleDelTesoroBlockEntity casa = null;
		for (Pirata p : ciurma) {
			if (casa == null && p.tesoro() != null && level.isLoaded(p.tesoro()) && level.getBlockEntity(p.tesoro()) instanceof BauleDelTesoroBlockEntity baule) {
				casa = baule;
			}
		}
		if (casa == null && !ciurma.isEmpty() && ciurma.getFirst().hasHome()) {
			casa = nuovoBaule(level, ciurma.getFirst().getHomePosition());
		}
		BlockPos dove = casa != null ? casa.getBlockPos() : nave.blockPosition().above();
		int monete = 0;
		for (ItemStack pila : nave.bottino()) {
			monete += ModPirati.valore(pila) * pila.getCount();
			ItemStack resto = casa == null ? pila : casa.aggiungi(pila);
			if (!resto.isEmpty()) {
				Block.popResource(level, dove.above(), resto);
			}
		}
		nave.bottino().clear();
		if (casa != null) {
			for (Pirata p : ciurma) {
				if (p.tesoro() == null) {
					p.abitaAlTesoro(dove);
				}
			}
			avvisa(level, dove, 320.0, Component.translatable("pirata.tesoro.a_casa", monete));
			level.playSound(null, dove, SoundEvents.CHEST_CLOSE, SoundSource.NEUTRAL, 1.0F, 0.9F);
		}
	}

	/** Un baule nuovo per terra, all'aperto, vicino a {@code casa} (null: non c'e' posto). */
	private static @Nullable BauleDelTesoroBlockEntity nuovoBaule(final ServerLevel level, final BlockPos casa) {
		for (BlockPos pos : BlockPos.withinBoxByManhattanDistance(casa, 12, 4, 12)) {
			if (level.isLoaded(pos) && CasaPirati.vuoto(level.getBlockState(pos)) && CasaPirati.naturale(level.getBlockState(pos.below())) && alloScoperto(level, pos)) {
				level.setBlockAndUpdate(pos, ModPirati.BAULE_DEL_TESORO.defaultBlockState());
				return level.getBlockEntity(pos) instanceof BauleDelTesoroBlockEntity baule ? baule : null;
			}
		}
		return null;
	}

	/** A piedi: il baule piu' vicino con un tesoro da spendere o una casa da finire, dove questo pirata non ha gia' provato ad andare. */
	static @Nullable BlockPos cercaAPiedi(final ServerLevel level, final Pirata pirata) {
		for (BauleDelTesoroBlockEntity baule : inVista(level, pirata.blockPosition(), VISTA_A_PIEDI, 32)) {
			if ((baule.casa() != null || baule.pronto(level)) && !pirata.haRinunciato(baule.getBlockPos())) {
				return baule.getBlockPos();
			}
		}
		return null;
	}

	/** E' arrivato al baule: trova il tesoro (o si unisce a chi sta gia' costruendo) e viene ad abitare qui. */
	static boolean arriva(final ServerLevel level, final Pirata pirata, final BlockPos pos) {
		if (level.getBlockEntity(pos) instanceof BauleDelTesoroBlockEntity baule && (baule.casa() != null || baule.pronto(level) && trova(level, baule))) {
			pirata.abitaAlTesoro(pos);
			return true;
		}
		return false;
	}

	/** Aprono il baule, scelgono la casa e fanno festa (false: li' intorno non c'e' posto per costruire). */
	private static boolean trova(final ServerLevel level, final BauleDelTesoroBlockEntity baule) {
		int monete = baule.moneteInTutto();
		BlockPos pos = baule.getBlockPos();
		if (!baule.progetta(level)) {
			avvisa(level, pos, 32.0, Component.translatable(baule.problema()));
			return false;
		}
		festa(level, baule, monete, "pirata.tesoro.trovato");
		return true;
	}

	private static void festa(final ServerLevel level, final BauleDelTesoroBlockEntity baule, final int monete, final String messaggio) {
		BlockPos pos = baule.getBlockPos();
		avvisa(level, pos, 320.0, Component.translatable(messaggio, monete));
		level.playSound(null, pos, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.NEUTRAL, 1.0F, 1.1F);
		level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 40, 0.3, 0.4, 0.3, 0.3);
	}

	/** L'ultimo cubo e' al suo posto. */
	static void finita(final ServerLevel level, final BlockPos baule, final CasaPirati casa) {
		BlockPos porta = casa.pianta().porta();
		avvisa(level, baule, 320.0, Component.translatable(switch (casa.tipo()) {
			case Grotta.TIPO -> "pirata.tesoro.finita_grotta";
			case Veliero.TIPO -> "pirata.tesoro.finita_nave";
			case Passaggio.TIPO -> "pirata.tesoro.finito_passaggio";
			default -> "pirata.tesoro.finita";
		}, casa.totale()));
		level.playSound(null, porta, SoundEvents.PLAYER_LEVELUP, SoundSource.NEUTRAL, 1.0F, 1.0F);
		level.sendParticles(ParticleTypes.HAPPY_VILLAGER, porta.getX() + 0.5, porta.getY() + 1.5, porta.getZ() + 0.5, 40, 2.5, 1.5, 2.5, 0.0);
	}

	private static void avvisa(final ServerLevel level, final BlockPos dove, final double raggio, final Component messaggio) {
		for (ServerPlayer player : level.players()) {
			if (player.blockPosition().closerThan(dove, raggio)) {
				player.sendOverlayMessage(messaggio);
			}
		}
	}

	/** Un posto all'asciutto dove stare in piedi accanto al baule. */
	static Vec3 accanto(final ServerLevel level, final BlockPos baule, final RandomSource caso) {
		List<Vec3> buoni = new ArrayList<>();
		for (BlockPos pos : BlockPos.betweenClosed(baule.offset(-3, -2, -3), baule.offset(3, 2, 3))) {
			if (level.getBlockState(pos).getCollisionShape(level, pos).isEmpty() && level.getFluidState(pos).isEmpty()
				&& level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty()
				&& level.getBlockState(pos.below()).isCollisionShapeFullBlock(level, pos.below())) {
				buoni.add(Vec3.atBottomCenterOf(pos));
			}
		}
		return buoni.isEmpty() ? Vec3.atBottomCenterOf(baule.above()) : buoni.get(caso.nextInt(buoni.size()));
	}
}
