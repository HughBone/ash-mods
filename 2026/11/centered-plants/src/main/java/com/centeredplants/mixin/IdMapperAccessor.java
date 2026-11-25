package com.centeredplants.mixin;

import it.unimi.dsi.fastutil.objects.Reference2IntMap;
import java.util.List;
import net.minecraft.core.IdMapper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(IdMapper.class)
public interface IdMapperAccessor<T> {
	@Accessor("tToId")
	Reference2IntMap<T> centeredplants$tToId();

	@Accessor("idToT")
	List<T> centeredplants$idToT();

	@Accessor("nextId")
	void centeredplants$setNextId(int nextId);
}
