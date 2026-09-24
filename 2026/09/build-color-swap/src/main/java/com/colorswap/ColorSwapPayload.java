package com.colorswap;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server -> client notification of the active colour. An empty string means the
 * cycle is stopped and every block is allowed again.
 *
 * <p>{@code announce} is set only for a fresh swap, so the client shows the
 * on-screen banner then but not when it is merely being told the current colour
 * on join.
 */
public record ColorSwapPayload(String color, boolean announce) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<ColorSwapPayload> ID =
            new CustomPacketPayload.Type<>(ColorSwap.id("active_color"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ColorSwapPayload> CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.STRING_UTF8, ColorSwapPayload::color,
                    ByteBufCodecs.BOOL, ColorSwapPayload::announce,
                    ColorSwapPayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return ID;
    }
}
