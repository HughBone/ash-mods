package com.randomhotbar;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Randomhotbar implements ModInitializer {
	public static final String MOD_ID = "randomhotbar";

	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	/** Ticks between hotbar swaps: 30 seconds at 20 ticks per second. */
	private static final int SWAP_INTERVAL_TICKS = 30 * 20;

	/** Hotbar slots are inventory slots 0-8. */
	private static final int HOTBAR_SIZE = 9;

	/** Players who have the randomizer enabled. */
	private static final Set<UUID> ENABLED = new HashSet<>();

	private int tickCounter;

	@Override
	public void onInitialize() {
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
			LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("randomhotbar")
					.executes(context -> toggle(context.getSource()));
			dispatcher.register(root);
		});

		ServerTickEvents.END_SERVER_TICK.register(this::onEndTick);

		LOGGER.info("randomhotbar initialized");
	}

	private int toggle(CommandSourceStack source) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
		ServerPlayer player = source.getPlayerOrException();
		UUID id = player.getUUID();

		if (ENABLED.remove(id)) {
			source.sendSuccess(() -> Component.literal("Random hotbar disabled."), false);
			return 0;
		}

		ENABLED.add(id);
		source.sendSuccess(() -> Component.literal("Random hotbar enabled: your hotbar will be randomized every 30 seconds."), false);
		// Give an immediate first shuffle so the effect is visible right away.
		randomizeHotbar(player);
		return 1;
	}

	private void onEndTick(MinecraftServer server) {
		if (ENABLED.isEmpty()) {
			tickCounter = 0;
			return;
		}

		if (++tickCounter < SWAP_INTERVAL_TICKS) {
			return;
		}
		tickCounter = 0;

		// Copy the ids so a disconnected player can be dropped while iterating.
		for (UUID id : Set.copyOf(ENABLED)) {
			ServerPlayer player = server.getPlayerList().getPlayer(id);

			if (player == null) {
				ENABLED.remove(id);
				continue;
			}

			randomizeHotbar(player);
		}
	}

	private static void randomizeHotbar(ServerPlayer player) {
		RandomSource random = player.getRandom();

		for (int slot = 0; slot < HOTBAR_SIZE; slot++) {
			player.getInventory().setItem(slot, randomStack(random));
		}

		player.containerMenu.broadcastChanges();
	}

	private static ItemStack randomStack(RandomSource random) {
		Item item = BuiltInRegistries.ITEM.getRandom(random)
				.map(holder -> holder.value())
				.orElse(null);

		if (item == null) {
			return ItemStack.EMPTY;
		}

		ItemStack stack = new ItemStack(item);
		stack.setCount(Math.min(random.nextInt(stack.getMaxStackSize()) + 1, stack.getMaxStackSize()));
		return stack;
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
