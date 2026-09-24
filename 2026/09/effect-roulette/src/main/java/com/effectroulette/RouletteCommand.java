package com.effectroulette;

import com.mojang.brigadier.CommandDispatcher;

import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** Registers {@code /roulette start} and {@code /roulette stop}. */
public final class RouletteCommand {
	private RouletteCommand() {
	}

	public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(Commands.literal("roulette")
				.then(Commands.literal("start").executes(context -> {
					ServerPlayer player = context.getSource().getPlayerOrException();

					if (!RouletteManager.start(player)) {
						context.getSource().sendFailure(
								Component.literal("The roulette is already running. Use /roulette stop to end it."));
						return 0;
					}

					context.getSource().sendSuccess(() -> Component
							.literal("Effect roulette started -- a new permanent effect every 60 seconds.")
							.withStyle(ChatFormatting.GREEN), false);
					return 1;
				}))
				.then(Commands.literal("stop").executes(context -> {
					ServerPlayer player = context.getSource().getPlayerOrException();

					if (!RouletteManager.stop(player)) {
						context.getSource().sendFailure(Component.literal("The roulette isn't running."));
						return 0;
					}

					context.getSource().sendSuccess(() -> Component
							.literal("Effect roulette stopped.")
							.withStyle(ChatFormatting.YELLOW), false);
					return 1;
				})));
	}
}
