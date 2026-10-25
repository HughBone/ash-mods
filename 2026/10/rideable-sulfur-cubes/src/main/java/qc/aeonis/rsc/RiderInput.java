package qc.aeonis.rsc;

import java.util.function.Predicate;
import net.minecraft.world.entity.player.Player;

/**
 * Rider key state that common code can't read directly. A riding player never
 * counts as sprinting, so the client swaps in a check of the actual sprint key.
 */
public final class RiderInput {
	public static Predicate<Player> sprintHeld = Player::isSprinting;

	private RiderInput() {
	}
}
