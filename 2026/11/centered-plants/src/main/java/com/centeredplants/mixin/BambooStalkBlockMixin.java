package com.centeredplants.mixin;

import com.centeredplants.CenteredPlants;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.BambooStalkBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** New bamboo segments line up with the stalk. */
@Mixin(BambooStalkBlock.class)
public abstract class BambooStalkBlockMixin {
	@ModifyArg(method = "growBamboo", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;setBlockAndUpdate(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)Z", ordinal = 2))
	private BlockState centeredplants$growStraight(BlockState grown, @Local(argsOnly = true) BlockState state) {
		return CenteredPlants.copy(state, grown);
	}
}
