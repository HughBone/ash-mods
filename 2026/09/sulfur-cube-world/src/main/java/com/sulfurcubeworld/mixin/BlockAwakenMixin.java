package com.sulfurcubeworld.mixin;

import com.sulfurcubeworld.SulfurAwakening;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Turns a punched block into the sulfur cube that was encasing it.
 *
 * <p>Every block in the world is drawn inside a sulfur casing, so a player who
 * starts breaking one is really hitting a sulfur cube. Rather than let the block
 * break, the block is removed and a live {@code SULFUR_CUBE} is spawned in its
 * cell holding that block as its absorbed contents - the casing comes alive with
 * whatever it was wrapped around still inside it.
 *
 * <p>This hooks the start of destruction rather than the completion: the cube wakes
 * on the first hit, so a block is never actually mined through. Both the survival
 * path and the creative instant-break path run through
 * {@code handleBlockBreakAction} with {@code START_DESTROY_BLOCK}, so catching it
 * here covers every game mode with one injection.
 *
 * <p>Injected after the vanilla range and height checks have run, so a punch that
 * vanilla would have rejected as out of reach does not wake anything.
 */
@Mixin(ServerPlayerGameMode.class)
public class BlockAwakenMixin {
	@Shadow
	@Final
	protected ServerPlayer player;

	@Shadow
	protected ServerLevel level;

	@Inject(
		method = "handleBlockBreakAction",
		at = @At("HEAD"),
		cancellable = true
	)
	private void sulfurcubeworld$awaken(
		final BlockPos pos,
		final ServerboundPlayerActionPacket.Action action,
		final Direction direction,
		final int maxY,
		final int sequence,
		final CallbackInfo callback
	) {
		if (action != ServerboundPlayerActionPacket.Action.START_DESTROY_BLOCK) {
			return;
		}

		// Leave the vanilla rejections alone: an out-of-reach or too-high punch
		// never reached the block, so there is nothing to wake.
		if (!this.player.isWithinBlockInteractionRange(pos, 1.0) || pos.getY() > maxY) {
			return;
		}

		if (SulfurAwakening.awaken(this.level, pos, this.player)) {
			callback.cancel();
		}
	}
}
