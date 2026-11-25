package com.centeredplants.mixin;

import com.centeredplants.CenteredPlants;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.EyeblossomBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Eyeblossoms keep their position when they open and close. */
@Mixin(EyeblossomBlock.class)
public abstract class EyeblossomBlockMixin {
	@ModifyArg(method = "tryChangingState", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;setBlockAndUpdate(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)Z"))
	private BlockState centeredplants$keepCentered(BlockState grown, @Local(argsOnly = true) BlockState state) {
		return CenteredPlants.copy(state, grown);
	}

	/** Vanilla wakes up nearby eyeblossoms with the identical state; do the same for those that differ only in centering. */
	@Inject(method = "tryChangingState", at = @At("RETURN"))
	private void centeredplants$wakeOthers(BlockState state, ServerLevel level, BlockPos pos, RandomSource random, CallbackInfoReturnable<Boolean> cir) {
		if (!cir.getReturnValueZ() || !CenteredPlants.isSupported(state)) {
			return;
		}
		BlockState other = CenteredPlants.withCentered(state, !CenteredPlants.isCentered(state));
		for (BlockPos nearby : BlockPos.betweenClosed(pos.offset(-3, -2, -3), pos.offset(3, 2, 3))) {
			if (level.getBlockState(nearby) == other) {
				double distance = Math.sqrt(pos.distSqr(nearby));
				level.scheduleTick(nearby.immutable(), state.getBlock(), random.nextIntBetweenInclusive((int) (distance * 5.0), (int) (distance * 10.0)));
			}
		}
	}
}
