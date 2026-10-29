package com.advancementabilities;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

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
			CommandSourceStack src = ctx.getSource();
			UnlockTracker.State state = UnlockTracker.state(p);
			Map<Ability, Integer> levels = state.levels();
			src.sendSystemMessage(Component.literal("Abilities (" + state.count() + " advancements, " + state.rolled().size() + " rolls):").withStyle(ChatFormatting.GOLD));

			List<Ability> locked = Arrays.stream(Ability.values()).filter(a -> a.isRestore() && !levels.containsKey(a)).toList();
			if (!locked.isEmpty()) {
				src.sendSystemMessage(list(Component.literal("Still locked: ").withStyle(ChatFormatting.RED), locked.stream()
					.map(a -> Component.literal(a.name).withStyle(ChatFormatting.GRAY)).toList()));
			}
			List<Ability> restored = Arrays.stream(Ability.values()).filter(a -> a.isRestore() && levels.containsKey(a)).toList();
			if (!restored.isEmpty()) {
				src.sendSystemMessage(list(Component.literal("Restored: ").withStyle(ChatFormatting.GREEN), restored.stream()
					.map(a -> Unlocks.describe(a, 1)).toList()));
			}
			List<Ability> boons = Arrays.stream(Ability.values()).filter(a -> !a.isRestore() && levels.containsKey(a)).toList();
			src.sendSystemMessage(boons.isEmpty()
				? Component.literal("Boons: none yet").withStyle(ChatFormatting.AQUA)
				: list(Component.literal("Boons: ").withStyle(ChatFormatting.AQUA), boons.stream()
					.map(a -> Unlocks.describe(a, levels.get(a))).toList()));
			if (p.isCreative() || p.isSpectator()) {
				src.sendSystemMessage(Component.literal("(Boons are switched off in creative and spectator.)").withStyle(ChatFormatting.DARK_GRAY));
			}
			src.sendSystemMessage(Reveal.poolLine(p));
			return state.count();
		}));
	}

	private static Component list(MutableComponent head, List<? extends Component> items) {
		for (int i = 0; i < items.size(); i++) {
			if (i > 0) {
				head.append(Component.literal(", ").withStyle(ChatFormatting.DARK_GRAY));
			}
			head.append(items.get(i));
		}
		return head;
	}
}
