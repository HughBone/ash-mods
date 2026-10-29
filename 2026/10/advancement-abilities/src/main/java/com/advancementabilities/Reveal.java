package com.advancementabilities;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/** Slot-machine style title that flicks through abilities, slows down, and lands on what you rolled. */
public final class Reveal {
	private static final int[] FRAME_DELAYS = {2, 2, 2, 2, 2, 2, 3, 3, 4, 5, 7, 9};
	private static final int PAUSE_AFTER = 50;

	private static final class Spin {
		final Ability result;
		int frame;
		int wait;
		Ability shown;

		Spin(Ability result) {
			this.result = result;
		}
	}

	private static final Map<UUID, Deque<Ability>> queues = new ConcurrentHashMap<>();
	private static final Map<UUID, Spin> spins = new ConcurrentHashMap<>();

	private Reveal() {}

	static void start(ServerPlayer p, List<Ability> rolled) {
		if (rolled.size() > 3) {
			// e.g. /advancement grant everything: no one wants to sit through 30 spins
			summary(p, rolled);
			return;
		}
		queues.computeIfAbsent(p.getUUID(), k -> new ArrayDeque<>()).addAll(rolled);
	}

	static void tick(MinecraftServer server) {
		for (ServerPlayer p : server.getPlayerList().getPlayers()) {
			UUID id = p.getUUID();
			Spin spin = spins.get(id);
			if (spin == null) {
				Deque<Ability> queue = queues.get(id);
				if (queue == null || queue.isEmpty()) {
					continue;
				}
				spin = new Spin(queue.poll());
				spins.put(id, spin);
			}
			if (--spin.wait > 0) {
				continue;
			}
			if (spin.frame < FRAME_DELAYS.length) {
				flick(p, spin);
				spin.wait = FRAME_DELAYS[spin.frame++];
			} else if (spin.frame == FRAME_DELAYS.length) {
				land(p, spin.result);
				spin.frame++;
				spin.wait = PAUSE_AFTER;
			} else {
				spins.remove(id);
			}
		}
	}

	private static void flick(ServerPlayer p, Spin spin) {
		Ability[] all = Ability.values();
		Ability face;
		do {
			face = all[p.getRandom().nextInt(all.length)];
		} while (face == spin.shown);
		spin.shown = face;
		p.connection.send(new ClientboundSetTitlesAnimationPacket(0, 20, 0));
		p.connection.send(new ClientboundSetTitleTextPacket(Component.literal(face.name).withStyle(face.rarity.color)));
		p.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal("rolling...").withStyle(ChatFormatting.DARK_GRAY)));
		sound(p, SoundEvents.NOTE_BLOCK_HAT, 0.6F, 0.8F + spin.frame * 0.08F);
	}

	private static void land(ServerPlayer p, Ability a) {
		p.connection.send(new ClientboundSetTitlesAnimationPacket(0, 60, 20));
		p.connection.send(new ClientboundSetTitleTextPacket(Component.literal(a.name).withStyle(a.rarity.color, ChatFormatting.BOLD)));
		p.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal(a.rarity.label + ": ").withStyle(a.rarity.color)
			.append(Component.literal(a.description).withStyle(ChatFormatting.GRAY))));
		sound(p, BuiltInRegistries.SOUND_EVENT.wrapAsHolder(a.rarity.sound), 1.0F, 1.0F);
		p.sendSystemMessage(rolledLine(p, a));
		p.sendSystemMessage(poolLine(p));
	}

	private static void summary(ServerPlayer p, List<Ability> rolled) {
		p.connection.send(new ClientboundSetTitlesAnimationPacket(10, 60, 20));
		p.connection.send(new ClientboundSetTitleTextPacket(Component.literal(rolled.size() + " Abilities!").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)));
		p.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal("Check your chat").withStyle(ChatFormatting.GRAY)));
		sound(p, BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE), 1.0F, 1.0F);
		for (Ability a : rolled) {
			p.sendSystemMessage(rolledLine(p, a));
		}
		p.sendSystemMessage(poolLine(p));
	}

	private static Component rolledLine(ServerPlayer p, Ability a) {
		return Component.literal(a.isRestore() ? "Restored: " : "Rolled: ").withStyle(ChatFormatting.GRAY)
			.append(Unlocks.describe(a, Unlocks.level(p, a)))
			.append(Component.literal(" - " + a.description).withStyle(ChatFormatting.DARK_GRAY));
	}

	static Component poolLine(ServerPlayer p) {
		int left = UnlockTracker.order(p).size() - UnlockTracker.state(p).rolled().size();
		if (left <= 0) {
			return Component.literal("You've rolled every ability there is!").withStyle(ChatFormatting.GOLD);
		}
		return Component.literal(left + " abilit" + (left == 1 ? "y" : "ies") + " left in the pool. Every advancement rolls one.").withStyle(ChatFormatting.GRAY);
	}

	private static void sound(ServerPlayer p, Holder<SoundEvent> sound, float volume, float pitch) {
		p.connection.send(new ClientboundSoundPacket(sound, SoundSource.PLAYERS, p.getX(), p.getY(), p.getZ(), volume, pitch, p.getRandom().nextLong()));
	}

	static void forget(UUID uuid) {
		queues.remove(uuid);
		spins.remove(uuid);
	}

	static void clear() {
		queues.clear();
		spins.clear();
	}
}
