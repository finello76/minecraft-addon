package it.finello76.minecraft.addon.amico.gadget;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * Mattone segreto: sembra un normale muro di mattoni (si riconosce solo da qualche scintillina), ma i giocatori
 * ci passano attraverso. Mostri, animali, Gattodoro, oggetti e frecce invece ci sbattono contro: serve per i passaggi segreti.
 * <p>
 * Sopra ci si cammina come su un pavimento normale; accovacciandosi si scende giu' attraverso (una botola segreta).
 * Dentro non si soffoca: si vede solo il muro scuro finche' non si esce dall'altra parte.
 */
public class MattoneSegretoBlock extends Block {
	/** Scintilline color oro chiaro, piccole piccole. */
	private static final DustParticleOptions SCINTILLA = new DustParticleOptions(0xFFE9A6, 0.55F);

	public MattoneSegretoBlock(final Properties properties) {
		super(properties);
	}

	/** Vuoto per i giocatori (tranne quando ci stanno in piedi sopra), pieno per tutto il resto. */
	@Override
	protected VoxelShape getCollisionShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext context) {
		return lasciaPassare(pos, context) ? Shapes.empty() : Shapes.block();
	}

	/** Per la telecamera in terza persona resta un muro vero: cosi' non ci entra dentro mostrando le grotte. */
	@Override
	protected VoxelShape getVisualShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext context) {
		return Shapes.block();
	}

	/*
	 * Attenzione: non si puo' usare context.isPlacement() per riconoscere "lo sto piazzando", perche' anche il controllo
	 * anti-trucchi del server sui movimenti del giocatore usa un contesto "placement" (CollisionContext.withPosition):
	 * il server rimanderebbe indietro il giocatore. Per non piazzarlo addosso ai mob c'e' getStateForPlacement.
	 */
	public static boolean lasciaPassare(final BlockPos pos, final CollisionContext context) {
		if (!(context instanceof EntityCollisionContext entityContext) || !(entityContext.getEntity() instanceof Player)) {
			return false;
		}
		boolean inPiediSopra = context.isAbove(Shapes.block(), pos, false) && !context.isDescending();
		return !inPiediSopra;
	}

	/** Non si piazza addosso a mob, animali o oggetti (resterebbero incastrati); addosso ai giocatori si', tanto ci passano. */
	@Override
	public @Nullable BlockState getStateForPlacement(final BlockPlaceContext context) {
		return ingombrato(context.getLevel(), context.getClickedPos()) ? null : super.getStateForPlacement(context);
	}

	/** C'e' qualcosa (che non sia un giocatore) che resterebbe incastrato in un mattone segreto messo qui? */
	public static boolean ingombrato(final Level level, final BlockPos pos) {
		return !level.getEntities((Entity) null, new AABB(pos), entity -> !(entity instanceof Player) && entity.blocksBuilding && !entity.isRemoved()).isEmpty();
	}

	/**
	 * Ogni tanto una scintillina su un lato scoperto, come la pietrarossa ma molto piu' discreta.
	 * (Il gioco chiama animateTick solo per pochi blocchi a caso intorno al giocatore: circa una volta ogni due secondi per blocco.)
	 */
	@Override
	public void animateTick(final BlockState state, final Level level, final BlockPos pos, final RandomSource random) {
		for (int i = 0; i < 2; i++) {
			scintilla(level, pos, random);
		}
	}

	private static void scintilla(final Level level, final BlockPos pos, final RandomSource random) {
		Direction lato = Direction.getRandom(random);
		if (level.getBlockState(pos.relative(lato)).isSolidRender()) {
			return;
		}
		Direction.Axis asse = lato.getAxis();
		double fuori = 0.5 + 0.53 * lato.getAxisDirection().getStep();
		double x = asse == Direction.Axis.X ? fuori : random.nextDouble();
		double y = asse == Direction.Axis.Y ? fuori : random.nextDouble();
		double z = asse == Direction.Axis.Z ? fuori : random.nextDouble();
		level.addParticle(SCINTILLA, pos.getX() + x, pos.getY() + y, pos.getZ() + z, 0.0, 0.0, 0.0);
	}
}
