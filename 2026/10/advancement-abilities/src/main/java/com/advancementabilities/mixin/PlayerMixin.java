package com.advancementabilities.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.advancementabilities.Ability;
import com.advancementabilities.Unlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.VehicleEntity;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

@Mixin(Player.class)
public abstract class PlayerMixin extends LivingEntity {
	protected PlayerMixin(EntityType<? extends LivingEntity> type, Level level) {
		super(type, level);
	}

	private Player self() {
		return (Player) (Object) this;
	}

	@Inject(method = "updatePlayerPose", at = @At("HEAD"), cancellable = true)
	private void advancementabilities$lieDown(CallbackInfo ci) {
		if (!Unlocks.has(self(), Ability.STAND) && !this.isSpectator() && !this.isPassenger() && !this.isSleeping()) {
			this.setPose(Pose.SWIMMING);
			ci.cancel();
		}
	}

	@Inject(method = "blockActionRestricted", at = @At("HEAD"), cancellable = true)
	private void advancementabilities$breakBlocks(Level level, BlockPos pos, GameType gameType, CallbackInfoReturnable<Boolean> cir) {
		if (!Unlocks.has(self(), Ability.BREAK_BLOCKS)) {
			Unlocks.deny(self(), Ability.BREAK_BLOCKS);
			cir.setReturnValue(true);
		}
	}

	@Inject(method = "attack", at = @At("HEAD"), cancellable = true)
	private void advancementabilities$attack(Entity entity, CallbackInfo ci) {
		if (!Unlocks.has(self(), Ability.ATTACK)) {
			Unlocks.deny(self(), Ability.ATTACK);
			ci.cancel();
		}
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
}
