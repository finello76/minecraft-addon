package com.persiane;

import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * Persiana alta due blocchi, appesa al muro davanti a una finestra.
 *
 * <p>Si apre e si chiude col tasto destro, come una botola: da chiusa copre la finestra, da aperta si ribalta sul
 * cardine e resta piatta contro il muro accanto alla finestra, come le persiane vere. Visto che da aperta sta davanti
 * a un altro pezzo di muro, aprendola il blocco si sposta di una colonna dalla parte dei cardini (e torna indietro
 * quando si chiude): per questo serve un po' di spazio libero accanto.
 *
 * <ul>
 *   <li>{@link #FACING}: da che parte guarda il davanti della persiana (verso fuori, lontano dal muro).</li>
 *   <li>{@link #HINGE}: da che parte stanno i cardini, per chi la guarda da davanti quando e' chiusa.</li>
 *   <li>{@link #OPEN}: aperta = spostata di lato contro il muro.</li>
 *   <li>{@link #INCASSATA}: messa dentro il buco della finestra, a filo del muro. Da chiusa sta sul davanti del suo
 *       blocco, da aperta finisce in diagonale, piatta sul muro davanti al pezzo accanto.</li>
 * </ul>
 * Due persiane vicine con i cardini dalle parti opposte sono una persiana a due ante: si aprono e si chiudono insieme
 * (accovacciato si muove solo quella che clicchi).
 */
public class PersianaBlock extends Block {
	public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;
	public static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;
	public static final EnumProperty<DoorHingeSide> HINGE = BlockStateProperties.DOOR_HINGE;
	public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
	public static final BooleanProperty INCASSATA = BooleanProperty.create("incassata");
	/** C'era corrente l'ultima volta che si e' controllato (per accorgersi di quando arriva e quando va via). */
	public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
	/** Da quanti controlli la corrente c'e' ancora: arrivato in fondo e' una leva, non un pulsante. */
	public static final IntegerProperty TENUTO = IntegerProperty.create("tenuto", 0, 10);

	/** Ogni quanti tick la persiana guarda se c'e' corrente intorno (anche dove andrebbe aperta). */
	private static final int CONTROLLO = 4;
	/** 10 controlli = 40 tick = 2 secondi: piu' di un pulsante di legno (30 tick). */
	private static final int LEVA = 10;

	/** Il pannello attaccato al dietro del blocco (contro il muro); le forme sono per FACING = nord. */
	private static final Map<Direction, VoxelShape> DIETRO = Shapes.rotateHorizontal(Block.boxZ(16.0, 13.0, 16.0));
	/** Il pannello sul davanti del blocco (persiana incassata nel buco della finestra, chiusa). */
	private static final Map<Direction, VoxelShape> DAVANTI = Shapes.rotateHorizontal(Block.boxZ(16.0, 0.0, 3.0));

	public PersianaBlock(final Properties properties) {
		super(properties);
		this.registerDefaultState(this.stateDefinition.any()
			.setValue(FACING, Direction.NORTH)
			.setValue(HALF, DoubleBlockHalf.LOWER)
			.setValue(HINGE, DoorHingeSide.LEFT)
			.setValue(OPEN, false)
			.setValue(INCASSATA, false)
			.setValue(POWERED, false)
			.setValue(TENUTO, 0));
	}

	@Override
	protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, HALF, HINGE, OPEN, INCASSATA, POWERED, TENUTO);
	}

	@Override
	protected VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext context) {
		boolean davanti = state.getValue(INCASSATA) && !state.getValue(OPEN);
		return (davanti ? DAVANTI : DIETRO).get(state.getValue(FACING));
	}

	// ---------------------------------------------------------------- geometria

	/** La direzione (nel mondo) in cui stanno i cardini quando e' chiusa: aprendosi va da quella parte. */
	public static Direction latoCardini(final BlockState state) {
		Direction davanti = state.getValue(FACING);
		// chi guarda la persiana da davanti ha la sinistra in senso orario rispetto al davanti
		return state.getValue(HINGE) == DoorHingeSide.LEFT ? davanti.getClockWise() : davanti.getCounterClockWise();
	}

	/** Dove sta (la meta' bassa di) questa persiana quando e' chiusa. */
	public static BlockPos posChiusa(final BlockPos basso, final BlockState state) {
		if (!state.getValue(OPEN)) {
			return basso;
		}
		BlockPos p = basso.relative(latoCardini(state).getOpposite());
		return state.getValue(INCASSATA) ? p.relative(state.getValue(FACING).getOpposite()) : p;
	}

	/** Dove va (la meta' bassa di) questa persiana quando si apre. */
	public static BlockPos posAperta(final BlockPos chiusa, final BlockState state) {
		BlockPos p = chiusa.relative(latoCardini(state));
		return state.getValue(INCASSATA) ? p.relative(state.getValue(FACING)) : p;
	}

	/** C'e' posto per una persiana (due blocchi in colonna)? Aria, erba, neve sottile... vanno bene. */
	private static boolean libero(final LevelReader level, final BlockPos basso) {
		return level.isInsideBuildHeight(basso.above())
			&& level.getBlockState(basso).canBeReplaced()
			&& level.getBlockState(basso.above()).canBeReplaced();
	}

	/** Dietro alla colonna c'e' un muro vero (pieno e non trasparente) per tutte e due le altezze? Il vetro non conta. */
	private static boolean muroDietro(final LevelReader level, final BlockPos basso, final Direction davanti) {
		Direction dietro = davanti.getOpposite();
		return level.getBlockState(basso.relative(dietro)).isSolidRender()
			&& level.getBlockState(basso.above().relative(dietro)).isSolidRender();
	}

	// ---------------------------------------------------------------- piazzamento

	@Override
	public @Nullable BlockState getStateForPlacement(final BlockPlaceContext context) {
		BlockPos pos = context.getClickedPos();
		Level level = context.getLevel();
		if (pos.getY() >= level.getMaxY() || !level.getBlockState(pos.above()).canBeReplaced(context)) {
			return null;
		}

		Direction faccia = context.getClickedFace();
		BlockState stato;
		if (faccia.getAxis().isHorizontal()) {
			// cliccando un muro (o un vetro) la persiana ci si appende sopra
			stato = appesa(context, faccia);
		} else {
			// cliccando un pavimento: si appende al muro che si sta guardando...
			Direction versoDiMe = context.getHorizontalDirection().getOpposite();
			stato = appesa(context, versoDiMe);
			if (stato == null) {
				// ...oppure, se e' nel buco di una finestra, ci si incastra a filo del muro
				stato = incassata(context, versoDiMe);
			}
		}

		if (stato == null && !level.isClientSide() && context.getPlayer() != null) {
			context.getPlayer().sendOverlayMessage(Component.translatable("persiane.non_si_aprirebbe"));
		}
		return stato;
	}

	/** Persiana appesa al muro alle sue spalle, col davanti verso {@code davanti}. */
	private @Nullable BlockState appesa(final BlockPlaceContext context, final Direction davanti) {
		Level level = context.getLevel();
		BlockPos pos = context.getClickedPos();
		Direction sinistra = davanti.getClockWise();
		Direction destra = davanti.getCounterClockWise();
		boolean cliccatoASinistra = cliccatoASinistra(context, sinistra);
		BlockState base = this.defaultBlockState().setValue(FACING, davanti).setValue(INCASSATA, false);

		// Appoggiata a un muro con una finestra accanto: e' una persiana gia' aperta, che chiudendosi va sulla finestra.
		if (muroDietro(level, pos, davanti)) {
			boolean finestraASinistra = libero(level, pos.relative(sinistra)) && !muroDietro(level, pos.relative(sinistra), davanti);
			boolean finestraADestra = libero(level, pos.relative(destra)) && !muroDietro(level, pos.relative(destra), davanti);
			if (finestraASinistra || finestraADestra) {
				boolean aSinistra = finestraASinistra && (!finestraADestra || cliccatoASinistra);
				// i cardini sono tra la finestra e il muro: la persiana chiusa li ha dalla parte opposta alla finestra
				return base.setValue(OPEN, true).setValue(HINGE, aSinistra ? DoorHingeSide.RIGHT : DoorHingeSide.LEFT);
			}
		}

		// Chiusa: si aprira' dalla parte dove c'e' posto, meglio se li' dietro c'e' un muro su cui appoggiarsi.
		DoorHingeSide cardini = sceltaCardini(level, pos, sinistra, destra, cliccatoASinistra, davanti, false);
		return cardini == null ? null : base.setValue(OPEN, false).setValue(HINGE, cardini);
	}

	/** Persiana nel buco della finestra, a filo del muro: il davanti guarda verso {@code davanti} (cioe' verso chi la mette). */
	private @Nullable BlockState incassata(final BlockPlaceContext context, final Direction davanti) {
		Level level = context.getLevel();
		BlockPos pos = context.getClickedPos();
		Direction sinistra = davanti.getClockWise();
		Direction destra = davanti.getCounterClockWise();
		DoorHingeSide cardini = sceltaCardini(level, pos.relative(davanti), sinistra, destra, cliccatoASinistra(context, sinistra), davanti, true);
		return cardini == null ? null : this.defaultBlockState()
			.setValue(FACING, davanti)
			.setValue(INCASSATA, true)
			.setValue(OPEN, false)
			.setValue(HINGE, cardini);
	}

	/**
	 * Sceglie i cardini guardando le due colonne accanto a {@code centro} (dove andrebbe la persiana aperta):
	 * devono essere libere, ed e' meglio se dietro c'e' un muro. A parita' decide da che parte si e' cliccato.
	 */
	private static @Nullable DoorHingeSide sceltaCardini(
		final Level level, final BlockPos centro, final Direction sinistra, final Direction destra,
		final boolean cliccatoASinistra, final Direction davanti, final boolean bastaLiberi
	) {
		int punteggioSinistra = punteggio(level, centro.relative(sinistra), davanti, bastaLiberi);
		int punteggioDestra = punteggio(level, centro.relative(destra), davanti, bastaLiberi);
		if (punteggioSinistra < 0 && punteggioDestra < 0) {
			return null;
		}
		if (punteggioSinistra != punteggioDestra) {
			return punteggioSinistra > punteggioDestra ? DoorHingeSide.LEFT : DoorHingeSide.RIGHT;
		}
		return cliccatoASinistra ? DoorHingeSide.LEFT : DoorHingeSide.RIGHT;
	}

	/** -1 = occupato, 0 = libero, 1 = libero e con un muro dietro. */
	private static int punteggio(final Level level, final BlockPos basso, final Direction davanti, final boolean bastaLiberi) {
		if (!libero(level, basso)) {
			return -1;
		}
		return !bastaLiberi && muroDietro(level, basso, davanti) ? 1 : 0;
	}

	/** Il punto cliccato e' nella meta' sinistra del blocco (per chi guarda la persiana da davanti)? */
	private static boolean cliccatoASinistra(final BlockPlaceContext context, final Direction sinistra) {
		Vec3 click = context.getClickLocation();
		Vec3 centro = Vec3.atCenterOf(context.getClickedPos());
		return (click.x - centro.x) * sinistra.getStepX() + (click.z - centro.z) * sinistra.getStepZ() > 0.0;
	}

	@Override
	public void setPlacedBy(final Level level, final BlockPos pos, final BlockState state, final @Nullable LivingEntity by, final ItemStack itemStack) {
		level.setBlockAndUpdate(pos.above(), state.setValue(HALF, DoubleBlockHalf.UPPER));
	}

	// ---------------------------------------------------------------- apri e chiudi

	@Override
	protected InteractionResult useWithoutItem(final BlockState state, final Level level, final BlockPos pos, final Player player, final BlockHitResult hitResult) {
		if (level.isClientSide()) {
			return InteractionResult.SUCCESS;
		}
		BlockPos basso = state.getValue(HALF) == DoubleBlockHalf.LOWER ? pos : pos.below();
		BlockState stato = level.getBlockState(basso);
		if (!(stato.getBlock() instanceof PersianaBlock)) {
			return InteractionResult.PASS;
		}

		// l'altra anta va cercata prima di spostare questa
		BlockPos compagna = player.isShiftKeyDown() ? null : compagna(level, basso, stato);
		if (!muovi(level, basso, stato, player)) {
			level.playSound(null, pos, SoundEvents.WOOD_HIT, SoundSource.BLOCKS, 1.0F, 0.6F);
			player.sendOverlayMessage(Component.translatable("persiane.bloccata"));
			return InteractionResult.SUCCESS;
		}
		if (compagna != null) {
			muovi(level, compagna, level.getBlockState(compagna), player);
		}
		return InteractionResult.SUCCESS;
	}

	/**
	 * L'altra anta di una persiana doppia: la persiana accanto (dalla parte opposta ai cardini quando sono chiuse),
	 * con i cardini dall'altra parte e nello stesso stato. Restituisce la sua meta' bassa, o null se non c'e'.
	 */
	public static @Nullable BlockPos compagna(final LevelReader level, final BlockPos basso, final BlockState state) {
		Direction cardini = latoCardini(state);
		BlockPos chiusaLei = posChiusa(basso, state).relative(cardini.getOpposite());
		BlockState comeLei = state.cycle(HINGE);
		BlockPos dove = state.getValue(OPEN) ? posAperta(chiusaLei, comeLei) : chiusaLei;
		BlockState lei = level.getBlockState(dove);
		if (lei.getBlock() instanceof PersianaBlock
			&& lei.getValue(HALF) == DoubleBlockHalf.LOWER
			&& lei.getValue(FACING) == state.getValue(FACING)
			&& lei.getValue(OPEN) == state.getValue(OPEN)
			&& lei.getValue(INCASSATA) == state.getValue(INCASSATA)
			&& latoCardini(lei) == cardini.getOpposite()) {
			return dove;
		}
		return null;
	}

	/**
	 * Apre o chiude la persiana che ha la meta' bassa in {@code basso}, spostandola nella sua altra posizione.
	 * Restituisce false (e non tocca niente) se li' non c'e' posto.
	 */
	public static boolean muovi(final Level level, final BlockPos basso, final BlockState state, final @Nullable Player player) {
		if (!(state.getBlock() instanceof PersianaBlock) || state.getValue(HALF) != DoubleBlockHalf.LOWER) {
			return false;
		}
		boolean apri = !state.getValue(OPEN);
		BlockPos chiusa = posChiusa(basso, state);
		BlockPos arrivo = apri ? posAperta(chiusa, state) : chiusa;
		if (!libero(level, arrivo)) {
			return false;
		}

		// Prima si toglie la meta' alta senza avvisare quella bassa (che altrimenti si "romperebbe" lasciando l'oggetto),
		// poi la bassa, poi si rimette tutto nella posizione nuova.
		BlockState aria = Blocks.AIR.defaultBlockState();
		level.setBlock(basso.above(), aria, Block.UPDATE_NEIGHBORS | Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
		level.setBlock(basso, aria, Block.UPDATE_ALL);
		BlockState nuova = state.setValue(OPEN, apri);
		level.setBlock(arrivo, nuova.setValue(HALF, DoubleBlockHalf.LOWER), Block.UPDATE_ALL);
		level.setBlock(arrivo.above(), nuova.setValue(HALF, DoubleBlockHalf.UPPER), Block.UPDATE_ALL);

		// lo stesso rumore delle botole di legno
		level.playSound(null, arrivo.above(), apri ? SoundEvents.WOODEN_TRAPDOOR_OPEN : SoundEvents.WOODEN_TRAPDOOR_CLOSE,
			SoundSource.BLOCKS, 1.0F, level.getRandom().nextFloat() * 0.1F + 0.9F);
		level.gameEvent(player, apri ? GameEvent.BLOCK_OPEN : GameEvent.BLOCK_CLOSE, arrivo);
		return true;
	}

	// ---------------------------------------------------------------- redstone
	//
	// Quando arriva la corrente la persiana si apre (o si chiude, se era aperta) e resta cosi': un pulsante la apre,
	// un altro colpo di pulsante la richiude. Se pero' la corrente resta accesa piu' di 2 secondi (una leva, un sensore
	// di luce diurna...) quando va via la persiana si richiude: leva accesa = aperta, leva spenta = chiusa.
	//
	// La corrente si cerca intorno a tutti e due i posti della persiana (chiusa e aperta) e anche nel muro o nel vetro
	// subito dietro: cosi' funziona un pulsante messo dentro casa, sul muro accanto alla finestra. Siccome il posto
	// vuoto non riceve avvisi dai vicini, la persiana controlla da sola ogni pochi tick.

	@Override
	protected void onPlace(final BlockState state, final Level level, final BlockPos pos, final BlockState oldState, final boolean movedByPiston) {
		if (state.getValue(HALF) == DoubleBlockHalf.LOWER && !level.getBlockTicks().hasScheduledTick(pos, this)) {
			level.scheduleTick(pos, this, CONTROLLO);
		}
	}

	@Override
	protected void neighborChanged(
		final BlockState state, final Level level, final BlockPos pos, final Block block, final @Nullable Orientation orientation, final boolean movedByPiston
	) {
		// non si muove subito (potrebbe essere a meta' di uno spostamento): ci pensa il prossimo controllo
		BlockPos basso = state.getValue(HALF) == DoubleBlockHalf.LOWER ? pos : pos.below();
		if (!level.isClientSide() && level.getBlockState(basso).is(this) && !level.getBlockTicks().hasScheduledTick(basso, this)) {
			level.scheduleTick(basso, this, 1);
		}
	}

	@Override
	protected void tick(final BlockState state, final ServerLevel level, final BlockPos pos, final RandomSource random) {
		if (state.getValue(HALF) != DoubleBlockHalf.LOWER) {
			return;
		}
		level.scheduleTick(pos, this, CONTROLLO);

		boolean corrente = alimentata(level, pos, state);
		boolean prima = state.getValue(POWERED);
		if (corrente == prima) {
			// la corrente resta: si conta quanto dura, per distinguere una leva da un pulsante
			if (corrente && state.getValue(TENUTO) < LEVA) {
				aggiorna(level, pos, state.setValue(TENUTO, state.getValue(TENUTO) + 1));
			}
			return;
		}

		BlockPos compagna = compagna(level, pos, state);
		if (corrente) {
			// e' appena arrivata: apri o chiudi
			cambia(level, pos, state, true, true);
			if (compagna != null) {
				cambia(level, compagna, level.getBlockState(compagna), true, true);
			}
		} else {
			// e' andata via: se era una leva si richiude, se era un pulsante resta com'e'
			boolean chiudi = state.getValue(TENUTO) >= LEVA;
			cambia(level, pos, state, false, chiudi && state.getValue(OPEN));
			if (compagna != null) {
				BlockState lei = level.getBlockState(compagna);
				cambia(level, compagna, lei, false, chiudi && lei.getValue(OPEN));
			}
		}
	}

	/** Segna la corrente nuova e, se serve, muove la persiana (se non c'e' posto resta dov'e'). */
	private static void cambia(final ServerLevel level, final BlockPos basso, final BlockState state, final boolean corrente, final boolean muovi) {
		BlockState nuovo = state.setValue(POWERED, corrente).setValue(TENUTO, 0);
		if (!muovi || !muovi(level, basso, nuovo, null)) {
			aggiorna(level, basso, nuovo);
		}
	}

	/** Cambia lo stato di tutte e due le meta' senza spostarle e senza disturbare i vicini. */
	private static void aggiorna(final Level level, final BlockPos basso, final BlockState state) {
		level.setBlock(basso, state.setValue(HALF, DoubleBlockHalf.LOWER), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
		level.setBlock(basso.above(), state.setValue(HALF, DoubleBlockHalf.UPPER), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
	}

	/** C'e' corrente intorno a questa persiana o all'altra anta, se e' una persiana doppia? */
	public static boolean alimentata(final Level level, final BlockPos basso, final BlockState state) {
		if (correnteIntorno(level, basso, state)) {
			return true;
		}
		BlockPos compagna = compagna(level, basso, state);
		return compagna != null && correnteIntorno(level, compagna, level.getBlockState(compagna));
	}

	private static boolean correnteIntorno(final Level level, final BlockPos basso, final BlockState state) {
		BlockPos chiusa = posChiusa(basso, state);
		Direction dietro = state.getValue(FACING).getOpposite();
		for (BlockPos colonna : new BlockPos[] {chiusa, posAperta(chiusa, state)}) {
			for (int dy = 0; dy < 2; dy++) {
				BlockPos p = colonna.above(dy);
				if (level.hasNeighborSignal(p) || level.hasNeighborSignal(p.relative(dietro))) {
					return true;
				}
			}
		}
		return false;
	}

	// ---------------------------------------------------------------- le due meta'

	@Override
	protected BlockState updateShape(
		final BlockState state, final LevelReader level, final ScheduledTickAccess ticks, final BlockPos pos,
		final Direction directionToNeighbour, final BlockPos neighbourPos, final BlockState neighbourState, final RandomSource random
	) {
		DoubleBlockHalf half = state.getValue(HALF);
		if (directionToNeighbour.getAxis() == Direction.Axis.Y && (half == DoubleBlockHalf.LOWER) == (directionToNeighbour == Direction.UP)) {
			// l'altra meta': se sparisce, sparisce anche questa
			return neighbourState.is(this) && neighbourState.getValue(HALF) != half
				? neighbourState.setValue(HALF, half)
				: Blocks.AIR.defaultBlockState();
		}
		return super.updateShape(state, level, ticks, pos, directionToNeighbour, neighbourPos, neighbourState, random);
	}

	@Override
	public BlockState playerWillDestroy(final Level level, final BlockPos pos, final BlockState state, final Player player) {
		// in creativa, rompendo la meta' alta la bassa non deve lasciare l'oggetto (come le porte)
		if (!level.isClientSide() && player.preventsBlockDrops() && state.getValue(HALF) == DoubleBlockHalf.UPPER) {
			BlockPos sotto = pos.below();
			BlockState statoSotto = level.getBlockState(sotto);
			if (statoSotto.is(this) && statoSotto.getValue(HALF) == DoubleBlockHalf.LOWER) {
				level.setBlock(sotto, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
				level.levelEvent(player, 2001, sotto, Block.getId(statoSotto));
			}
		}
		return super.playerWillDestroy(level, pos, state, player);
	}

	@Override
	protected BlockState rotate(final BlockState state, final Rotation rotation) {
		return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
	}

	@Override
	protected BlockState mirror(final BlockState state, final Mirror mirror) {
		return mirror == Mirror.NONE ? state : state.rotate(mirror.getRotation(state.getValue(FACING))).cycle(HINGE);
	}
}
