package com.centeredplants.mixin;

import com.centeredplants.CenteredPlants;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Gives every randomly offset block an extra {@code offset} state property. */
@Mixin(Block.class)
public abstract class BlockMixin {
	@WrapOperation(method = "<init>", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/Block;createBlockStateDefinition(Lnet/minecraft/world/level/block/state/StateDefinition$Builder;)V"))
	private void centeredplants$addOffsetProperty(Block self, StateDefinition.Builder<Block, BlockState> builder, Operation<Void> original, @Local(argsOnly = true) BlockBehaviour.Properties properties) {
		original.call(self, builder);
		// A block with its own "offset" property is left alone: adding a second one would crash the game.
		if (((PropertiesAccessor) properties).centeredplants$offsetFunction() != null
			&& !((StateDefinitionBuilderAccessor) builder).centeredplants$properties().containsKey(CenteredPlants.OFFSET.getName())) {
			builder.add(CenteredPlants.OFFSET);
		}
	}
}
