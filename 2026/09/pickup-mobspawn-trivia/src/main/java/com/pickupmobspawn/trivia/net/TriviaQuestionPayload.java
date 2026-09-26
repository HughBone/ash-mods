package com.pickupmobspawn.trivia.net;

import java.util.List;

import com.pickupmobspawn.PickupMobSpawn;
import com.pickupmobspawn.trivia.TriviaQuestion;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server -> client: open the trivia menu for this question.
 *
 * <p>The answer is deliberately left out; the server does the grading, so a client
 * cannot peek at it.
 */
public record TriviaQuestionPayload(String question, List<String> choices) implements CustomPacketPayload {
	public static final CustomPacketPayload.Type<TriviaQuestionPayload> ID =
		new CustomPacketPayload.Type<>(PickupMobSpawn.id("trivia_question"));

	public static final StreamCodec<RegistryFriendlyByteBuf, TriviaQuestionPayload> CODEC =
		StreamCodec.composite(
			ByteBufCodecs.STRING_UTF8, TriviaQuestionPayload::question,
			ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list(TriviaQuestion.CHOICE_COUNT)), TriviaQuestionPayload::choices,
			TriviaQuestionPayload::new);

	public TriviaQuestionPayload(TriviaQuestion question) {
		this(question.question(), question.choices());
	}

	@Override
	public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
		return ID;
	}
}
