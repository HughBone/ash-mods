package com.advancementabilities.client;

import java.util.EnumMap;
import java.util.Map;

import com.advancementabilities.Ability;
import com.advancementabilities.Unlocks;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

public final class ClientUnlocks {
	public static volatile int count;

	private static final Map<Ability, Long> lastDeny = new EnumMap<>(Ability.class);

	private ClientUnlocks() {}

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
		count = 0;
		lastDeny.clear();
	}
}
