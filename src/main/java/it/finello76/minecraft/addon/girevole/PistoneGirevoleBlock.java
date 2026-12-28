package it.finello76.minecraft.addon.girevole;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * Pistone appiccicoso che invece di uscire gira, a 4 velocita'. Si piazza e si accende come quello normale; un clic a mani
 * vuote cambia la velocita' (il numero sui lati), accovacciati cambia il verso.
 * <p>
 * Quando e' acceso, tutto quello che e' attaccato davanti alla testa (vedi {@link Raccolta}) gira con lei. Quando si spegne
 * finisce il giro, cosi' ogni blocco torna esattamente dov'era. Il movimento lo fa {@link PistoneGirevoleBlockEntity}.
 */
public class PistoneGirevoleBlock extends BaseEntityBlock {
	public static final int VELOCITA_MASSIMA = 4;
	public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;
	public static final IntegerProperty VELOCITA = IntegerProperty.create("velocita", 1, VELOCITA_MASSIMA);
	/** Arriva corrente. */
	public static final BooleanProperty ACCESO = BooleanProperty.create("acceso");
	/** Gira in senso orario per chi guarda la testa del pistone. */
	public static final BooleanProperty ORARIO = BooleanProperty.create("orario");
	public static final EnumProperty<Parte> PARTE = EnumProperty.create("parte", Parte.class);

	/** INTERO da fermo; mentre gira nel mondo resta la BASE, e la TESTA (mai nel mondo) la disegna il client. */
	public enum Parte implements StringRepresentable {
		INTERO("intero"), BASE("base"), TESTA("testa");

		private final String nome;

		Parte(final String nome) {
			this.nome = nome;
		}

		@Override
		public String getSerializedName() {
			return this.nome;
		}
	}

	public PistoneGirevoleBlock(final BlockBehaviour.Properties properties) {
		super(properties);
		this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(VELOCITA, 1)
			.setValue(ACCESO, false).setValue(ORARIO, true).setValue(PARTE, Parte.INTERO));
	}

	@Override
	protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, VELOCITA, ACCESO, ORARIO, PARTE);
	}

	@Override
	public BlockState getStateForPlacement(final BlockPlaceContext context) {
		return this.defaultBlockState().setValue(FACING, context.getNearestLookingDirection().getOpposite());
	}

	@Override
	protected RenderShape getRenderShape(final BlockState state) {
		return RenderShape.MODEL;
	}

	/** Leve e pulsanti attaccati ai lati non si staccano quando gira. */
	@Override
	protected VoxelShape getBlockSupportShape(final BlockState state, final BlockGetter level, final BlockPos pos) {
		return Shapes.block();
	}

	@Override
	public BlockEntity newBlockEntity(final BlockPos pos, final BlockState state) {
		return new PistoneGirevoleBlockEntity(pos, state);
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(final Level level, final BlockState state, final BlockEntityType<T> type) {
		return createTickerHelper(type, ModGirevole.PISTONE_GIREVOLE_BE, level.isClientSide()
			? PistoneGirevoleBlockEntity::tickClient
			: PistoneGirevoleBlockEntity::tickServer);
	}

	/** Ogni tanto il server dice al client a che angolo e' arrivato (due numeri da 0 a 255). */
	@Override
	protected boolean triggerEvent(final BlockState state, final Level level, final BlockPos pos, final int b0, final int b1) {
		if (level.isClientSide() && level.getBlockEntity(pos) instanceof PistoneGirevoleBlockEntity pistone) {
			pistone.correggi((b0 << 8 | b1) * 360.0 / 65536.0);
		}
		return true;
	}

	// ---------------------------------------------------------------- velocita' e verso

	@Override
	protected InteractionResult useWithoutItem(final BlockState state, final Level level, final BlockPos pos, final Player player, final BlockHitResult hitResult) {
		if (!player.getMainHandItem().isEmpty()) {
			return InteractionResult.PASS; // con una leva in mano la si attacca al pistone
		}
		if (!level.isClientSide()) {
			if (player.isSecondaryUseActive()) {
				boolean orario = !state.getValue(ORARIO);
				level.setBlock(pos, state.setValue(ORARIO, orario), Block.UPDATE_CLIENTS);
				level.playSound(null, pos, SoundEvents.COMPARATOR_CLICK, SoundSource.BLOCKS, 0.3F, orario ? 1.1F : 0.9F);
				player.sendOverlayMessage(Component.translatable("superpistoni.pistone_girevole." + (orario ? "orario" : "antiorario")));
			} else {
				int velocita = state.getValue(VELOCITA) % VELOCITA_MASSIMA + 1;
				level.setBlock(pos, state.setValue(VELOCITA, velocita), Block.UPDATE_CLIENTS);
				level.playSound(null, pos, SoundEvents.COMPARATOR_CLICK, SoundSource.BLOCKS, 0.3F, 0.5F + velocita * 0.1F);
				player.sendOverlayMessage(Component.translatable("superpistoni.pistone_girevole.velocita", velocita));
			}
		}
		return InteractionResult.SUCCESS;
	}

	// ---------------------------------------------------------------- redstone

	@Override
	protected void onPlace(final BlockState state, final Level level, final BlockPos pos, final BlockState oldState, final boolean movedByPiston) {
		if (!oldState.is(this)) {
			this.controlla(state, level, pos);
		}
	}

	@Override
	protected void neighborChanged(final BlockState state, final Level level, final BlockPos pos, final Block block, final @Nullable Orientation orientation, final boolean movedByPiston) {
		this.controlla(state, level, pos);
	}

	private void controlla(final BlockState state, final Level level, final BlockPos pos) {
		if (!level.isClientSide()) {
			boolean acceso = corrente(level, pos, state.getValue(FACING));
			if (acceso != state.getValue(ACCESO)) {
				level.setBlock(pos, state.setValue(ACCESO, acceso), Block.UPDATE_CLIENTS);
			}
		}
	}

	/** Da tutti i lati tranne la testa, come il pistone normale (ma senza la corrente "di sbieco" dal blocco sopra). */
	private static boolean corrente(final Level level, final BlockPos pos, final Direction fronte) {
		for (Direction direction : Direction.values()) {
			if (direction != fronte && level.hasSignal(pos.relative(direction), direction)) {
				return true;
			}
		}
		return false;
	}
}
