package it.finello76.minecraft.addon.arredamento;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Lavandino (della cucina o del bagno): a mani vuote apri e chiudi il rubinetto (l'acqua scorre), con un secchio o una
 * bottiglia vuota li riempi d'acqua.
 */
public class LavandinoBlock extends MobileBlock {
	public static final BooleanProperty ACQUA = BooleanProperty.create("acqua");

	/** Altezza (in pixel) del fondo della vasca, dove cade l'acqua. */
	private final double fondo;

	public LavandinoBlock(BlockBehaviour.Properties properties, VoxelShape forma, double fondo) {
		super(properties, forma);
		this.fondo = fondo;
		registerDefaultState(defaultBlockState().setValue(ACQUA, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(ACQUA);
	}

	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
		ItemStack pieno;
		if (stack.is(Items.BUCKET)) {
			pieno = new ItemStack(Items.WATER_BUCKET);
		} else if (stack.is(Items.GLASS_BOTTLE)) {
			pieno = PotionContents.createItemStack(Items.POTION, Potions.WATER);
		} else {
			return InteractionResult.TRY_WITH_EMPTY_HAND;
		}
		if (!level.isClientSide()) {
			player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, pieno));
			player.awardStat(Stats.ITEM_USED.get(stack.getItem()));
			level.playSound(null, pos, stack.is(Items.BUCKET) ? SoundEvents.BUCKET_FILL : SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 1.0F, 1.0F);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
		if (!level.isClientSide()) {
			boolean acqua = !state.getValue(ACQUA);
			level.setBlock(pos, state.setValue(ACQUA, acqua), Block.UPDATE_ALL);
			level.playSound(null, pos, acqua ? SoundEvents.BUCKET_EMPTY : SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.5F, acqua ? 1.4F : 1.6F);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		if (!state.getValue(ACQUA)) {
			return;
		}
		// il getto si vede gia' nel modello: qui solo gli schizzi dove cade, nella vasca
		Direction d = state.getValue(FACING);
		double dietro = 2.0 / 16; // la bocca del rubinetto e' un po' dietro al centro
		double x = pos.getX() + 0.5 - d.getStepX() * dietro;
		double z = pos.getZ() + 0.5 - d.getStepZ() * dietro;
		if (random.nextInt(2) == 0) {
			level.addParticle(ParticleTypes.SPLASH, x, pos.getY() + fondo / 16 + 0.05, z, 0, 0.02, 0);
		}
		if (random.nextInt(4) == 0) {
			level.playLocalSound(pos, SoundEvents.WEATHER_RAIN, SoundSource.BLOCKS, 0.15F, 1.8F + random.nextFloat() * 0.2F, false);
		}
	}
}
