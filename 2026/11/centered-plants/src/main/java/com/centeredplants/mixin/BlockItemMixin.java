package com.centeredplants.mixin;

import com.centeredplants.CenteredPlants;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockItem.class)
public abstract class BlockItemMixin {
	/** Sneak-placing an offset plant places it centered. */
	@Inject(method = "getPlacementState", at = @At("RETURN"), cancellable = true)
	private void centeredplants$centerWhenSneaking(BlockPlaceContext context, CallbackInfoReturnable<BlockState> cir) {
		BlockState state = cir.getReturnValue();
		Player player = context.getPlayer();
		if (state != null && player != null && player.isShiftKeyDown() && state.hasProperty(CenteredPlants.OFFSET)) {
			cir.setReturnValue(state.setValue(CenteredPlants.OFFSET, false));
		}
	}

	/**
	 * Multi-block plants (tall flowers, pitcher plants, small dripleaf) place their other half
	 * in setPlacedBy from the default state; center those halves too so both line up.
	 */
	@Inject(method = "place", at = @At(value = "INVOKE", shift = At.Shift.AFTER, target = "Lnet/minecraft/world/level/block/Block;setPlacedBy(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;)V"))
	private void centeredplants$centerOtherHalf(BlockPlaceContext context, CallbackInfoReturnable<?> cir, @Local BlockPos pos, @Local Level level) {
		BlockState placed = level.getBlockState(pos);
		if (!placed.hasProperty(CenteredPlants.OFFSET) || placed.getValue(CenteredPlants.OFFSET)) {
			return;
		}
		for (Direction dir : new Direction[] {Direction.UP, Direction.DOWN}) {
			BlockPos other = pos.relative(dir);
			BlockState state = level.getBlockState(other);
			if (state.is(placed.getBlock()) && state.getValue(CenteredPlants.OFFSET)) {
				level.setBlock(other, state.setValue(CenteredPlants.OFFSET, false), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
			}
		}
	}
}
