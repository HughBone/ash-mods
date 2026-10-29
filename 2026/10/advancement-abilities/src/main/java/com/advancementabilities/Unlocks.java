package com.advancementabilities;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;

public final class Unlocks {
	public static Predicate<Player> isLocalPlayer = p -> false;
	public static ToIntFunction<Ability> clientLevel = a -> 0;
	public static Consumer<Ability> clientDeny = a -> {};

	private static final Map<UUID, Map<Ability, Long>> serverDenyTimes = new ConcurrentHashMap<>();

	private Unlocks() {}

	public static boolean has(Player player, Ability ability) {
		return level(player, ability) > 0;
	}

	/**
	 * Creative and spectator players have every restorable ability but no boons,
	 * so magnets and wall climbing don't get in the way of building.
	 */
	public static int level(Player player, Ability ability) {
		if (player == null || player.isCreative() || player.isSpectator()) {
			return ability.isRestore() ? 1 : 0;
		}
		if (player instanceof ServerPlayer sp) {
			return UnlockTracker.level(sp, ability);
		}
		if (player.level().isClientSide() && isLocalPlayer.test(player)) {
			return clientLevel.applyAsInt(ability);
		}
		return ability.isRestore() ? 1 : 0;
	}

	/**
	 * The order this player's rolls come out in. It's a pure function of the world seed and the player,
	 * so it survives restarts without being saved, and revoking advancements takes back the latest rolls.
	 */
	public static List<Ability> rollOrder(long worldSeed, UUID player) {
		RandomSource random = RandomSource.create(worldSeed ^ player.getMostSignificantBits() * 31 ^ player.getLeastSignificantBits());
		Map<Ability, Integer> left = new EnumMap<>(Ability.class);
		for (Ability a : Ability.values()) {
			left.put(a, a.maxLevel);
		}
		List<Ability> order = new ArrayList<>();
		while (!left.isEmpty()) {
			int advancement = order.size() + 1;
			List<Ability> eligible = left.keySet().stream().filter(a -> a.rarity.minAdvancements <= advancement).toList();
			if (eligible.isEmpty()) {
				eligible = List.copyOf(left.keySet());
			}
			// every remaining level is its own card, so stackables don't pile up at the end
			double total = eligible.stream().mapToDouble(a -> a.rarity.weight * left.get(a)).sum();
			double r = random.nextDouble() * total;
			Ability pick = eligible.getLast();
			for (Ability a : eligible) {
				r -= a.rarity.weight * left.get(a);
				if (r < 0) {
					pick = a;
					break;
				}
			}
			order.add(pick);
			left.computeIfPresent(pick, (k, n) -> n > 1 ? n - 1 : null);
		}
		return List.copyOf(order);
	}

	public static MutableComponent describe(Ability a, int level) {
		String name = a.maxLevel > 1 && level > 1 ? a.name + " x" + level : a.name;
		return Component.literal(name).withStyle(a.rarity.color)
			.withStyle(s -> s.withHoverEvent(new HoverEvent.ShowText(Component.literal(a.rarity.label).withStyle(a.rarity.color)
				.append(Component.literal("\n" + a.description).withStyle(ChatFormatting.GRAY)))));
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
}
