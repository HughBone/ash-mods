package com.brewanything.mixin;

import com.brewanything.Brews;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PotionContents.class)
public class PotionContentsMixin {
	@Inject(method = "onConsume", at = @At("HEAD"))
	private void brewanything$drink(Level level, LivingEntity user, ItemStack stack, Consumable consumable, CallbackInfo ci) {
		if (!level.isClientSide()) {
			Brews.drink(user, stack);
		}
	}
}
