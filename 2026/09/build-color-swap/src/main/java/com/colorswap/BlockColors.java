package com.colorswap;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Block -> colour-group table, generated offline from the 26.2 client jar by
 * averaging each block's textures and bucketing into the 16 dye colours.
 * Loaded once on both sides so the client can filter the creative menu without
 * asking the server what a given block's colour is.
 */
public final class BlockColors {
    private static final Map<String, Set<Item>> BY_COLOR = new HashMap<>();
    private static final Map<Item, String> COLOR_OF = new HashMap<>();
    private static final List<String> COLORS = new ArrayList<>();

    private BlockColors() {}

    public static void load() {
        if (!COLORS.isEmpty()) return;
        try (InputStream in = BlockColors.class.getResourceAsStream(
                "/assets/" + ColorSwap.MOD_ID + "/block_colors.json")) {
            if (in == null) {
                ColorSwap.LOGGER.error("block_colors.json missing from the jar");
                return;
            }
            JsonObject root = JsonParser.parseReader(
                    new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            for (Map.Entry<String, JsonElement> e : root.entrySet()) {
                Set<Item> items = new HashSet<>();
                for (JsonElement el : e.getValue().getAsJsonArray()) {
                    String id = el.getAsString();
                    Item item = BuiltInRegistries.ITEM.getValue(
                            Identifier.fromNamespaceAndPath("minecraft", id));
                    // Items dropped between versions simply fall out of the table.
                    if (item != null && item != net.minecraft.world.item.Items.AIR) {
                        items.add(item);
                        COLOR_OF.put(item, e.getKey());
                    }
                }
                if (!items.isEmpty()) {
                    BY_COLOR.put(e.getKey(), items);
                    COLORS.add(e.getKey());
                }
            }
            Collections.sort(COLORS);
            ColorSwap.LOGGER.info("Loaded {} blocks across {} colours", COLOR_OF.size(), COLORS.size());
        } catch (Exception ex) {
            ColorSwap.LOGGER.error("Failed to load block colours", ex);
        }
    }

    public static List<String> colors() {
        return Collections.unmodifiableList(COLORS);
    }

    public static Set<Item> itemsOf(String color) {
        return BY_COLOR.getOrDefault(color, Set.of());
    }

    /** True if the item is a block that belongs to the given colour group. */
    public static boolean matches(Item item, String color) {
        return color != null && color.equals(COLOR_OF.get(item));
    }

    /** True if we know a colour for this item at all (i.e. it is a placeable block). */
    public static boolean isKnownBlock(Item item) {
        return COLOR_OF.containsKey(item);
    }
}
