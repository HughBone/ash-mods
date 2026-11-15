package com.vanishingblocks.test;

import com.vanishingblocks.VanishingBlocks;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;

/** One sequential test, since the deleted-block list is global and parallel tests would trample it. */
public class VanishingBlocksTests {
	@GameTest(maxTicks = 200)
	public void vanishingBlocks(GameTestHelper helper) {
		MinecraftServer server = helper.getLevel().getServer();
		CommandSourceStack quiet = server.createCommandSourceStack().withSuppressedOutput();
		VanishingBlocks.resetForTest();

		// 1. Deleting a block removes it from already-loaded chunks (chests vanish without spilling).
		BlockPos a = new BlockPos(1, 1, 1), b = new BlockPos(2, 1, 1);
		helper.setBlock(a, Blocks.EMERALD_BLOCK);
		helper.setBlock(b, Blocks.CHEST);
		VanishingBlocks.deleteBlock(server, Blocks.EMERALD_BLOCK, null);
		VanishingBlocks.deleteBlock(server, Blocks.CHEST, null);

		helper.runAfterDelay(5, () -> {
			helper.assertBlockPresent(Blocks.AIR, a);
			helper.assertBlockPresent(Blocks.AIR, b);

			// 2. Brand-new chunks generate without deleted blocks.
			VanishingBlocks.deleteBlock(server, Blocks.STONE, null);
			VanishingBlocks.deleteBlock(server, Blocks.DIRT, null);
			LevelChunk chunk = helper.getLevel().getChunk(40000 >> 4, 40000 >> 4);
			for (LevelChunkSection s : chunk.getSections()) {
				helper.assertFalse(s.maybeHas(st -> st.is(Blocks.STONE) || st.is(Blocks.DIRT)), "new chunk still has stone or dirt");
			}

			// 3. Moving 6 blocks at 3 blocks per deletion deletes exactly 2 more.
			VanishingBlocks.resetForTest();
			VanishingBlocks.setBlocksPerDeletion(3);
			VanishingBlocks.setEnabled(quiet, true);
			ServerPlayer player = helper.makeMockServerPlayerInLevel();
			BlockPos start = helper.absolutePos(new BlockPos(1, 2, 1));
			for (int i = 0; i <= 3; i++) {
				double x = start.getX() + 0.5 + i * 2;
				helper.runAfterDelay(2 + i * 2, () -> player.teleportTo(x, start.getY(), start.getZ() + 0.5));
			}
			helper.runAfterDelay(14, () -> {
				int n = VanishingBlocks.deleted().size();
				VanishingBlocks.setEnabled(quiet, false);
				VanishingBlocks.setBlocksPerDeletion(1);
				VanishingBlocks.resetForTest();
				helper.assertTrue(n == 2, "moving 6 blocks at 3 per deletion should delete 2, got " + n);
				helper.succeed();
			});
		});
	}
}
