package com.pickupmobspawn.trivia.net;

import com.pickupmobspawn.PickupMobSpawn;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server -> client: how the open trivia menu should react. */
public record TriviaResultPayload(Result result) implements CustomPacketPayload {
	public enum Result {
		/** The last clicked choice was wrong; the same question stays open. */
		WRONG,
		/** Answered correctly; the menu closes and the player can move again. */
		CORRECT,
		/** Trivia was switched off or reloaded mid-question; close without a verdict. */
		CANCELLED
	}

	public static final CustomPacketPayload.Type<TriviaResultPayload> ID =
		new CustomPacketPayload.Type<>(PickupMobSpawn.id("trivia_result"));

	public static final StreamCodec<RegistryFriendlyByteBuf, TriviaResultPayload> CODEC =
		StreamCodec.composite(
			ByteBufCodecs.idMapper(i -> Result.values()[i], Result::ordinal), TriviaResultPayload::result,
			TriviaResultPayload::new);

	@Override
	public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
		return ID;
	}
}
