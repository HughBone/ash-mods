package com.letterlock.client.mixin;

import com.letterlock.LockedLetters;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.Unique;

/**
 * Drops locked items out of the creative menu once the tab contents have been
 * built, so they cannot simply be grabbed again after being confiscated.
 */
@Mixin(CreativeModeTab.class)
public abstract class CreativeModeTabMixin {

  @Inject(method = "buildContents", at = @At("RETURN"))
  private void letterlock$filterLocked(CreativeModeTab.ItemDisplayParameters params, CallbackInfo ci) {
    if (LockedLetters.isEmpty()) {
      return;
    }
    CreativeModeTab self = (CreativeModeTab) (Object) this;
    letterlock$strip(self.getDisplayItems());
    letterlock$strip(self.getSearchTabDisplayItems());
  }

  @Unique
  private static void letterlock$strip(java.util.Collection<ItemStack> stacks) {
    stacks.removeIf(LockedLetters::isLockedStack);
  }
}
