package com.sulfurcubeworld;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.cubemob.SulfurCube;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import org.jspecify.annotations.Nullable;

/**
 * Wakes the sulfur casing around a block into a live sulfur cube.
 *
 * <p>The block is removed and replaced, in the same cell, by a {@code SULFUR_CUBE}
 * carrying that block as its absorbed contents. A sulfur cube holds what it has
 * swallowed in its {@code BODY} equipment slot - that is what the vanilla
 * {@code sulfur_cube_content} component sets and what the renderer draws suspended
 * inside the cube - so putting the block's item there is what makes the cube appear
 * with the block visible inside it.
 */
public final class SulfurAwakening {
	/** A full-size cube, which is the one that fills a block's cell exactly. */
	private static final int FULL_SIZE = 2;

	private SulfurAwakening() {
	}

	/**
	 * Replaces the block at {@code pos} with a sulfur cube holding it.
	 *
	 * @return true if a cube was spawned and the punch should be consumed.
	 */
	public static boolean awaken(final ServerLevel level, final BlockPos pos, final ServerPlayer player) {
		return awaken(level, pos, player, player.getYRot()) != null;
	}

	/**
	 * Replaces the block at {@code pos} with a sulfur cube holding it.
	 *
	 * @param cause the entity to credit the block removal to, or null if nobody did it
	 * @param yRot  the yaw the new cube should face
	 * @return the spawned cube, or null if this block has no cube to wake.
	 */
	public static @Nullable SulfurCube awaken(
		final ServerLevel level,
		final BlockPos pos,
		final @Nullable ServerPlayer cause,
		final float yRot
	) {
		BlockState state = level.getBlockState(pos);

		// Air has no casing, and a block with no item form - fire, the two liquids,
		// portals - has nothing that could sit inside the cube. Let vanilla have
		// those so they still break normally.
		if (state.isAir()) {
			return null;
		}

		ItemStack contents = state.getCloneItemStack(level, pos, false);
		if (contents.isEmpty()) {
			return null;
		}

		// Unbreakable blocks stay unbreakable: bedrock and the portal frames should
		// not be liftable out of the world by punching them into a mob.
		if (state.getDestroySpeed(level, pos) < 0.0F) {
			return null;
		}

		SulfurCube cube = EntityTypes.SULFUR_CUBE.create(level, EntitySpawnReason.TRIGGERED);
		if (cube == null) {
			return null;
		}

		// Size 2 is the full-block cube. setSize must come before positioning, since
		// it resizes the bounding box that moveTo centres.
		cube.setSize(FULL_SIZE, true);

		// Centre the cube on the cell it is replacing, facing the player who woke it.
		cube.snapTo(
			pos.getX() + 0.5,
			pos.getY(),
			pos.getZ() + 0.5,
			yRot,
			0.0F
		);

		// The absorbed block. This is the pair that Mob's protected
		// setItemSlotAndDropWhenKilled wraps; the guaranteed drop is what makes
		// killing the cube give the block back instead of deleting it, since the
		// block has been moved into the cube rather than destroyed.
		cube.setItemSlot(EquipmentSlot.BODY, contents.copyWithCount(1));
		cube.setGuaranteedDrop(EquipmentSlot.BODY);

		// Remove the block only once the cube is ready to take its place, so a
		// failed spawn cannot leave a hole. Suppress the drop: the block is not
		// being mined, it is being carried off inside the cube.
		level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
		level.gameEvent(GameEvent.BLOCK_DESTROY, pos, GameEvent.Context.of(cause, state));

		level.addFreshEntity(cube);
		return cube;
	}
}
