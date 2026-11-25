package com.centeredplants;

import com.centeredplants.mixin.IdMapperAccessor;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Block states travel over the network as numbers, counted up over all blocks. The states this mod
 * adds go after everything else, so the numbers of all other states are the same with and without
 * the mod. Otherwise a client with the mod would see wrong blocks on a server without it.
 */
public final class StateIds {
	private StateIds() {}

	@SuppressWarnings("unchecked")
	public static void moveCenteredStatesToEnd() {
		List<BlockState> normal = new ArrayList<>();
		List<BlockState> centered = new ArrayList<>();
		for (BlockState state : Block.BLOCK_STATE_REGISTRY) {
			(CenteredPlants.isCentered(state) ? centered : normal).add(state);
		}
		IdMapperAccessor<BlockState> ids = (IdMapperAccessor<BlockState>) Block.BLOCK_STATE_REGISTRY;
		ids.centeredplants$tToId().clear();
		ids.centeredplants$idToT().clear();
		ids.centeredplants$setNextId(0);
		normal.forEach(Block.BLOCK_STATE_REGISTRY::add);
		centered.forEach(Block.BLOCK_STATE_REGISTRY::add);
	}

	/** Changes when the numbers of the centered states do. Equal on compatible client and server. */
	public static int fingerprint() {
		int hash = 1;
		for (BlockState state : Block.BLOCK_STATE_REGISTRY) {
			if (CenteredPlants.isCentered(state)) {
				hash = 31 * hash + Block.getId(state);
				hash = 31 * hash + state.toString().hashCode();
			}
		}
		return hash;
	}
}
