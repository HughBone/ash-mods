package com.brewanything;

import java.util.List;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class Fx {
	private Fx() {
	}

	/** Sets velocity and makes sure the client (including a player's own) hears about it. */
	public static void velocity(Entity e, Vec3 v) {
		e.setDeltaMovement(v);
		e.needsSync = true;
		e.syncVelocity = true;
		if (v.y > 0) {
			e.resetFallDistance();
		}
	}

	public static void push(Entity e, Vec3 v) {
		velocity(e, e.getDeltaMovement().add(v));
	}

	public static void sound(Entity at, SoundEvent sound, float volume, float pitch) {
		at.level().playSound(null, at.getX(), at.getY(), at.getZ(), sound, SoundSource.PLAYERS, volume, pitch);
	}

	public static void sound(Entity at, Holder<SoundEvent> sound, float volume, float pitch) {
		at.level().playSound(null, at.getX(), at.getY(), at.getZ(), sound, SoundSource.PLAYERS, volume, pitch);
	}

	public static void sound(ServerLevel level, Vec3 at, SoundEvent sound, float volume, float pitch) {
		level.playSound(null, at.x, at.y, at.z, sound, SoundSource.PLAYERS, volume, pitch);
	}

	public static void particles(ServerLevel level, ParticleOptions p, Vec3 at, int count, double spread, double speed) {
		level.sendParticles(p, at.x, at.y, at.z, count, spread, spread, spread, speed);
	}

	public static void particles(Entity e, ParticleOptions p, int count, double speed) {
		((ServerLevel) e.level()).sendParticles(p, e.getX(), e.getY() + e.getBbHeight() / 2, e.getZ(), count,
			e.getBbWidth() / 2 + 0.2, e.getBbHeight() / 2, e.getBbWidth() / 2 + 0.2, speed);
	}

	public static void effect(LivingEntity e, Holder<MobEffect> effect, int ticks, int amplifier) {
		e.addEffect(new MobEffectInstance(effect, ticks, amplifier, false, false, true));
	}

	/** Living things near {@code center}, never including {@code center} itself. */
	public static List<LivingEntity> nearby(LivingEntity center, double radius) {
		return nearby(center, radius, e -> true);
	}

	public static List<LivingEntity> nearby(LivingEntity center, double radius, Predicate<LivingEntity> test) {
		AABB box = center.getBoundingBox().inflate(radius);
		double r2 = radius * radius;
		return center.level().getEntitiesOfClass(LivingEntity.class, box,
			e -> e != center && e.isAlive() && !e.isSpectator() && e.distanceToSqr(center) <= r2 && test.test(e));
	}

	public static <T extends Entity> List<T> nearby(Entity center, Class<T> type, double radius) {
		double r2 = radius * radius;
		return center.level().getEntitiesOfClass(type, center.getBoundingBox().inflate(radius),
			e -> e != center && e.isAlive() && e.distanceToSqr(center) <= r2);
	}

	public static boolean isBoss(Entity e) {
		return e instanceof EnderDragon || e instanceof WitherBoss;
	}

	/** Where the entity is looking: what a player sees, or a mob's target. */
	public static Vec3 lookTarget(LivingEntity e, double range) {
		if (e instanceof Mob mob && mob.getTarget() != null) {
			return mob.getTarget().getBoundingBox().getCenter();
		}
		Vec3 eye = e.getEyePosition();
		Vec3 end = eye.add(e.getLookAngle().scale(range));
		BlockHitResult hit = e.level().clip(new ClipContext(eye, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, e));
		return hit.getType() == HitResult.Type.MISS ? end : hit.getLocation();
	}

	public static Vec3 lookDirection(LivingEntity e) {
		if (e instanceof Mob mob && mob.getTarget() != null) {
			return mob.getTarget().getEyePosition().subtract(e.getEyePosition()).normalize();
		}
		return e.getLookAngle();
	}

	public static Vec3 horizontalLook(LivingEntity e) {
		Vec3 look = e.getLookAngle();
		Vec3 flat = new Vec3(look.x, 0, look.z);
		return flat.lengthSqr() < 1.0E-4 ? new Vec3(0, 0, 1) : flat.normalize();
	}

	public static boolean isCreativeOrSpectator(LivingEntity e) {
		return e instanceof Player p && (p.isCreative() || p.isSpectator());
	}

	public static BlockPos feet(Entity e) {
		return BlockPos.containing(e.getX(), e.getY() + 0.01, e.getZ());
	}
}
