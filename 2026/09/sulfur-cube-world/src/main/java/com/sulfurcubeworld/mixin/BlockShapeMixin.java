package com.sulfurcubeworld.mixin;

import com.sulfurcubeworld.SulfurShell;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Shrinks collision to match the block drawn inside the casing.
 *
 * <p>{@link com.sulfurcubeworld.mixin.client.BakedQuadMixin} makes every block
 * render at 16/18 of its cell, so without this a player would stand on a surface a
 * little away from the visible block. Shrinking the collision shape by the same
 * factor lets the player settle into the casing's rim, the way a foot sinks into
 * the shell of a real sulfur cube.
 *
 * <p>Deliberately left alone: the interaction shape returned by {@code getShape},
 * and the occlusion shape. The interaction shape is what the outline is drawn from
 * and what the player's ray is clipped against, and the surface the player sees and
 * aims at is the casing, which fills the whole cell. Shrinking it put the outline
 * around the inner block and left a 1/18 rim the ray passed straight through, so a
 * block placed against an edge landed in the wrong cell. Occlusion decides face
 * culling and light; shrinking it would open a gap at every block boundary and let
 * light leak through solid ground, and it is invisible to the player anyway.
 */
@Mixin(BlockBehaviour.BlockStateBase.class)
public class BlockShapeMixin {
	@Inject(
		method = "getCollisionShape(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/phys/shapes/CollisionContext;)Lnet/minecraft/world/phys/shapes/VoxelShape;",
		at = @At("RETURN"),
		cancellable = true
	)
	private void sulfurcubeworld$shrinkCollision(
		final BlockGetter level,
		final BlockPos pos,
		final CollisionContext context,
		final CallbackInfoReturnable<VoxelShape> callback
	) {
		callback.setReturnValue(sulfurcubeworld$shrink(callback.getReturnValue()));
	}

	/** Scales every box of a shape toward the block centre. */
	private static VoxelShape sulfurcubeworld$shrink(final VoxelShape shape) {
		if (shape == null || shape.isEmpty()) {
			return shape;
		}

		VoxelShape result = Shapes.empty();
		for (AABB box : shape.toAabbs()) {
			result = Shapes.or(result, Shapes.box(
				SulfurShell.shrink(box.minX),
				SulfurShell.shrink(box.minY),
				SulfurShell.shrink(box.minZ),
				SulfurShell.shrink(box.maxX),
				SulfurShell.shrink(box.maxY),
				SulfurShell.shrink(box.maxZ)
			));
		}
		return result;
	}
}
