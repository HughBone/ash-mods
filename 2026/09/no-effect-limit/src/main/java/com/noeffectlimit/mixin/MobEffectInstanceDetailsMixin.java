package com.noeffectlimit.mixin;

import com.mojang.serialization.Codec;
import net.minecraft.util.ExtraCodecs;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(targets = "net.minecraft.world.effect.MobEffectInstance$Details")
public class MobEffectInstanceDetailsMixin {
	// The saved amplifier is an unsigned byte, so anything over 255 would fail to save.
	// lambda$static$1 is the RecordCodecBuilder group in MAP_CODEC.
	@Redirect(
		method = "lambda$static$1",
		at = @At(value = "FIELD", target = "Lnet/minecraft/util/ExtraCodecs;UNSIGNED_BYTE:Lcom/mojang/serialization/Codec;")
	)
	private static Codec<Integer> noeffectlimit$saveAmplifierAsInt() {
		return ExtraCodecs.NON_NEGATIVE_INT;
	}
}
