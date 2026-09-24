package com.colorswap.client;

import com.colorswap.BlockColors;
import com.colorswap.ColorSwapPayload;
import com.colorswap.client.mixin.CreativeModeTabsAccessor;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;

public class ColorSwapClient implements ClientModInitializer {
    /** Active colour, or null when the cycle is stopped and nothing is filtered. */
    private static volatile String activeColor = null;

    @Override
    public void onInitializeClient() {
        BlockColors.load();

        ClientPlayNetworking.registerGlobalReceiver(ColorSwapPayload.ID, (payload, context) ->
                context.client().execute(() -> {
                    String color = payload.color();
                    activeColor = color.isEmpty() ? null : color;
                    if (activeColor == null) {
                        ColorAnnouncement.clear();
                    } else if (payload.announce()) {
                        ColorAnnouncement.show(activeColor);
                    }
                    rebuildCreativeTabs();
                }));
    }

    public static String activeColor() {
        return activeColor;
    }

    /**
     * Item is hidden from the creative menu when a colour is active and either
     * it is a block of some other colour, or it cannot be placed at all.
     *
     * <p>Unplaceable items - swords, tools, food, enchanted books, spawn eggs -
     * go too, since during a swap the menu is only ever used to grab something
     * to build with. Items that place an entity instead of a block (boats,
     * paintings, item frames) still build, so they stay; see {@link Placeable}.
     *
     * <p>A block we have no colour for is left visible rather than hidden: the
     * table can miss blocks added by newer versions or other mods, and dropping
     * them outright would be a worse failure than showing an extra one.
     */
    public static boolean isHidden(Item item) {
        String color = activeColor;
        if (color == null) return false;
        if (!Placeable.test(item)) return true;
        if (!BlockColors.isKnownBlock(item)) return false;
        return !BlockColors.matches(item, color);
    }

    /**
     * Invalidate the cached tab contents so the colour filter is reapplied.
     *
     * <p>{@code CreativeModeTabs.tryRebuildTabContents} only does the work when
     * the display parameters changed, and those are identical between swaps, so
     * the cached parameters have to be dropped first.
     *
     * <p>When the creative screen is open we deliberately stop there and let its
     * own tick do the rebuild. The screen only refreshes the item grid it is
     * displaying when its rebuild call reports that it did the work - if we
     * rebuilt here we would consume that signal, and the menu would keep showing
     * the old colour until it was closed and reopened.
     */
    private static void rebuildCreativeTabs() {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || client.level == null) return;

        CreativeModeTabsAccessor.colorswap$setCachedParameters(null);
        if (client.gui.screen() instanceof CreativeModeInventoryScreen) return;

        CreativeModeTabs.tryRebuildTabContents(
                client.player.connection.enabledFeatures(),
                client.options.operatorItemsTab().get() && client.player.canUseGameMasterBlocks(),
                client.level.registryAccess());
    }
}
