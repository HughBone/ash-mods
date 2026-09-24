package com.letterlock;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;
import net.minecraft.world.item.ItemStack;

/**
 * The set of currently locked letters, plus the rules for deciding whether a
 * given item falls under the lock.
 *
 * <p>This class is used on both sides: the server owns the authoritative set and
 * the client keeps a synced copy so it can filter the creative menu.
 */
public final class LockedLetters {

  private static final Set<Character> LOCKED = Collections.synchronizedSet(new LinkedHashSet<>());

  private LockedLetters() {}

  public static void lock(char letter) {
    LOCKED.add(Character.toUpperCase(letter));
  }

  public static void clear() {
    LOCKED.clear();
  }

  public static boolean isLocked(char letter) {
    return LOCKED.contains(Character.toUpperCase(letter));
  }

  /** A snapshot copy, safe to iterate while the game keeps running. */
  public static Set<Character> snapshot() {
    synchronized (LOCKED) {
      return new LinkedHashSet<>(LOCKED);
    }
  }

  public static void replaceAll(Set<Character> letters) {
    synchronized (LOCKED) {
      LOCKED.clear();
      for (Character c : letters) {
        LOCKED.add(Character.toUpperCase(c));
      }
    }
  }

  public static boolean isEmpty() {
    return LOCKED.isEmpty();
  }

  /**
   * The letter an item is judged by: the first letter of the name the player
   * actually sees, so "Oak Log" locks under O. Items renamed in an anvil are
   * deliberately judged by their real name, otherwise renaming would be a
   * trivial bypass.
   */
  public static char letterOf(ItemStack stack) {
    String name = stack.getItem().getName(stack).getString();
    for (int i = 0; i < name.length(); i++) {
      char c = name.charAt(i);
      if (Character.isLetter(c)) {
        return Character.toUpperCase(c);
      }
    }
    return 0;
  }

  /** True if this stack is an item whose name starts with a locked letter. */
  public static boolean isLockedStack(ItemStack stack) {
    if (stack.isEmpty()) {
      return false;
    }
    char letter = letterOf(stack);
    return letter != 0 && isLocked(letter);
  }
}
