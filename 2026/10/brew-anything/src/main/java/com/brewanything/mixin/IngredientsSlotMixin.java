package com.brewanything.mixin;

import com.brewanything.Brewing;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "net.minecraft.world.inventory.BrewingStandMenu$IngredientsSlot")
public class IngredientsSlotMixin {
	@Inject(method = "mayPlace", at = @At("RETURN"), cancellable = true)
	private void brewanything$acceptAnything(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
		if (!cir.getReturnValueZ() && Brewing.isReagent(stack)) {
			cir.setReturnValue(true);
		}
	}
}
