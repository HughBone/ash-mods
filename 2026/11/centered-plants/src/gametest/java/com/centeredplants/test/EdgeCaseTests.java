package com.centeredplants.test;

import com.centeredplants.CenteredPlants;
import io.netty.buffer.Unpooled;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.PointedDripstoneBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.PalettedContainer;
import net.minecraft.world.level.chunk.PalettedContainerFactory;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Saving, networking, growth and placement corner cases. */
public class EdgeCaseTests {
	private static final BlockPos POS = new BlockPos(1, 1, 1);

	private static BlockState centered(Block block) {
		return block.defaultBlockState().setValue(CenteredPlants.OFFSET, false);
	}

	private static void assertCentered(GameTestHelper helper, BlockPos pos, boolean expected) {
		BlockState state = helper.getBlockState(pos);
		helper.assertTrue(state.hasProperty(CenteredPlants.OFFSET), pos + " is not an offset plant: " + state);
		helper.assertTrue(state.getValue(CenteredPlants.OFFSET) != expected, pos + " centered should be " + expected + ": " + state);
	}

	/** Clicks {@code side} of the block at {@code clicked}. */
	private static void click(GameTestHelper helper, ServerPlayer player, BlockPos clicked, Direction side, Item item, boolean sneaking) {
		player.setGameMode(GameType.CREATIVE);
		player.setShiftKeyDown(sneaking);
		ItemStack stack = new ItemStack(item);
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		BlockPos abs = helper.absolutePos(clicked);
		BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(abs).relative(side, 0.5), side, abs, false);
		player.gameMode.useItemOn(player, helper.getLevel(), stack, InteractionHand.MAIN_HAND, hit);
	}

	private static void click(GameTestHelper helper, BlockPos clicked, Direction side, Item item, boolean sneaking) {
		click(helper, helper.makeMockServerPlayerInLevel(), clicked, side, item, sneaking);
	}

	private static void bonemeal(GameTestHelper helper, BlockPos pos) {
		BlockPos abs = helper.absolutePos(pos);
		BlockState state = helper.getBlockState(pos);
		((net.minecraft.world.level.block.BonemealableBlock) state.getBlock()).performBonemeal(helper.getLevel(), helper.getLevel().getRandom(), abs, state, null);
	}

	private static List<Block> offsetBlocks() {
		return BuiltInRegistries.BLOCK.stream().filter(b -> CenteredPlants.isSupported(b.defaultBlockState())).toList();
	}

	// ---- network ids

	/** Joining a server without the mod only works if every vanilla state keeps its vanilla id. */
	@GameTest
	public void vanillaBlockStateIdsAreUnchanged(GameTestHelper helper) {
		int expected = 0;
		for (Block block : BuiltInRegistries.BLOCK) {
			for (BlockState state : block.getStateDefinition().getPossibleStates()) {
				if (CenteredPlants.isCentered(state)) {
					continue;
				}
				helper.assertValueEqual(expected++, Block.getId(state), "id of " + state);
			}
		}
		helper.succeed();
	}

	/** Writes our ids of all vanilla states for scripts/world_test.py to compare with the real vanilla server. */
	@GameTest
	public void dumpIds(GameTestHelper helper) throws java.io.IOException {
		StringBuilder out = new StringBuilder();
		for (Block block : BuiltInRegistries.BLOCK) {
			for (BlockState state : block.getStateDefinition().getPossibleStates()) {
				if (!CenteredPlants.isCentered(state)) {
					String props = state.getProperties().stream().filter(p -> p != CenteredPlants.OFFSET)
						.sorted(java.util.Comparator.comparing(p -> p.getName())).map(p -> value(state, p)).collect(java.util.stream.Collectors.joining(","));
					out.append(Block.getId(state)).append(' ').append(BuiltInRegistries.BLOCK.getKey(block)).append('[').append(props).append("]\n");
				}
			}
		}
		java.nio.file.Files.writeString(java.nio.file.Path.of(System.getProperty("centeredplants.idsFile", "centeredplants-ids.txt")), out);
		helper.succeed();
	}

	private static <T extends Comparable<T>> String value(BlockState state, net.minecraft.world.level.block.state.properties.Property<T> property) {
		return property.getName() + "=" + property.getName(state.getValue(property));
	}

	@GameTest
	public void everyStateHasAUniqueId(GameTestHelper helper) {
		int count = 0;
		for (Block block : BuiltInRegistries.BLOCK) {
			for (BlockState state : block.getStateDefinition().getPossibleStates()) {
				count++;
				helper.assertTrue(Block.stateById(Block.getId(state)) == state, "id does not round trip for " + state);
			}
		}
		helper.assertValueEqual(count, Block.BLOCK_STATE_REGISTRY.size(), "registry size");
		helper.succeed();
	}

	@GameTest
	public void chunkSectionSurvivesNetworkAndDisk(GameTestHelper helper) {
		PalettedContainerFactory factory = PalettedContainerFactory.create(helper.getLevel().registryAccess());
		PalettedContainer<BlockState> section = factory.createForBlockStates();
		// All offset states plus 2000 others: forces the palette through to global ids.
		List<BlockState> states = new java.util.ArrayList<>();
		offsetBlocks().forEach(b -> states.addAll(b.getStateDefinition().getPossibleStates()));
		for (int i = 0; i < 2000; i++) {
			states.add(Block.stateById(i * 7));
		}
		for (int i = 0; i < 4096; i++) {
			section.set(i & 15, i >> 8, i >> 4 & 15, states.get(i % states.size()));
		}
		FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
		section.write(buf);
		PalettedContainer<BlockState> received = factory.createForBlockStates();
		received.read(buf);
		var saved = factory.blockStatesContainerCodec().encodeStart(NbtOps.INSTANCE, section).getOrThrow();
		PalettedContainer<BlockState> loaded = factory.blockStatesContainerCodec().parse(NbtOps.INSTANCE, saved).getOrThrow();
		for (int i = 0; i < 4096; i++) {
			BlockState want = states.get(i % states.size());
			helper.assertTrue(received.get(i & 15, i >> 8, i >> 4 & 15) == want, "network changed " + want);
			helper.assertTrue(loaded.get(i & 15, i >> 8, i >> 4 & 15) == want, "disk changed " + want);
		}
		helper.succeed();
	}

	/** Joining a server with other block mods makes Fabric rebuild all ids in its own order. */
	@GameTest
	public void idsSurviveFabricRemapping(GameTestHelper helper) {
		int before = com.centeredplants.StateIds.fingerprint();
		net.fabricmc.fabric.api.event.registry.RegistryIdRemapCallback.event(BuiltInRegistries.BLOCK).invoker().onRemap(null);
		helper.assertValueEqual(before, com.centeredplants.StateIds.fingerprint(), "fingerprint");
		vanillaBlockStateIdsAreUnchanged(helper);
	}

	/** Another mod's plant with its own "offset" property used to crash the game at startup. */
	@GameTest
	public void otherModsOffsetPropertyIsLeftAlone(GameTestHelper helper) {
		BlockState state = TestBlocks.CLASHING.defaultBlockState();
		helper.assertFalse(CenteredPlants.isSupported(state), "clashing block must not be touched");
		Vec3 vanilla = state.getOffset(new BlockPos(3, 0, 5));
		helper.assertTrue(vanilla.lengthSqr() > 0, "bad test position");
		helper.assertValueEqual(vanilla, state.setValue(TestBlocks.OWN_OFFSET, false).getOffset(new BlockPos(3, 0, 5)), "offset");
		helper.assertTrue(CenteredPlants.isSupported(TestBlocks.MODDED_FLOWER.defaultBlockState()), "modded flowers are supported");
		helper.succeed();
	}

	// ---- save data

	/** Chunks written before the mod was installed, or by a game without it. */
	@GameTest
	public void statesSavedWithoutTheModLoadWithVanillaOffset(GameTestHelper helper) {
		for (Block block : offsetBlocks()) {
			for (BlockState state : block.getStateDefinition().getPossibleStates()) {
				if (!(BlockState.CODEC.encodeStart(NbtOps.INSTANCE, state).getOrThrow() instanceof CompoundTag tag)) {
					continue; // default states are saved as just the block name
				}
				for (String key : List.of("properties", "Properties")) {
					tag.getCompound(key).ifPresent(p -> p.remove("offset"));
				}
				BlockState loaded = BlockState.CODEC.parse(NbtOps.INSTANCE, tag).getOrThrow();
				helper.assertValueEqual(state.setValue(CenteredPlants.OFFSET, true), loaded, "loaded state");
			}
		}
		helper.succeed();
	}

	@GameTest
	public void corruptOffsetValueDoesNotLoseTheBlock(GameTestHelper helper) {
		CompoundTag tag = (CompoundTag) BlockState.CODEC.encodeStart(NbtOps.INSTANCE, centered(Blocks.LILAC)).getOrThrow();
		for (String key : List.of("properties", "Properties")) {
			tag.getCompound(key).ifPresent(p -> p.putString("offset", "banana"));
		}
		BlockState loaded = BlockState.CODEC.parse(NbtOps.INSTANCE, tag).resultOrPartial().orElseThrow();
		helper.assertValueEqual(Blocks.LILAC.defaultBlockState(), loaded, "loaded state");
		helper.succeed();
	}

	@GameTest
	public void everyCenteredStateHasNoOffsetAndKeepsItWhenRotated(GameTestHelper helper) {
		helper.assertTrue(offsetBlocks().size() > 30, "expected every vanilla plant, got " + offsetBlocks());
		for (Block block : offsetBlocks()) {
			helper.assertTrue(block.defaultBlockState().getValue(CenteredPlants.OFFSET), block + " default must be vanilla");
			for (BlockState state : block.getStateDefinition().getPossibleStates()) {
				if (state.getValue(CenteredPlants.OFFSET)) {
					continue;
				}
				helper.assertValueEqual(Vec3.ZERO, state.getOffset(new BlockPos(123, 4, -77)), "offset of " + state);
				for (Rotation r : Rotation.values()) {
					helper.assertFalse(state.rotate(r).getValue(CenteredPlants.OFFSET), "rotation lost centering: " + state);
				}
				for (Mirror m : Mirror.values()) {
					helper.assertFalse(state.mirror(m).getValue(CenteredPlants.OFFSET), "mirror lost centering: " + state);
				}
			}
		}
		helper.succeed();
	}

	@GameTest
	public void centeredPlantDropsAnOrdinaryItem(GameTestHelper helper) {
		List<ItemStack> drops = Block.getDrops(centered(Blocks.POPPY), helper.getLevel(), helper.absolutePos(POS), null);
		helper.assertTrue(drops.size() == 1 && ItemStack.isSameItemSameComponents(drops.getFirst(), new ItemStack(Items.POPPY)), "drops: " + drops);
		helper.succeed();
	}

	// ---- double plants

	@GameTest
	public void breakingOneHalfRemovesBoth(GameTestHelper helper) {
		for (boolean top : new boolean[] {true, false}) {
			helper.setBlock(POS.below(), Blocks.GRASS_BLOCK);
			click(helper, POS.below(), Direction.UP, Items.PEONY, true);
			assertCentered(helper, POS, true);
			assertCentered(helper, POS.above(), true);
			helper.getLevel().destroyBlock(helper.absolutePos(top ? POS.above() : POS), false);
			helper.assertBlockPresent(Blocks.AIR, POS);
			helper.assertBlockPresent(Blocks.AIR, POS.above());
		}
		helper.succeed();
	}

	@GameTest
	public void smallDripleafBothHalvesCentered(GameTestHelper helper) {
		helper.setBlock(POS.below(), Blocks.CLAY);
		click(helper, POS.below(), Direction.UP, Items.SMALL_DRIPLEAF, true);
		assertCentered(helper, POS, true);
		assertCentered(helper, POS.above(), true);
		helper.assertValueEqual(helper.getBlockState(POS).getValue(BlockStateProperties.HORIZONTAL_FACING),
			helper.getBlockState(POS.above()).getValue(BlockStateProperties.HORIZONTAL_FACING), "facing");
		helper.succeed();
	}

	// ---- growth

	@GameTest
	public void centeredBambooGrowsStraight(GameTestHelper helper) {
		helper.setBlock(POS.below(), Blocks.GRASS_BLOCK);
		click(helper, POS.below(), Direction.UP, Items.BAMBOO, true);
		helper.assertBlockPresent(Blocks.BAMBOO_SAPLING, POS);
		assertCentered(helper, POS, true);
		bonemeal(helper, POS);
		for (int i = 0; i < 3; i++) {
			bonemeal(helper, POS);
		}
		int height = 0;
		while (helper.getBlockState(POS.above(height)).is(Blocks.BAMBOO)) {
			assertCentered(helper, POS.above(height++), true);
		}
		helper.assertTrue(height >= 4, "bamboo only grew to " + height);
		clear(helper);
		helper.succeed();
	}

	@GameTest
	public void normalBambooGrowsWithVanillaOffset(GameTestHelper helper) {
		helper.setBlock(POS.below(), Blocks.GRASS_BLOCK);
		click(helper, POS.below(), Direction.UP, Items.BAMBOO, false);
		bonemeal(helper, POS);
		bonemeal(helper, POS);
		for (int i = 0; helper.getBlockState(POS.above(i)).is(Blocks.BAMBOO); i++) {
			assertCentered(helper, POS.above(i), false);
		}
		clear(helper);
		helper.succeed();
	}

	private static void clear(GameTestHelper helper) {
		for (int i = 16; i >= 0; i--) {
			helper.getLevel().setBlock(helper.absolutePos(POS.above(i)), Blocks.AIR.defaultBlockState(), 2);
		}
	}

	@GameTest
	public void bonemealedGrassStaysCentered(GameTestHelper helper) {
		Block[][] cases = {{Blocks.SHORT_GRASS, Blocks.TALL_GRASS}, {Blocks.FERN, Blocks.LARGE_FERN}, {Blocks.SHORT_DRY_GRASS, Blocks.TALL_DRY_GRASS}};
		for (Block[] c : cases) {
			for (boolean center : new boolean[] {true, false}) {
				helper.setBlock(POS.below(), Blocks.GRASS_BLOCK);
				helper.setBlock(POS, center ? centered(c[0]) : c[0].defaultBlockState());
				bonemeal(helper, POS);
				helper.assertBlockPresent(c[1], POS);
				assertCentered(helper, POS, center);
				if (c[1].defaultBlockState().hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)) {
					assertCentered(helper, POS.above(), center);
				}
				helper.setBlock(POS, Blocks.AIR);
			}
		}
		helper.succeed();
	}

	@GameTest
	public void eyeblossomStaysCenteredWhenOpeningAndClosing(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos side = POS.east();
		for (boolean center : new boolean[] {true, false}) {
			boolean flipped = false;
			for (Block block : new Block[] {Blocks.OPEN_EYEBLOSSOM, Blocks.CLOSED_EYEBLOSSOM}) {
				for (BlockPos p : new BlockPos[] {POS, side}) {
					helper.setBlock(p.below(), Blocks.GRASS_BLOCK);
				}
				helper.setBlock(POS, center ? centered(block) : block.defaultBlockState());
				// The neighbour is the other kind: the wave must still reach it.
				helper.setBlock(side, center ? block.defaultBlockState() : centered(block));
				helper.getBlockState(POS).randomTick(level, helper.absolutePos(POS), level.getRandom());
				if (!helper.getBlockState(POS).is(block)) {
					flipped = true;
					assertCentered(helper, POS, center);
					helper.assertTrue(level.getBlockTicks().hasScheduledTick(helper.absolutePos(side), block), "neighbour eyeblossom was not woken up");
				}
				helper.setBlock(POS, Blocks.AIR);
				helper.setBlock(side, Blocks.AIR);
			}
			helper.assertTrue(flipped, "neither eyeblossom changed state");
		}
		helper.succeed();
	}

	@GameTest
	public void centeredDripstoneGrowsStraight(GameTestHelper helper) {
		BlockPos top = new BlockPos(1, 5, 1);
		helper.setBlock(top.above(), Blocks.DRIPSTONE_BLOCK);
		helper.setBlock(top.above(2), Blocks.WATER);
		BlockState tip = centered(Blocks.POINTED_DRIPSTONE).setValue(BlockStateProperties.VERTICAL_DIRECTION, Direction.DOWN);
		helper.setBlock(top, tip);
		for (int i = 0; i < 200 && !helper.getBlockState(top.below()).is(Blocks.POINTED_DRIPSTONE); i++) {
			// Vanilla randomly grows a separate stalagmite on the floor instead: keep it out of the way.
			for (int y = 1; y < top.getY(); y++) {
				helper.setBlock(new BlockPos(1, y, 1), Blocks.AIR);
			}
			((PointedDripstoneBlock) Blocks.POINTED_DRIPSTONE).growStalactiteOrStalagmiteIfPossible(
				helper.getBlockState(top), helper.getLevel(), helper.absolutePos(top), helper.getLevel().getRandom());
		}
		assertCentered(helper, top, true);
		assertCentered(helper, top.below(), true);
		helper.setBlock(top.above(2), Blocks.AIR);
		helper.succeed();
	}

	/** Dripstone that grows until the tips meet: each half keeps what it was. */
	@GameTest
	public void mergingDripstoneKeepsEachHalf(GameTestHelper helper) {
		BlockPos top = new BlockPos(1, 2, 1);
		helper.setBlock(top.above(), Blocks.DRIPSTONE_BLOCK);
		helper.setBlock(top.above(2), Blocks.WATER);
		helper.setBlock(POS.below(), Blocks.STONE);
		helper.setBlock(POS, Blocks.POINTED_DRIPSTONE.defaultBlockState());
		helper.setBlock(top, Blocks.AIR);
		BlockState down = centered(Blocks.POINTED_DRIPSTONE).setValue(BlockStateProperties.VERTICAL_DIRECTION, Direction.DOWN);
		helper.getLevel().setBlock(helper.absolutePos(top), down, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
		for (int i = 0; i < 40; i++) {
			((PointedDripstoneBlock) Blocks.POINTED_DRIPSTONE).growStalactiteOrStalagmiteIfPossible(
				helper.getBlockState(top), helper.getLevel(), helper.absolutePos(top), helper.getLevel().getRandom());
		}
		assertCentered(helper, top, true);
		assertCentered(helper, POS, false);
		helper.setBlock(top.above(2), Blocks.AIR);
		helper.succeed();
	}

	// ---- placement

	@GameTest
	public void addingToACenteredStalkStaysStraight(GameTestHelper helper) {
		helper.setBlock(POS.below(), Blocks.GRASS_BLOCK);
		helper.setBlock(POS, centered(Blocks.BAMBOO));
		click(helper, POS, Direction.UP, Items.BAMBOO, false);
		assertCentered(helper, POS.above(), true);
		clear(helper);
		helper.succeed();
	}

	@GameTest
	public void sneakPlacingNeverMovesExistingBlocks(GameTestHelper helper) {
		helper.setBlock(POS.below(), Blocks.GRASS_BLOCK);
		helper.setBlock(POS, Blocks.BAMBOO.defaultBlockState());
		click(helper, POS, Direction.UP, Items.BAMBOO, true);
		assertCentered(helper, POS, false);
		assertCentered(helper, POS.above(), false);
		clear(helper);

		helper.setBlock(POS.below(), Blocks.STONE);
		helper.setBlock(POS, Blocks.POINTED_DRIPSTONE.defaultBlockState());
		click(helper, POS, Direction.UP, Items.POINTED_DRIPSTONE, true);
		assertCentered(helper, POS, false);
		assertCentered(helper, POS.above(), false);
		clear(helper);
		helper.succeed();
	}

	/** Bamboo has collision: the "is something in the way" check must use the centered spot. */
	@GameTest
	public void centeredBambooIsCheckedAgainstItsRealPosition(GameTestHelper helper) {
		// The test area is somewhere else every run: find a column whose vanilla bamboo misses the centre.
		BlockPos base = java.util.stream.IntStream.range(0, 25).mapToObj(i -> new BlockPos(i % 5, 1, i / 5))
			.filter(p -> Blocks.BAMBOO.defaultBlockState().getOffset(helper.absolutePos(p)).horizontalDistance() > 0.2)
			.findFirst().orElseThrow();
		helper.setBlock(base.below(), Blocks.GRASS_BLOCK);
		helper.setBlock(base.below(2), Blocks.STONE);
		helper.setBlock(base, centered(Blocks.BAMBOO));
		BlockPos target = helper.absolutePos(base.above());
		BlockState uncentered = Blocks.BAMBOO.defaultBlockState();
		var normal = uncentered.getCollisionShape(helper.getLevel(), target).bounds();
		// A tiny marker-like mob standing in the exact centre only blocks the centered spot.
		var silverfish = helper.spawnWithNoFreeWill(net.minecraft.world.entity.EntityTypes.SILVERFISH, base.above());
		silverfish.setNoGravity(true);
		silverfish.setPos(target.getX() + 0.5, target.getY(), target.getZ() + 0.5);
		silverfish.setBoundingBox(new net.minecraft.world.phys.AABB(target.getX() + 0.49, target.getY(), target.getZ() + 0.49, target.getX() + 0.51, target.getY() + 0.5, target.getZ() + 0.51));
		helper.assertFalse(normal.contains(0.5, 0.2, 0.5), "bad test position, vanilla bamboo covers the centre");
		click(helper, base, Direction.UP, Items.BAMBOO, true);
		helper.assertBlockPresent(Blocks.AIR, base.above());
		helper.setBlock(base, Blocks.AIR);
		silverfish.discard();
		helper.succeed();
	}

	/** Dispensers, mods and fake players can place blocks with no player at all. */
	@GameTest
	public void placingWithoutAPlayerKeepsVanillaOffset(GameTestHelper helper) {
		helper.setBlock(POS.below(), Blocks.GRASS_BLOCK);
		BlockPos abs = helper.absolutePos(POS);
		var context = new net.minecraft.world.item.context.DirectionalPlaceContext(helper.getLevel(), abs, Direction.DOWN, new ItemStack(Items.POPPY), Direction.UP);
		((BlockItem) Items.POPPY).place(context);
		assertCentered(helper, POS, false);
		helper.succeed();
	}

	/** Water, neighbour changes and piston-like updates must not reset the property. */
	@GameTest
	public void neighbourUpdatesDoNotUncenter(GameTestHelper helper) {
		helper.setBlock(POS.below(), Blocks.GRASS_BLOCK);
		for (Block block : new Block[] {Blocks.POPPY, Blocks.SHORT_GRASS, Blocks.BAMBOO, Blocks.BAMBOO_SAPLING, Blocks.MANGROVE_PROPAGULE}) {
			helper.setBlock(POS, centered(block));
			for (Direction d : Direction.Plane.HORIZONTAL) {
				helper.setBlock(POS.relative(d), Blocks.STONE);
				helper.setBlock(POS.relative(d), Blocks.AIR);
			}
			helper.setBlock(POS.below(), Blocks.DIRT);
			helper.setBlock(POS.below(), Blocks.GRASS_BLOCK);
			assertCentered(helper, POS, true);
			helper.setBlock(POS, Blocks.AIR);
		}
		helper.succeed();
	}
}
