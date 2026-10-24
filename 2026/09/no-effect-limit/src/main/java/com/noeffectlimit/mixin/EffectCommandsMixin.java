package com.noeffectlimit.mixin;

import net.minecraft.server.commands.EffectCommands;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(EffectCommands.class)
public class EffectCommandsMixin {
	// Both "amplifier" arguments of /effect give are integer(0, 255).
	@ModifyConstant(method = "register", constant = @Constant(intValue = 255))
	private static int noeffectlimit$raiseAmplifierArgMax(int max) {
		return Integer.MAX_VALUE;
	}
}
