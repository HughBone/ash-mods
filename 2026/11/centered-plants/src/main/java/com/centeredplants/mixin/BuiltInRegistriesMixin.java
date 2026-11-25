package com.centeredplants.mixin;

import com.centeredplants.StateIds;
import net.minecraft.core.registries.BuiltInRegistries;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Registries freeze once all mods have registered their blocks, before any world exists. */
@Mixin(BuiltInRegistries.class)
public abstract class BuiltInRegistriesMixin {
	@Inject(method = "freeze", at = @At("TAIL"))
	private static void centeredplants$orderStateIds(CallbackInfo ci) {
		StateIds.moveCenteredStatesToEnd();
	}
}
