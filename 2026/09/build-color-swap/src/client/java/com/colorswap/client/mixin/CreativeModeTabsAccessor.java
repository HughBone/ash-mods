package com.colorswap.client.mixin;

import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * {@link CreativeModeTabs#tryRebuildTabContents} skips the rebuild when the
 * display parameters are unchanged, and it knows nothing about the active
 * colour. Clearing the cached parameters forces the next call to go through.
 */
@Mixin(CreativeModeTabs.class)
public interface CreativeModeTabsAccessor {
    @Accessor("CACHED_PARAMETERS")
    static void colorswap$setCachedParameters(CreativeModeTab.ItemDisplayParameters params) {
        throw new AssertionError();
    }
}
