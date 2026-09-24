package com.pickupteleport;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Set;

/**
 * Picks a random spot within {@link #RADIUS} blocks of the player (same dimension) and teleports
 * them there, provided the spot is somewhere a player can actually stand:
 * feet and head clear of collision, standing on a solid block, and not over lava.
 * Water is allowed.
 */
public final class RandomTeleporter {
	/** Horizontal search radius, in blocks, around the player's current position. */
	public static final int RADIUS = 100_000;

	/** Highest Y a random candidate may start from. Scanning then proceeds downward from there. */
	public static final int MAX_Y = 200;

	/** Nearby offsets tried around a failed candidate before giving up on that area. */
	private static final int NEARBY_ATTEMPTS = 8;

	/** Horizontal spread, in blocks, of those nearby retries. */
	private static final int NEARBY_SPREAD = 16;

	/**
	 * Fresh random locations are tried indefinitely across pickups, but a single pickup stops after
	 * this many so the tick thread is never hard-locked. Each candidate column generates a chunk
	 * synchronously, so this stays small: a solid destination is normally found on the first or
	 * second try, and anything that exhausts this budget simply retries on the next pickup.
	 */
	private static final int FRESH_LOCATIONS_PER_TICK = 16;

	private RandomTeleporter() {
	}

	/**
	 * Teleports the player to a random valid location. Returns false only if no spot was found
	 * within this tick's budget, in which case the caller may simply try again later.
	 */
	public static boolean teleportRandomly(ServerPlayer player) {
		ServerLevel level = player.level();
		RandomSource random = player.getRandom();
		BlockPos origin = player.blockPosition();

		for (int attempt = 0; attempt < FRESH_LOCATIONS_PER_TICK; attempt++) {
			int x = origin.getX() + random.nextInt(-RADIUS, RADIUS + 1);
			int z = origin.getZ() + random.nextInt(-RADIUS, RADIUS + 1);
			int y = randomStartY(level, random);

			BlockPos spot = findSpotNear(level, player, x, y, z, random);
			if (spot != null) {
				teleportTo(player, level, spot);
				return true;
			}
		}

		PickupTeleport.LOGGER.warn(
				"No valid teleport destination for {} after {} random locations in {}; will retry on the next pickup.",
				player.getGameProfile().name(), FRESH_LOCATIONS_PER_TICK, level.dimension().identifier());
		return false;
	}

	/** A random Y in the dimension's build range, capped at {@link #MAX_Y}. */
	private static int randomStartY(ServerLevel level, RandomSource random) {
		int minY = level.getMinY();
		int maxY = Math.min(MAX_Y, level.getMaxY());
		return maxY <= minY ? minY : random.nextInt(minY, maxY + 1);
	}

	/**
	 * Tries the given column, then a handful of nearby columns, scanning downward in each.
	 * Returns the feet position of the first valid standing spot, or null if this area has none.
	 */
	private static BlockPos findSpotNear(ServerLevel level, ServerPlayer player, int x, int y, int z, RandomSource random) {
		BlockPos spot = findSpotInColumn(level, player, x, y, z);
		if (spot != null) {
			return spot;
		}

		for (int i = 0; i < NEARBY_ATTEMPTS; i++) {
			int nx = x + random.nextInt(-NEARBY_SPREAD, NEARBY_SPREAD + 1);
			int nz = z + random.nextInt(-NEARBY_SPREAD, NEARBY_SPREAD + 1);
			spot = findSpotInColumn(level, player, nx, y, nz);
			if (spot != null) {
				return spot;
			}
		}
		return null;
	}

	/**
	 * Scans downward from {@code startY} for the first spot in this column where the player can
	 * stand. Returns the feet position, or null if the column has none.
	 */
	private static BlockPos findSpotInColumn(ServerLevel level, ServerPlayer player, int x, int startY, int z) {
		if (!level.getWorldBorder().isWithinBounds(x, z)) {
			return null;
		}

		// Generate the chunk synchronously. Without this the column would read as air, since
		// nothing is loaded 100k blocks out; the boolean asks for the chunk to be created.
		level.getChunk(x >> 4, z >> 4, ChunkStatus.FULL, true);

		int minY = level.getMinY();
		int topY = Math.min(startY, level.getMaxY());
		BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

		for (int y = topY; y > minY; y--) {
			cursor.set(x, y, z);
			if (isStandable(level, player, cursor)) {
				return cursor.immutable();
			}
		}
		return null;
	}

	/**
	 * True if {@code feet} is a spot the player can occupy: their hitbox fits without colliding or
	 * suffocating, they are supported from below, and neither the ground nor the space they occupy
	 * is lava. Uses the player's real bounding box rather than a two-block approximation, so spots
	 * like a slab under a low ceiling are judged correctly.
	 */
	private static boolean isStandable(ServerLevel level, ServerPlayer player, BlockPos feet) {
		BlockPos ground = feet.below();
		if (ground.getY() < level.getMinY() || feet.getY() + 1 > level.getMaxY()) {
			return false;
		}

		BlockState groundState = level.getBlockState(ground);
		if (!groundState.entityCanStandOn(level, ground, player)) {
			return false;
		}
		if (isLava(groundState.getFluidState())) {
			return false;
		}

		AABB box = player.getDimensions(player.getPose())
				.makeBoundingBox(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5);
		return level.noCollision(player, box) && !isSuffocating(level, box) && !containsLava(level, box);
	}

	/** True if any block overlapping the box would suffocate the player standing in it. */
	private static boolean isSuffocating(ServerLevel level, AABB box) {
		for (BlockPos pos : BlockPos.betweenClosed(shrink(box))) {
			if (level.getBlockState(pos).isSuffocating(level, pos)) {
				return true;
			}
		}
		return false;
	}

	/** True if any block overlapping the box holds lava. */
	private static boolean containsLava(ServerLevel level, AABB box) {
		for (BlockPos pos : BlockPos.betweenClosed(shrink(box))) {
			if (isLava(level.getFluidState(pos))) {
				return true;
			}
		}
		return false;
	}

	/**
	 * Pulls the box in slightly so that merely touching a neighbouring block's face - which the
	 * player's hitbox does constantly - is not counted as being inside that block.
	 */
	private static AABB shrink(AABB box) {
		return box.deflate(1.0E-6);
	}

	private static boolean isLava(FluidState fluid) {
		return fluid.is(Fluids.LAVA) || fluid.is(Fluids.FLOWING_LAVA);
	}

	private static void teleportTo(ServerPlayer player, ServerLevel level, BlockPos feet) {
		Vec3 target = new Vec3(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5);
		player.teleportTo(level, target.x, target.y, target.z, Set.of(), player.getYRot(), player.getXRot(), true);
		player.setDeltaMovement(Vec3.ZERO);
		player.resetFallDistance();
	}
}
