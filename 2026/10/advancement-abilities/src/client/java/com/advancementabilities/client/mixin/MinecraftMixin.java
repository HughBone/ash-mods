package com.advancementabilities.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.advancementabilities.Ability;
import com.advancementabilities.Unlocks;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Enemy;

@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
	private static final double SIXTH_SENSE_RANGE = 24;

	@Shadow
	public LocalPlayer player;

	@Inject(method = "shouldEntityAppearGlowing", at = @At("RETURN"), cancellable = true)
	private void advancementabilities$sixthSense(Entity entity, CallbackInfoReturnable<Boolean> cir) {
		if (!cir.getReturnValueZ() && this.player != null && entity instanceof Enemy && entity.isAlive()
			&& entity.distanceToSqr(this.player) < SIXTH_SENSE_RANGE * SIXTH_SENSE_RANGE && Unlocks.has(this.player, Ability.SIXTH_SENSE)) {
			cir.setReturnValue(true);
		}
	}
}
