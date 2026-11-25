package com.centeredplants;

import io.netty.buffer.ByteBuf;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerConfigurationConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerConfigurationNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * A client without the mod can't decode centered plants: it would be kicked with a decoder error,
 * or see garbage, as soon as it came near one. So tell it what is wrong while it is still joining.
 */
public final class Handshake {
	/** Literal text: whoever sees these may not have the mod, hence no translations. */
	public static final Component MISSING = Component.literal("This server uses the Centered Plants mod. Install it (and Fabric API) to join.");
	public static final Component MISMATCH = Component.literal("Centered Plants: your blocks don't match the server's. Use the same block-adding mods and the same mod versions as the server.");

	public record Hello(int fingerprint) implements CustomPacketPayload {
		public static final Type<Hello> TYPE = new Type<>(Identifier.fromNamespaceAndPath(CenteredPlants.MOD_ID, "hello"));
		public static final StreamCodec<ByteBuf, Hello> CODEC = ByteBufCodecs.INT.map(Hello::new, Hello::fingerprint);

		@Override
		public Type<Hello> type() {
			return TYPE;
		}
	}

	private Handshake() {}

	static void register() {
		PayloadTypeRegistry.clientboundConfiguration().register(Hello.TYPE, Hello.CODEC);
		ServerConfigurationConnectionEvents.CONFIGURE.register((handler, server) -> {
			if (ServerConfigurationNetworking.canSend(handler, Hello.TYPE)) {
				ServerConfigurationNetworking.send(handler, new Hello(StateIds.fingerprint()));
			} else {
				handler.disconnect(MISSING);
			}
		});
	}
}
