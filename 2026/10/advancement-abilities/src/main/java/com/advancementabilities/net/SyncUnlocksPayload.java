package com.advancementabilities.net;

import java.util.List;

import com.advancementabilities.AdvancementAbilities;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Ability ordinals the player has rolled so far, in order. */
public record SyncUnlocksPayload(List<Integer> rolled) implements CustomPacketPayload {
	public static final CustomPacketPayload.Type<SyncUnlocksPayload> ID =
		new CustomPacketPayload.Type<>(AdvancementAbilities.id("sync"));

	public static final StreamCodec<RegistryFriendlyByteBuf, SyncUnlocksPayload> CODEC =
		StreamCodec.composite(
			ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()), SyncUnlocksPayload::rolled,
			SyncUnlocksPayload::new);

	@Override
	public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
		return ID;
	}
}
