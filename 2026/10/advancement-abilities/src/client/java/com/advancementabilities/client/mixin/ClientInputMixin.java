package com.advancementabilities.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.advancementabilities.Ability;
import com.advancementabilities.Unlocks;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;

@Mixin(ClientInput.class)
public abstract class ClientInputMixin {
	// auto-jump calls this directly, skipping the key checks
	@Inject(method = "makeJump", at = @At("HEAD"), cancellable = true)
	private void advancementabilities$makeJump(CallbackInfo ci) {
		LocalPlayer player = Minecraft.getInstance().player;
		if (player != null && !Unlocks.has(player, Ability.JUMP)) {
			ci.cancel();
		}
	}
}
