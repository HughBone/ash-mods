package com.letterlock;

import com.letterlock.net.LockedLettersPayload;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;

/**
 * Drives the running game: every {@link #INTERVAL_TICKS} it announces a new
 * letter, locks it, and purges the now-illegal items from every inventory.
 */
public final class LetterlockGame {

  /** 10 seconds at 20 ticks per second. */
  public static final int INTERVAL_TICKS = 200;

  private static boolean running = false;
  private static int ticks = 0;

  private LetterlockGame() {}

  public static boolean isRunning() {
    return running;
  }

  public static void start(MinecraftServer server) {
    running = true;
    ticks = 0;
    LockedLetters.clear();
    syncAll(server);
    broadcast(
      server,
      Component.literal("[LetterLock] ").withStyle(ChatFormatting.GOLD)
        .append(Component.literal("The game begins. A letter is locked every 10 seconds.")
          .withStyle(ChatFormatting.YELLOW))
    );
  }

  public static void stop(MinecraftServer server) {
    running = false;
    ticks = 0;
    LockedLetters.clear();
    syncAll(server);
    broadcast(
      server,
      Component.literal("[LetterLock] ").withStyle(ChatFormatting.GOLD)
        .append(Component.literal("Game over. Everything is unlocked again.")
          .withStyle(ChatFormatting.GREEN))
    );
  }

  public static void tick(MinecraftServer server) {
    if (!running) {
      return;
    }
    ticks++;
    if (ticks >= INTERVAL_TICKS) {
      ticks = 0;
      lockNextLetter(server);
    }
  }

  /**
   * Picks a random letter that is not locked yet. Once all 26 are gone the game
   * stops on its own -- there is nothing left to take away.
   */
  private static void lockNextLetter(MinecraftServer server) {
    List<Character> available = new ArrayList<>();
    for (char c = 'A'; c <= 'Z'; c++) {
      if (!LockedLetters.isLocked(c)) {
        available.add(c);
      }
    }
    if (available.isEmpty()) {
      broadcast(
        server,
        Component.literal("[LetterLock] ").withStyle(ChatFormatting.GOLD)
          .append(Component.literal("Every letter is locked. Nothing is left to use!")
            .withStyle(ChatFormatting.RED))
      );
      running = false;
      return;
    }

    Collections.shuffle(available);
    char letter = available.get(0);
    LockedLetters.lock(letter);

    announce(server, letter);
    purgeInventories(server);
    syncAll(server);
  }

  private static void announce(MinecraftServer server, char letter) {
    Component title = Component.literal(String.valueOf(letter))
      .withStyle(ChatFormatting.RED, ChatFormatting.BOLD);
    Component subtitle = Component.literal("Items starting with " + letter + " are locked")
      .withStyle(ChatFormatting.YELLOW);

    broadcast(
      server,
      Component.literal("[LetterLock] ").withStyle(ChatFormatting.GOLD)
        .append(Component.literal("The letter ").withStyle(ChatFormatting.WHITE))
        .append(Component.literal(String.valueOf(letter))
          .withStyle(ChatFormatting.RED, ChatFormatting.BOLD))
        .append(Component.literal(" is now locked!").withStyle(ChatFormatting.WHITE))
    );

    for (ServerPlayer player : server.getPlayerList().getPlayers()) {
      // fade in / stay / fade out, in ticks
      player.connection.send(new ClientboundSetTitlesAnimationPacket(5, 40, 10));
      player.connection.send(new ClientboundSetSubtitleTextPacket(subtitle));
      player.connection.send(new ClientboundSetTitleTextPacket(title));
      player.connection.send(new ClientboundSoundPacket(
        SoundEvents.NOTE_BLOCK_PLING,
        SoundSource.MASTER,
        player.getX(), player.getY(), player.getZ(),
        1.0F, 0.5F, player.getRandom().nextLong()
      ));
    }
  }

  /** Removes every newly-locked item from every player's inventory. */
  private static void purgeInventories(MinecraftServer server) {
    for (ServerPlayer player : server.getPlayerList().getPlayers()) {
      int removed = 0;
      var inventory = player.getInventory();
      for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
        ItemStack stack = inventory.getItem(slot);
        if (LockedLetters.isLockedStack(stack)) {
          removed += stack.getCount();
          inventory.setItem(slot, ItemStack.EMPTY);
        }
      }
      // The cursor and crafting grid live outside the inventory proper, so a
      // locked stack held by the mouse would otherwise survive the purge.
      ItemStack carried = player.containerMenu.getCarried();
      if (LockedLetters.isLockedStack(carried)) {
        removed += carried.getCount();
        player.containerMenu.setCarried(ItemStack.EMPTY);
      }

      if (removed > 0) {
        player.sendSystemMessage(
          Component.literal("[LetterLock] ").withStyle(ChatFormatting.GOLD)
            .append(Component.literal("Confiscated " + removed + " locked item(s).")
              .withStyle(ChatFormatting.RED))
        );
      }
      player.containerMenu.broadcastChanges();
    }
  }

  public static void syncAll(MinecraftServer server) {
    LockedLettersPayload payload = new LockedLettersPayload(LockedLetters.snapshot());
    for (ServerPlayer player : server.getPlayerList().getPlayers()) {
      ServerPlayNetworking.send(player, payload);
    }
  }

  public static void syncTo(ServerPlayer player) {
    ServerPlayNetworking.send(player, new LockedLettersPayload(LockedLetters.snapshot()));
  }

  private static void broadcast(MinecraftServer server, Component message) {
    server.getPlayerList().broadcastSystemMessage(message, false);
  }
}
