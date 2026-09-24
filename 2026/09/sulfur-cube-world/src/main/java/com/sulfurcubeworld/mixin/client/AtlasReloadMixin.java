package com.sulfurcubeworld.mixin.client;

import com.sulfurcubeworld.client.SulfurShellQuads;
import net.minecraft.client.renderer.texture.SpriteLoader;
import net.minecraft.client.renderer.texture.TextureAtlas;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Rebuilds the casing's quads whenever an atlas is re-stitched.
 *
 * <p>{@link SulfurShellQuads} holds its six faces forever once built, and each one
 * points at a {@code TextureAtlasSprite} belonging to the atlas that was loaded at
 * the time. A resource reload throws those sprites away, so without this the casing
 * would keep drawing from a closed atlas after the first F3+T.
 */
@Mixin(TextureAtlas.class)
public class AtlasReloadMixin {
	@Inject(method = "upload", at = @At("RETURN"))
	private void sulfurcubeworld$invalidate(
		final SpriteLoader.Preparations preparations,
		final CallbackInfo callback
	) {
		SulfurShellQuads.invalidate();
	}
}
