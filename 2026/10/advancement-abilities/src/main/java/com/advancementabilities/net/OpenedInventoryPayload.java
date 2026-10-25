package com.advancementabilities.net;

import com.advancementabilities.AdvancementAbilities;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record OpenedInventoryPayload() implements CustomPacketPayload {
	public static final OpenedInventoryPayload INSTANCE = new OpenedInventoryPayload();

	public static final CustomPacketPayload.Type<OpenedInventoryPayload> ID =
		new CustomPacketPayload.Type<>(AdvancementAbilities.id("opened_inventory"));

	public static final StreamCodec<RegistryFriendlyByteBuf, OpenedInventoryPayload> CODEC = StreamCodec.unit(INSTANCE);

	@Override
	public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
		return ID;
	}
}
