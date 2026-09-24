package com.sulfurcubeworld.mixin;

import com.sulfurcubeworld.SulfurBlast;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.cubemob.SulfurCube;
import net.minecraft.world.level.ExplosionDamageCalculator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Makes explosions throw sulfur cubes much further than anything else.
 *
 * <p>Sulfur cubes have no explosion knockback resistance to remove - the attribute
 * defaults to zero and is clamped there - so the way to make a blast move them
 * more is the other side of the same multiplication in {@code hurtEntities}: the
 * knockback multiplier, which vanilla leaves at 1 for every entity and which has
 * no upper bound.
 *
 * <p>This sits on the base calculator, which neither subclass overrides, so it
 * covers every explosion in the game rather than only TNT.
 */
@Mixin(ExplosionDamageCalculator.class)
public class SulfurCubeKnockbackMixin {
	@Inject(
		method = "getKnockbackMultiplier",
		at = @At("HEAD"),
		cancellable = true
	)
	private void sulfurcubeworld$throwCubesHarder(
		final Entity entity,
		final CallbackInfoReturnable<Float> callback
	) {
		if (entity instanceof SulfurCube) {
			callback.setReturnValue(SulfurBlast.KNOCKBACK_MULTIPLIER);
		}
	}
}
