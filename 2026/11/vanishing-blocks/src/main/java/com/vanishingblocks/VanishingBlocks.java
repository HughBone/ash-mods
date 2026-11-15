package com.vanishingblocks;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.AirBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;

public final class VanishingBlocks implements ModInitializer {
	public static final String MOD_ID = "vanishingblocks";
	/** Moves bigger than this in one tick are teleports and don't count. */
	private static final double MAX_STEP = 10.0;

	private static VanishData data;
	private static final Map<UUID, Vec3> lastPos = new HashMap<>();
	private static final Map<UUID, Double> walked = new HashMap<>();
	private static final RandomSource random = RandomSource.create();

	@Override
	public void onInitialize() {
		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			data = server.getDataStorage().computeIfAbsent(VanishData.TYPE);
			Purger.setDeleted(data.deleted);
			Purger.requeueAll(); // spawn chunks loaded before we knew what was deleted
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			data = null;
			lastPos.clear();
			walked.clear();
			Purger.clear();
		});
		ServerChunkEvents.CHUNK_LOAD.register((level, chunk, generated) -> Purger.onChunkLoad(level, chunk));
		ServerChunkEvents.CHUNK_UNLOAD.register(Purger::onChunkUnload);
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (data == null) return;
			if (data.enabled) trackMovement(server);
			Purger.tick(server.getAllLevels());
		});
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> dispatcher.register(
			Commands.literal("vanishingblocks")
				.executes(ctx -> status(ctx.getSource()))
				.then(Commands.literal("on").executes(ctx -> setEnabled(ctx.getSource(), true)))
				.then(Commands.literal("off").executes(ctx -> setEnabled(ctx.getSource(), false)))
				.then(Commands.literal("blocks").then(Commands.argument("count", IntegerArgumentType.integer(1, 10000))
					.executes(ctx -> {
						data.blocksPerDeletion = IntegerArgumentType.getInteger(ctx, "count");
						data.setDirty();
						ctx.getSource().sendSuccess(() -> Component.literal("Every " + data.blocksPerDeletion
							+ " block(s) moved now deletes a random block."), true);
						return data.blocksPerDeletion;
					})))
				.then(Commands.literal("list").executes(ctx -> list(ctx.getSource())))));
	}

	public static void setBlocksPerDeletion(int n) {
		data.blocksPerDeletion = n;
		data.setDirty();
	}

	public static List<Block> deleted() {
		return List.copyOf(data.deleted);
	}

	/** Test hook: forget everything that was deleted. */
	public static void resetForTest() {
		data.deleted.clear();
		Purger.setDeleted(data.deleted);
		walked.clear();
		lastPos.clear();
	}

	public static int setEnabled(CommandSourceStack src, boolean on) {
		data.enabled = on;
		data.setDirty();
		lastPos.clear();
		walked.clear();
		src.sendSuccess(() -> Component.literal("Vanishing blocks " + (on ? "enabled" : "disabled")
			+ (on ? ": every " + data.blocksPerDeletion + " block(s) moved deletes a random block." : ".")), true);
		return 1;
	}

	private static int status(CommandSourceStack src) {
		src.sendSuccess(() -> Component.literal("Vanishing blocks is " + (data.enabled ? "ON" : "OFF")
			+ ". Blocks per deletion: " + data.blocksPerDeletion + ". Deleted: " + data.deleted.size() + ".\n"
			+ "Use /vanishingblocks on|off|blocks <n>|list"), false);
		return data.enabled ? 1 : 0;
	}

	private static int list(CommandSourceStack src) {
		if (data.deleted.isEmpty()) {
			src.sendSuccess(() -> Component.literal("Nothing has been deleted yet."), false);
		} else {
			Component msg = Component.literal("Deleted (" + data.deleted.size() + "): ");
			for (int i = 0; i < data.deleted.size(); i++) {
				if (i > 0) ((net.minecraft.network.chat.MutableComponent) msg).append(", ");
				((net.minecraft.network.chat.MutableComponent) msg).append(data.deleted.get(i).getName().withStyle(ChatFormatting.RED));
			}
			src.sendSuccess(() -> msg, false);
		}
		return data.deleted.size();
	}

	private static void trackMovement(MinecraftServer server) {
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			if (player.isSpectator()) continue;
			UUID id = player.getUUID();
			Vec3 now = player.position();
			Vec3 before = lastPos.put(id, now);
			if (before == null) continue;
			double step = now.distanceTo(before);
			if (step > MAX_STEP) continue;
			double total = walked.getOrDefault(id, 0.0) + step;
			while (total >= data.blocksPerDeletion) {
				total -= data.blocksPerDeletion;
				deleteRandomBlock(server, player);
			}
			walked.put(id, total);
		}
	}

	private static void deleteRandomBlock(MinecraftServer server, ServerPlayer player) {
		List<Block> candidates = BuiltInRegistries.BLOCK.stream()
			.filter(b -> !(b instanceof AirBlock) && !Purger.isDeleted(b))
			.toList();
		if (candidates.isEmpty()) return;
		deleteBlock(server, candidates.get(random.nextInt(candidates.size())), player);
	}

	/** Deletes {@code block} from the world: announces it, strips it from loaded chunks and future worldgen. */
	public static void deleteBlock(MinecraftServer server, Block block, ServerPlayer player) {
		if (Purger.isDeleted(block)) return;
		data.deleted.add(block);
		data.setDirty();
		Purger.setDeleted(data.deleted);
		Purger.requeueAll();
		// overlay = true: shown in the action bar, just above the hotbar
		server.getPlayerList().broadcastSystemMessage(Component.empty()
			.append(block.getName().withStyle(ChatFormatting.RED, ChatFormatting.BOLD))
			.append(Component.literal(" has been deleted!").withStyle(ChatFormatting.GRAY)), true);
	}
}
