package com.centeredplants.mixin;

import com.centeredplants.CenteredPlants;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Centered plants have no offset: affects rendering, outline and collision alike. */
@Mixin(BlockBehaviour.BlockStateBase.class)
public abstract class BlockStateBaseMixin {
	@Shadow
	protected abstract BlockState asState();

	@Inject(method = "getOffset", at = @At("HEAD"), cancellable = true)
	private void centeredplants$center(BlockPos pos, CallbackInfoReturnable<Vec3> cir) {
		BlockState state = this.asState();
		if (state.hasProperty(CenteredPlants.OFFSET) && !state.getValue(CenteredPlants.OFFSET)) {
			cir.setReturnValue(Vec3.ZERO);
		}
	}
}
