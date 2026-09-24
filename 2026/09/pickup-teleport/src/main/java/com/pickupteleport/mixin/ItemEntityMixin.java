package com.pickupteleport.mixin;

import com.pickupteleport.RandomTeleporter;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Teleports a player somewhere random whenever they pick an item up off the ground.
 *
 * <p>Injecting at the {@code Player.take} call means this only fires on a pickup that actually
 * succeeded - not on one blocked by pickup delay, ownership, or a full inventory. It also keeps
 * the hook to ground items only: XP orbs and container transfers never reach this method.
 */
@Mixin(ItemEntity.class)
public class ItemEntityMixin {
	@Inject(
			method = "playerTouch",
			at = @At(
					value = "INVOKE",
					target = "Lnet/minecraft/world/entity/player/Player;take(Lnet/minecraft/world/entity/Entity;I)V",
					shift = At.Shift.AFTER
			)
	)
	private void pickupTeleport$teleportOnPickup(Player player, CallbackInfo info) {
		if (player instanceof ServerPlayer serverPlayer) {
			RandomTeleporter.teleportRandomly(serverPlayer);
		}
	}
}
