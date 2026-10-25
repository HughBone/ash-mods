package com.advancementabilities;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.function.IntSupplier;
import java.util.function.Predicate;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

public final class Unlocks {
	public record Step(int requiredCount, String name, List<Ability> abilities) {}

	public static final List<Step> STEPS;

	static {
		Map<Integer, List<Ability>> byCount = new java.util.TreeMap<>();
		for (Ability a : Ability.values()) {
			byCount.computeIfAbsent(a.requiredCount, k -> new ArrayList<>()).add(a);
		}
		List<Step> steps = new ArrayList<>();
		byCount.forEach((count, abilities) -> steps.add(new Step(count, stepName(count, abilities), List.copyOf(abilities))));
		STEPS = List.copyOf(steps);
	}

	private static String stepName(int count, List<Ability> abilities) {
		return switch (count) {
			case 1 -> "Crawling, Jumping & Breaking Blocks";
			case 2 -> "Placing & Using Blocks";
			default -> abilities.getFirst().name;
		};
	}

	public static Predicate<Player> isLocalPlayer = p -> false;
	public static IntSupplier clientCount = () -> 0;
	public static Consumer<Ability> clientDeny = a -> {};

	private static final Map<UUID, Map<Ability, Long>> serverDenyTimes = new ConcurrentHashMap<>();

	private Unlocks() {}

	public static boolean has(Player player, Ability ability) {
		if (player == null || player.isCreative() || player.isSpectator()) {
			return true;
		}
		if (player instanceof ServerPlayer sp) {
			return UnlockTracker.count(sp) >= ability.requiredCount;
		}
		if (player.level().isClientSide() && isLocalPlayer.test(player)) {
			return clientCount.getAsInt() >= ability.requiredCount;
		}
		return true;
	}

	public static Component lockedMessage(Ability a) {
		return Component.literal("You haven't unlocked " + a.name + " yet!").withStyle(ChatFormatting.RED);
	}

	public static void deny(Player p, Ability a) {
		if (p.level().isClientSide()) {
			clientDeny.accept(a);
		}
	}

	public static void denyFromServer(ServerPlayer p, Ability a) {
		Map<Ability, Long> times = serverDenyTimes.computeIfAbsent(p.getUUID(), k -> new EnumMap<>(Ability.class));
		long now = p.level().getGameTime();
		Long last = times.get(a);
		if (last != null && now - last < 20 && now >= last) {
			return;
		}
		times.put(a, now);
		p.sendOverlayMessage(lockedMessage(a));
	}

	static void forget(UUID uuid) {
		serverDenyTimes.remove(uuid);
	}

	static void clear() {
		serverDenyTimes.clear();
	}

	/** Index of the first step not yet reached, or STEPS.size() when all are unlocked. */
	public static int nextStepIndex(int count) {
		for (int i = 0; i < STEPS.size(); i++) {
			if (count < STEPS.get(i).requiredCount()) {
				return i;
			}
		}
		return STEPS.size();
	}
}
