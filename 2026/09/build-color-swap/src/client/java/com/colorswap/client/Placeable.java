package com.colorswap.client;

import net.minecraft.world.item.ArmorStandItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BoatItem;
import net.minecraft.world.item.EndCrystalItem;
import net.minecraft.world.item.HangingEntityItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.MinecartItem;

/**
 * Tells apart items that put something into the world from ones that do not.
 *
 * <p>While a colour is active the creative menu is a block palette, so items
 * that can only be held - swords, tools, food, enchanted books, spawn eggs -
 * are just noise and get hidden. Items that place an entity rather than a
 * block (boats, paintings, item frames, armor stands, minecarts) still build
 * something, so they stay.
 *
 * <p>There is no shared interface for entity-placing items in vanilla, hence
 * the explicit list.
 */
public final class Placeable {
    private Placeable() {}

    public static boolean test(Item item) {
        return item instanceof BlockItem
                || item instanceof BoatItem
                || item instanceof HangingEntityItem
                || item instanceof MinecartItem
                || item instanceof ArmorStandItem
                || item instanceof EndCrystalItem;
    }
}
