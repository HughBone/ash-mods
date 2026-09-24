package com.effectroulette;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class EffectRoulette implements ModInitializer {
	public static final String MOD_ID = "effectroulette";

	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		CommandRegistrationCallback.EVENT.register(
				(dispatcher, registryAccess, environment) -> RouletteCommand.register(dispatcher));

		ServerTickEvents.END_SERVER_TICK.register(RouletteManager::tick);

		ServerPlayConnectionEvents.DISCONNECT.register(
				(handler, server) -> RouletteManager.onDisconnect(handler.getPlayer()));

		LOGGER.info("Effect Roulette ready -- /roulette start");
	}
}
