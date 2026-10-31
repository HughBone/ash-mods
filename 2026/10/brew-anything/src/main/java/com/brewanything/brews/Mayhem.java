package com.brewanything.brews;

import static com.brewanything.Brew.sec;

import com.brewanything.Active;
import com.brewanything.Brew;
import com.brewanything.Brews;
import com.brewanything.Effects;
import com.brewanything.Fx;
import com.brewanything.mixin.FireworkRocketEntityAccessor;
import com.mojang.math.Transformation;
import it.unimi.dsi.fastutil.ints.IntList;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityReference;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileDeflection;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.entity.projectile.hurtingprojectile.AbstractHurtingProjectile;
import net.minecraft.world.entity.projectile.hurtingprojectile.DragonFireball;
import net.minecraft.world.entity.projectile.hurtingprojectile.SmallFireball;
import net.minecraft.world.entity.projectile.hurtingprojectile.WitherSkull;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.item.component.Fireworks;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Explosions, projectiles and violence. */
public final class Mayhem {
	private Mayhem() {
	}

	public static final Brew TNT = new Brew("tnt", 0xdb2b2b, sec(4),
		"You explode. Not right away, though. You get four seconds.") {
		@Override
		public void start(Active a) {
			Fx.sound(a.entity, SoundEvents.TNT_PRIMED, 1.5f, 1);
		}

		@Override
		public void tick(Active a) {
			LivingEntity e = a.entity;
			Fx.particles(a.level(), ParticleTypes.SMOKE, e.getEyePosition().add(0, 0.5, 0), 2, 0.05, 0.02);
			if (a.every(10)) {
				Fx.effect(e, MobEffects.GLOWING, 5, 0);
				float pitch = 0.6f + a.age / (float) a.duration;
				Fx.sound(e, SoundEvents.NOTE_BLOCK_BIT, 1, pitch);
				int secs = (a.remaining() + 19) / 20;
				a.say("§c§l" + "BOOM IN " + secs);
			}
		}

		@Override
		public void end(Active a) {
			LivingEntity e = a.entity;
			e.level().explode(null, e.getX(), e.getY() + 0.5, e.getZ(), 6, Level.ExplosionInteraction.TNT);
		}
	};

	private static final class Cannon {
		Vec3 dir;
		Vec3 last;
		int stuck;
	}

	public static final Brew HUMAN_CANNONBALL = new Brew("human_cannonball", 0xff7a1a, sec(8),
		"Human Cannonball: you're fired in the direction you're looking and explode on impact. You're fine. Everything else isn't.") {
		@Override
		public void start(Active a) {
			Cannon c = new Cannon();
			c.dir = Fx.lookDirection(a.entity);
			c.last = a.entity.position();
			a.state = c;
			a.multiply(Attributes.FALL_DAMAGE_MULTIPLIER, 0);
			Fx.sound(a.entity, SoundEvents.GHAST_SHOOT, 2, 1);
			Fx.effect(a.entity, MobEffects.FIRE_RESISTANCE, sec(12), 0);
		}

		@Override
		public void tick(Active a) {
			Cannon c = (Cannon) a.state;
			LivingEntity e = a.entity;
			if (a.flag) {
				return;
			}
			Fx.velocity(e, c.dir.scale(1.6));
			Fx.particles(a.level(), ParticleTypes.FLAME, e.position().add(0, 1, 0), 6, 0.3, 0.02);
			Fx.particles(a.level(), ParticleTypes.LARGE_SMOKE, e.position().add(0, 1, 0), 2, 0.2, 0.01);
			boolean hitEntity = !e.level().getEntities(e, e.getBoundingBox().inflate(0.6), o -> o instanceof LivingEntity && o.isAlive()).isEmpty();
			c.stuck = e.position().distanceToSqr(c.last) < 0.16 ? c.stuck + 1 : 0;
			c.last = e.position();
			boolean crashed = a.age > 3 && (e.horizontalCollision || e.verticalCollision || c.stuck >= 2 || hitEntity || e.isInWater());
			if (crashed || a.remaining() <= 1) {
				a.flag = true;
				Fx.velocity(e, Vec3.ZERO);
				e.level().explode(e, e.getX(), e.getY() + 0.5, e.getZ(), 3.5f, true, Level.ExplosionInteraction.MOB);
				// Stay immune for a moment after the blast.
				a.duration = Math.min(a.duration, a.age + 10);
			}
		}

		@Override
		public boolean allowDamage(Active a, DamageSource source, float amount) {
			return !source.is(DamageTypeTags.IS_EXPLOSION) && !source.is(DamageTypeTags.IS_FIRE) && !source.is(DamageTypes.FLY_INTO_WALL);
		}
	};

	public static final Brew BLAST_OFF = new Brew("blast_off", 0xff3c78, 50,
		"Blast Off: you shoot into the sky like a firework and burst into colors at the top.") {
		@Override
		public void start(Active a) {
			Fx.sound(a.entity, SoundEvents.FIREWORK_ROCKET_LAUNCH, 3, 1);
		}

		@Override
		public void tick(Active a) {
			LivingEntity e = a.entity;
			if (a.age < 30) {
				Vec3 v = e.getDeltaMovement();
				Fx.velocity(e, new Vec3(v.x * 0.5, 1.6, v.z * 0.5));
				Fx.particles(a.level(), ParticleTypes.FIREWORK, e.position(), 6, 0.15, 0.05);
			} else if (a.age == 30) {
				burst(a.level(), e.position().add(0, 1, 0), e);
				Fx.effect(e, MobEffects.SLOW_FALLING, sec(30), 0);
			}
		}

		@Override
		public boolean allowDamage(Active a, DamageSource source, float amount) {
			return !source.is(DamageTypes.FIREWORKS);
		}
	};

	public static final Brew GALE = new Brew("gale", 0xc6e9ef, sec(30),
		"Gale Force: every time you sneak, a wind charge goes off under you. No fall damage.") {
		@Override
		public void start(Active a) {
			a.multiply(Attributes.FALL_DAMAGE_MULTIPLIER, 0);
		}

		@Override
		public void tick(Active a) {
			LivingEntity e = a.entity;
			boolean trigger;
			if (e instanceof Player) {
				boolean sneaking = e.isShiftKeyDown();
				trigger = sneaking && !a.flag;
				a.flag = sneaking;
			} else {
				trigger = a.every(40);
			}
			if (!trigger) {
				return;
			}
			Fx.velocity(e, Fx.horizontalLook(e).scale(1.1).add(0, 1.5, 0));
			Fx.particles(a.level(), ParticleTypes.GUST_EMITTER_SMALL, e.position(), 1, 0, 0);
			Fx.sound(e, SoundEvents.WIND_CHARGE_BURST, 1, 1);
			for (LivingEntity o : Fx.nearby(e, 4)) {
				Fx.push(o, o.position().subtract(e.position()).normalize().scale(1.2).add(0, 0.4, 0));
			}
		}
	};

	public static final Brew CREEPER = new Brew("creeper", 0x0da70b, sec(60),
		"Creeper: hold sneak for a second and a half to explode. You survive. You can do it again.") {
		@Override
		public void tick(Active a) {
			LivingEntity e = a.entity;
			boolean charging = e instanceof Player ? e.isShiftKeyDown() : a.age % 60 >= 30;
			if (a.counter < 0) {
				a.counter++;
				return;
			}
			if (!charging) {
				a.counter = 0;
				return;
			}
			if (a.counter++ == 0) {
				Fx.sound(e, SoundEvents.CREEPER_PRIMED, 1, 0.5f);
			}
			Fx.particles(a.level(), ParticleTypes.WHITE_SMOKE, e.position().add(0, 1, 0), 3, 0.4, 0.01);
			if (a.counter >= 30) {
				e.level().explode(e, e.getX(), e.getY() + 0.5, e.getZ(), 3.5f, Level.ExplosionInteraction.MOB);
				a.counter = -40;
			}
		}

		@Override
		public boolean allowDamage(Active a, DamageSource source, float amount) {
			return !(source.is(DamageTypeTags.IS_EXPLOSION) && source.getEntity() == a.entity);
		}
	};

	public static final Brew VOLATILE = new Brew("volatile", 0xd17bff, sec(60),
		"Volatile: like an End Crystal, you heal constantly, but if anything hits you, you explode.") {
		@Override
		public void start(Active a) {
			Fx.effect(a.entity, MobEffects.REGENERATION, a.duration, 3);
		}

		@Override
		public void tick(Active a) {
			if (a.every(3)) {
				LivingEntity e = a.entity;
				for (int i = 0; i < 6; i++) {
					Fx.particles(a.level(), ParticleTypes.END_ROD, e.position().add(0, 2.2 + i * 1.5, 0), 1, 0.05, 0);
				}
			}
		}

		@Override
		public boolean allowDamage(Active a, DamageSource source, float amount) {
			LivingEntity e = a.entity;
			if (source.is(DamageTypeTags.IS_EXPLOSION)) {
				return source.getEntity() != e;
			}
			if (source.getEntity() != null && source.getEntity() != e && a.age - a.counter > 20) {
				a.counter = a.age;
				e.level().explode(e, e.getX(), e.getY() + 0.5, e.getZ(), 6, Level.ExplosionInteraction.MOB);
				return false;
			}
			return true;
		}
	};

	public static final Brew FLAMETHROWER = new Brew("flamethrower", 0xffb627, sec(15),
		"Flamethrower: a constant stream of fireballs out of your face.") {
		@Override
		public void start(Active a) {
			Fx.effect(a.entity, MobEffects.FIRE_RESISTANCE, a.duration + sec(5), 0);
		}

		@Override
		public void tick(Active a) {
			if (a.every(3)) {
				LivingEntity e = a.entity;
				RandomSource r = e.getRandom();
				Vec3 dir = Fx.lookDirection(e).add(r.nextGaussian() * 0.05, r.nextGaussian() * 0.05, r.nextGaussian() * 0.05).normalize();
				fire(e, new SmallFireball(e.level(), e, dir), dir);
				if (a.every(9)) {
					Fx.sound(e, SoundEvents.BLAZE_SHOOT, 1, 1);
				}
			}
		}
	};

	public static final Brew DRAGON_BREATH = new Brew("dragon_breath", 0xb43dd9, sec(15),
		"Dragon's Breath: you spit dragon fireballs, once a second.") {
		@Override
		public void tick(Active a) {
			if (a.every(20)) {
				LivingEntity e = a.entity;
				Vec3 dir = Fx.lookDirection(e);
				fire(e, new DragonFireball(e.level(), e, dir), dir);
				Fx.sound(e, SoundEvents.ENDER_DRAGON_SHOOT, 2, 1);
			}
		}

		@Override
		public boolean allowDamage(Active a, DamageSource source, float amount) {
			return !(source.is(DamageTypes.DRAGON_BREATH) && source.getEntity() == a.entity);
		}
	};

	public static final Brew WITHER_STORM = new Brew("wither_storm", 0x2b2b2b, sec(12),
		"Wither Storm: you fire a skull every few ticks, and one in five is the blue kind.") {
		@Override
		public void tick(Active a) {
			if (a.every(6)) {
				LivingEntity e = a.entity;
				Vec3 dir = Fx.lookDirection(e);
				WitherSkull skull = new WitherSkull(e.level(), e, dir);
				skull.setDangerous(e.getRandom().nextInt(5) == 0);
				fire(e, skull, dir);
				Fx.sound(e, SoundEvents.WITHER_SHOOT, 0.8f, 1);
			}
		}

		@Override
		public boolean allowDamage(Active a, DamageSource source, float amount) {
			return !(source.getEntity() == a.entity && source.is(DamageTypeTags.IS_EXPLOSION));
		}
	};

	public static final Brew THOR = new Brew("thor", 0x7fd4ff, sec(20),
		"Thor: lightning strikes wherever you look, every 3/4 of a second. You're immune.") {
		@Override
		public void start(Active a) {
			Fx.effect(a.entity, MobEffects.FIRE_RESISTANCE, a.duration + sec(10), 0);
		}

		@Override
		public void tick(Active a) {
			if (a.every(15)) {
				LivingEntity e = a.entity;
				LightningBolt bolt = EntityTypes.LIGHTNING_BOLT.create(e.level(), EntitySpawnReason.TRIGGERED);
				if (bolt != null) {
					bolt.snapTo(Fx.lookTarget(e, 96));
					if (e instanceof ServerPlayer p) {
						bolt.setCause(p);
					}
					e.level().addFreshEntity(bolt);
				}
			}
		}

		@Override
		public boolean allowDamage(Active a, DamageSource source, float amount) {
			return !source.is(DamageTypes.LIGHTNING_BOLT) && !source.is(DamageTypeTags.IS_FIRE);
		}
	};

	public static final Brew SONIC_BOOM = new Brew("sonic_boom", 0x0e5e69, sec(15),
		"Sonic Boom: fire a Warden's sonic boom out of your chest every second and a half.") {
		@Override
		public void tick(Active a) {
			LivingEntity e = a.entity;
			if (a.age % 30 == 0) {
				Fx.sound(e, SoundEvents.WARDEN_SONIC_CHARGE, 1.5f, 1);
			}
			if (a.age % 30 != 20) {
				return;
			}
			Vec3 start = e.getEyePosition().subtract(0, 0.3, 0);
			Vec3 dir = Fx.lookDirection(e);
			ServerLevel level = a.level();
			for (int i = 1; i <= 24; i++) {
				Fx.particles(level, ParticleTypes.SONIC_BOOM, start.add(dir.scale(i)), 1, 0, 0);
			}
			Vec3 end = start.add(dir.scale(24));
			for (LivingEntity o : level.getEntitiesOfClass(LivingEntity.class, new AABB(start, end).inflate(1.5), o -> o != e && o.isAlive())) {
				Vec3 c = o.getBoundingBox().getCenter();
				double t = Math.max(0, c.subtract(start).dot(dir));
				if (c.distanceTo(start.add(dir.scale(t))) < 1.5) {
					o.hurtServer(level, e.damageSources().sonicBoom(e), 12);
					Fx.push(o, dir.scale(2.5).add(0, 0.5, 0));
				}
			}
			Fx.sound(e, SoundEvents.WARDEN_SONIC_BOOM, 3, 1);
		}
	};

	public static final Brew PORCUPINE = new Brew("porcupine", 0x8a6f4f, sec(15),
		"Porcupine: you shoot arrows out of your body in every direction, twice a second.") {
		@Override
		public void tick(Active a) {
			if (!a.every(10)) {
				return;
			}
			LivingEntity e = a.entity;
			RandomSource r = e.getRandom();
			for (int i = 0; i < 16; i++) {
				double yaw = Math.toRadians(i * 22.5 + a.age * 7);
				double pitch = Math.toRadians(-10 + r.nextDouble() * 40);
				Vec3 dir = new Vec3(Math.cos(yaw) * Math.cos(pitch), Math.sin(pitch), Math.sin(yaw) * Math.cos(pitch));
				Arrow arrow = new Arrow(e.level(), e, new ItemStack(Items.ARROW), null);
				arrow.setPos(e.getX() + dir.x * 0.8, e.getY() + e.getBbHeight() * 0.6, e.getZ() + dir.z * 0.8);
				arrow.shoot(dir.x, dir.y, dir.z, 1.8f, 1);
				arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
				e.level().addFreshEntity(arrow);
			}
			Fx.sound(e, SoundEvents.ARROW_SHOOT, 1.2f, 0.8f);
		}
	};

	public static final Brew LASER = new Brew("laser", 0xbfe3ff, sec(60),
		"Laser Arrows: arrows you shoot ignore gravity and fly dead straight until they hit something.") {
		@Override
		public void tick(Active a) {
			LivingEntity e = a.entity;
			for (AbstractArrow arrow : e.level().getEntitiesOfClass(AbstractArrow.class, e.getBoundingBox().inflate(8),
				o -> o.getOwner() == e && !o.isNoGravity() && o.tickCount < 5)) {
				arrow.setNoGravity(true);
				Fx.particles(a.level(), ParticleTypes.GUST, arrow.position(), 1, 0, 0);
				Fx.sound(e, SoundEvents.WIND_CHARGE_BURST, 0.5f, 1.6f);
				// Nothing pulls them down, so ones that miss would float forever. Clean up the stragglers.
				Effects.later(sec(10), () -> {
					if (arrow.isAlive() && arrow.getDeltaMovement().lengthSqr() > 0.0025) {
						arrow.discard();
					}
				});
			}
		}
	};

	public static final Brew HOME_RUN = new Brew("home_run", 0x6b6b80, sec(60),
		"Home Run: everything you hit gets launched straight into the stratosphere.") {
		@Override
		public void attack(Active a, Entity target) {
			if (!(target instanceof LivingEntity) || Fx.isBoss(target)) {
				return;
			}
			Effects.later(1, () -> {
				Fx.velocity(target, new Vec3(0, 4, 0));
				Fx.particles((ServerLevel) target.level(), ParticleTypes.EXPLOSION, target.position(), 1, 0, 0);
			});
			Fx.sound(target, SoundEvents.MACE_SMASH_GROUND_HEAVY, 1.5f, 1);
			a.say("§6§lHOME RUN!");
		}
	};

	public static final Brew KNOCKBACK = new Brew("knockback", 0x9c7a4b, sec(60),
		"Knockback 1000: every hit sends the target flying across the map.") {
		@Override
		public void attack(Active a, Entity target) {
			if (Fx.isBoss(target)) {
				return;
			}
			Vec3 dir = Fx.horizontalLook(a.entity);
			Effects.later(1, () -> Fx.velocity(target, dir.scale(5).add(0, 0.7, 0)));
			Fx.sound(target, SoundEvents.PLAYER_ATTACK_KNOCKBACK, 1.5f, 0.6f);
		}
	};

	public static final Brew ANVIL_RAIN = new Brew("anvil_rain", 0x505050, sec(10),
		"Anvil Rain: anvils fall from the sky onto everything around you. Mostly not you.") {
		@Override
		public void start(Active a) {
			a.state = new ArrayList<FallingBlockEntity>();
		}

		@Override
		@SuppressWarnings("unchecked")
		public void tick(Active a) {
			List<FallingBlockEntity> anvils = (List<FallingBlockEntity>) a.state;
			ServerLevel level = a.level();
			anvils.removeIf(fb -> {
				if (!fb.isRemoved()) {
					return false;
				}
				// No free anvils: they vanish once they land.
				for (BlockPos pos : BlockPos.betweenClosed(fb.blockPosition().offset(-1, -1, -1), fb.blockPosition().offset(1, 1, 1))) {
					if (level.getBlockState(pos).is(BlockTags.ANVIL)) {
						level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
						Fx.particles(level, ParticleTypes.POOF, Vec3.atCenterOf(pos), 5, 0.3, 0.01);
					}
				}
				return true;
			});
			if (!a.every(4) || a.remaining() < 40) {
				return;
			}
			LivingEntity e = a.entity;
			List<LivingEntity> targets = Fx.nearby(e, 20);
			BlockPos base;
			if (!targets.isEmpty() && e.getRandom().nextInt(4) != 0) {
				base = targets.get(e.getRandom().nextInt(targets.size())).blockPosition();
			} else {
				base = e.blockPosition().offset(e.getRandom().nextInt(17) - 8, 0, e.getRandom().nextInt(17) - 8);
				if (base.closerThan(e.blockPosition(), 2)) {
					return;
				}
			}
			for (int dy = 14; dy >= 4; dy--) {
				BlockPos pos = base.above(dy);
				if (level.getBlockState(pos).isAir()) {
					FallingBlockEntity fb = FallingBlockEntity.fall(level, pos, Blocks.ANVIL.defaultBlockState());
					fb.setHurtsEntities(2, 40);
					fb.dropItem = false;
					anvils.add(fb);
					return;
				}
			}
		}
	};

	public static final Brew BLACK_HOLE = new Brew("black_hole", 0x1b0b2e, sec(12),
		"Black Hole: you become a singularity. Everything within 24 blocks is pulled in, including the ground.") {
		@Override
		public void start(Active a) {
			a.state = new ArrayList<FallingBlockEntity>();
			a.add(Attributes.KNOCKBACK_RESISTANCE, 1);
			Fx.sound(a.entity, SoundEvents.WARDEN_SONIC_CHARGE, 3, 0.5f);
		}

		@Override
		@SuppressWarnings("unchecked")
		public void tick(Active a) {
			List<FallingBlockEntity> debris = (List<FallingBlockEntity>) a.state;
			LivingEntity e = a.entity;
			ServerLevel level = a.level();
			Vec3 c = e.position().add(0, e.getBbHeight() / 2, 0);
			for (Entity o : level.getEntities(e, e.getBoundingBox().inflate(24), o -> !o.isSpectator() && !(o instanceof Display))) {
				Vec3 to = c.subtract(o.position().add(0, o.getBbHeight() / 2, 0));
				double d = to.length();
				if (d > 24) {
					continue;
				}
				if (d < 1.6) {
					if (o instanceof FallingBlockEntity) {
						o.discard();
					} else if (o instanceof LivingEntity l) {
						l.hurtServer(level, e.damageSources().magic(), 3);
					} else {
						o.discard();
					}
					continue;
				}
				double pull = Math.min(0.35, 4 / (d * d) + 0.06);
				Vec3 v = o.getDeltaMovement().scale(0.9).add(to.normalize().scale(pull));
				Fx.velocity(o, v);
			}
			debris.removeIf(Entity::isRemoved);
			if (a.remaining() > 10 && debris.size() < 200) {
				RandomSource r = e.getRandom();
				for (int i = 0; i < 4; i++) {
					BlockPos pos = e.blockPosition().offset(r.nextInt(21) - 10, r.nextInt(11) - 6, r.nextInt(21) - 10);
					BlockState state = level.getBlockState(pos);
					if (state.isAir() || !state.getFluidState().isEmpty() || state.getDestroySpeed(level, pos) < 0
						|| level.getBlockEntity(pos) != null || !state.isCollisionShapeFullBlock(level, pos)) {
						continue;
					}
					FallingBlockEntity fb = FallingBlockEntity.fall(level, pos, state);
					fb.dropItem = false;
					fb.setNoGravity(true);
					debris.add(fb);
				}
			}
			level.sendParticles(ParticleTypes.REVERSE_PORTAL, c.x, c.y, c.z, 20, 2, 2, 2, 0.5);
			level.sendParticles(ParticleTypes.SQUID_INK, c.x, c.y, c.z, 6, 0.3, 0.3, 0.3, 0.01);
			if (a.every(20)) {
				Fx.sound(e, SoundEvents.WARDEN_HEARTBEAT, 3, 0.5f);
			}
		}

		@Override
		@SuppressWarnings("unchecked")
		public void end(Active a) {
			for (FallingBlockEntity fb : (List<FallingBlockEntity>) a.state) {
				fb.discard();
			}
			Fx.particles(a.level(), ParticleTypes.EXPLOSION_EMITTER, a.entity.position(), 1, 0, 0);
			Fx.sound(a.entity, SoundEvents.GENERIC_EXPLODE, 2, 0.5f);
		}

		@Override
		public boolean allowDamage(Active a, DamageSource source, float amount) {
			return !source.is(DamageTypes.FALLING_BLOCK) && !source.is(DamageTypes.IN_WALL);
		}
	};

	public static final Brew SWORD_STORM = new Brew("sword_storm", 0xc7d3dd, sec(30),
		"Sword Storm: four copies of the sword orbit you and cut anything that gets close.") {
		@Override
		public void start(Active a) {
			List<Display.ItemDisplay> swords = new ArrayList<>();
			for (int i = 0; i < 4; i++) {
				Display.ItemDisplay d = new Display.ItemDisplay(EntityTypes.ITEM_DISPLAY, a.level());
				d.setItemStack(a.ingredient.copy());
				d.setTransformation(new Transformation(null, new Quaternionf().rotateZ((float) Math.toRadians(-45)), new Vector3f(1.3f), null));
				d.setPosRotInterpolationDuration(2);
				d.setPos(a.entity.position());
				a.level().addFreshEntity(d);
				swords.add(d);
			}
			a.state = swords;
			a.onCleanup(() -> swords.forEach(Entity::discard));
			Fx.sound(a.entity, SoundEvents.PLAYER_ATTACK_SWEEP, 1.5f, 0.8f);
		}

		@Override
		@SuppressWarnings("unchecked")
		public void tick(Active a) {
			List<Display.ItemDisplay> swords = (List<Display.ItemDisplay>) a.state;
			LivingEntity e = a.entity;
			ServerLevel level = a.level();
			double radius = 2.2 * e.getScale();
			for (int i = 0; i < swords.size(); i++) {
				Display.ItemDisplay d = swords.get(i);
				double angle = a.age * 0.3 + i * Math.PI / 2;
				Vec3 pos = e.position().add(Math.cos(angle) * radius, e.getBbHeight() * 0.55, Math.sin(angle) * radius);
				if (d.level() != e.level()) {
					continue;
				}
				d.snapTo(pos.x, pos.y, pos.z, (float) Math.toDegrees(-angle), 0);
				for (LivingEntity o : level.getEntitiesOfClass(LivingEntity.class, new AABB(pos, pos).inflate(0.9), o -> o != e && o.isAlive())) {
					if (o.hurtServer(level, Body.attack(e), 6)) {
						Fx.sound(o, SoundEvents.PLAYER_ATTACK_SWEEP, 1, 1.2f);
						level.sendParticles(ParticleTypes.SWEEP_ATTACK, pos.x, pos.y, pos.z, 1, 0, 0, 0, 0);
					}
				}
			}
		}
	};

	public static final Brew ALARM_BELL = new Brew("alarm_bell", 0xf5c542, sec(60),
		"Alarm Bell: whenever you're hit you ring, knocking everything back and lighting up every monster nearby.") {
		@Override
		public boolean allowDamage(Active a, DamageSource source, float amount) {
			LivingEntity e = a.entity;
			if (a.age - a.counter < 10 && a.counter != 0) {
				return true;
			}
			a.counter = Math.max(a.age, 1);
			e.level().playSound(null, e.getX(), e.getY(), e.getZ(), SoundEvents.BELL_BLOCK, e.getSoundSource(), 3, 0.8f);
			for (LivingEntity o : Fx.nearby(e, 8)) {
				Fx.push(o, o.position().subtract(e.position()).normalize().scale(1.6).add(0, 0.5, 0));
			}
			for (LivingEntity o : Fx.nearby(e, 48, o -> o instanceof Enemy)) {
				Fx.effect(o, MobEffects.GLOWING, sec(10), 0);
			}
			for (int i = 0; i < 24; i++) {
				double ang = i * Math.PI / 12;
				Fx.particles(a.level(), ParticleTypes.CLOUD, e.position().add(Math.cos(ang) * 2, 0.5, Math.sin(ang) * 2), 1, 0, 0);
			}
			return true;
		}
	};

	public static final Brew RAM = new Brew("ram", 0xd9cfb5, sec(60),
		"Battering Ram: sprint into anything to send it flying, goat style.") {
		@Override
		public void start(Active a) {
			var horns = SoundEvents.GOAT_HORN_SOUND_VARIANTS;
			a.entity.level().playSound(null, a.entity.getX(), a.entity.getY(), a.entity.getZ(),
				horns.get(a.entity.getRandom().nextInt(horns.size())), a.entity.getSoundSource(), 8, 1);
			a.add(Attributes.KNOCKBACK_RESISTANCE, 1);
		}

		@Override
		public void tick(Active a) {
			LivingEntity e = a.entity;
			if (e instanceof Player ? !e.isSprinting() : e.getDeltaMovement().horizontalDistanceSqr() < 0.01) {
				return;
			}
			Vec3 look = Fx.horizontalLook(e);
			for (LivingEntity o : e.level().getEntitiesOfClass(LivingEntity.class, e.getBoundingBox().inflate(0.8).move(look.scale(0.5)),
				o -> o != e && o.isAlive() && o.hurtTime == 0)) {
				o.hurtServer(a.level(), Body.attack(e), 4);
				Fx.velocity(o, look.scale(2.5).add(0, 0.9, 0));
				Fx.sound(o, SoundEvents.GOAT_RAM_IMPACT, 1.5f, 1);
			}
		}
	};

	public static final Brew SQUID_JET = new Brew("squid_jet", 0x1d1d33, 10,
		"Squid Jet: you squirt ink, blinding everything nearby, and rocket backwards.") {
		@Override
		public void start(Active a) {
			LivingEntity e = a.entity;
			Fx.particles(e, ParticleTypes.SQUID_INK, 80, 0.2);
			Fx.sound(e, SoundEvents.SQUID_SQUIRT, 2, 0.8f);
			for (LivingEntity o : Fx.nearby(e, 8)) {
				Fx.effect(o, MobEffects.BLINDNESS, sec(6), 0);
			}
			Fx.velocity(e, e.getLookAngle().scale(-2.2).add(0, 0.4, 0));
		}
	};

	public static final Brew FORCE_FIELD = new Brew("force_field", 0x9b8a5c, sec(30),
		"Force Field: everything within five blocks of you gets shoved away. Mobs, arrows, items, all of it.") {
		@Override
		public void tick(Active a) {
			LivingEntity e = a.entity;
			Vec3 c = e.position().add(0, e.getBbHeight() / 2, 0);
			boolean pushed = false;
			for (Entity o : e.level().getEntities(e, e.getBoundingBox().inflate(5), o -> !o.isSpectator() && !(o instanceof Display))) {
				Vec3 away = o.position().add(0, o.getBbHeight() / 2, 0).subtract(c);
				double d = away.length();
				if (d < 5 && d > 0.01) {
					Fx.push(o, away.normalize().scale((5 - d) * 0.12));
					pushed = true;
				}
			}
			if (pushed && a.every(20)) {
				Fx.sound(e, SoundEvents.PISTON_EXTEND, 0.8f, 1);
			}
		}
	};

	public static final Brew TRACTOR_BEAM = new Brew("tractor_beam", 0x8fb25a, sec(20),
		"Tractor Beam: every living thing within 20 blocks gets dragged towards you.") {
		@Override
		public void tick(Active a) {
			LivingEntity e = a.entity;
			for (LivingEntity o : Fx.nearby(e, 20)) {
				Vec3 to = e.position().subtract(o.position());
				if (to.length() > 2) {
					Fx.velocity(o, o.getDeltaMovement().scale(0.8).add(to.normalize().scale(0.18)));
				}
			}
			if (a.every(20)) {
				Fx.sound(e, SoundEvents.PISTON_CONTRACT, 0.8f, 0.7f);
			}
		}
	};

	public static final Brew DEFLECTOR = new Brew("deflector", 0x7d5e3a, sec(60),
		"Deflector: arrows, fireballs and tridents bounce back at whoever fired them.") {
		@Override
		public void tick(Active a) {
			LivingEntity e = a.entity;
			Vec3 c = e.position().add(0, e.getBbHeight() / 2, 0);
			for (Projectile p : e.level().getEntitiesOfClass(Projectile.class, e.getBoundingBox().inflate(4), p -> !p.isRemoved())) {
				if (p.getOwner() == e) {
					continue;
				}
				Vec3 v = p.getDeltaMovement();
				if (v.dot(c.subtract(p.position())) <= 0) {
					continue;
				}
				p.deflect(ProjectileDeflection.REVERSE, e, EntityReference.of(e), false, 2.4);
				if (p instanceof AbstractHurtingProjectile h) {
					h.accelerationPower = -h.accelerationPower;
				}
				Fx.sound(e, SoundEvents.SHIELD_BLOCK, 1, 1.2f);
			}
		}
	};

	static void fire(LivingEntity e, Projectile p, Vec3 dir) {
		Vec3 at = e.getEyePosition().add(dir.scale(1.2)).subtract(0, 0.2, 0);
		p.setPos(at.x, at.y, at.z);
		e.level().addFreshEntity(p);
	}

	/** A big colorful firework burst at {@code at}. */
	static void burst(ServerLevel level, Vec3 at, Entity owner) {
		RandomSource r = level.getRandom();
		List<FireworkExplosion> explosions = new ArrayList<>();
		FireworkExplosion.Shape[] shapes = FireworkExplosion.Shape.values();
		for (int i = 0; i < 4; i++) {
			int color = java.awt.Color.HSBtoRGB(r.nextFloat(), 0.9f, 1) & 0xffffff;
			int fade = java.awt.Color.HSBtoRGB(r.nextFloat(), 0.9f, 1) & 0xffffff;
			explosions.add(new FireworkExplosion(shapes[r.nextInt(shapes.length)], IntList.of(color), IntList.of(fade), true, true));
		}
		ItemStack rocket = new ItemStack(Items.FIREWORK_ROCKET);
		rocket.set(DataComponents.FIREWORKS, new Fireworks(1, explosions));
		FireworkRocketEntity entity = new FireworkRocketEntity(level, owner, at.x, at.y, at.z, rocket);
		level.addFreshEntity(entity);
		Effects.later(1, () -> {
			if (!entity.isRemoved()) {
				((FireworkRocketEntityAccessor) entity).brewanything$explode(level);
			}
		});
	}

	public static void register() {
		Brews.register(TNT, Items.TNT);
		Brews.register(HUMAN_CANNONBALL, Items.FIRE_CHARGE);
		Brews.register(BLAST_OFF, Items.FIREWORK_ROCKET);
		Brews.register(GALE, Items.DRIED_GHAST);
		Brews.register(LASER, Items.WIND_CHARGE);
		Brews.register(CREEPER, Items.CREEPER_HEAD);
		Brews.register(VOLATILE, Items.END_CRYSTAL);
		Brews.register(FLAMETHROWER, Items.BLAZE_ROD);
		Brews.register(DRAGON_BREATH, Items.DRAGON_HEAD);
		Brews.register(WITHER_STORM, Items.WITHER_SKELETON_SKULL);
		Brews.register(THOR, Items.TRIDENT);
		Brews.register(SONIC_BOOM, Items.ECHO_SHARD);
		Brews.register(PORCUPINE, Items.ARROW);
		Brews.register(HOME_RUN, Items.MACE);
		Brews.register(KNOCKBACK, Items.STICK);
		Brews.register(ANVIL_RAIN, Items.ANVIL, Items.CHIPPED_ANVIL, Items.DAMAGED_ANVIL);
		Brews.register(BLACK_HOLE, Items.HEAVY_CORE);
		Brews.register(ALARM_BELL, Items.BELL);
		Brews.register(RAM, Items.GOAT_HORN);
		Brews.register(SQUID_JET, Items.INK_SAC);
		Brews.register(FORCE_FIELD, Items.PISTON);
		Brews.register(TRACTOR_BEAM, Items.STICKY_PISTON);
		Brews.register(DEFLECTOR, Items.SHIELD);
	}
}
