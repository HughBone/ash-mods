package com.pickupmobspawn.trivia.net;

import com.pickupmobspawn.PickupMobSpawn;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client -> server: the player clicked a choice button. {@code choice} is 0-3 for A-D. */
public record TriviaAnswerPayload(int choice) implements CustomPacketPayload {
	public static final CustomPacketPayload.Type<TriviaAnswerPayload> ID =
		new CustomPacketPayload.Type<>(PickupMobSpawn.id("trivia_answer"));

	public static final StreamCodec<RegistryFriendlyByteBuf, TriviaAnswerPayload> CODEC =
		StreamCodec.composite(
			ByteBufCodecs.VAR_INT, TriviaAnswerPayload::choice,
			TriviaAnswerPayload::new);

	@Override
	public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
		return ID;
	}
}
