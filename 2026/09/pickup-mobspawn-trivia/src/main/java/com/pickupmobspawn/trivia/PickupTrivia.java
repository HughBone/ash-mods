package com.pickupmobspawn.trivia;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.pickupmobspawn.PickupMobSpawn;
import com.pickupmobspawn.trivia.net.TriviaAnswerPayload;
import com.pickupmobspawn.trivia.net.TriviaQuestionPayload;
import com.pickupmobspawn.trivia.net.TriviaResultPayload;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;

/**
 * Asks a multiple-choice question when a player picks something up and holds them in
 * place until they answer it correctly.
 *
 * <p>Players with the mod installed get an on-screen menu they cannot close and answer
 * by clicking a button. Anyone without it (a vanilla client on a modded server) gets the
 * question in chat and types the letter instead, so they are never frozen with no way
 * to answer.
 *
 * <p>A player has at most one pending question: picking up a second item while already
 * frozen does not stack up a queue of questions to work through.
 *
 * <p>No question is asked twice while the feature stays on. The pool is shared by
 * everyone on the server rather than tracked per player, because running out turns the
 * feature off for everyone. The pool resets whenever trivia is switched on or the
 * config is reloaded.
 */
public final class PickupTrivia {
	/** Only one question per player, keyed by UUID so a reconnect does not strand a freeze. */
	private static final Map<UUID, TriviaQuestion> pending = new ConcurrentHashMap<>();

	/**
	 * Indices into the loaded question list that have already been asked since trivia was
	 * last switched on, so none repeats. Indices rather than the questions themselves:
	 * two identical entries in the config are still two separate questions to ask.
	 */
	private static final Set<Integer> used = ConcurrentHashMap.newKeySet();

	/**
	 * Max-health modifier that grows by one heart per wrong answer. Permanent modifiers
	 * are saved with the player and carried over on respawn, so the loss sticks.
	 */
	private static final Identifier LOST_HEARTS = PickupMobSpawn.id("trivia_lost_hearts");

	/** One heart, in health points. */
	private static final double HEART = 2.0;

	/** Never take the last heart: max health stays at least this. */
	private static final double MIN_MAX_HEALTH = 2.0;

	private static volatile TriviaConfig config = null;
	private static volatile boolean enabled = false;

	private PickupTrivia() {
	}

	public static void init() {
		config = TriviaConfig.load();
		enabled = config.enabledByDefault();

		PayloadTypeRegistry.clientboundPlay().register(TriviaQuestionPayload.ID, TriviaQuestionPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(TriviaResultPayload.ID, TriviaResultPayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(TriviaAnswerPayload.ID, TriviaAnswerPayload.CODEC);

		ServerPlayNetworking.registerGlobalReceiver(TriviaAnswerPayload.ID, (payload, context) ->
			context.server().execute(() -> answer(context.player(), payload.choice())));
	}

	public static boolean isEnabled() {
		return enabled;
	}

	public static void setEnabled(MinecraftServer server, boolean value) {
		enabled = value;

		// Turning the feature off must not leave anyone frozen forever.
		if (!value) {
			cancelAll(server);
		} else {
			// Switching back on starts a fresh run through the whole question pool.
			used.clear();
		}
	}

	/** Re-reads the config file. Returns the number of questions now loaded. */
	public static int reload(MinecraftServer server) {
		TriviaConfig reloaded = TriviaConfig.load();
		config = reloaded;
		cancelAll(server);
		used.clear();
		return reloaded.questions().size();
	}

	public static int questionCount() {
		TriviaConfig current = config;
		return current == null ? 0 : current.questions().size();
	}

	/** How many questions are still unasked in the current run. */
	public static int remainingCount() {
		TriviaConfig current = config;
		return current == null ? 0 : current.questions().size() - used.size();
	}

	/** True while the player owes an answer, which is what blocks their movement. */
	public static boolean isFrozen(Player player) {
		return pending.containsKey(player.getUUID());
	}

	public static void forget(Player player) {
		pending.remove(player.getUUID());
	}

	/** Unfreezes everyone and closes any trivia menu still open on their screen. */
	private static void cancelAll(MinecraftServer server) {
		for (UUID id : pending.keySet()) {
			ServerPlayer player = server == null ? null : server.getPlayerList().getPlayer(id);
			if (player != null && hasMenu(player)) {
				ServerPlayNetworking.send(player, new TriviaResultPayload(TriviaResultPayload.Result.CANCELLED));
			}
		}
		pending.clear();
	}

	/** Whether this player's client has the mod, and so can show the trivia menu. */
	private static boolean hasMenu(ServerPlayer player) {
		return ServerPlayNetworking.canSend(player, TriviaQuestionPayload.ID);
	}

	/** Called on pickup; asks a question unless the player already has one open. */
	public static void onPickup(Player player) {
		TriviaConfig current = config;

		if (!enabled || current == null || !(player instanceof ServerPlayer serverPlayer)) {
			return;
		}

		if (pending.containsKey(player.getUUID())) {
			return;
		}

		// Only the questions nobody has been asked yet this run.
		List<TriviaQuestion> questions = current.questions();
		List<Integer> unused = new ArrayList<>();
		for (int i = 0; i < questions.size(); i++) {
			if (!used.contains(i)) {
				unused.add(i);
			}
		}

		if (unused.isEmpty()) {
			exhausted(serverPlayer);
			return;
		}

		RandomSource random = player.level().getRandom();
		int index = unused.get(random.nextInt(unused.size()));

		// Claim the question before asking, so two players picking up at the same moment
		// cannot both be handed the last one.
		if (!used.add(index)) {
			return;
		}

		TriviaQuestion question = questions.get(index);
		pending.put(player.getUUID(), question);
		ask(serverPlayer, question);
	}

	/**
	 * Every question has been asked. Says so to everyone and switches trivia off, rather
	 * than silently repeating questions or freezing someone with nothing to answer.
	 */
	private static void exhausted(ServerPlayer player) {
		MinecraftServer server = player.level().getServer();
		setEnabled(server, false);

		Component message = Component.literal("Out of trivia questions - Pickup Trivia is now OFF.")
			.withStyle(ChatFormatting.GOLD);

		if (server != null) {
			server.getPlayerList().broadcastSystemMessage(message, false);
		} else {
			player.sendSystemMessage(message);
		}
	}

	private static void ask(ServerPlayer player, TriviaQuestion question) {
		if (hasMenu(player)) {
			ServerPlayNetworking.send(player, new TriviaQuestionPayload(question));
			return;
		}

		player.sendSystemMessage(Component.literal("Answer to move again:").withStyle(ChatFormatting.GOLD));
		player.sendSystemMessage(Component.literal(question.question()).withStyle(ChatFormatting.YELLOW));

		List<String> choices = question.choices();
		for (int i = 0; i < choices.size(); i++) {
			player.sendSystemMessage(Component.literal("  " + (char) ('A' + i) + ") " + choices.get(i))
				.withStyle(ChatFormatting.WHITE));
		}

		player.sendSystemMessage(
			Component.literal("Type A, B, C or D in chat.").withStyle(ChatFormatting.GRAY));
	}

	/**
	 * Whether this message should be taken as an answer rather than ordinary chat.
	 * Safe to call off the server thread.
	 *
	 * <p>Only a bare single letter A-D counts, so a frozen player can still talk to the
	 * rest of the server while they think.
	 */
	public static boolean isAnswerAttempt(Player player, String message) {
		if (!pending.containsKey(player.getUUID())) {
			return false;
		}

		String trimmed = message.trim();
		return trimmed.length() == 1 && TriviaQuestion.letterToIndex(trimmed.charAt(0)) >= 0;
	}

	/**
	 * Grades a chat message. Returns true if the message was consumed as an answer
	 * attempt, in which case it must not also be broadcast as normal chat.
	 *
	 * <p>Must run on the server thread.
	 */
	public static boolean handleChat(ServerPlayer player, String message) {
		if (!pending.containsKey(player.getUUID())) {
			return false;
		}

		String trimmed = message.trim();
		int guess = trimmed.length() == 1 ? TriviaQuestion.letterToIndex(trimmed.charAt(0)) : -1;
		if (guess < 0) {
			return false;
		}

		answer(player, guess);
		return true;
	}

	/**
	 * Grades a guess, whether it came from a menu button or a letter typed in chat.
	 * Must run on the server thread.
	 */
	private static void answer(ServerPlayer player, int guess) {
		TriviaQuestion question = pending.get(player.getUUID());

		// A click can arrive after trivia was switched off, or be forged out of range.
		if (question == null || guess < 0 || guess >= TriviaQuestion.CHOICE_COUNT) {
			return;
		}

		boolean correct = guess == question.answerIndex();
		if (correct) {
			pending.remove(player.getUUID());
		} else {
			loseHeart(player);
		}

		if (hasMenu(player)) {
			ServerPlayNetworking.send(player, new TriviaResultPayload(
				correct ? TriviaResultPayload.Result.CORRECT : TriviaResultPayload.Result.WRONG));
		} else if (correct) {
			player.sendSystemMessage(Component.literal("Correct - you can move again.")
				.withStyle(ChatFormatting.GREEN));
		} else {
			player.sendSystemMessage(Component.literal("Wrong. Try again.").withStyle(ChatFormatting.RED));
			ask(player, question);
		}
	}

	/** Permanently lowers the player's max health by one heart, down to a single heart. */
	private static void loseHeart(ServerPlayer player) {
		AttributeInstance maxHealth = player.getAttribute(Attributes.MAX_HEALTH);
		if (maxHealth == null || maxHealth.getValue() - HEART < MIN_MAX_HEALTH) {
			return;
		}

		AttributeModifier current = maxHealth.getModifier(LOST_HEARTS);
		double lost = current == null ? 0 : current.amount();
		maxHealth.addOrReplacePermanentModifier(
			new AttributeModifier(LOST_HEARTS, lost - HEART, AttributeModifier.Operation.ADD_VALUE));

		if (player.getHealth() > player.getMaxHealth()) {
			player.setHealth(player.getMaxHealth());
		}

		player.sendSystemMessage(Component.literal("Wrong answer - you lost a heart for good.")
			.withStyle(ChatFormatting.DARK_RED));
	}

	/** Pins a frozen player to where they were, ignoring look direction. */
	public static void holdInPlace(ServerPlayer player) {
		player.connection.teleport(player.getX(), player.getY(), player.getZ(),
			player.getYRot(), player.getXRot());
	}
}
