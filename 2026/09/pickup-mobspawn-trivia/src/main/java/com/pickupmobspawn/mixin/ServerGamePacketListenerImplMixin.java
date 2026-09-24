package com.pickupmobspawn.mixin;

import com.pickupmobspawn.trivia.PickupTrivia;

import net.minecraft.network.DisconnectionDetails;
import net.minecraft.network.protocol.game.ServerboundChatPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerGamePacketListenerImplMixin {
	@Shadow
	public ServerPlayer player;

	/**
	 * Drops movement packets from a player who owes a trivia answer and snaps them back
	 * to where they were, which stops walking, sprinting and jumping while still letting
	 * them turn to look around.
	 */
	@Inject(method = "handleMovePlayer", at = @At("HEAD"), cancellable = true)
	private void pickupmobspawn$freezeWhileAnswering(ServerboundMovePlayerPacket packet, CallbackInfo ci) {
		if (!PickupTrivia.isFrozen(this.player)) {
			return;
		}

		// A look-only packet carries no position, so letting it through costs nothing
		// and keeps the camera from feeling broken.
		if (!packet.hasPosition()) {
			return;
		}

		PickupTrivia.holdInPlace(this.player);
		ci.cancel();
	}

	/**
	 * Intercepts a frozen player's answer before vanilla broadcasts it, so "A" is graded
	 * rather than sent to everyone on the server.
	 *
	 * <p>This runs on the network thread, so the grading itself is handed to the server
	 * thread; the check for a pending question is a concurrent map read and is safe here.
	 */
	@Inject(method = "handleChat", at = @At("HEAD"), cancellable = true)
	private void pickupmobspawn$gradeAnswer(ServerboundChatPacket packet, CallbackInfo ci) {
		ServerPlayer serverPlayer = this.player;

		if (!PickupTrivia.isAnswerAttempt(serverPlayer, packet.message())) {
			return;
		}

		ci.cancel();
		serverPlayer.level().getServer().execute(() -> PickupTrivia.handleChat(serverPlayer, packet.message()));
	}

	/**
	 * Clears a pending question on disconnect. The question itself is not persisted, so
	 * keeping the freeze across a relog would leave the player stuck with nothing to
	 * answer; they simply get a fresh question on their next pickup.
	 */
	@Inject(method = "onDisconnect", at = @At("HEAD"))
	private void pickupmobspawn$clearOnDisconnect(DisconnectionDetails details, CallbackInfo ci) {
		PickupTrivia.forget(this.player);
	}
}
