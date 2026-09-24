package com.sulfurcubeworld.mixin.client;

import com.sulfurcubeworld.SulfurShell;
import com.sulfurcubeworld.client.ShellBuild;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Shrinks every block in the world to 16/18 of its cell, about its own centre.
 *
 * <p>This is what makes room for the casing: the block itself becomes the sulfur
 * cube's inner box, and the free 1/18 on each side is where the shell is drawn by
 * {@link SulfurShellRenderMixin}. Because the shell is exactly one block wide, the
 * shells of two neighbouring blocks meet flush instead of intersecting, which is
 * the problem a shell larger than its cell can never avoid.
 *
 * <p>A BakedQuad is a record built once per quad at model load, so scaling its
 * vertices here costs nothing per frame and automatically covers every block in
 * the game with no per-block models.
 */
@Mixin(BakedQuad.class)
public class BakedQuadMixin {
	@ModifyVariable(method = "<init>", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private static Vector3fc sulfurcubeworld$shrink0(final Vector3fc position) {
		return sulfurcubeworld$scale(position);
	}

	@ModifyVariable(method = "<init>", at = @At("HEAD"), argsOnly = true, ordinal = 1)
	private static Vector3fc sulfurcubeworld$shrink1(final Vector3fc position) {
		return sulfurcubeworld$scale(position);
	}

	@ModifyVariable(method = "<init>", at = @At("HEAD"), argsOnly = true, ordinal = 2)
	private static Vector3fc sulfurcubeworld$shrink2(final Vector3fc position) {
		return sulfurcubeworld$scale(position);
	}

	@ModifyVariable(method = "<init>", at = @At("HEAD"), argsOnly = true, ordinal = 3)
	private static Vector3fc sulfurcubeworld$shrink3(final Vector3fc position) {
		return sulfurcubeworld$scale(position);
	}

	private static Vector3fc sulfurcubeworld$scale(final Vector3fc position) {
		// The casing is itself a BakedQuad, and it must stay a full block.
		if (ShellBuild.active()) {
			return position;
		}

		return new Vector3f(
			SulfurShell.shrink(position.x()),
			SulfurShell.shrink(position.y()),
			SulfurShell.shrink(position.z())
		);
	}
}
