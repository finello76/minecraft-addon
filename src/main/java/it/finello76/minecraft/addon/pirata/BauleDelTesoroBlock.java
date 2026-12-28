package it.finello76.minecraft.addon.pirata;

import it.finello76.minecraft.addon.nave.PezzoNaveBlock;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/**
 * Il baule del tesoro: ci metti le monete d'oro e i pirati, quando lo trovano, si costruiscono la casa li' accanto (10 cubi
 * per ogni moneta, vedi {@link BauleDelTesoroBlockEntity}). Si apre come un baule, ma sta sempre da solo.
 */
public class BauleDelTesoroBlock extends PezzoNaveBlock implements EntityBlock {
	/** Che cosa si vede: chiuso tutto intero; aperto (o mentre si chiude) solo la cassa, e il coperchio si disegna a parte. */
	public enum Parte implements StringRepresentable {
		CHIUSO, APERTO, CHIUDE, COPERCHIO;

		@Override
		public String getSerializedName() {
			return this.name().toLowerCase(Locale.ROOT);
		}
	}

	public static final EnumProperty<Parte> PARTE = EnumProperty.create("parte", Parte.class);
	/** Ci sono monete: da aperto si vede l'oro. */
	public static final BooleanProperty PIENO = BooleanProperty.create("pieno");

	public BauleDelTesoroBlock(final BlockBehaviour.Properties properties) {
		super(Block.box(0, 0, 1.5, 16, 14.5, 14.5), Verso.VERSO_DI_TE, properties);
		this.registerDefaultState(this.defaultBlockState().setValue(PARTE, Parte.CHIUSO).setValue(PIENO, false));
	}

	@Override
	protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(PARTE, PIENO);
	}

	@Override
	public @Nullable BlockEntity newBlockEntity(final BlockPos pos, final BlockState state) {
		return new BauleDelTesoroBlockEntity(pos, state);
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(final Level level, final BlockState state, final BlockEntityType<T> type) {
		return level.isClientSide() && type == ModPirati.BAULE_BE ? (l, pos, stato, be) -> ((BauleDelTesoroBlockEntity) be).muoviCoperchio(stato) : null;
	}

	@Override
	protected InteractionResult useWithoutItem(final BlockState state, final Level level, final BlockPos pos, final Player player, final BlockHitResult hitResult) {
		if (level instanceof ServerLevel && level.getBlockEntity(pos) instanceof BauleDelTesoroBlockEntity baule) {
			player.openMenu(baule);
		}
		return InteractionResult.SUCCESS;
	}

	/** Il coperchio ha finito di scendere. */
	@Override
	protected void tick(final BlockState state, final ServerLevel level, final BlockPos pos, final RandomSource random) {
		if (level.getBlockEntity(pos) instanceof BauleDelTesoroBlockEntity baule) {
			baule.aggiornaCoperchio(true);
		}
	}
}
