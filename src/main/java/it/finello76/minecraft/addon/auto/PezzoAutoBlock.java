package it.finello76.minecraft.addon.auto;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * I pezzi per costruire le automobili: sono tutti cubi, cosi' si attaccano come si vuole al resto della macchina.
 * <ul>
 *   <li><b>Ruota</b>: un cubo con una ruota su un lato (FACING = il lato della ruota). Se ne mettono quante si vuole.</li>
 *   <li><b>Volante</b>: un cubo con il volante e il clacson (FACING = verso chi guida, che si siede dietro).</li>
 *   <li><b>Pulsante Avanti / Indietro</b>: cubi con un grosso bottone sopra; servono per andare avanti e indietro
 *       (FACING = la direzione della freccia).</li>
 * </ul>
 * Clic destro su un pezzo: la macchina si mette in moto e ti siedi al volante.
 */
public class PezzoAutoBlock extends Block {
	public enum Tipo {
		RUOTA,
		VOLANTE,
		AVANTI,
		INDIETRO
	}

	/**
	 * Solo per disegnare la macchina mentre viaggia: TUTTO e' il blocco normale; BASE e' solo il cubo e MOBILE solo la
	 * parte che si muove (la ruota che gira, il volante che sterza). Per i pulsanti MOBILE e' il bottone premuto.
	 */
	public enum Parte implements StringRepresentable {
		TUTTO("tutto"),
		BASE("base"),
		MOBILE("mobile");

		private final String name;

		Parte(final String name) {
			this.name = name;
		}

		@Override
		public String getSerializedName() {
			return this.name;
		}
	}

	public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
	public static final EnumProperty<Parte> PARTE = EnumProperty.create("parte", Parte.class);

	private final Tipo tipo;

	public PezzoAutoBlock(final Tipo tipo, final BlockBehaviour.Properties properties) {
		super(properties);
		this.tipo = tipo;
		this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(PARTE, Parte.TUTTO));
	}

	public Tipo tipo() {
		return this.tipo;
	}

	public static boolean is(final BlockState state, final Tipo tipo) {
		return state.getBlock() instanceof PezzoAutoBlock pezzo && pezzo.tipo == tipo;
	}

	@Override
	protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, PARTE);
	}

	@Override
	public BlockState getStateForPlacement(final BlockPlaceContext context) {
		Direction guardo = context.getHorizontalDirection();
		// ruota e volante si girano verso chi li piazza; la freccia dei pulsanti punta dove guardi
		Direction facing = this.tipo == Tipo.AVANTI || this.tipo == Tipo.INDIETRO ? guardo : guardo.getOpposite();
		return this.defaultBlockState().setValue(FACING, facing);
	}

	@Override
	protected BlockState rotate(final BlockState state, final Rotation rotation) {
		return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
	}

	@Override
	protected BlockState mirror(final BlockState state, final Mirror mirror) {
		return state.rotate(mirror.getRotation(state.getValue(FACING)));
	}

	@Override
	protected InteractionResult useWithoutItem(final BlockState state, final Level level, final BlockPos pos, final Player player, final BlockHitResult hitResult) {
		if (level instanceof ServerLevel serverLevel) {
			Montaggio.sali(serverLevel, pos, player);
		}
		return InteractionResult.SUCCESS;
	}
}
