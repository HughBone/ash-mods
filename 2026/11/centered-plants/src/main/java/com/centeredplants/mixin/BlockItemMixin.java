package com.centeredplants.mixin;

import com.centeredplants.CenteredPlants;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockItem.class)
public abstract class BlockItemMixin {
	/** Sneak-placing an offset plant places it centered. Runs before the obstruction check, which needs the real shape. */
	@ModifyExpressionValue(method = "getPlacementState", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/Block;getStateForPlacement(Lnet/minecraft/world/item/context/BlockPlaceContext;)Lnet/minecraft/world/level/block/state/BlockState;"))
	private BlockState centeredplants$centerWhenSneaking(BlockState state, BlockPlaceContext context) {
		return state == null ? null : CenteredPlants.forPlacement(state, context);
	}

	/**
	 * Multi-block plants (tall flowers, pitcher plants, small dripleaf) place their other half
	 * in setPlacedBy from the default state; center those halves too so both line up.
	 */
	@Inject(method = "place", at = @At(value = "INVOKE", shift = At.Shift.AFTER, target = "Lnet/minecraft/world/level/block/Block;setPlacedBy(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;)V"))
	private void centeredplants$centerOtherHalf(BlockPlaceContext context, CallbackInfoReturnable<?> cir, @Local BlockPos pos, @Local Level level) {
		BlockState placed = level.getBlockState(pos);
		if (!CenteredPlants.isCentered(placed) || !placed.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)) {
			return;
		}
		DoubleBlockHalf half = placed.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF);
		BlockPos other = half == DoubleBlockHalf.LOWER ? pos.above() : pos.below();
		BlockState state = level.getBlockState(other);
		if (state.is(placed.getBlock()) && state.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) != half) {
			level.setBlock(other, CenteredPlants.withCentered(state, true), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
		}
	}
}
