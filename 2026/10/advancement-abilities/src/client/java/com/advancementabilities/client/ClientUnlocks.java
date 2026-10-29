package com.advancementabilities.client;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import com.advancementabilities.Ability;
import com.advancementabilities.Unlocks;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

public final class ClientUnlocks {
	private static volatile Map<Ability, Integer> levels = Map.of();

	private static final Map<Ability, Long> lastDeny = new EnumMap<>(Ability.class);

	private ClientUnlocks() {}

	public static int level(Ability a) {
		return levels.getOrDefault(a, 0);
	}

	static void set(List<Integer> rolled) {
		Ability[] all = Ability.values();
		Map<Ability, Integer> m = new EnumMap<>(Ability.class);
		for (int i : rolled) {
			if (i >= 0 && i < all.length) {
				m.merge(all[i], 1, Integer::sum);
			}
		}
		levels = m;
	}

	public static void deny(Ability a) {
		LocalPlayer player = Minecraft.getInstance().player;
		if (player == null) {
			return;
		}
		long now = player.level().getGameTime();
		Long last = lastDeny.get(a);
		if (last != null && now - last < 20 && now >= last) {
			return;
		}
		lastDeny.put(a, now);
		player.sendOverlayMessage(Unlocks.lockedMessage(a));
	}

	static void reset() {
		levels = Map.of();
		lastDeny.clear();
	}
}
