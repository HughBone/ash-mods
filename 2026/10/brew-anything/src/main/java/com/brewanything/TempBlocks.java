package com.brewanything;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Blocks that put themselves back the way they were after a while. */
public final class TempBlocks {
	private record Key(ResourceKey<Level> dimension, BlockPos pos) {
	}

	private static final class Entry {
		final BlockState original;
		final BlockState placed;
		int ticksLeft;

		Entry(BlockState original, BlockState placed, int ticksLeft) {
			this.original = original;
			this.placed = placed;
			this.ticksLeft = ticksLeft;
		}
	}

	private static final Map<Key, Entry> BLOCKS = new LinkedHashMap<>();
	private static MinecraftServer server;

	private TempBlocks() {
	}

	/** Places {@code state} for {@code ticks}, then restores the old block if nobody changed it meanwhile. */
	public static boolean place(ServerLevel level, BlockPos pos, BlockState state, int ticks) {
		return place(level, pos, state, ticks, Block.UPDATE_ALL);
	}

	public static boolean place(ServerLevel level, BlockPos pos, BlockState state, int ticks, int flags) {
		if (!level.isInWorldBounds(pos) || level.getBlockEntity(pos) != null) {
			return false;
		}
		server = level.getServer();
		Key key = new Key(level.dimension(), pos.immutable());
		Entry existing = BLOCKS.get(key);
		if (existing != null) {
			// Already ours: just keep it around longer.
			if (existing.placed == state) {
				existing.ticksLeft = Math.max(existing.ticksLeft, ticks);
				return true;
			}
			BlockState original = existing.original;
			BLOCKS.remove(key);
			if (!level.setBlock(pos, state, flags)) {
				return false;
			}
			BLOCKS.put(key, new Entry(original, state, ticks));
			return true;
		}
		BlockState original = level.getBlockState(pos);
		if (original == state || !level.setBlock(pos, state, flags)) {
			return false;
		}
		BLOCKS.put(key, new Entry(original, state, ticks));
		return true;
	}

	public static boolean isTemp(ServerLevel level, BlockPos pos) {
		return BLOCKS.containsKey(new Key(level.dimension(), pos));
	}

	/** Restores now. */
	public static void restore(ServerLevel level, BlockPos pos) {
		Key key = new Key(level.dimension(), pos.immutable());
		Entry e = BLOCKS.remove(key);
		if (e != null) {
			put(level, pos, e);
		}
	}

	static void tick() {
		if (server == null || BLOCKS.isEmpty()) {
			return;
		}
		for (Iterator<Map.Entry<Key, Entry>> it = BLOCKS.entrySet().iterator(); it.hasNext(); ) {
			Map.Entry<Key, Entry> e = it.next();
			if (--e.getValue().ticksLeft <= 0) {
				it.remove();
				ServerLevel level = server.getLevel(e.getKey().dimension());
				if (level != null) {
					put(level, e.getKey().pos(), e.getValue());
				}
			}
		}
	}

	private static void put(ServerLevel level, BlockPos pos, Entry e) {
		if (level.getBlockState(pos) == e.placed) {
			level.setBlock(pos, e.original, Block.UPDATE_ALL);
		}
	}

	static void restoreAll() {
		if (server != null) {
			for (Map.Entry<Key, Entry> e : BLOCKS.entrySet()) {
				ServerLevel level = server.getLevel(e.getKey().dimension());
				if (level != null) {
					put(level, e.getKey().pos(), e.getValue());
				}
			}
		}
		BLOCKS.clear();
		server = null;
	}
}
