package com.centeredplants.mixin;

import com.centeredplants.CenteredPlants;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.SpeleothemBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** New dripstone lines up with what it grows from; merging tips stay where they are. */
@Mixin(SpeleothemBlock.class)
public abstract class SpeleothemBlockMixin {
	@ModifyArg(method = "createSpeleothem", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/LevelAccessor;setBlockAndUpdate(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)Z"))
	private BlockState centeredplants$growStraight(BlockState grown, @Local(argsOnly = true) LevelAccessor level, @Local(argsOnly = true) BlockPos pos, @Local(argsOnly = true) Direction direction) {
		BlockState existing = level.getBlockState(pos);
		BlockState from = existing.is(grown.getBlock()) ? existing : level.getBlockState(pos.relative(direction.getOpposite()));
		return from.is(grown.getBlock()) ? CenteredPlants.copy(from, grown) : grown;
	}
}
