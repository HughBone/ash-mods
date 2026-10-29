package com.advancementabilities.net;

import com.advancementabilities.AdvancementAbilities;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record DoubleJumpPayload() implements CustomPacketPayload {
	public static final DoubleJumpPayload INSTANCE = new DoubleJumpPayload();

	public static final CustomPacketPayload.Type<DoubleJumpPayload> ID =
		new CustomPacketPayload.Type<>(AdvancementAbilities.id("double_jump"));

	public static final StreamCodec<RegistryFriendlyByteBuf, DoubleJumpPayload> CODEC = StreamCodec.unit(INSTANCE);

	@Override
	public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
		return ID;
	}
}
