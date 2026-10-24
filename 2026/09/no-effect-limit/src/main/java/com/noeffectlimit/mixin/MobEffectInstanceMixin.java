package com.noeffectlimit.mixin;

import net.minecraft.world.effect.MobEffectInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(MobEffectInstance.class)
public class MobEffectInstanceMixin {
	// Every constructor ends up here, which clamps the amplifier to 0..255.
	@ModifyConstant(
		method = "<init>(Lnet/minecraft/core/Holder;IIZZZLnet/minecraft/world/effect/MobEffectInstance;)V",
		constant = @Constant(intValue = MobEffectInstance.MAX_AMPLIFIER)
	)
	private int noeffectlimit$removeAmplifierCap(int max) {
		return Integer.MAX_VALUE;
	}
}
