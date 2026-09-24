package com.colorswap;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Map;
import java.util.Random;

public class ColorSwap implements ModInitializer {
    public static final String MOD_ID = "colorswap";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    /**
     * Default seconds between colour swaps, until /colorswap interval changes it.
     */
    public static final int DEFAULT_INTERVAL_SECONDS = 60;
    public static final int MIN_INTERVAL_SECONDS = 1;
    public static final int MAX_INTERVAL_SECONDS = 3600;

    private static final Random RANDOM = new Random();

    /**
     * Chat colour per colour group. These are the dye colours lightened where
     * needed - the raw dye RGB for black/blue/brown is too dark to read against
     * the chat background.
     */
    private static final Map<String, Integer> CHAT_COLORS = Map.ofEntries(
            Map.entry("black", 0x4C4C4C),
            Map.entry("blue", 0x5A6BE0),
            Map.entry("brown", 0xA0703F),
            Map.entry("cyan", 0x169C9C),
            Map.entry("gray", 0x8B8B8B),
            Map.entry("green", 0x66A81E),
            Map.entry("light_blue", 0x3AB3DA),
            Map.entry("light_gray", 0xAEB5B5),
            Map.entry("lime", 0x80C71F),
            Map.entry("magenta", 0xC74EBD),
            Map.entry("orange", 0xF9801D),
            Map.entry("pink", 0xF38BAA),
            Map.entry("purple", 0xA34FCA),
            Map.entry("red", 0xE33C33),
            Map.entry("white", 0xFFFFFF),
            Map.entry("yellow", 0xFED83D));

    private static boolean running = false;
    private static String activeColor = null;
    private static int ticksLeft = 0;
    private static int intervalSeconds = DEFAULT_INTERVAL_SECONDS;

    @Override
    public void onInitialize() {
        BlockColors.load();

        PayloadTypeRegistry.clientboundPlay().register(ColorSwapPayload.ID, ColorSwapPayload.CODEC);

        CommandRegistrationCallback.EVENT.register((dispatcher, registry, env) -> register(dispatcher));

        // Late-joining players need the current colour, or their creative menu
        // would show everything until the next swap.
        ServerPlayConnectionEvents.JOIN
                .register((handler, sender, server) -> sendTo(handler.player, activeColor, false));

        ServerTickEvents.END_SERVER_TICK.register(ColorSwap::tick);
    }

    private static void tick(MinecraftServer server) {
        if (!running)
            return;
        if (--ticksLeft > 0)
            return;
        swap(server);
    }

    private static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("colorswap")
                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .then(Commands.literal("start").executes(ctx -> {
                    MinecraftServer server = ctx.getSource().getServer();
                    if (running) {
                        ctx.getSource().sendFailure(Component.literal("Colour swap is already running."));
                        return 0;
                    }
                    running = true;
                    swap(server);
                    return 1;
                }))
                .then(Commands.literal("stop").executes(ctx -> {
                    if (!running) {
                        ctx.getSource().sendFailure(Component.literal("Colour swap is not running."));
                        return 0;
                    }
                    running = false;
                    activeColor = null;
                    MinecraftServer server = ctx.getSource().getServer();
                    broadcast(server, null);
                    announce(server, Component.literal("Colour swap stopped - all blocks unlocked.")
                            .withStyle(ChatFormatting.GRAY));
                    return 1;
                }))
                .then(Commands.literal("skip").executes(ctx -> {
                    if (!running) {
                        ctx.getSource().sendFailure(Component.literal("Colour swap is not running."));
                        return 0;
                    }
                    swap(ctx.getSource().getServer());
                    return 1;
                }))
                .then(Commands.literal("interval")
                        .executes(ctx -> {
                            ctx.getSource().sendSuccess(() -> Component.literal(
                                    "Colour swap interval is " + intervalSeconds + " seconds."), false);
                            return intervalSeconds;
                        })
                        .then(Commands.argument("seconds", IntegerArgumentType.integer(
                                MIN_INTERVAL_SECONDS, MAX_INTERVAL_SECONDS))
                                .executes(ctx -> {
                                    int seconds = IntegerArgumentType.getInteger(ctx, "seconds");
                                    intervalSeconds = seconds;
                                    // Re-clamp the countdown so shortening the interval takes
                                    // effect now instead of after the long wait already queued.
                                    if (running) {
                                        ticksLeft = Math.min(ticksLeft, seconds * 20);
                                    }
                                    announce(ctx.getSource().getServer(), Component.literal(
                                            "Colour swap interval set to " + seconds + " seconds.")
                                            .withStyle(ChatFormatting.GRAY));
                                    return seconds;
                                }))));
    }

    /**
     * Pick a new colour (never the same twice in a row), wipe inventories, notify
     * clients.
     */
    private static void swap(MinecraftServer server) {
        List<String> colors = BlockColors.colors();
        if (colors.isEmpty()) {
            LOGGER.error("No colours loaded; cannot start colour swap");
            running = false;
            return;
        }
        String next;
        if (colors.size() == 1) {
            next = colors.get(0);
        } else {
            do {
                next = colors.get(RANDOM.nextInt(colors.size()));
            } while (next.equals(activeColor));
        }
        activeColor = next;
        ticksLeft = intervalSeconds * 20;

        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            clearInventory(player);
            sendTo(player, activeColor, true);
        }
        announce(server, Component.literal("Build colour is now ")
                .append(Component.literal(pretty(activeColor))
                        .withStyle(style -> style.withBold(true).withColor(chatColor(activeColor))))
                .withStyle(ChatFormatting.WHITE));
    }

    /**
     * Wipe the inventory wholesale. Players are expected to be in creative and
     * pull the newly-allowed blocks straight out of the filtered menu.
     */
    private static void clearInventory(ServerPlayer player) {
        player.getInventory().clearContent();
        // Clear whatever is on the cursor / in the crafting grid too, otherwise
        // a held stack survives the swap.
        player.containerMenu.setCarried(ItemStack.EMPTY);
        player.inventoryMenu.setCarried(ItemStack.EMPTY);
        player.inventoryMenu.getCraftSlots().clearContent();
        player.inventoryMenu.broadcastChanges();
    }

    private static void sendTo(ServerPlayer player, String color, boolean announce) {
        ServerPlayNetworking.send(player, new ColorSwapPayload(color == null ? "" : color, announce));
    }

    private static void broadcast(MinecraftServer server, String color) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            sendTo(player, color, false);
        }
    }

    private static void announce(MinecraftServer server, Component message) {
        server.getPlayerList().broadcastSystemMessage(message, false);
    }

    /** Chat colour for a colour group, falling back to white for unknown names. */
    private static TextColor chatColor(String color) {
        return TextColor.fromRgb(CHAT_COLORS.getOrDefault(color, 0xFFFFFF));
    }

    private static String pretty(String color) {
        return color.replace('_', ' ').toUpperCase();
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }
}
