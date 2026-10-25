package com.advancementabilities;

import com.mojang.brigadier.CommandDispatcher;

import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;

public final class AbilitiesCommand {
	private AbilitiesCommand() {}

	public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(Commands.literal("abilities").executes(ctx -> {
			ServerPlayer p = ctx.getSource().getPlayerOrException();
			int count = UnlockTracker.count(p);
			CommandSourceStack src = ctx.getSource();
			src.sendSystemMessage(Component.literal("Abilities (" + count + " advancements):").withStyle(ChatFormatting.GOLD));
			for (Unlocks.Step step : Unlocks.STEPS) {
				boolean done = count >= step.requiredCount();
				MutableComponent line = Component.literal(done ? "✔ " : "✘ ").withStyle(done ? ChatFormatting.GREEN : ChatFormatting.RED)
					.append(Component.literal(step.requiredCount() + ". " + step.name()).withStyle(done ? ChatFormatting.WHITE : ChatFormatting.GRAY));
				src.sendSystemMessage(line);
			}
			src.sendSystemMessage(UnlockTracker.nextLine(count));
			return count;
		}));
	}
}
