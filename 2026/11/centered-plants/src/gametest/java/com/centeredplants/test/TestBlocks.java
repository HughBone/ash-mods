package com.centeredplants.test;

import net.fabricmc.api.ModInitializer;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/** Stand-ins for blocks of other mods. */
public class TestBlocks implements ModInitializer {
	public static final BooleanProperty OWN_OFFSET = BooleanProperty.create("offset");
	public static Block MODDED_FLOWER;
	public static Block CLASHING;

	private static class ClashingBlock extends Block {
		ClashingBlock(Properties properties) {
			super(properties);
		}

		@Override
		protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
			builder.add(OWN_OFFSET);
		}
	}

	private static BlockBehaviour.Properties properties() {
		return BlockBehaviour.Properties.of().noCollision().offsetType(BlockBehaviour.OffsetType.XZ);
	}

	private static ResourceKey<Block> key(String name) {
		return ResourceKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("centeredplants-test", name));
	}

	@Override
	public void onInitialize() {
		MODDED_FLOWER = Blocks.register(key("modded_flower"), Block::new, properties());
		CLASHING = Blocks.register(key("clashing"), ClashingBlock::new, properties());
	}
}
