package com.pickupmobspawn.trivia;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

/**
 * {@code /pickuptrivia [on|off|reload]} - separate from {@code /pickupmobspawn} so the
 * two pickup features can be turned on independently.
 */
public final class PickupTriviaCommand {
	private PickupTriviaCommand() {
	}

	public static void register() {
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
			LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("pickuptrivia")
				// Operators only: this changes the world for everyone on the server.
				.requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
				.executes(context -> report(context.getSource()))
				.then(Commands.literal("on").executes(context -> set(context.getSource(), true)))
				.then(Commands.literal("off").executes(context -> set(context.getSource(), false)))
				.then(Commands.literal("reload").executes(context -> reload(context.getSource())));

			dispatcher.register(root);
		});
	}

	private static int set(CommandSourceStack source, boolean value) {
		PickupTrivia.setEnabled(source.getServer(), value);

		// Switching on resets the pool, so say how many questions that is.
		String detail = value ? " (" + PickupTrivia.questionCount() + " questions)" : "";
		source.sendSuccess(() -> Component.literal("Pickup Trivia is now " + state(value) + detail + "."), true);
		return 1;
	}

	private static int report(CommandSourceStack source) {
		boolean value = PickupTrivia.isEnabled();
		source.sendSuccess(() -> Component.literal("Pickup Trivia is currently " + state(value)
			+ " (" + PickupTrivia.remainingCount() + " of " + PickupTrivia.questionCount()
			+ " questions unasked)."), false);
		return 1;
	}

	private static int reload(CommandSourceStack source) {
		int count = PickupTrivia.reload(source.getServer());
		source.sendSuccess(() -> Component.literal("Reloaded " + count + " trivia questions."), true);
		return count;
	}

	private static String state(boolean value) {
		return value ? "ON" : "OFF";
	}
}
