package com.letterlock.client;

import com.letterlock.LockedLetters;
import com.letterlock.net.LockedLettersPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.CreativeModeTabs;

public class LetterlockClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ClientPlayNetworking.registerGlobalReceiver(LockedLettersPayload.ID, (payload, context) -> {
			LockedLetters.replaceAll(payload.letters());
			// Rebuilding the tabs re-runs buildContents, which drops the newly
			// locked blocks out of the creative menu.
			context.client().execute(LetterlockClient::rebuildCreativeTabs);
		});
	}

	private static void rebuildCreativeTabs() {
		Minecraft client = Minecraft.getInstance();
		if (client.level == null || client.player == null) {
			return;
		}
		CreativeModeTabs.tryRebuildTabContents(
			client.player.connection.enabledFeatures(),
			client.player.canUseGameMasterBlocks(),
			client.level.registryAccess()
		);
	}
}
