package it.finello76.minecraft.addon.mago;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * Il posto lasciato vuoto da un cubo che sta fluttuando. Non si vede (il cubo in volo lo disegna il client), non si puo'
 * cliccare ne' rompere. Chi ci cammina sopra resta su, come se il cubo ci fosse ancora: cosi' non si cade mai nei buchi.
 * Chi invece ci arriva di fianco (un muro, un albero, una collina) ci passa attraverso.
 */
public class CuboFluttuanteBlock extends BaseEntityBlock {
	/** Quanto puo' stare piu' in alto dei piedi un gradino per salirci ancora (come il passo del giocatore). */
	private static final double GRADINO = 0.6;

	public CuboFluttuanteBlock(final BlockBehaviour.Properties properties) {
		super(properties);
	}

	@Override
	public BlockEntity newBlockEntity(final BlockPos pos, final BlockState state) {
		return new CuboFluttuanteBlockEntity(pos, state);
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(final Level level, final BlockState state, final BlockEntityType<T> type) {
		return createTickerHelper(type, ModMago.CUBO_FLUTTUANTE_ENTITY, level.isClientSide()
			? CuboFluttuanteBlockEntity::tickClient
			: CuboFluttuanteBlockEntity::tickServer);
	}

	@Override
	protected RenderShape getRenderShape(final BlockState state) {
		return RenderShape.INVISIBLE;
	}

	@Override
	protected VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext context) {
		return Shapes.empty();
	}

	@Override
	protected VoxelShape getVisualShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext context) {
		return Shapes.empty();
	}

	@Override
	protected VoxelShape getCollisionShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext context) {
		VoxelShape intero = Shapes.block();
		if (level.getBlockEntity(pos) instanceof CuboFluttuanteBlockEntity cubo && !cubo.blocco().isAir()) {
			intero = cubo.blocco().getCollisionShape(level, pos, context);
		}
		if (intero.isEmpty()) {
			return intero;
		}
		if (intero == Shapes.block()) {
			return daSopra(context, intero, pos) ? intero : Shapes.empty();
		}
		// scalini, lastre, muretti: vale per ogni pezzo, altrimenti dal gradino basso di una scala si cadrebbe giu'
		VoxelShape sotto = Shapes.empty();
		for (AABB pezzo : intero.toAabbs()) {
			VoxelShape forma = Shapes.create(pezzo);
			if (daSopra(context, forma, pos)) {
				sotto = Shapes.or(sotto, forma);
			}
		}
		return sotto;
	}

	private static boolean daSopra(final CollisionContext context, final VoxelShape forma, final BlockPos pos) {
		return context.isAbove(forma.move(0.0, -GRADINO, 0.0), pos, true);
	}
}
