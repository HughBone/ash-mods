package com.letterlock;

import com.letterlock.net.LockedLettersPayload;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.BlockEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Letterlock implements ModInitializer {
	public static final String MOD_ID = "letterlock";

	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		PayloadTypeRegistry.clientboundPlay().register(LockedLettersPayload.ID, LockedLettersPayload.CODEC);

		registerCommand();
		registerEnforcement();

		ServerTickEvents.END_SERVER_TICK.register(LetterlockGame::tick);

		// A joining player needs the current lock state for their creative menu.
		ServerPlayConnectionEvents.JOIN.register(
			(handler, sender, server) -> LetterlockGame.syncTo(handler.getPlayer())
		);
	}

	private void registerCommand() {
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
			dispatcher.register(Commands.literal("letterlock").executes(ctx -> {
				var server = ctx.getSource().getServer();
				if (LetterlockGame.isRunning()) {
					LetterlockGame.stop(server);
				} else {
					LetterlockGame.start(server);
				}
				return 1;
			}))
		);
	}

	/**
	 * Server-side enforcement. Placement, use and combat all run through here,
	 * so a modified client cannot sneak a locked item back into play.
	 */
	private void registerEnforcement() {
		// Placing a block, or using any item against a block.
		BlockEvents.USE_ITEM_ON.register((stack, state, level, pos, player, hand, hit) -> {
			if (LockedLetters.isLockedStack(stack)) {
				deny(player, stack);
				return InteractionResult.FAIL;
			}
			return InteractionResult.PASS;
		});

		// Using an item in the air (eating, drawing a bow, throwing a pearl...).
		UseItemCallback.EVENT.register((player, level, hand) -> {
			ItemStack stack = player.getItemInHand(hand);
			if (LockedLetters.isLockedStack(stack)) {
				deny(player, stack);
				return InteractionResult.FAIL;
			}
			return InteractionResult.PASS;
		});

		// Using a locked item on an entity (buckets on cows, shears, name tags...).
		UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			ItemStack stack = player.getItemInHand(hand);
			if (LockedLetters.isLockedStack(stack)) {
				deny(player, stack);
				return InteractionResult.FAIL;
			}
			return InteractionResult.PASS;
		});

		// Swinging a locked weapon or tool at something.
		AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			ItemStack stack = player.getItemInHand(hand);
			if (LockedLetters.isLockedStack(stack)) {
				deny(player, stack);
				return InteractionResult.FAIL;
			}
			return InteractionResult.PASS;
		});
	}

	private static void deny(Player player, ItemStack stack) {
		if (!(player instanceof ServerPlayer serverPlayer)) {
			return;
		}
		char letter = LockedLetters.letterOf(stack);
		serverPlayer.sendOverlayMessage(
			Component.literal(stack.getItem().getName(stack).getString())
				.withStyle(ChatFormatting.RED)
				.append(Component.literal(" is locked -- the letter " + letter + " is out of play.")
					.withStyle(ChatFormatting.GRAY))
		);
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
