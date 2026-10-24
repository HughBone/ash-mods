package com.hiddenblocks.mixin;

import com.hiddenblocks.HiddenBlocks;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MultiPlayerGameMode.class)
public class MultiPlayerGameModeMixin {
	@Inject(method = "startDestroyBlock", at = @At("HEAD"))
	private void hiddenblocks$revealOnMine(BlockPos pos, Direction direction, CallbackInfoReturnable<Boolean> cir) {
		HiddenBlocks.reveal(pos.immutable());
	}
}
