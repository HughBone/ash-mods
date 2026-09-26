package com.pickupmobspawn.client;

import com.pickupmobspawn.trivia.net.TriviaQuestionPayload;
import com.pickupmobspawn.trivia.net.TriviaResultPayload;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;

/**
 * Opens the trivia menu when the server asks a question, and keeps it open until the
 * question is answered.
 */
public class PickupTriviaClient implements ClientModInitializer {
	/** The menu for the question currently owed, or null when the player is free. */
	private static TriviaScreen current = null;

	@Override
	public void onInitializeClient() {
		ClientPlayNetworking.registerGlobalReceiver(TriviaQuestionPayload.ID, (payload, context) -> {
			current = new TriviaScreen(payload.question(), payload.choices());
			context.client().gui.setScreen(current);
			context.client().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_PLING, 1.0F));
		});

		ClientPlayNetworking.registerGlobalReceiver(TriviaResultPayload.ID, (payload, context) -> {
			TriviaScreen screen = current;
			if (screen == null) {
				return;
			}

			switch (payload.result()) {
				case WRONG -> screen.onWrong();
				case CORRECT -> {
					// The screen shows "Correct!" briefly and then closes itself.
					screen.onCorrect();
					current = null;
				}
				case CANCELLED -> {
					screen.close();
					current = null;
				}
			}
		});

		// Something else can still take over the screen - dying, most obviously. Once it
		// is gone, put the question straight back up.
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			TriviaScreen screen = current;
			if (screen != null && !screen.isSolved() && client.player != null && client.gui.screen() == null) {
				client.gui.setScreen(screen);
			}
		});

		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> current = null);
	}
}
