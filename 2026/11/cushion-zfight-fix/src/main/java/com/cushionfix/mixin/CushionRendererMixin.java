package com.cushionfix.mixin;

import com.cushionfix.CushionFix;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.CushionRenderer;
import net.minecraft.client.renderer.entity.state.CushionRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CushionRenderer.class)
public class CushionRendererMixin {
	/** Vanilla half-width of the cushion model in blocks: (8 - 0.005) / 16. */
	private static final float VANILLA_HALF_WIDTH = 7.995F / 16.0F;

	/**
	 * Shrinks the cushion sideways around its center, right after vanilla pushes
	 * its pose. Height is untouched, so it still sits on the floor.
	 */
	@Inject(method = "submit", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;pushPose()V", shift = At.Shift.AFTER))
	private void cushionfix$shrinkSides(CushionRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera, CallbackInfo ci) {
		if (CushionFix.enabled) {
			float scale = (0.5F - CushionFix.inset) / VANILLA_HALF_WIDTH;
			poseStack.scale(scale, 1.0F, scale);
		}
	}
}
