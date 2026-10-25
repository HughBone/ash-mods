package qc.aeonis.rsc.mixin;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PlayerRideableJumping;
import net.minecraft.world.entity.monster.cubemob.AbstractCubeMob;
import net.minecraft.world.entity.monster.cubemob.SulfurCube;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import qc.aeonis.rsc.RiderInput;
import qc.aeonis.rsc.SulfurCubeState;

/**
 * Lets the rider drive the cube the way you drive a horse. WASD moves it, and holding
 * space charges a jump that fires on release. The cube moves through the normal
 * travel code, so its bounciness still applies when it lands.
 *
 * <p>Vanilla ridden movement feels bad on a cube: gravity alone triggers a small
 * bounce every tick, which keeps the cube airborne, and in the air a mob only gets
 * a tiny push. So the rider's input is applied straight to the cube's momentum
 * instead. You keep momentum: gentle ground friction, almost no air drag, and some
 * steering in the air. Small landings are soaked up, big ones bounce and fling
 * the cube forward, and it still bounces off walls.
 *
 * <p>The rider's client simulates the cube's movement, just as it does for a horse.
 * Tamed state isn't synced to clients, so control only checks ownership. The
 * owner check passes when there's no owner, and only the owner can mount anyway.
 */
@Mixin(SulfurCube.class)
public abstract class SulfurCubeRidingMixin extends AbstractCubeMob implements PlayerRideableJumping {
	/**
	 * Push per tick on the ground. With the planks cube's ground friction (about 0.88
	 * kept per tick) this settles around 0.5 blocks/tick, or 0.7 when sprinting.
	 */
	@Unique
	private static final double GROUND_ACCEL = 0.06;
	@Unique
	private static final double SPRINT_GROUND_ACCEL = 0.085;
	/** Steering push in the air. It only helps up to cruising speed, so air control can't build infinite speed. */
	@Unique
	private static final double AIR_ACCEL = 0.03;
	@Unique
	private static final double AIR_CRUISE_SPEED = 0.55;
	@Unique
	private static final double SPRINT_AIR_CRUISE_SPEED = 0.75;
	/** Landings slower than this don't bounce while ridden, so cruising stays flat. */
	@Unique
	private static final double MIN_RIDDEN_BOUNCE_SPEED = 0.3;
	/** Share of each vertical bounce kept while ridden, so bouncing settles after a few hops. */
	@Unique
	private static final double RIDDEN_BOUNCE_KEEP = 0.75;
	/** How much of a landing's fall speed gets turned into a forward fling. */
	@Unique
	private static final double LANDING_FLING = 0.25;
	/** Flings stop adding speed past this. */
	@Unique
	private static final double MAX_FLING_SPEED = 1.0;

	@Unique
	private float rsc$jumpPendingScale;
	/** Fall speed of a big bounce that landed this tick, or 0. */
	@Unique
	private double rsc$bounceSpeed;

	protected SulfurCubeRidingMixin(EntityType<? extends AbstractCubeMob> type, Level level) {
		super(type, level);
	}

	@Override
	public LivingEntity getControllingPassenger() {
		Entity passenger = this.getFirstPassenger();
		if (passenger instanceof Player player && SulfurCubeState.isOwnedBy(this, player)) {
			return player;
		}
		return super.getControllingPassenger();
	}

	@Override
	public boolean isSuppressingBounce() {
		if (this.getControllingPassenger() instanceof Player player) {
			return player.isShiftKeyDown();
		}
		return super.isSuppressingBounce();
	}

	/**
	 * The rider counts as a player touching the cube. Without this, every server tick
	 * the push-the-ball code shoves the cube from underneath its own rider and syncs
	 * that to the client, which wipes out the rider's speed.
	 */
	@Inject(method = "playerTouch", at = @At("HEAD"), cancellable = true)
	private void rsc$ignoreOwnRider(Player player, CallbackInfo ci) {
		if (player.getVehicle() == (Object)this) {
			ci.cancel();
		}
	}

	@Override
	protected void tickRidden(Player player, Vec3 input) {
		super.tickRidden(player, input);
		this.setRot(player.getYRot(), 0.0F);
		this.yRotO = this.yBodyRot = this.yHeadRot = this.getYRot();

		if (!this.isLocalInstanceAuthoritative()) {
			return;
		}

		float yaw = this.getYRot() * ((float)Math.PI / 180.0F);
		double sin = Math.sin(yaw);
		double cos = Math.cos(yaw);
		Vec3 motion = this.getDeltaMovement();

		// A big landing bounced us back up: turn some of that fall into extra speed
		// in the direction we're already going, up to a limit.
		if (this.rsc$bounceSpeed > 0.0) {
			double speed = motion.horizontalDistance();
			if (speed > 0.05) {
				double boosted = Math.min(speed + this.rsc$bounceSpeed * LANDING_FLING, MAX_FLING_SPEED);
				double factor = Math.max(boosted, speed) / speed;
				motion = new Vec3(motion.x * factor, motion.y, motion.z * factor);
			}
			this.targetSquish = -0.7F;
			this.rsc$bounceSpeed = 0.0;
		}

		double strafe = player.xxa;
		double forward = player.zza < 0.0F ? player.zza * 0.6 : player.zza;
		double length = Math.sqrt(strafe * strafe + forward * forward);
		if (length > 0.01) {
			strafe /= Math.max(length, 1.0);
			forward /= Math.max(length, 1.0);
			double dirX = strafe * cos - forward * sin;
			double dirZ = forward * cos + strafe * sin;
			boolean sprinting = RiderInput.sprintHeld.test(player);
			if (this.onGround()) {
				double accel = sprinting ? SPRINT_GROUND_ACCEL : GROUND_ACCEL;
				motion = motion.add(dirX * accel, 0.0, dirZ * accel);
			} else {
				// Only push while slower than cruising speed in the steered direction.
				double alongInput = (motion.x * dirX + motion.z * dirZ) / Math.max(Math.hypot(dirX, dirZ), 1.0E-4);
				double cruise = sprinting ? SPRINT_AIR_CRUISE_SPEED : AIR_CRUISE_SPEED;
				double accel = Math.min(AIR_ACCEL, Math.max(0.0, cruise - alongInput));
				motion = motion.add(dirX * accel, 0.0, dirZ * accel);
			}
		}

		if (this.onGround() && this.rsc$jumpPendingScale > 0.0F) {
			motion = this.rsc$riderJump(motion, this.rsc$jumpPendingScale, forward, sin, cos);
		}
		if (this.onGround()) {
			this.rsc$jumpPendingScale = 0.0F;
		}

		this.setDeltaMovement(motion);
	}

	@Override
	public void travel(Vec3 input) {
		double fallSpeed = -this.getDeltaMovement().y;
		super.travel(input);
		Vec3 motion = this.getDeltaMovement();
		if (this.getControllingPassenger() instanceof Player && fallSpeed > 0.0 && motion.y > 0.0 && this.verticalCollisionBelow) {
			if (fallSpeed < MIN_RIDDEN_BOUNCE_SPEED) {
				// Soak up small landings so driving over bumps stays smooth.
				this.setDeltaMovement(motion.x, 0.0, motion.z);
			} else {
				this.setDeltaMovement(motion.x, motion.y * RIDDEN_BOUNCE_KEEP, motion.z);
				this.rsc$bounceSpeed = fallSpeed;
			}
		}
	}

	@Override
	protected Vec3 getRiddenInput(Player player, Vec3 input) {
		// Steering is applied to momentum in tickRidden.
		return Vec3.ZERO;
	}

	@Override
	protected float getRiddenSpeed(Player player) {
		return 0.0F;
	}

	@Unique
	private Vec3 rsc$riderJump(Vec3 motion, float scale, double forward, double sin, double cos) {
		double up = (0.42 + 0.43 * scale) * this.getBlockJumpFactor() + this.getJumpBoostPower();
		double push = forward > 0.0 ? 0.35 * scale : 0.0;
		this.needsSync = true;
		this.targetSquish = -1.0F;
		this.playSound(this.getJumpSound(), this.getSoundVolume(), this.getSoundPitch());
		return new Vec3(motion.x - sin * push, Math.max(motion.y, 0.0) + up, motion.z + cos * push);
	}

	@Override
	public void onPlayerJump(int power) {
		this.rsc$jumpPendingScale = this.getPlayerJumpPendingScale(Math.max(power, 0));
	}

	@Override
	public boolean canJump() {
		return true;
	}

	@Override
	public void handleStartJump(int power) {
	}

	@Override
	public void handleStopJump() {
	}
}
