package com.centeredplants.test;

import com.centeredplants.CenteredPlants;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public class CenteredPlantsTests {
	/** Right-clicks the top of the block below {@code pos} with {@code item}, like a real player. */
	private static BlockState place(GameTestHelper helper, BlockPos pos, Item item, boolean sneaking) {
		helper.setBlock(pos.below(), Blocks.GRASS_BLOCK);
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setShiftKeyDown(sneaking);
		ItemStack stack = new ItemStack(item);
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		BlockPos abs = helper.absolutePos(pos);
		BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(abs.below()).add(0, 0.5, 0), Direction.UP, abs.below(), false);
		player.gameMode.useItemOn(player, helper.getLevel(), stack, InteractionHand.MAIN_HAND, hit);
		BlockState state = helper.getBlockState(pos);
		helper.assertTrue(state.is(((net.minecraft.world.item.BlockItem) item).getBlock()), item + " was not placed, got " + state);
		return state;
	}

	private static Vec3 vanillaOffset(Block block, BlockPos absPos) {
		return block.defaultBlockState().getOffset(absPos);
	}

	@GameTest
	public void offsetPropertyIsAddedOnlyToOffsetBlocks(GameTestHelper helper) {
		helper.assertTrue(Blocks.POPPY.defaultBlockState().hasProperty(CenteredPlants.OFFSET), "poppy missing offset property");
		helper.assertTrue(Blocks.SHORT_GRASS.defaultBlockState().hasProperty(CenteredPlants.OFFSET), "short grass missing offset property");
		helper.assertTrue(Blocks.BAMBOO.defaultBlockState().hasProperty(CenteredPlants.OFFSET), "bamboo missing offset property");
		helper.assertTrue(Blocks.POPPY.defaultBlockState().getValue(CenteredPlants.OFFSET), "default must keep vanilla offset");
		helper.assertFalse(Blocks.STONE.defaultBlockState().hasProperty(CenteredPlants.OFFSET), "stone should be untouched");
		helper.assertFalse(Blocks.WHEAT.defaultBlockState().hasProperty(CenteredPlants.OFFSET), "wheat is never offset");
		helper.succeed();
	}

	@GameTest
	public void sneakPlacedFlowerIsCentered(GameTestHelper helper) {
		BlockPos pos = new BlockPos(1, 1, 1);
		Vec3 vanilla = vanillaOffset(Blocks.POPPY, helper.absolutePos(pos));
		BlockState state = place(helper, pos, Items.POPPY, true);
		helper.assertFalse(state.getValue(CenteredPlants.OFFSET), "sneak-placed poppy not marked centered");
		helper.assertValueEqual(Vec3.ZERO, state.getOffset(helper.absolutePos(pos)), "poppy offset");
		// The outline is what the player sees highlighted: it must be centered too.
		Vec3 center = state.getShape(helper.getLevel(), helper.absolutePos(pos)).bounds().getCenter();
		helper.assertTrue(Math.abs(center.x - 0.5) < 1e-6 && Math.abs(center.z - 0.5) < 1e-6, "outline not centered: " + center);
		helper.assertTrue(vanilla.lengthSqr() > 0, "test position has no vanilla offset, pick another");
		helper.succeed();
	}

	@GameTest
	public void normalPlacementKeepsVanillaOffset(GameTestHelper helper) {
		BlockPos pos = new BlockPos(1, 1, 1);
		BlockState state = place(helper, pos, Items.POPPY, false);
		Vec3 vanilla = vanillaOffset(Blocks.POPPY, helper.absolutePos(pos));
		helper.assertTrue(state.getValue(CenteredPlants.OFFSET), "normal placement should keep the offset");
		helper.assertValueEqual(vanilla, state.getOffset(helper.absolutePos(pos)), "poppy offset");
		helper.assertTrue(vanilla.lengthSqr() > 0, "test position has no vanilla offset, pick another");
		helper.succeed();
	}

	@GameTest
	public void sneakPlacedTallFlowerIsCenteredTopAndBottom(GameTestHelper helper) {
		BlockPos pos = new BlockPos(1, 1, 1);
		place(helper, pos, Items.LILAC, true);
		for (BlockPos p : new BlockPos[] {pos, pos.above()}) {
			BlockState state = helper.getBlockState(p);
			helper.assertTrue(state.is(Blocks.LILAC), "lilac half missing at " + p);
			helper.assertValueEqual(Vec3.ZERO, state.getOffset(helper.absolutePos(p)), "lilac offset at " + p);
		}
		helper.succeed();
	}

	@GameTest
	public void centeringSurvivesStateChangesAndSaving(GameTestHelper helper) {
		BlockPos pos = new BlockPos(1, 1, 1);
		BlockState state = place(helper, pos, Items.SHORT_GRASS, true);
		// Round trip through the save format.
		var tag = net.minecraft.nbt.NbtUtils.writeBlockState(state);
		BlockState loaded = net.minecraft.nbt.NbtUtils.readBlockState(helper.getLevel().holderLookup(net.minecraft.core.registries.Registries.BLOCK), tag);
		helper.assertValueEqual(state, loaded, "state after save/load");
		helper.assertValueEqual(Vec3.ZERO, loaded.getOffset(helper.absolutePos(pos)), "grass offset after save/load");
		helper.succeed();
	}
}
