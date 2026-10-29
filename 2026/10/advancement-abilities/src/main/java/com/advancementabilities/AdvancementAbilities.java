package com.advancementabilities;

import com.advancementabilities.net.DoubleJumpPayload;
import com.advancementabilities.net.OpenedInventoryPayload;
import com.advancementabilities.net.SyncUnlocksPayload;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.resources.Identifier;

public class AdvancementAbilities implements ModInitializer {
	public static final String MOD_ID = "advancementabilities";

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		PayloadTypeRegistry.clientboundPlay().register(SyncUnlocksPayload.ID, SyncUnlocksPayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(OpenedInventoryPayload.ID, OpenedInventoryPayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(DoubleJumpPayload.ID, DoubleJumpPayload.CODEC);

		// Java has no "open your inventory" advancement, so the client reports it and we award our own
		ServerPlayNetworking.registerGlobalReceiver(OpenedInventoryPayload.ID, (payload, context) -> {
			AdvancementHolder holder = context.server().getAdvancements().get(id("taking_inventory"));
			if (holder != null) {
				context.player().getAdvancements().award(holder, "opened");
			}
		});

		ServerPlayNetworking.registerGlobalReceiver(DoubleJumpPayload.ID, (payload, context) -> Boons.doubleJumped(context.player()));

		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> UnlockTracker.update(handler.player, false));
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> UnlockTracker.forget(handler.player.getUUID()));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> UnlockTracker.clear());
		ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> {
			UnlockTracker.sync(newPlayer);
			if (!alive) {
				// spawned before Heart Containers were applied
				newPlayer.setHealth(newPlayer.getMaxHealth());
			}
		});
		Boons.register();

		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> AbilitiesCommand.register(dispatcher));
	}
}
