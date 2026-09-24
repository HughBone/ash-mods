package com.colorswap.client.mixin;

import com.colorswap.client.ColorSwapClient;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Collection;
import java.util.Set;

/**
 * Drops disallowed blocks from the creative menu right after vanilla fills the
 * tab, so both the tab itself and the search tab only show the active colour.
 */
@Mixin(CreativeModeTab.class)
public abstract class CreativeModeTabMixin {
    @Shadow
    private Collection<ItemStack> displayItems;

    @Shadow
    private Set<ItemStack> displayItemsSearchTab;

    @Inject(method = "buildContents", at = @At("TAIL"))
    private void colorswap$filterByColor(CreativeModeTab.ItemDisplayParameters params, CallbackInfo ci) {
        if (ColorSwapClient.activeColor() == null) return;
        displayItems.removeIf(stack -> ColorSwapClient.isHidden(stack.getItem()));
        displayItemsSearchTab.removeIf(stack -> ColorSwapClient.isHidden(stack.getItem()));
    }
}
