package com.brewanything;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class BrewAnything implements ModInitializer {
	public static final String MOD_ID = "brewanything";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		Brews.bootstrap();

		ServerTickEvents.END_SERVER_TICK.register(server -> {
			Effects.tick();
			TempBlocks.tick();
		});
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
			Effects.endEverything();
			TempBlocks.restoreAll();
		});
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> Effects.endAll(handler.player));

		ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
			for (Active a : Effects.on(entity)) {
				if (!a.brew.allowDamage(a, source, amount)) {
					return false;
				}
			}
			return true;
		});
		ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, amount) -> {
			for (Active a : Effects.on(entity)) {
				if (!a.brew.allowDeath(a, source)) {
					return false;
				}
			}
			return true;
		});
		AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			if (!level.isClientSide()) {
				for (Active a : Effects.on(player)) {
					a.brew.attack(a, entity);
				}
			}
			return InteractionResult.PASS;
		});
		UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			if (!level.isClientSide()) {
				for (Active a : Effects.on(player)) {
					if (a.brew.useEntity(a, entity)) {
						return InteractionResult.SUCCESS;
					}
				}
			}
			return InteractionResult.PASS;
		});
		PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, blockEntity) -> {
			if (!level.isClientSide()) {
				for (Active a : Effects.on(player)) {
					a.brew.blockBroken(a, pos, state);
				}
			}
		});
	}
}
