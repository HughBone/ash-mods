package com.advancementabilities.net;

import com.advancementabilities.AdvancementAbilities;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record SyncUnlocksPayload(int count) implements CustomPacketPayload {
	public static final CustomPacketPayload.Type<SyncUnlocksPayload> ID =
		new CustomPacketPayload.Type<>(AdvancementAbilities.id("sync"));

	public static final StreamCodec<RegistryFriendlyByteBuf, SyncUnlocksPayload> CODEC =
		StreamCodec.composite(
			ByteBufCodecs.VAR_INT, SyncUnlocksPayload::count,
			SyncUnlocksPayload::new);

	@Override
	public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
		return ID;
	}
}
