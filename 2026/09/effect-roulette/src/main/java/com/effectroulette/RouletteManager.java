package com.effectroulette;

import java.util.HashMap;
import java.util.Map;
import java.util.Map.Entry;
import java.util.UUID;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;

/**
 * Tracks which players have the roulette running and rolls them a new effect once per interval.
 *
 * <p>State lives in memory only, keyed by player UUID: a server restart stops every roulette,
 * which is the behaviour you want for something you opt into with a command.
 */
public final class RouletteManager {
	/** Ticks between rolls. 60 seconds at the usual 20 ticks per second. */
	public static final int INTERVAL_TICKS = 20 * 60;

	/**
	 * Rolled effects never expire. {@link MobEffectInstance#INFINITE_DURATION} is the vanilla
	 * sentinel the game renders as "**:**" rather than a countdown.
	 */
	private static final int EFFECT_DURATION_TICKS = MobEffectInstance.INFINITE_DURATION;

	private static final Map<UUID, Integer> TICKS_UNTIL_ROLL = new HashMap<>();

	private RouletteManager() {
	}

	public static boolean isRunning(ServerPlayer player) {
		return TICKS_UNTIL_ROLL.containsKey(player.getUUID());
	}

	/**
	 * Starts the roulette for a player and rolls their first effect immediately, so the command
	 * gives feedback right away instead of sitting quiet for a minute.
	 *
	 * @return false if it was already running for that player
	 */
	public static boolean start(ServerPlayer player) {
		if (isRunning(player)) {
			return false;
		}

		TICKS_UNTIL_ROLL.put(player.getUUID(), INTERVAL_TICKS);
		roll(player);
		return true;
	}

	/** @return false if it wasn't running for that player */
	public static boolean stop(ServerPlayer player) {
		return TICKS_UNTIL_ROLL.remove(player.getUUID()) != null;
	}

	/** Called every server tick; counts each running player down and rolls when they hit zero. */
	public static void tick(MinecraftServer server) {
		if (TICKS_UNTIL_ROLL.isEmpty()) {
			return;
		}

		for (Entry<UUID, Integer> entry : TICKS_UNTIL_ROLL.entrySet()) {
			int remaining = entry.getValue() - 1;

			if (remaining > 0) {
				entry.setValue(remaining);
				continue;
			}

			entry.setValue(INTERVAL_TICKS);

			// A player who logged out keeps their countdown running but gets nothing applied;
			// they pick the roulette back up where they left it when they return.
			ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());

			if (player != null) {
				roll(player);
			}
		}
	}

	/** Drops a player's timer when they disconnect so the map doesn't grow without bound. */
	public static void onDisconnect(ServerPlayer player) {
		TICKS_UNTIL_ROLL.remove(player.getUUID());
	}

	/** Picks a weighted-random effect from the pool and applies it to the player. */
	private static void roll(ServerPlayer player) {
		RandomSource random = player.getRandom();
		int target = random.nextInt(RouletteEffect.TOTAL_WEIGHT);
		RouletteEffect chosen = RouletteEffect.POOL.getLast();

		for (RouletteEffect candidate : RouletteEffect.POOL) {
			target -= candidate.weight();

			if (target < 0) {
				chosen = candidate;
				break;
			}
		}

		int amplifier = chosen.minAmplifier()
				+ random.nextInt(chosen.maxAmplifier() - chosen.minAmplifier() + 1);

		// Rolling an effect the player already has stacks on top of it instead of replacing it:
		// vanilla's addEffect would keep whichever instance is stronger, which would silently
		// drop most repeat rolls now that nothing ever expires.
		MobEffectInstance existing = player.getEffect(chosen.effect());

		if (existing != null) {
			amplifier += existing.getAmplifier() + 1;
		}

		player.addEffect(new MobEffectInstance(chosen.effect(), EFFECT_DURATION_TICKS, amplifier));

		Component name = chosen.effect().value().getDisplayName();

		player.sendSystemMessage(Component.literal("Rolled: ")
				.withStyle(ChatFormatting.GRAY)
				.append(Component.empty().append(name).withStyle(ChatFormatting.YELLOW))
				.append(Component.literal(amplifier > 0 ? " " + toRoman(amplifier + 1) : "")
						.withStyle(ChatFormatting.YELLOW)));
	}

	private static String toRoman(int level) {
		return switch (level) {
			case 1 -> "I";
			case 2 -> "II";
			case 3 -> "III";
			default -> String.valueOf(level);
		};
	}
}
