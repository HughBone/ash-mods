package com.centeredplants.mixin;

import net.minecraft.world.level.block.state.BlockBehaviour;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(BlockBehaviour.Properties.class)
public interface PropertiesAccessor {
	@Accessor("offsetFunction")
	BlockBehaviour.OffsetFunction centeredplants$offsetFunction();
}
