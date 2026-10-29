package com.advancementabilities;

import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.advancementabilities.net.SyncUnlocksPayload;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.server.level.ServerPlayer;

public final class UnlockTracker {
	/** Rolled abilities in the order they came out, plus how many advancements earned them. */
	public record State(int count, List<Ability> rolled, Map<Ability, Integer> levels) {}

	private static final Map<UUID, List<Ability>> orders = new ConcurrentHashMap<>();
	private static final Map<UUID, State> states = new ConcurrentHashMap<>();

	private UnlockTracker() {}

	public static int recompute(ServerPlayer p) {
		int n = 0;
		for (AdvancementHolder holder : p.level().getServer().getAdvancements().getAllAdvancements()) {
			if (holder.value().display().isPresent() && p.getAdvancements().getOrStartProgress(holder).isDone()) {
				n++;
			}
		}
		return n;
	}

	public static List<Ability> order(ServerPlayer p) {
		return orders.computeIfAbsent(p.getUUID(), uuid -> Unlocks.rollOrder(p.level().getServer().overworld().getSeed(), uuid));
	}

	private static State build(ServerPlayer p, int count) {
		List<Ability> order = order(p);
		List<Ability> rolled = order.subList(0, Math.min(count, order.size()));
		Map<Ability, Integer> levels = new EnumMap<>(Ability.class);
		for (Ability a : rolled) {
			levels.merge(a, 1, Integer::sum);
		}
		return new State(count, rolled, Collections.unmodifiableMap(levels));
	}

	public static State state(ServerPlayer p) {
		State s = states.get(p.getUUID());
		return s != null ? s : build(p, recompute(p));
	}

	public static int level(ServerPlayer p, Ability a) {
		return state(p).levels().getOrDefault(a, 0);
	}

	public static void update(ServerPlayer p, boolean announce) {
		State now = build(p, recompute(p));
		State old = states.put(p.getUUID(), now);
		if (old == null && announce) {
			// awarded during login, before JOIN: JOIN does the initial sync
			return;
		}
		if (p.connection != null && (!announce || old.count() != now.count())) {
			sync(p);
		}
		if (announce && old != null && now.rolled().size() > old.rolled().size()) {
			Reveal.start(p, now.rolled().subList(old.rolled().size(), now.rolled().size()));
		}
	}

	public static void sync(ServerPlayer p) {
		ServerPlayNetworking.send(p, new SyncUnlocksPayload(state(p).rolled().stream().map(Ability::ordinal).toList()));
		Boons.apply(p);
	}

	public static void forget(UUID uuid) {
		orders.remove(uuid);
		states.remove(uuid);
		Unlocks.forget(uuid);
		Reveal.forget(uuid);
	}

	public static void clear() {
		orders.clear();
		states.clear();
		Unlocks.clear();
		Reveal.clear();
		Boons.clear();
	}
}
