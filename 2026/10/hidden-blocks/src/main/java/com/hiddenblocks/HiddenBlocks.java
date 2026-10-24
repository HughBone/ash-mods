package com.hiddenblocks;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;

public class HiddenBlocks implements ClientModInitializer {
	// Blocks you've started mining. Read from the chunk mesher threads, so it has to be concurrent.
	private static final Set<Long> REVEALED = ConcurrentHashMap.newKeySet();

	@Override
	public void onInitializeClient() {
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> REVEALED.clear());
	}

	public static boolean isRevealed(BlockPos pos) {
		return REVEALED.contains(pos.asLong());
	}

	public static void reveal(BlockPos pos) {
		if (REVEALED.add(pos.asLong())) {
			var level = Minecraft.getInstance().level;
			if (level != null) {
				level.setSectionDirtyWithNeighbors(
					SectionPos.blockToSectionCoord(pos.getX()),
					SectionPos.blockToSectionCoord(pos.getY()),
					SectionPos.blockToSectionCoord(pos.getZ())
				);
			}
		}
	}
}
