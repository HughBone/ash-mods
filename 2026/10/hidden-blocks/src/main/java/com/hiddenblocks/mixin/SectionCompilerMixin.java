package com.hiddenblocks.mixin;

import com.hiddenblocks.HiddenBlocks;
import net.minecraft.client.renderer.chunk.RenderSectionRegion;
import net.minecraft.client.renderer.chunk.SectionCompiler;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(SectionCompiler.class)
public class SectionCompilerMixin {
	// The mesher skips air, so treating unrevealed blocks as air leaves them out of the mesh.
	// Neighbour lookups for face culling still see the real blocks.
	@Redirect(
		method = "compile",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/chunk/RenderSectionRegion;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;")
	)
	private BlockState hiddenblocks$hideUnrevealed(RenderSectionRegion region, BlockPos pos) {
		return HiddenBlocks.isRevealed(pos) ? region.getBlockState(pos) : Blocks.AIR.defaultBlockState();
	}
}
