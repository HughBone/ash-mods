package com.centeredplants.mixin;

import com.centeredplants.CenteredPlants;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.TallGrassBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Bone-mealing centered grass gives centered tall grass. */
@Mixin(TallGrassBlock.class)
public abstract class TallGrassBlockMixin {
	@ModifyArg(method = "performBonemeal", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/DoublePlantBlock;placeAt(Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;I)V"))
	private BlockState centeredplants$keepCentered(BlockState grown, @Local(argsOnly = true) BlockState state) {
		return CenteredPlants.copy(state, grown);
	}
}
