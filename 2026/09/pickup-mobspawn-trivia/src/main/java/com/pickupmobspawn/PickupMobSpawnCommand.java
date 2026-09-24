package com.pickupmobspawn;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

/**
 * {@code /pickupmobspawn [on|off]} - with no argument it reports the current state,
 * so the command doubles as a way to check whether the mod is doing anything.
 */
public final class PickupMobSpawnCommand {
	/** Off until someone asks for it: the mod is disruptive enough to be opt-in. */
	private static volatile boolean enabled = false;

	private PickupMobSpawnCommand() {
	}

	public static boolean isEnabled() {
		return enabled;
	}

	public static void register() {
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
			LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal(PickupMobSpawn.MOD_ID)
				// Operators only: this changes the world for everyone on the server.
				.requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
				.executes(context -> report(context.getSource()))
				.then(Commands.literal("on").executes(context -> set(context.getSource(), true)))
				.then(Commands.literal("off").executes(context -> set(context.getSource(), false)));

			dispatcher.register(root);
		});
	}

	private static int set(CommandSourceStack source, boolean value) {
		enabled = value;
		source.sendSuccess(() -> Component.literal("Pickup Mob Spawn is now " + state(value) + "."), true);
		return 1;
	}

	private static int report(CommandSourceStack source) {
		boolean value = enabled;
		source.sendSuccess(() -> Component.literal("Pickup Mob Spawn is currently " + state(value) + "."), false);
		return 1;
	}

	private static String state(boolean value) {
		return value ? "ON" : "OFF";
	}
}
