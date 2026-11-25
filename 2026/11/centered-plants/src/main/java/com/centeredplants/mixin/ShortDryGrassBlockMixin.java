package com.centeredplants.mixin;

import com.centeredplants.CenteredPlants;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.ShortDryGrassBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Bone-mealing centered dry grass gives centered tall dry grass. */
@Mixin(ShortDryGrassBlock.class)
public abstract class ShortDryGrassBlockMixin {
	@ModifyArg(method = "performBonemeal", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;setBlockAndUpdate(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)Z"))
	private BlockState centeredplants$keepCentered(BlockState grown, @Local(argsOnly = true) BlockState state) {
		return CenteredPlants.copy(state, grown);
	}
}
