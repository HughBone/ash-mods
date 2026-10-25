package com.advancementabilities.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.advancementabilities.Ability;
import com.advancementabilities.Overrides;
import com.advancementabilities.Unlocks;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

@Mixin(ItemStack.class)
public abstract class ItemStackMixin {
	@Shadow
	public abstract Item getItem();

	private ItemStack self() {
		return (ItemStack) (Object) this;
	}

	@Inject(method = "useOn", at = @At("HEAD"), cancellable = true)
	private void advancementabilities$useOn(UseOnContext context, CallbackInfoReturnable<InteractionResult> cir) {
		Player player = context.getPlayer();
		Item item = this.getItem();
		if (player == null || item instanceof BlockItem || Unlocks.has(player, Ability.USE_TOOLS)) {
			return;
		}
		if (Overrides.overrides(item.getClass(), Item.class, "useOn")) {
			Unlocks.deny(player, Ability.USE_TOOLS);
		}
		cir.setReturnValue(InteractionResult.PASS);
	}

	@Inject(method = "use", at = @At("HEAD"), cancellable = true)
	private void advancementabilities$use(Level level, Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
		ItemStack stack = self();
		Item item = this.getItem();
		Ability needed;
		boolean doesSomething;
		if (stack.has(DataComponents.CONSUMABLE)) {
			needed = Ability.EAT;
			doesSomething = true;
		} else if (item instanceof BlockItem && !stack.has(DataComponents.EQUIPPABLE)) {
			return;
		} else {
			needed = Ability.USE_ITEMS;
			// mirrors the components Item.use acts on
			doesSomething = Overrides.overrides(item.getClass(), Item.class, "use")
				|| stack.has(DataComponents.EQUIPPABLE)
				|| stack.has(DataComponents.BLOCKS_ATTACKS)
				|| stack.has(DataComponents.KINETIC_WEAPON);
		}
		// items that do nothing on use keep vanilla's PASS, so the offhand still gets a turn
		if (doesSomething && !Unlocks.has(player, needed)) {
			Unlocks.deny(player, needed);
			cir.setReturnValue(InteractionResult.FAIL);
		}
	}
}
