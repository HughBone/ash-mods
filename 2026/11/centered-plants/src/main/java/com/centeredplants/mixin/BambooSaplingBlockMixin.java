package com.centeredplants.mixin;

import com.centeredplants.CenteredPlants;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BambooSaplingBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** A centered shoot becomes a centered stalk. */
@Mixin(BambooSaplingBlock.class)
public abstract class BambooSaplingBlockMixin {
	@ModifyArg(method = "growBamboo", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;setBlockAndUpdate(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)Z"))
	private BlockState centeredplants$growStraight(BlockState grown, @Local(argsOnly = true) Level level, @Local(argsOnly = true) BlockPos pos) {
		return CenteredPlants.copy(level.getBlockState(pos), grown);
	}

	@ModifyReturnValue(method = "updateShape", at = @At("RETURN"))
	private BlockState centeredplants$keepCentered(BlockState result, @Local(argsOnly = true, ordinal = 0) BlockState state) {
		return CenteredPlants.copy(state, result);
	}
}
