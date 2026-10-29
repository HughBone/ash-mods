package com.advancementabilities.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.advancementabilities.Ability;
import com.advancementabilities.Overrides;
import com.advancementabilities.Unlocks;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AnvilBlock;
import net.minecraft.world.level.block.BeaconBlock;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BrewingStandBlock;
import net.minecraft.world.level.block.EnchantingTableBlock;
import net.minecraft.world.level.block.GrindstoneBlock;
import net.minecraft.world.level.block.RespawnAnchorBlock;
import net.minecraft.world.level.block.SmithingTableBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.phys.BlockHitResult;

@Mixin(BlockBehaviour.BlockStateBase.class)
public abstract class BlockStateBaseMixin {
	@Shadow
	public abstract Block getBlock();

	private static Ability advancementabilities$needed(Block block) {
		if (block instanceof BedBlock || block instanceof RespawnAnchorBlock) {
			return Ability.SLEEP;
		}
		if (block instanceof EnchantingTableBlock || block instanceof AnvilBlock || block instanceof BrewingStandBlock
			|| block instanceof SmithingTableBlock || block instanceof GrindstoneBlock || block instanceof BeaconBlock) {
			return Ability.WORKSTATIONS;
		}
		return null;
	}

	@Inject(method = "useWithoutItem", at = @At("HEAD"), cancellable = true)
	private void advancementabilities$useWithoutItem(Level level, Player player, BlockHitResult hitResult, CallbackInfoReturnable<InteractionResult> cir) {
		Block block = this.getBlock();
		Ability needed = advancementabilities$needed(block);
		if (needed != null && !Unlocks.has(player, needed)) {
			if (Overrides.overrides(block.getClass(), BlockBehaviour.class, "useWithoutItem")) {
				Unlocks.deny(player, needed);
			}
			cir.setReturnValue(InteractionResult.PASS);
		}
	}

	@Inject(method = "useItemOn", at = @At("HEAD"), cancellable = true)
	private void advancementabilities$useItemOn(ItemStack itemStack, Level level, Player player, InteractionHand hand, BlockHitResult hitResult,
		CallbackInfoReturnable<InteractionResult> cir) {
		Block block = this.getBlock();
		Ability needed = advancementabilities$needed(block);
		if (needed != null && !Unlocks.has(player, needed)) {
			if (Overrides.overrides(block.getClass(), BlockBehaviour.class, "useItemOn")) {
				Unlocks.deny(player, needed);
			}
			cir.setReturnValue(InteractionResult.TRY_WITH_EMPTY_HAND);
		}
	}
}
