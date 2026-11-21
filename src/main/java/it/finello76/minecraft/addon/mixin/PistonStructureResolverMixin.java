package it.finello76.minecraft.addon.mixin;

import it.finello76.minecraft.addon.piston.Glue;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.piston.PistonStructureResolver;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Insegna la super colla anche ai pistoni vanilla. */
@Mixin(PistonStructureResolver.class)
public abstract class PistonStructureResolverMixin {
	@Shadow
	@Final
	private Level level;

	@Shadow
	@Final
	private List<BlockPos> toPush;

	@Shadow
	public abstract boolean resolve();

	@Unique
	private int superpistoni$limit = Glue.NORMAL_LIMIT;

	@Unique
	private boolean superpistoni$retrying;

	@Inject(method = "isSticky", at = @At("HEAD"), cancellable = true)
	private static void superpistoni$glueIsSticky(BlockState state, CallbackInfoReturnable<Boolean> cir) {
		if (Glue.isGlue(state)) {
			cir.setReturnValue(true);
		}
	}

	@Inject(method = "canStickToEachOther", at = @At("HEAD"), cancellable = true)
	private static void superpistoni$glueSticksToEverything(BlockState state1, BlockState state2, CallbackInfoReturnable<Boolean> cir) {
		if (Glue.isGlue(state1) || Glue.isGlue(state2)) {
			cir.setReturnValue(true);
		}
	}

	@ModifyConstant(method = "addBlockLine", constant = @Constant(intValue = 12))
	private int superpistoni$pushLimit(int original) {
		return this.superpistoni$limit;
	}

	/** Se la spinta fallisce, riprova con il limite alto: va bene solo se nella struttura c'e' della super colla. */
	@Inject(method = "resolve", at = @At("RETURN"), cancellable = true)
	private void superpistoni$retryWithGlue(CallbackInfoReturnable<Boolean> cir) {
		if (cir.getReturnValueZ() || this.superpistoni$retrying) {
			return;
		}

		this.superpistoni$retrying = true;
		this.superpistoni$limit = Glue.GLUE_LIMIT;
		try {
			if (this.resolve() && Glue.containsGlue(this.level, this.toPush)) {
				cir.setReturnValue(true);
			}
		} finally {
			this.superpistoni$limit = Glue.NORMAL_LIMIT;
			this.superpistoni$retrying = false;
		}
	}
}
