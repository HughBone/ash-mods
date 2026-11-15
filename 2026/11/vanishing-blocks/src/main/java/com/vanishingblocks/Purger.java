package com.vanishingblocks;

import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongLinkedOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Removes deleted blocks from the world without freezing the server.
 *
 * <ul>
 *   <li>New chunks: stripped during worldgen, so they never contain deleted blocks.</li>
 *   <li>Loaded chunks and chunks loaded from disk: queued, then cleaned a section at a time,
 *       nearest-to-a-player first, within a small time budget each tick.</li>
 * </ul>
 * Sections are skipped by checking only their palette, so chunks without the block cost almost nothing.
 */
public final class Purger {
	/** Immutable snapshot; read from worldgen threads. */
	private static volatile Set<Block> deleted = Set.of();
	private static final Predicate<BlockState> IS_DELETED = s -> deleted.contains(s.getBlock());
	private static final BlockState AIR = Blocks.AIR.defaultBlockState();
	/** No neighbour updates, no drops, no container spills: the block just stops existing. */
	private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS
		| Block.UPDATE_SKIP_BLOCK_ENTITY_SIDEEFFECTS | Block.UPDATE_SKIP_ON_PLACE;
	private static final long BUDGET_NANOS = 4_000_000L; // 4 ms per tick

	private static final Map<ServerLevel, LevelQueue> QUEUES = new IdentityHashMap<>();

	private static final class LevelQueue {
		final LongOpenHashSet loaded = new LongOpenHashSet();
		final LongLinkedOpenHashSet pending = new LongLinkedOpenHashSet();
		long current = Long.MAX_VALUE; // chunk being worked on
		int section;                    // next section index in that chunk
	}

	private Purger() {}

	public static boolean isDeleted(Block block) {
		return deleted.contains(block);
	}

	static void setDeleted(List<Block> blocks) {
		Set<Block> set = Collections.newSetFromMap(new IdentityHashMap<>());
		set.addAll(blocks);
		deleted = Collections.unmodifiableSet(set);
	}

	static void clear() {
		QUEUES.clear();
		deleted = Set.of();
	}

	private static LevelQueue queue(ServerLevel level) {
		return QUEUES.computeIfAbsent(level, l -> new LevelQueue());
	}

	static void onChunkLoad(ServerLevel level, LevelChunk chunk) {
		LevelQueue q = queue(level);
		long pos = chunk.getPos().pack();
		q.loaded.add(pos);
		if (!deleted.isEmpty() && hasDeleted(chunk)) q.pending.add(pos);
	}

	static void onChunkUnload(ServerLevel level, LevelChunk chunk) {
		LevelQueue q = queue(level);
		long pos = chunk.getPos().pack();
		q.loaded.remove(pos);
		q.pending.remove(pos); // rechecked when it loads again
		if (q.current == pos) q.current = Long.MAX_VALUE;
	}

	/** A new block was deleted: every loaded chunk needs another look. */
	static void requeueAll() {
		for (LevelQueue q : QUEUES.values()) {
			q.pending.addAll(q.loaded);
			q.section = 0; // restart the chunk in progress too
		}
	}

	private static boolean hasDeleted(ChunkAccess chunk) {
		for (LevelChunkSection s : chunk.getSections()) {
			if (!s.hasOnlyAir() && s.maybeHas(IS_DELETED)) return true;
		}
		return false;
	}

	/** Worldgen thread: write straight into the proto chunk's sections. */
	public static void stripGenerating(ChunkAccess chunk) {
		if (deleted.isEmpty()) return;
		LevelChunkSection[] sections = chunk.getSections();
		boolean changed = false;
		int baseX = chunk.getPos().getMinBlockX(), baseZ = chunk.getPos().getMinBlockZ();
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int i = 0; i < sections.length; i++) {
			LevelChunkSection s = sections[i];
			if (s.hasOnlyAir() || !s.maybeHas(IS_DELETED)) continue;
			int baseY = chunk.getSectionYFromSectionIndex(i) << 4;
			for (int y = 0; y < 16; y++) for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) {
				if (IS_DELETED.test(s.getBlockState(x, y, z))) {
					s.setBlockState(x, y, z, AIR, false);
					chunk.removeBlockEntity(pos.set(baseX + x, baseY + y, baseZ + z));
					changed = true;
				}
			}
		}
		if (changed) {
			Heightmap.primeHeightmaps(chunk, java.util.EnumSet.allOf(Heightmap.Types.class));
		}
	}

	/** Main thread, once per tick. */
	static void tick(Iterable<ServerLevel> levels) {
		if (deleted.isEmpty()) return;
		long deadline = System.nanoTime() + BUDGET_NANOS;
		for (ServerLevel level : levels) {
			LevelQueue q = QUEUES.get(level);
			if (q == null || (q.pending.isEmpty() && q.current == Long.MAX_VALUE)) continue;
			while (System.nanoTime() < deadline) {
				if (q.current == Long.MAX_VALUE) {
					if (q.pending.isEmpty()) break;
					q.current = nearest(level, q.pending);
					q.pending.remove(q.current);
					q.section = 0;
				}
				LevelChunk chunk = level.getChunkSource().getChunkNow(ChunkPos.getX(q.current), ChunkPos.getZ(q.current));
				if (chunk == null) { q.current = Long.MAX_VALUE; continue; }
				LevelChunkSection[] sections = chunk.getSections();
				if (q.section >= sections.length) { q.current = Long.MAX_VALUE; continue; }
				purgeSection(level, chunk, q.section++);
			}
		}
	}

	private static void purgeSection(ServerLevel level, LevelChunk chunk, int index) {
		LevelChunkSection s = chunk.getSections()[index];
		if (s.hasOnlyAir() || !s.maybeHas(IS_DELETED)) return;
		int baseX = chunk.getPos().getMinBlockX(), baseZ = chunk.getPos().getMinBlockZ();
		int baseY = chunk.getSectionYFromSectionIndex(index) << 4;
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int y = 0; y < 16; y++) for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) {
			if (IS_DELETED.test(s.getBlockState(x, y, z))) {
				level.setBlock(pos.set(baseX + x, baseY + y, baseZ + z), AIR, FLAGS);
			}
		}
	}

	private static long nearest(ServerLevel level, LongLinkedOpenHashSet pending) {
		List<ServerPlayer> players = level.players();
		if (players.isEmpty()) return pending.firstLong();
		long best = pending.firstLong();
		double bestDist = Double.MAX_VALUE;
		for (LongIterator it = pending.iterator(); it.hasNext(); ) {
			long p = it.nextLong();
			int cx = ChunkPos.getX(p), cz = ChunkPos.getZ(p);
			for (ServerPlayer player : players) {
				double dx = cx - (player.getBlockX() >> 4), dz = cz - (player.getBlockZ() >> 4);
				double d = dx * dx + dz * dz;
				if (d < bestDist) { bestDist = d; best = p; }
			}
		}
		return best;
	}
}
