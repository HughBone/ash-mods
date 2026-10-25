package com.advancementabilities;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.advancementabilities.net.SyncUnlocksPayload;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

public final class UnlockTracker {
	private static final Map<UUID, Integer> counts = new ConcurrentHashMap<>();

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

	public static int count(ServerPlayer p) {
		Integer c = counts.get(p.getUUID());
		return c != null ? c : recompute(p);
	}

	public static void update(ServerPlayer p, boolean announce) {
		int now = recompute(p);
		Integer old = counts.put(p.getUUID(), now);
		if (old == null && announce) {
			// awarded during login, before JOIN: JOIN does the initial sync
			return;
		}
		if (p.connection != null && (!announce || old != now)) {
			ServerPlayNetworking.send(p, new SyncUnlocksPayload(now));
		}
		if (announce && old != null && now > old) {
			announce(p, old, now);
		}
	}

	public static void resync(ServerPlayer p) {
		ServerPlayNetworking.send(p, new SyncUnlocksPayload(count(p)));
	}

	public static void forget(UUID uuid) {
		counts.remove(uuid);
		Unlocks.forget(uuid);
	}

	public static void clear() {
		counts.clear();
		Unlocks.clear();
	}

	private static void announce(ServerPlayer p, int old, int now) {
		var newSteps = Unlocks.STEPS.stream().filter(s -> old < s.requiredCount() && s.requiredCount() <= now).toList();
		if (newSteps.isEmpty()) {
			return;
		}
		String subtitle = newSteps.getLast().name();
		if (newSteps.size() > 1) {
			subtitle += " (+" + (newSteps.size() - 1) + " more)";
		}
		p.connection.send(new ClientboundSetTitlesAnimationPacket(10, 60, 20));
		p.connection.send(new ClientboundSetTitleTextPacket(Component.literal("Ability Unlocked!").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)));
		p.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal(subtitle).withStyle(ChatFormatting.GREEN)));
		p.connection.send(new ClientboundSoundPacket(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.PLAYER_LEVELUP), SoundSource.PLAYERS,
			p.getX(), p.getY(), p.getZ(), 1.0F, 1.0F, p.getRandom().nextLong()));

		for (Unlocks.Step step : newSteps) {
			p.sendSystemMessage(Component.literal("Unlocked: " + step.name()).withStyle(ChatFormatting.GREEN));
		}
		p.sendSystemMessage(nextLine(now));
	}

	public static Component nextLine(int count) {
		int next = Unlocks.nextStepIndex(count);
		if (next >= Unlocks.STEPS.size()) {
			return Component.literal("You've unlocked every ability!").withStyle(ChatFormatting.GOLD);
		}
		Unlocks.Step step = Unlocks.STEPS.get(next);
		int k = step.requiredCount() - count;
		return Component.literal("Next: " + step.name() + " (" + k + " more advancement" + (k == 1 ? "" : "s") + ")").withStyle(ChatFormatting.GRAY);
	}
}
