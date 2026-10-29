package com.advancementabilities.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.advancementabilities.Ability;
import com.advancementabilities.Unlocks;

import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin extends Entity {
	protected LivingEntityMixin(EntityType<?> type, Level level) {
		super(type, level);
	}

	@Shadow
	protected abstract boolean canGlide();

	@Shadow
	public abstract ItemStack getItemBySlot(EquipmentSlot slot);

	@Shadow
	public abstract void stopFallFlying();

	@Inject(method = "setSprinting", at = @At("HEAD"), cancellable = true)
	private void advancementabilities$sprint(boolean isSprinting, CallbackInfo ci) {
		if (isSprinting && (Object) this instanceof Player p && !Unlocks.has(p, Ability.SPRINT)) {
			Unlocks.deny(p, Ability.SPRINT);
			ci.cancel();
		}
	}

	@Inject(method = "onClimbable", at = @At("RETURN"), cancellable = true)
	private void advancementabilities$climb(CallbackInfoReturnable<Boolean> cir) {
		if (!((Object) this instanceof Player p)) {
			return;
		}
		if (cir.getReturnValueZ() && !Unlocks.has(p, Ability.CLIMB)) {
			Unlocks.deny(p, Ability.CLIMB);
			cir.setReturnValue(false);
		} else if (!cir.getReturnValueZ() && this.horizontalCollision && !p.isFallFlying() && !p.isSpectator() && Unlocks.has(p, Ability.SPIDER_CLIMB)) {
			cir.setReturnValue(true);
		}
	}

	@Inject(method = "canBreatheUnderwater", at = @At("RETURN"), cancellable = true)
	private void advancementabilities$gills(CallbackInfoReturnable<Boolean> cir) {
		if (!cir.getReturnValueZ() && (Object) this instanceof Player p && Unlocks.has(p, Ability.GILLS)) {
			cir.setReturnValue(true);
		}
	}

	@Inject(method = "canGlide", at = @At("RETURN"), cancellable = true)
	private void advancementabilities$wings(CallbackInfoReturnable<Boolean> cir) {
		if (!cir.getReturnValueZ() && (Object) this instanceof Player p && Unlocks.has(p, Ability.WINGS)
			&& !this.onGround() && !this.isPassenger() && !p.hasEffect(MobEffects.LEVITATION)) {
			cir.setReturnValue(true);
		}
	}

	// vanilla picks a random equipped glider to damage, which crashes when there isn't one
	@Inject(method = "updateFallFlying", at = @At("HEAD"), cancellable = true)
	private void advancementabilities$wingsWithoutElytra(CallbackInfo ci) {
		if (!((Object) this instanceof Player p) || !Unlocks.has(p, Ability.WINGS)) {
			return;
		}
		for (EquipmentSlot slot : EquipmentSlot.VALUES) {
			if (LivingEntity.canGlideUsing(this.getItemBySlot(slot), slot)) {
				return;
			}
		}
		this.checkFallDistanceAccumulation();
		if (!this.level().isClientSide() && !this.canGlide()) {
			this.stopFallFlying();
		}
		ci.cancel();
	}
}
