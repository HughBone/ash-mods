package com.advancementabilities.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.advancementabilities.Ability;
import com.advancementabilities.Unlocks;
import com.advancementabilities.net.DoubleJumpPayload;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.authlib.GameProfile;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;

@Mixin(LocalPlayer.class)
public abstract class LocalPlayerMixin extends AbstractClientPlayer {
	@Unique
	private boolean advancementabilities$doubleJumped;

	protected LocalPlayerMixin(ClientLevel level, GameProfile profile) {
		super(level, profile);
	}

	@Inject(method = "aiStep", at = @At("HEAD"))
	private void advancementabilities$landed(CallbackInfo ci) {
		if (this.onGround() || this.onClimbable() || this.isInLiquid() || this.isPassenger() || this.getAbilities().flying) {
			this.advancementabilities$doubleJumped = false;
		}
	}

	// vanilla tries to start gliding on a mid-air jump press; the first one becomes a double jump instead
	@WrapOperation(method = "aiStep", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;tryToStartFallFlying()Z"))
	private boolean advancementabilities$doubleJump(LocalPlayer self, Operation<Boolean> original) {
		if (!this.advancementabilities$doubleJumped && !this.onGround() && !this.isInLiquid() && !this.isPassenger() && !this.isFallFlying()
			&& !this.getAbilities().flying && Unlocks.has(self, Ability.DOUBLE_JUMP) && ClientPlayNetworking.canSend(DoubleJumpPayload.ID)) {
			this.advancementabilities$doubleJumped = true;
			Vec3 d = this.getDeltaMovement();
			this.setDeltaMovement(d.x, this.getJumpPower(), d.z);
			this.resetFallDistance();
			ClientPlayNetworking.send(DoubleJumpPayload.INSTANCE);
			return false;
		}
		return original.call(self);
	}
}
