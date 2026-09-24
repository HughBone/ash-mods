package com.sulfurcubeworld;

import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Makes the whole world look like it is built out of sulfur cubes.
 *
 * <p>There are no blocks of its own and nothing is changed about world generation.
 * Every block is simply drawn shrunk to 16/18 of its cell with a sulfur casing
 * around it, which is the shape of a real sulfur cube, and its collision box is
 * shrunk to match. Because nothing about the world's contents changes, a world can
 * be played with the mod on or off.
 */
public class SulfurCubeWorld implements ModInitializer {
	public static final String MOD_ID = "sulfurcubeworld";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
	}

	public static Identifier id(final String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
