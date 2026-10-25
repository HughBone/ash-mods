package com.advancementabilities.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.advancementabilities.Ability;
import com.advancementabilities.Unlocks;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
	@Inject(method = "setSprinting", at = @At("HEAD"), cancellable = true)
	private void advancementabilities$sprint(boolean isSprinting, CallbackInfo ci) {
		if (isSprinting && (Object) this instanceof Player p && !Unlocks.has(p, Ability.SPRINT)) {
			Unlocks.deny(p, Ability.SPRINT);
			ci.cancel();
		}
	}

	@Inject(method = "onClimbable", at = @At("RETURN"), cancellable = true)
	private void advancementabilities$climb(CallbackInfoReturnable<Boolean> cir) {
		if (cir.getReturnValueZ() && (Object) this instanceof Player p && !Unlocks.has(p, Ability.CLIMB)) {
			Unlocks.deny(p, Ability.CLIMB);
			cir.setReturnValue(false);
		}
	}
}
