package com.centeredplants;

import net.minecraft.world.level.block.state.properties.BooleanProperty;

public final class CenteredPlants {
	public static final String MOD_ID = "centeredplants";

	/**
	 * Added to every block that vanilla randomly offsets (flowers, grass, bamboo, ...).
	 * {@code true} (the default) keeps the vanilla random offset; {@code false} means the
	 * block was placed while sneaking and sits exactly in the middle of its block space.
	 * Stored in the block state, so it saves with the world and syncs to clients for free.
	 */
	public static final BooleanProperty OFFSET = BooleanProperty.create("offset");

	private CenteredPlants() {}
}
