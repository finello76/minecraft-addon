package it.finello76.minecraft.addon.nave;

import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Un pezzo della nave girato in una delle 4 direzioni (timone, vele, sartiame, bandiere, ancora, cannone).
 * La forma e' data per FACING = nord e girata per le altre direzioni (come i modelli in tools/GenNavi.java).
 */
public class PezzoNaveBlock extends Block {
	public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;

	/** Come si gira quando lo piazzi. */
	public enum Verso {
		/** Guarda verso chi lo piazza (timone: chi guida sta da quella parte). */
		VERSO_DI_TE,
		/** Guarda dove guardi tu (cannone: spara davanti a te; vele: le vedi di fronte). */
		DAVANTI,
		/** Si appoggia al lato del blocco cliccato, come una scala a pioli (ancora). */
		AL_MURO
	}

	private final Map<Direction, VoxelShape> forme;
	private final Verso verso;

	public PezzoNaveBlock(final VoxelShape nord, final Verso verso, final BlockBehaviour.Properties properties) {
		super(properties);
		this.forme = Shapes.rotateHorizontal(nord);
		this.verso = verso;
		this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
	}

	@Override
	protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING);
	}

	@Override
	public BlockState getStateForPlacement(final BlockPlaceContext context) {
		Direction guardo = context.getHorizontalDirection();
		Direction facing = switch (this.verso) {
			case VERSO_DI_TE -> guardo.getOpposite();
			case DAVANTI -> guardo;
			case AL_MURO -> context.getClickedFace().getAxis().isHorizontal() ? context.getClickedFace() : guardo.getOpposite();
		};
		return this.defaultBlockState().setValue(FACING, facing);
	}

	@Override
	protected VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext context) {
		return this.forme.get(state.getValue(FACING));
	}

	@Override
	protected BlockState rotate(final BlockState state, final Rotation rotation) {
		return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
	}

	@Override
	protected BlockState mirror(final BlockState state, final Mirror mirror) {
		return state.rotate(mirror.getRotation(state.getValue(FACING)));
	}
}
