package qc.aeonis.rsc.mixin;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.cubemob.SulfurCube;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Switches a sulfur cube's own AI off while a player rides it, so its hopping and
 * wandering on the server don't fight the rider's steering.
 */
@Mixin(Mob.class)
public abstract class MobRiddenAiMixin {
	@Inject(method = "serverAiStep", at = @At("HEAD"), cancellable = true)
	private void rsc$skipAiWhileRidden(CallbackInfo ci) {
		Mob self = (Mob)(Object)this;
		if (self instanceof SulfurCube && self.getControllingPassenger() instanceof Player) {
			self.setJumping(false);
			self.setZza(0.0F);
			self.setXxa(0.0F);
			ci.cancel();
		}
	}
}
