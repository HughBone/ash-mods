package com.colorswap.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Hud;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.DyeColor;

/**
 * Shows the new build colour as a vanilla title across the middle of the
 * screen: a square in that colour, then the colour's name.
 *
 * <p>Both the square and the name are tinted with the dye's own colour, which
 * keeps this a plain title - no custom HUD element, so it fades and stacks
 * with vanilla titles the way players expect.
 */
public final class ColorAnnouncement {
    /** Ticks: quarter-second fade in, two seconds held, half-second fade out. */
    private static final int FADE_IN = 5;
    private static final int STAY = 40;
    private static final int FADE_OUT = 10;

    private ColorAnnouncement() {}

    public static void show(String color) {
        Hud hud = Minecraft.getInstance().gui.hud;
        DyeColor dye = DyeColor.byName(color, DyeColor.WHITE);

        Component title = Component.literal("■ " + pretty(color))
                .withColor(dye.getTextureDiffuseColor());

        hud.setTimes(FADE_IN, STAY, FADE_OUT);
        hud.setTitle(title);
    }

    public static void clear() {
        Minecraft.getInstance().gui.hud.clearTitles();
    }

    private static String pretty(String color) {
        return color.replace('_', ' ').toUpperCase();
    }
}
