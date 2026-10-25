package com.advancementabilities.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.advancementabilities.Ability;
import com.advancementabilities.Unlocks;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

@Mixin(Entity.class)
public abstract class EntityMixin {
	@Inject(method = "startRiding(Lnet/minecraft/world/entity/Entity;ZZ)Z", at = @At("HEAD"), cancellable = true)
	private void advancementabilities$ride(Entity entityToRide, boolean force, boolean sendEventAndTriggers, CallbackInfoReturnable<Boolean> cir) {
		if (!force && (Object) this instanceof ServerPlayer sp && !Unlocks.has(sp, Ability.RIDE)) {
			Unlocks.denyFromServer(sp, Ability.RIDE);
			cir.setReturnValue(false);
		}
	}
}
