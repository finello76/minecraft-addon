package it.finello76.minecraft.addon.mare;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * La cima della palma, con il ciuffo e 3 noci di cocco. Ogni 3 tocchi ne cade una dalla parte di chi tocca; quando sono finite,
 * un altro tocco fa cadere tutta la palma.
 */
public class CimaDiPalmaBlock extends Block implements Palma.Pezzo {
	public static final int MAX_COCCHI = 3;
	public static final int TOCCHI_PER_COCCO = 3;
	public static final IntegerProperty COCCHI = IntegerProperty.create("cocchi", 0, MAX_COCCHI);
	public static final IntegerProperty TOCCHI = IntegerProperty.create("tocchi", 0, TOCCHI_PER_COCCO - 1);
	private static final VoxelShape FORMA = Block.box(3, 0, 3, 13, 13, 13);

	public CimaDiPalmaBlock(final BlockBehaviour.Properties properties) {
		super(properties);
		this.registerDefaultState(this.stateDefinition.any().setValue(COCCHI, MAX_COCCHI).setValue(TOCCHI, 0));
	}

	@Override
	protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(COCCHI, TOCCHI);
	}

	@Override
	protected VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext context) {
		return FORMA;
	}

	/** Un tocco alla palma: le foglie si scuotono, e al terzo cade una noce di cocco; senza noci cade la palma. */
	static void scuoti(final ServerLevel level, final BlockPos pos, final Player player) {
		BlockState state = level.getBlockState(pos);
		Vec3 centro = Vec3.atCenterOf(pos);
		int cocchi = state.getValue(COCCHI);
		int tocchi = state.getValue(TOCCHI) + 1;
		level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ModMare.FOGLIA_DI_PALMA.defaultBlockState()),
			centro.x, centro.y + 0.2, centro.z, 14, 0.8, 0.2, 0.8, 0.02);
		// il fruscio sale di tono a ogni tocco: si sente che sta per cadere
		level.playSound(null, pos, SoundEvents.AZALEA_LEAVES_HIT, SoundSource.BLOCKS, 1.0F, 0.7F + 0.25F * tocchi);

		if (cocchi == 0) {
			if (player.mayBuild()) { // in modalita' avventura non si rompe niente
				Palma.faiCadere(level, pos, player);
			}
		} else if (tocchi < TOCCHI_PER_COCCO) {
			level.setBlock(pos, state.setValue(TOCCHI, tocchi), Block.UPDATE_CLIENTS);
		} else {
			level.setBlock(pos, state.setValue(TOCCHI, 0).setValue(COCCHI, cocchi - 1), Block.UPDATE_CLIENTS);
			faiCadere(level, centro, player);
		}
	}

	/** La noce parte sotto le foglie, dalla parte del giocatore, e cade accanto al tronco. */
	private static void faiCadere(final ServerLevel level, final Vec3 centro, final Player player) {
		Vec3 verso = new Vec3(player.getX() - centro.x, 0, player.getZ() - centro.z);
		verso = verso.lengthSqr() < 0.01 ? new Vec3(0, 0, 1) : verso.normalize();
		ItemEntity cocco = new ItemEntity(level, centro.x + verso.x * 0.6, centro.y - 0.5, centro.z + verso.z * 0.6,
			new ItemStack(ModMare.NOCE_DI_COCCO), verso.x * 0.06, 0.0, verso.z * 0.06);
		cocco.setDefaultPickUpDelay();
		level.addFreshEntity(cocco);
		level.playSound(null, centro.x, centro.y, centro.z, SoundEvents.BAMBOO_WOOD_HIT, SoundSource.BLOCKS, 1.0F, 0.7F);
	}

	@Override
	protected InteractionResult useItemOn(final ItemStack stack, final BlockState state, final Level level, final BlockPos pos, final Player player,
		final InteractionHand hand, final BlockHitResult hit) {
		return Palma.conOggetto(stack, hand);
	}

	@Override
	protected InteractionResult useWithoutItem(final BlockState state, final Level level, final BlockPos pos, final Player player, final BlockHitResult hit) {
		return Palma.tocca(level, pos, player);
	}

	@Override
	protected void attack(final BlockState state, final Level level, final BlockPos pos, final Player player) {
		Palma.tocca(level, pos, player);
	}
}
