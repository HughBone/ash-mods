package com.advancementabilities.client;

import com.advancementabilities.Unlocks;
import com.advancementabilities.net.OpenedInventoryPayload;
import com.advancementabilities.net.SyncUnlocksPayload;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;

public class AdvancementAbilitiesClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		Unlocks.isLocalPlayer = p -> p == Minecraft.getInstance().player;
		Unlocks.clientCount = () -> ClientUnlocks.count;
		Unlocks.clientDeny = ClientUnlocks::deny;

		ClientPlayNetworking.registerGlobalReceiver(SyncUnlocksPayload.ID, (payload, context) -> ClientUnlocks.count = payload.count());
		ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
			if (screen instanceof InventoryScreen && ClientPlayNetworking.canSend(OpenedInventoryPayload.ID)) {
				ClientPlayNetworking.send(OpenedInventoryPayload.INSTANCE);
			}
		});
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ClientUnlocks.reset());
	}
}
