package com.sulfurcubeworld.mixin;

import com.sulfurcubeworld.SulfurBlast;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ServerExplosion;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.callback.LocalCapture;

/**
 * Wakes the blocks in a blast rather than letting it destroy them.
 *
 * <p>The cubes are spawned in the window between the explosion working out which
 * blocks it covers and it handing out knockback, so that by the time
 * {@code hurtEntities} sweeps the blast radius the cubes are already standing
 * there and are thrown by the explosion itself. Waking them any later - at
 * {@code interactWithBlocks}, where the blocks actually break - would leave them
 * sitting still in the crater, since the knockback has been dealt out by then.
 */
@Mixin(ServerExplosion.class)
public abstract class ExplosionAwakenMixin {
	@Shadow
	@Final
	private ServerLevel level;

	@Shadow
	protected abstract boolean interactsWithBlocks();

	@Inject(
		method = "explode",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/world/level/ServerExplosion;hurtEntities()V",
			shift = At.Shift.BEFORE
		),
		locals = LocalCapture.CAPTURE_FAILHARD
	)
	private void sulfurcubeworld$awakenBlast(
		final CallbackInfoReturnable<Integer> callback,
		final List<BlockPos> toBlow
	) {
		// A blast that leaves blocks alone - one under mobGriefing off, or in
		// water - has nothing to wake.
		if (this.interactsWithBlocks()) {
			SulfurBlast.awakenAll(this.level, toBlow);
		}
	}
}
