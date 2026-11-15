package com.vanishingblocks;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/** World-wide settings and the ordered list of deleted blocks, saved with the world. */
public final class VanishData extends SavedData {
	public static final Codec<VanishData> CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.BOOL.optionalFieldOf("enabled", false).forGetter(d -> d.enabled),
			Codec.INT.optionalFieldOf("blocks_per_deletion", 1).forGetter(d -> d.blocksPerDeletion),
			BuiltInRegistries.BLOCK.byNameCodec().listOf().optionalFieldOf("deleted", List.of()).forGetter(d -> d.deleted))
		.apply(i, VanishData::new));
	public static final SavedDataType<VanishData> TYPE = new SavedDataType<>(
		Identifier.fromNamespaceAndPath(VanishingBlocks.MOD_ID, "state"), VanishData::new, CODEC, null);

	boolean enabled;
	int blocksPerDeletion = 1;
	final List<Block> deleted = new ArrayList<>();

	public VanishData() {}

	private VanishData(boolean enabled, int blocksPerDeletion, List<Block> deleted) {
		this.enabled = enabled;
		this.blocksPerDeletion = Math.max(1, blocksPerDeletion);
		this.deleted.addAll(deleted);
	}
}
