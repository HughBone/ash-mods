package com.sulfurcubeworld;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/**
 * Wakes the blocks an explosion is about to destroy instead of destroying them.
 *
 * <p>Every block is encased in sulfur, so a blast does not shatter one - it jolts
 * the casing awake, as a punch does. Each block the explosion would have broken
 * becomes a live sulfur cube carrying that block, so the crater fills with cubes
 * rather than with dropped items.
 *
 * <p>The cubes are spawned before the explosion hands out its knockback, so the
 * blast picks them up as ordinary entities and throws them itself. Nothing here
 * pushes them by hand.
 */
public final class SulfurBlast {
	/**
	 * How much harder an explosion throws a sulfur cube than anything else.
	 *
	 * <p>A cube is a full block of sulfur crust with nothing anchoring it, and the
	 * point of a blast is to see the crater come apart, so they are thrown well
	 * past the vanilla multiplier of 1.
	 */
	public static final float KNOCKBACK_MULTIPLIER = 4.0F;

	private SulfurBlast() {
	}

	/** Turns each of {@code targetBlocks} into the sulfur cube that was encasing it. */
	public static void awakenAll(final ServerLevel level, final List<BlockPos> targetBlocks) {
		for (BlockPos pos : targetBlocks) {
			// A random yaw, so a crater does not come up as a grid of
			// identically-facing cubes.
			float yRot = level.getRandom().nextFloat() * 360.0F;
			SulfurAwakening.awaken(level, pos, null, yRot);
		}
	}
}
