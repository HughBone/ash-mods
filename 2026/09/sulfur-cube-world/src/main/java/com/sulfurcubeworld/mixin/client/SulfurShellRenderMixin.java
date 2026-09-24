package com.sulfurcubeworld.mixin.client;

import com.sulfurcubeworld.client.SulfurShellQuads;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter;
import net.fabricmc.fabric.impl.client.indigo.renderer.render.AltModelBlockRendererImpl;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Draws the sulfur casing around every block.
 *
 * <p>The block itself has already been shrunk to 16/18 of its cell by
 * {@link BakedQuadMixin}, so the casing drawn here fills the whole cell and the
 * result has exactly the proportions of a real sulfur cube. Because each casing is
 * one block wide, neighbouring casings meet flush rather than intersecting.
 *
 * <p>This targets Indigo rather than {@code ModelBlockRenderer}: Fabric API
 * redirects the terrain call in {@code SectionCompiler} to
 * {@link net.fabricmc.fabric.api.client.renderer.v1.render.AltModelBlockRenderer},
 * so vanilla's {@code tesselateBlock} never runs for chunks and injecting there
 * would silently do nothing.
 *
 * <p>The injection point matters as much as the class. Indigo wraps the model's
 * own {@code emitQuads} in {@code pushTransform}/{@code popTransform}, and that
 * transform is what lights, shades and - crucially - translates each quad from
 * block-local space to its place in the chunk. Emitting after the method returns
 * would skip all of it and pile every casing in the world unlit at the section's
 * origin, which is exactly the "gap but no casing" the shell used to render as.
 * Injecting immediately after {@code emitQuads}, while the transform is still on
 * the stack, puts the casing through the same pipeline as the block it encloses.
 */
@Mixin(AltModelBlockRendererImpl.class)
public class SulfurShellRenderMixin {
	@Inject(
		method = "tesselateBlock",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/client/renderer/block/dispatch/BlockStateModel;emitQuads(Lnet/fabricmc/fabric/api/client/renderer/v1/mesh/QuadEmitter;Lnet/minecraft/client/renderer/block/BlockAndTintGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/util/RandomSource;Ljava/util/function/Predicate;)V",
			shift = At.Shift.AFTER
		),
		remap = false
	)
	private void sulfurcubeworld$addShell(
		final QuadEmitter emitter,
		final float x,
		final float y,
		final float z,
		final BlockAndTintGetter level,
		final BlockPos pos,
		final BlockState state,
		final BlockStateModel model,
		final long seed,
		final CallbackInfo callback
	) {
		SulfurShellQuads.emit(emitter, level, pos);
	}
}
