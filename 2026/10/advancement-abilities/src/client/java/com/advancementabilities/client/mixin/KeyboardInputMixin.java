package com.advancementabilities.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.advancementabilities.Ability;
import com.advancementabilities.Unlocks;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec2;

@Mixin(KeyboardInput.class)
public abstract class KeyboardInputMixin extends ClientInput {
	@Inject(method = "tick", at = @At("TAIL"))
	private void advancementabilities$restrict(CallbackInfo ci) {
		LocalPlayer player = Minecraft.getInstance().player;
		if (player == null) {
			return;
		}
		Input in = this.keyPresses;
		boolean forward = in.forward(), backward = in.backward(), left = in.left(), right = in.right();
		boolean jump = in.jump(), shift = in.shift(), sprint = in.sprint();
		boolean clearMove = false;

		if (!Unlocks.has(player, Ability.MOVE)) {
			if (forward || backward || left || right) {
				Unlocks.deny(player, Ability.MOVE);
			}
			clearMove = true;
		}
		if (jump && !Unlocks.has(player, Ability.JUMP)) {
			Unlocks.deny(player, Ability.JUMP);
			jump = false;
		}
		if (shift && !Unlocks.has(player, Ability.CROUCH)) {
			Unlocks.deny(player, Ability.CROUCH);
			shift = false;
		}
		if (sprint && !Unlocks.has(player, Ability.SPRINT)) {
			Unlocks.deny(player, Ability.SPRINT);
			sprint = false;
		}
		if (player.isInLiquid() && !Unlocks.has(player, Ability.SWIM)) {
			if (jump) {
				Unlocks.deny(player, Ability.SWIM);
				jump = false;
			}
			if (!player.onGround() && !clearMove) {
				if (forward || backward || left || right) {
					Unlocks.deny(player, Ability.SWIM);
				}
				clearMove = true;
			}
		}

		if (clearMove) {
			forward = backward = left = right = false;
			this.moveVector = Vec2.ZERO;
		}
		this.keyPresses = new Input(forward, backward, left, right, jump, shift, sprint);
	}
}
