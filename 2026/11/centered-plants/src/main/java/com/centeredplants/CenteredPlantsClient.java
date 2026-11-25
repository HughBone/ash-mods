package com.centeredplants;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientConfigurationConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientConfigurationNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;

public final class CenteredPlantsClient implements ClientModInitializer {
	private static volatile int serverFingerprint;

	@Override
	public void onInitializeClient() {
		ClientConfigurationConnectionEvents.INIT.register((handler, client) -> CenteredPlants.serverHasMod = false);
		ClientConfigurationNetworking.registerGlobalReceiver(Handshake.Hello.TYPE, (hello, context) -> {
			serverFingerprint = hello.fingerprint();
			CenteredPlants.serverHasMod = true;
		});
		// Compare only now: Fabric may still renumber modded blocks during configuration.
		ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
			if (CenteredPlants.serverHasMod && serverFingerprint != StateIds.fingerprint()) {
				handler.getConnection().disconnect(Handshake.MISMATCH);
			}
		});
	}
}
