package com.pickupmobspawn.mixin;

import com.pickupmobspawn.PickupMobSpawn;

import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.LocalCapture;

@Mixin(ItemEntity.class)
public abstract class ItemEntityMixin {
	/**
	 * Injected at the point vanilla awards the "items picked up" stat, which is only
	 * reached once the items are actually in the player's inventory.
	 *
	 * <p>{@code stack} is the item entity's stack and {@code originalCount} is how many
	 * items it held before the inventory took from it. A partial pickup leaves the
	 * remainder in the stack, so the number that genuinely moved is the difference.
	 */
	@Inject(
		method = "playerTouch",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/world/entity/player/Player;awardStat(Lnet/minecraft/stats/Stat;I)V"
		),
		locals = LocalCapture.CAPTURE_FAILHARD
	)
	private void pickupmobspawn$onPickup(Player player, CallbackInfo ci, ItemStack stack, net.minecraft.world.item.Item item, int originalCount) {
		int pickedUp = originalCount - stack.getCount();

		// The stack is emptied and refilled to its original count when the whole entity
		// is consumed, so a zero difference there still means everything was taken.
		if (pickedUp <= 0) {
			pickedUp = originalCount;
		}

		PickupMobSpawn.onItemsPickedUp(player, (ItemEntity) (Object) this, pickedUp);
	}
}
