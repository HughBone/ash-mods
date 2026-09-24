package com.letterlock.net;

import com.letterlock.Letterlock;
import java.util.LinkedHashSet;
import java.util.Set;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server -> client sync of the locked letter set. The client needs this only so
 * it can hide locked blocks from the creative menu; the server still enforces
 * every placement itself.
 */
public record LockedLettersPayload(Set<Character> letters) implements CustomPacketPayload {

  public static final CustomPacketPayload.Type<LockedLettersPayload> ID =
    new CustomPacketPayload.Type<>(Letterlock.id("locked_letters"));

  public static final StreamCodec<RegistryFriendlyByteBuf, LockedLettersPayload> CODEC =
    StreamCodec.of(
      (buf, payload) -> {
        buf.writeVarInt(payload.letters().size());
        for (Character c : payload.letters()) {
          buf.writeVarInt(c);
        }
      },
      buf -> {
        int size = buf.readVarInt();
        Set<Character> letters = new LinkedHashSet<>();
        for (int i = 0; i < size; i++) {
          letters.add((char) buf.readVarInt());
        }
        return new LockedLettersPayload(letters);
      }
    );

  @Override
  public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
    return ID;
  }
}
