package com.centeredplants;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.registry.RegistryIdRemapCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.BambooSaplingBlock;
import net.minecraft.world.level.block.BambooStalkBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SpeleothemBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import org.jspecify.annotations.Nullable;

public final class CenteredPlants implements ModInitializer {
	public static final String MOD_ID = "centeredplants";

	/**
	 * Added to every block that vanilla randomly offsets (flowers, grass, bamboo, ...).
	 * {@code true} (the default) keeps the vanilla random offset; {@code false} means the
	 * block was placed while sneaking and sits exactly in the middle of its block space.
	 * Stored in the block state, so it saves with the world and syncs to clients for free.
	 */
	public static final BooleanProperty OFFSET = BooleanProperty.create("offset");

	/** Whether the server this client is connected to has the mod. Only meaningful on the client. */
	public static volatile boolean serverHasMod;

	@Override
	public void onInitialize() {
		Handshake.register();
		// Fabric rebuilds all block state ids when it syncs modded registries; run after it has.
		Identifier phase = Identifier.fromNamespaceAndPath(MOD_ID, "after_fabric");
		var event = RegistryIdRemapCallback.event(BuiltInRegistries.BLOCK);
		event.addPhaseOrdering(net.fabricmc.fabric.api.event.Event.DEFAULT_PHASE, phase);
		event.register(phase, state -> StateIds.moveCenteredStatesToEnd());
	}

	/** Whether this mod added {@link #OFFSET} to the block (another mod may have its own "offset"). */
	public static boolean isSupported(BlockState state) {
		// Identity on purpose: equal-looking properties of other mods are not ours.
		return state.getBlock().getStateDefinition().getProperty(OFFSET.getName()) == OFFSET;
	}

	public static boolean isCentered(BlockState state) {
		return isSupported(state) && !state.getValue(OFFSET);
	}

	public static BlockState withCentered(BlockState state, boolean centered) {
		return isSupported(state) ? state.setValue(OFFSET, !centered) : state;
	}

	/** Makes {@code to} centered or not like {@code from}, for plants that turn or grow into others. */
	public static BlockState copy(BlockState from, BlockState to) {
		return isSupported(from) ? withCentered(to, isCentered(from)) : to;
	}

	/** Applies the sneak rule to a block about to be placed. */
	public static BlockState forPlacement(BlockState state, BlockPlaceContext context) {
		if (!isSupported(state)) {
			return state;
		}
		BlockState column = columnNeighbour(state, context.getLevel(), context.getClickedPos());
		if (column != null) {
			return copy(column, state);
		}
		Player player = context.getPlayer();
		// Don't predict a centered block that a server without the mod will never place.
		boolean possible = !context.getLevel().isClientSide() || serverHasMod;
		return withCentered(state, possible && player != null && player.isShiftKeyDown());
	}

	/** The existing block of the same stalk or dripstone that this one extends: they must line up. */
	private static @Nullable BlockState columnNeighbour(BlockState state, BlockGetter level, BlockPos pos) {
		Block block = state.getBlock();
		if (block instanceof BambooStalkBlock || block instanceof BambooSaplingBlock) {
			BlockState below = level.getBlockState(pos.below());
			if (isBamboo(below)) {
				return below;
			}
			BlockState above = level.getBlockState(pos.above());
			return isBamboo(above) ? above : null;
		}
		if (block instanceof SpeleothemBlock) {
			Direction tip = state.getValue(BlockStateProperties.VERTICAL_DIRECTION);
			BlockState base = level.getBlockState(pos.relative(tip.getOpposite()));
			if (base.is(block) && base.getValue(BlockStateProperties.VERTICAL_DIRECTION) == tip) {
				return base;
			}
			BlockState front = level.getBlockState(pos.relative(tip));
			return front.is(block) && front.getValue(BlockStateProperties.VERTICAL_DIRECTION) == tip ? front : null;
		}
		return null;
	}

	private static boolean isBamboo(BlockState state) {
		return state.getBlock() instanceof BambooStalkBlock || state.getBlock() instanceof BambooSaplingBlock;
	}
}
