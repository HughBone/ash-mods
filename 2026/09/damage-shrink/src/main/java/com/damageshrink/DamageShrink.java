package com.damageshrink;

import com.mojang.brigadier.CommandDispatcher;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.resources.Identifier;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class DamageShrink implements ModInitializer {
	public static final String MOD_ID = "damageshrink";

	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	/** Fraction of the current size kept after each hit. */
	private static final double SHRINK_FACTOR = 0.9;

	/** Whether hits currently shrink players. Toggled by /damageshrink on|off. */
	private static boolean enabled = true;

	@Override
	public void onInitialize() {
		ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, dealt, taken, blocked) -> {
			if (!enabled || !(entity instanceof Player player) || taken <= 0.0F) {
				return;
			}

			AttributeInstance scale = player.getAttribute(Attributes.SCALE);
			if (scale == null) {
				return;
			}

			// No floor of our own: keep multiplying down for as long as the hits keep
			// coming. The attribute clamps the *effective* scale at 0.0625 on its way
			// out, so players bottom out at 1/16 size however far the base value falls.
			scale.setBaseValue(scale.getBaseValue() * SHRINK_FACTOR);
		});

		// Death is a clean slate: come back at normal size.
		ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> {
			if (alive) {
				return;
			}

			resetScale(newPlayer);
		});

		CommandRegistrationCallback.EVENT.register((dispatcher, registry, environment) -> registerCommands(dispatcher));
	}

	private static void registerCommands(CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(Commands.literal(MOD_ID)
				.requires(source -> Commands.LEVEL_GAMEMASTERS.check(source.permissions()))
				.then(Commands.literal("on").executes(context -> setEnabled(context.getSource(), true)))
				.then(Commands.literal("off").executes(context -> setEnabled(context.getSource(), false)))
				.then(Commands.literal("reset").executes(context -> reset(context.getSource()))));
	}

	private static int setEnabled(CommandSourceStack source, boolean value) {
		enabled = value;
		Component message = Component.literal("Damage Shrink is now " + (value ? "on" : "off") + ".");
		source.sendSuccess(() -> message, true);
		return 1;
	}

	/** Restores everyone to normal size, leaving the on/off state alone. */
	private static int reset(CommandSourceStack source) {
		int count = 0;

		for (ServerPlayer player : source.getServer().getPlayerList().getPlayers()) {
			if (resetScale(player)) {
				count++;
			}
		}

		int reset = count;
		source.sendSuccess(() -> Component.literal("Reset the size of " + reset + " player(s)."), true);
		return reset;
	}

	/** Puts a player back at the default scale. Returns whether the size actually changed. */
	private static boolean resetScale(Player player) {
		AttributeInstance scale = player.getAttribute(Attributes.SCALE);
		if (scale == null) {
			return false;
		}

		double defaultValue = scale.getAttribute().value().getDefaultValue();
		if (scale.getBaseValue() == defaultValue) {
			return false;
		}

		scale.setBaseValue(defaultValue);
		return true;
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
