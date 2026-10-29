package com.advancementabilities.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.advancementabilities.Ability;
import com.advancementabilities.Unlocks;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.VehicleEntity;
import net.minecraft.world.phys.Vec3;

@Mixin(Player.class)
public abstract class PlayerMixin {
	private Player self() {
		return (Player) (Object) this;
	}

	@Inject(method = "interactOn", at = @At("HEAD"), cancellable = true)
	private void advancementabilities$interact(Entity entity, InteractionHand hand, Vec3 location, CallbackInfoReturnable<InteractionResult> cir) {
		Ability needed = entity instanceof VehicleEntity ? Ability.RIDE
			: entity instanceof AbstractVillager ? Ability.TRADE
			: Ability.INTERACT_MOBS;
		if (!Unlocks.has(self(), needed)) {
			Unlocks.deny(self(), needed);
			cir.setReturnValue(InteractionResult.PASS);
		}
	}

	@ModifyVariable(method = "causeFoodExhaustion", at = @At("HEAD"), argsOnly = true)
	private float advancementabilities$ironStomach(float amount) {
		return Unlocks.has(self(), Ability.IRON_STOMACH) ? amount * 0.5F : amount;
	}
}
