package com.brewanything.brews;

import static com.brewanything.Brew.sec;

import com.brewanything.Active;
import com.brewanything.Brew;
import com.brewanything.Brews;
import com.brewanything.Fx;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BucketPickup;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Brews that change what your body is or how it moves. */
public final class Body {
	private Body() {
	}

	public static final Brew BEDROCK = new Brew("bedrock", 0x3d3d3d, sec(60),
		"Resistance 10,000,000. Nothing can hurt you, and nothing can push you around.") {
		@Override
		public void start(Active a) {
			a.add(Attributes.KNOCKBACK_RESISTANCE, 1);
			a.add(Attributes.EXPLOSION_KNOCKBACK_RESISTANCE, 1);
			a.multiply(Attributes.GRAVITY, 2);
		}

		@Override
		public void tick(Active a) {
			if (a.every(20)) {
				a.say("§8§lRESISTANCE 10,000,000 §7(" + a.remaining() / 20 + "s)");
			}
		}

		@Override
		public boolean allowDamage(Active a, DamageSource source, float amount) {
			// /kill still works. Everything else bounces off.
			if (source.is(DamageTypes.GENERIC_KILL)) {
				return true;
			}
			if (a.age - a.counter > 5) {
				a.counter = a.age;
				Fx.sound(a.entity, SoundEvents.ANVIL_LAND, 0.4f, 1.8f);
				Fx.particles(a.entity, new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BEDROCK.defaultBlockState()), 12, 0.1);
			}
			return false;
		}
	};

	public static final Brew FEATHER = new Brew("feather", 0xf2f2f2, sec(60),
		"Featherweight: a tenth of normal gravity, no fall damage, and the wind pushes you around.") {
		@Override
		public void start(Active a) {
			a.multiply(Attributes.GRAVITY, 0.1);
			a.multiply(Attributes.FALL_DAMAGE_MULTIPLIER, 0);
			a.multiply(Attributes.JUMP_STRENGTH, 1.3);
		}

		@Override
		public void tick(Active a) {
			if (a.every(40) && !a.entity.onGround()) {
				double angle = a.entity.getRandom().nextDouble() * Math.PI * 2;
				Fx.push(a.entity, new Vec3(Math.cos(angle) * 0.5, 0.05, Math.sin(angle) * 0.5));
				Fx.particles(a.entity, ParticleTypes.CLOUD, 10, 0.05);
				Fx.sound(a.entity, SoundEvents.BREEZE_IDLE_AIR, 0.6f, 1.4f);
			}
		}
	};

	public static final Brew ELYTRA = new Brew("elytra", 0x8b8bb5, sec(60),
		"You can fly. Double-tap jump. Don't be in the air when it wears off.") {
		@Override
		public void start(Active a) {
			ServerPlayer p = a.player();
			if (p == null) {
				Fx.effect(a.entity, MobEffects.LEVITATION, a.duration, 1);
				return;
			}
			p.getAbilities().mayfly = true;
			p.onUpdateAbilities();
		}

		@Override
		public void tick(Active a) {
			if (a.remaining() == sec(5)) {
				a.say("§eYour wings give out in 5 seconds!");
			}
		}

		@Override
		public void end(Active a) {
			ServerPlayer p = a.player();
			if (p != null && !p.isCreative() && !p.isSpectator()) {
				p.getAbilities().mayfly = false;
				p.getAbilities().flying = false;
				p.onUpdateAbilities();
				Fx.effect(p, MobEffects.SLOW_FALLING, sec(15), 0);
			}
		}
	};

	public static final Brew SLIME = new Brew("slime", 0x7ebf6e, sec(60),
		"You bounce off every floor, wall and ceiling, forever. Sneak to land.") {
		@Override
		public void start(Active a) {
			a.add(Attributes.BOUNCINESS, 1);
			a.multiply(Attributes.FALL_DAMAGE_MULTIPLIER, 0);
			a.multiply(Attributes.JUMP_STRENGTH, 1.3);
		}

		@Override
		public void tick(Active a) {
			if (a.every(10) && !a.entity.onGround()) {
				Fx.particles(a.entity, ParticleTypes.ITEM_SLIME, 4, 0.05);
			}
		}
	};

	public static final Brew GREASED = new Brew("greased", 0x9ec4ff, sec(45),
		"Greased: zero friction. You speed up forever and you cannot stop.") {
		@Override
		public void start(Active a) {
			a.multiply(Attributes.FRICTION_MODIFIER, 0);
			a.multiply(Attributes.AIR_DRAG_MODIFIER, 0.15);
		}

		@Override
		public void tick(Active a) {
			if (a.every(4) && a.entity.onGround()) {
				Fx.particles(a.entity, ParticleTypes.SNOWFLAKE, 2, 0.02);
			}
		}
	};

	public static final Brew NEWTON = new Brew("newton", 0xd8342c, sec(12),
		"Newton's Revenge: gravity is reversed. You fall up.") {
		@Override
		public void start(Active a) {
			a.add(Attributes.GRAVITY, -0.12);
			a.multiply(Attributes.FALL_DAMAGE_MULTIPLIER, 0);
			Fx.push(a.entity, new Vec3(0, 0.3, 0));
		}

		@Override
		public void tick(Active a) {
			int r = a.remaining();
			if (r == 60 || r == 40 || r == 20) {
				a.say("§cGravity returns in " + r / 20 + "...");
			}
		}

		@Override
		public void end(Active a) {
			Fx.effect(a.entity, MobEffects.SLOW_FALLING, sec(20), 0);
		}
	};

	public static final Brew SUPER_MUSHROOM = new Brew("super_mushroom", 0xe52521, sec(60),
		"Super Mushroom: you grow three times taller, hit twice as hard, and stomp anything you land on.") {
		@Override
		public void start(Active a) {
			a.multiply(Attributes.SCALE, 3);
			a.multiply(Attributes.ATTACK_DAMAGE, 2);
			a.add(Attributes.STEP_HEIGHT, 1);
			a.add(Attributes.ENTITY_INTERACTION_RANGE, 3);
			a.add(Attributes.BLOCK_INTERACTION_RANGE, 3);
			a.multiply(Attributes.MOVEMENT_SPEED, 1.25);
			powerUp(a.entity, true);
		}

		@Override
		public void tick(Active a) {
			LivingEntity me = a.entity;
			if (me.onGround() || me.fallDistance < 0.3) {
				return;
			}
			AABB box = me.getBoundingBox();
			AABB feet = new AABB(box.minX, box.minY - 0.8, box.minZ, box.maxX, box.minY + 0.3, box.maxZ);
			boolean stomped = false;
			for (LivingEntity e : me.level().getEntitiesOfClass(LivingEntity.class, feet,
				e -> e != me && e.isAlive() && e.getBoundingBox().maxY <= box.minY + 0.5)) {
				e.hurtServer(a.level(), Body.attack(me), 50);
				stomped = true;
			}
			if (stomped) {
				Fx.sound(me, SoundEvents.SLIME_SQUISH, 1.5f, 0.6f);
				Fx.particles(a.level(), ParticleTypes.CRIT, me.position(), 20, 0.5, 0.2);
				Vec3 v = me.getDeltaMovement();
				Fx.velocity(me, new Vec3(v.x, 1.0, v.z));
			}
		}

		@Override
		public void end(Active a) {
			powerUp(a.entity, false);
		}
	};

	public static final Brew MINI_MUSHROOM = new Brew("mini_mushroom", 0x9a6b4c, sec(60),
		"Mini Mushroom: you shrink to a fifth of your size and float like Mario.") {
		@Override
		public void start(Active a) {
			a.multiply(Attributes.SCALE, 0.2);
			a.multiply(Attributes.GRAVITY, 0.45);
			a.multiply(Attributes.MOVEMENT_SPEED, 1.2);
			a.multiply(Attributes.FALL_DAMAGE_MULTIPLIER, 0);
			powerUp(a.entity, false);
		}

		@Override
		public void end(Active a) {
			powerUp(a.entity, true);
		}
	};

	public static final Brew GLASS_CANNON = new Brew("glass_cannon", 0xc8e6f0, sec(60),
		"Glass Cannon: you deal 10x damage, you're see-through, and you have exactly one heart.") {
		@Override
		public void start(Active a) {
			LivingEntity e = a.entity;
			a.multiply(Attributes.ATTACK_DAMAGE, 10);
			a.add(Attributes.MAX_HEALTH, 2 - e.getMaxHealth());
			e.setHealth(Math.min(e.getHealth(), 2));
			Fx.effect(e, MobEffects.INVISIBILITY, a.duration, 0);
			a.onCleanup(() -> e.removeEffect(MobEffects.INVISIBILITY));
			Fx.sound(e, SoundEvents.AMETHYST_BLOCK_CHIME, 1, 1.5f);
		}

		@Override
		public boolean allowDamage(Active a, DamageSource source, float amount) {
			Fx.sound(a.entity, SoundEvents.GLASS_BREAK, 1.2f, 1);
			Fx.particles(a.entity, new BlockParticleOption(ParticleTypes.BLOCK, Blocks.GLASS.defaultBlockState()), 40, 0.2);
			return true;
		}
	};

	public static final Brew GOLDEN_HEARTS = new Brew("golden_hearts", 0xf7d23e, sec(120),
		"Absorption CCLV: 1,020 golden hearts. They do not fit on your screen.") {
		@Override
		public void start(Active a) {
			a.entity.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, a.duration, 254));
			Fx.sound(a.entity, SoundEvents.PLAYER_LEVELUP, 1, 0.6f);
		}
	};

	public static final Brew EVERYTHING_GOOD = new Brew("everything_good", 0xff5bd6, sec(60),
		"Every single good effect in the game, at level X.") {
		@Override
		public void start(Active a) {
			BuiltInRegistries.MOB_EFFECT.listElements().forEach(effect -> {
				MobEffect value = effect.value();
				if (value.getCategory() == MobEffectCategory.BENEFICIAL && !value.isInstantaneous()) {
					a.entity.addEffect(new MobEffectInstance(effect, a.duration, 9));
				}
			});
			a.entity.setHealth(a.entity.getMaxHealth());
			Fx.sound(a.entity, SoundEvents.BEACON_POWER_SELECT, 1, 1.2f);
		}
	};

	public static final Brew NINE_LIVES = new Brew("nine_lives", 0xe8d36b, sec(180),
		"Nine Lives: for the next three minutes, the first nine times you'd die, you don't.") {
		@Override
		public boolean allowDeath(Active a, DamageSource source) {
			if (source.is(DamageTypes.GENERIC_KILL)) {
				return true;
			}
			LivingEntity e = a.entity;
			a.counter++;
			e.setHealth(e.getMaxHealth());
			e.level().broadcastEntityEvent(e, (byte) 35);
			Fx.effect(e, MobEffects.REGENERATION, sec(5), 1);
			Fx.effect(e, MobEffects.FIRE_RESISTANCE, sec(10), 0);
			int left = 9 - a.counter;
			a.say(left > 0 ? "§6" + left + (left == 1 ? " life" : " lives") + " left" : "§cThat was your last life.");
			if (left <= 0) {
				a.finish();
			}
			return false;
		}
	};

	public static final Brew PUFFED = new Brew("puffed", 0xf2c94c, sec(30),
		"Puffed Up: you inflate to three times your size, and anything that touches you gets poisoned.") {
		@Override
		public void start(Active a) {
			a.multiply(Attributes.SCALE, 3);
			Fx.sound(a.entity, SoundEvents.PUFFER_FISH_BLOW_UP, 1.5f, 0.7f);
		}

		@Override
		public void tick(Active a) {
			if (!a.every(10)) {
				return;
			}
			LivingEntity me = a.entity;
			for (LivingEntity e : me.level().getEntitiesOfClass(LivingEntity.class, me.getBoundingBox().inflate(0.6), e -> e != me && e.isAlive())) {
				e.hurtServer(a.level(), me.damageSources().thorns(me), 2);
				Fx.effect(e, MobEffects.POISON, sec(6), 1);
				Fx.effect(e, MobEffects.NAUSEA, sec(6), 0);
				Fx.push(e, e.position().subtract(me.position()).normalize().scale(0.6).add(0, 0.2, 0));
				Fx.sound(e, SoundEvents.PUFFER_FISH_STING, 1, 1);
			}
		}

		@Override
		public void end(Active a) {
			Fx.sound(a.entity, SoundEvents.PUFFER_FISH_BLOW_OUT, 1.5f, 0.7f);
		}
	};

	public static final Brew CACTUS = new Brew("cactus", 0x5a8f29, sec(60),
		"Cactus Skin: whatever hurts you takes double back, and brushing past you stings.") {
		@Override
		public boolean allowDamage(Active a, DamageSource source, float amount) {
			if (source.getEntity() instanceof LivingEntity attacker && attacker != a.entity && !source.is(DamageTypes.THORNS)) {
				attacker.hurtServer(a.level(), a.entity.damageSources().thorns(a.entity), amount * 2 + 2);
				Fx.particles(attacker, ParticleTypes.DAMAGE_INDICATOR, 6, 0.1);
			}
			return true;
		}

		@Override
		public void tick(Active a) {
			if (!a.every(10)) {
				return;
			}
			LivingEntity me = a.entity;
			for (LivingEntity e : me.level().getEntitiesOfClass(LivingEntity.class, me.getBoundingBox().inflate(0.3), e -> e != me && e.isAlive())) {
				e.hurtServer(a.level(), me.damageSources().thorns(me), 1);
			}
		}
	};

	public static final Brew SUGAR_RUSH = new Brew("sugar_rush", 0xffffff, sec(50),
		"SUGAR RUSH!!! Speed X and Haste X for 30 seconds. Then the crash.") {
		@Override
		public void tick(Active a) {
			LivingEntity e = a.entity;
			if (a.age < sec(30)) {
				if (a.every(20)) {
					Fx.effect(e, MobEffects.SPEED, 30, 9);
					Fx.effect(e, MobEffects.HASTE, 30, 9);
					Fx.effect(e, MobEffects.JUMP_BOOST, 30, 2);
					String[] shouts = {"SUGAR!!!", "§dI CAN SEE SOUNDS", "§eGOTTA GO FAST", "§bWHEEEEEE", "§aI'M NOT EVEN TIRED"};
					a.say("§l" + shouts[e.getRandom().nextInt(shouts.length)]);
				}
				if (a.every(2)) {
					Fx.particles(e, ParticleTypes.END_ROD, 1, 0.05);
				}
			} else if (a.age == sec(30)) {
				e.removeEffect(MobEffects.SPEED);
				e.removeEffect(MobEffects.HASTE);
				e.removeEffect(MobEffects.JUMP_BOOST);
				Fx.effect(e, MobEffects.SLOWNESS, sec(20), 3);
				Fx.effect(e, MobEffects.MINING_FATIGUE, sec(20), 2);
				Fx.effect(e, MobEffects.WEAKNESS, sec(20), 1);
				Fx.effect(e, MobEffects.BLINDNESS, sec(3), 0);
				Fx.sound(e, SoundEvents.PLAYER_BURP, 1, 0.5f);
				a.say("§7...sugar crash.");
			}
		}
	};

	public static final Brew MAD_HATTER = new Brew("mad_hatter", 0xc0392b, sec(40),
		"Mad as a Hatter: cinnabar is mercury ore. Every three seconds you get a random effect at a random strength.") {
		@Override
		@SuppressWarnings("unchecked")
		public void tick(Active a) {
			if (!a.every(60)) {
				return;
			}
			LivingEntity e = a.entity;
			if (a.state instanceof Holder<?> old) {
				e.removeEffect((Holder<MobEffect>) old);
			}
			List<Holder.Reference<MobEffect>> pool = BuiltInRegistries.MOB_EFFECT.listElements()
				.filter(h -> !h.value().isInstantaneous() && h != MobEffects.BAD_OMEN && h != MobEffects.RAID_OMEN && h != MobEffects.TRIAL_OMEN)
				.toList();
			Holder<MobEffect> pick = pool.get(e.getRandom().nextInt(pool.size()));
			int amp = e.getRandom().nextInt(5);
			e.addEffect(new MobEffectInstance(pick, 70, amp));
			a.state = pick;
			a.say(Component.literal("§dYou feel... ").append(Component.translatable(pick.value().getDescriptionId())).append(" " + (amp + 1)));
			Fx.sound(e, SoundEvents.WITCH_CELEBRATE, 0.8f, 1.5f);
		}
	};

	public static final Brew GHOST = new Brew("ghost", 0xbac4d6, sec(15),
		"Ghost: you phase out of reality and can fly through walls for 15 seconds.") {
		@Override
		public void start(Active a) {
			gameModeFor(a, GameType.SPECTATOR);
			if (a.player() == null) {
				Fx.effect(a.entity, MobEffects.INVISIBILITY, a.duration, 0);
			}
		}

		@Override
		public void tick(Active a) {
			int r = a.remaining();
			if (r == 60 || r == 40 || r == 20) {
				a.say("§7Solidifying in " + r / 20 + "...");
			}
		}

		@Override
		public void end(Active a) {
			restoreGameMode(a);
		}
	};

	public static final Brew GODHOOD = new Brew("godhood", 0xfff4c2, sec(30),
		"Godhood: Creative Mode for 30 seconds. Make it count.") {
		@Override
		public void start(Active a) {
			gameModeFor(a, GameType.CREATIVE);
			Fx.sound(a.entity, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1, 1);
			if (a.player() == null) {
				a.entity.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, a.duration, 4));
			}
		}

		@Override
		public void tick(Active a) {
			int r = a.remaining();
			if (r == 100 || r == 60 || r == 40 || r == 20) {
				a.say("§eMortality returns in " + r / 20 + "...");
			}
		}

		@Override
		public void end(Active a) {
			restoreGameMode(a);
			Fx.effect(a.entity, MobEffects.SLOW_FALLING, sec(20), 0);
		}
	};

	public static final Brew FISH = new Brew("fish", 0x4e9fd1, sec(60),
		"Fish Out of Water: you can only breathe underwater, where you swim like a dolphin. On land you flop.") {
		@Override
		public void tick(Active a) {
			LivingEntity e = a.entity;
			if (e.isInWater()) {
				e.setAirSupply(e.getMaxAirSupply());
				if (a.every(20)) {
					Fx.effect(e, MobEffects.DOLPHINS_GRACE, 30, 2);
				}
				return;
			}
			if (Fx.isCreativeOrSpectator(e)) {
				return;
			}
			e.setAirSupply(e.getAirSupply() - 7);
			if (e.getAirSupply() <= -20) {
				e.setAirSupply(0);
				e.hurtServer(a.level(), e.damageSources().drown(), 2);
			}
			if (e.onGround() && a.every(15)) {
				double angle = e.getRandom().nextDouble() * Math.PI * 2;
				Fx.velocity(e, new Vec3(Math.cos(angle) * 0.25, 0.45, Math.sin(angle) * 0.25));
				Fx.sound(e, SoundEvents.COD_FLOP, 1, 0.8f);
			}
		}
	};

	public static final Brew HEAVY = new Brew("heavy", 0x4d494d, sec(45),
		"You weigh as much as a block of netherite. Triple gravity, no knockback, and every fall leaves a crater.") {
		@Override
		public void start(Active a) {
			a.multiply(Attributes.GRAVITY, 3);
			a.multiply(Attributes.JUMP_STRENGTH, 1.5);
			a.add(Attributes.KNOCKBACK_RESISTANCE, 1);
			a.multiply(Attributes.FALL_DAMAGE_MULTIPLIER, 0);
			a.multiply(Attributes.MOVEMENT_SPEED, 0.85);
		}

		@Override
		public void tick(Active a) {
			LivingEntity e = a.entity;
			if (e.onGround() && a.number > 4) {
				float power = (float) Math.min(1.5 + a.number / 5, 6);
				e.level().explode(e, e.getX(), e.getY(), e.getZ(), power, Level.ExplosionInteraction.TNT);
				Fx.particles(a.level(), ParticleTypes.EXPLOSION_EMITTER, e.position(), 1, 0, 0);
			}
			a.number = e.fallDistance;
		}

		@Override
		public boolean allowDamage(Active a, DamageSource source, float amount) {
			return !(source.is(DamageTypeTags.IS_EXPLOSION) && source.getEntity() == a.entity);
		}
	};

	public static final Brew FINAL_BOSS = new Brew("final_boss", 0x2a0f3d, sec(120),
		"Final Boss: 100 hearts, giant, and everyone nearby gets a boss bar with your name on it.") {
		@Override
		public void start(Active a) {
			LivingEntity e = a.entity;
			a.add(Attributes.MAX_HEALTH, 180);
			e.setHealth(e.getMaxHealth());
			a.multiply(Attributes.SCALE, 1.6);
			a.add(Attributes.ATTACK_DAMAGE, 8);
			a.add(Attributes.KNOCKBACK_RESISTANCE, 1);
			ServerBossEvent bar = new ServerBossEvent(UUID.randomUUID(), e.getDisplayName().copy().withStyle(s -> s.withBold(true)),
				BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.NOTCHED_10);
			bar.setDarkenScreen(true);
			bar.setPlayBossMusic(true);
			a.state = bar;
			a.onCleanup(bar::removeAllPlayers);
			e.level().playSound(null, e.getX(), e.getY(), e.getZ(), SoundEvents.ENDER_DRAGON_GROWL, e.getSoundSource(), 5, 0.8f);
		}

		@Override
		public void tick(Active a) {
			if (!(a.state instanceof ServerBossEvent bar)) {
				return;
			}
			LivingEntity e = a.entity;
			bar.setProgress(Mth.clamp(e.getHealth() / e.getMaxHealth(), 0, 1));
			if (a.every(20)) {
				for (ServerPlayer p : a.level().players()) {
					if (p.distanceToSqr(e) < 96 * 96) {
						bar.addPlayer(p);
					} else {
						bar.removePlayer(p);
					}
				}
			}
		}
	};

	public static final Brew COUCH_POTATO = new Brew("couch_potato", 0xb5a33a, sec(45),
		"Couch Potato: you turn into a giant potato. You can't move, but you heal very fast.") {
		@Override
		public void start(Active a) {
			Catchall.disguiseAsItem(a, new ItemStack(Items.POTATO), 2.2f);
			a.multiply(Attributes.MOVEMENT_SPEED, 0);
			a.multiply(Attributes.JUMP_STRENGTH, 0);
			Fx.effect(a.entity, MobEffects.REGENERATION, a.duration, 2);
		}

		@Override
		public void tick(Active a) {
			Catchall.keepUp(a);
		}
	};

	public static final Brew SNEEZE = new Brew("sneeze", 0xfbfbf6, sec(20),
		"Lactose Intolerant: violent sneezes fling you backwards every couple of seconds.") {
		@Override
		public void start(Active a) {
			a.multiply(Attributes.FALL_DAMAGE_MULTIPLIER, 0.3);
			a.counter = 30;
		}

		@Override
		public void tick(Active a) {
			if (--a.counter > 0) {
				return;
			}
			LivingEntity e = a.entity;
			a.counter = 30 + e.getRandom().nextInt(40);
			Fx.sound(e, SoundEvents.PANDA_SNEEZE, 2, 0.9f + e.getRandom().nextFloat() * 0.3f);
			Vec3 look = e.getLookAngle();
			Fx.particles(a.level(), ParticleTypes.SNEEZE, e.getEyePosition().add(look.scale(0.6)), 15, 0.15, 0.1);
			Fx.velocity(e, look.scale(-1.6).add(0, 0.5, 0));
		}
	};

	public static final Brew SPONGE = new Brew("sponge", 0xd8c94a, sec(20),
		"You soak up every drop of water in a 12 block radius, and swell up accordingly.") {
		@Override
		public void start(Active a) {
			ServerLevel level = a.level();
			BlockPos center = a.entity.blockPosition();
			int r = 12;
			int absorbed = 0;
			for (BlockPos pos : BlockPos.betweenClosed(center.offset(-r, -r, -r), center.offset(r, r, r))) {
				if (pos.distSqr(center) > r * r || !level.getFluidState(pos).is(FluidTags.WATER)) {
					continue;
				}
				BlockState state = level.getBlockState(pos);
				if (state.getBlock() instanceof BucketPickup pickup && !pickup.pickupBlock(null, level, pos, state).isEmpty()) {
					absorbed++;
				} else if (state.getBlock() instanceof LiquidBlock) {
					level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
					absorbed++;
				} else if (state.is(Blocks.KELP) || state.is(Blocks.KELP_PLANT) || state.is(Blocks.SEAGRASS) || state.is(Blocks.TALL_SEAGRASS)) {
					level.destroyBlock(pos, true);
					absorbed++;
				}
			}
			a.multiply(Attributes.SCALE, 1 + Math.min(absorbed / 300.0, 3));
			Fx.sound(a.entity, SoundEvents.SPONGE_ABSORB, 2, 0.7f);
			a.say("§eAbsorbed " + absorbed + " blocks of water.");
		}

		@Override
		public void tick(Active a) {
			if (a.every(3)) {
				Fx.particles(a.entity, ParticleTypes.DRIPPING_WATER, 4, 0);
			}
		}
	};

	static void powerUp(Entity e, boolean up) {
		int[] notes = up ? new int[] {7, 11, 14, 19} : new int[] {19, 14, 11, 7};
		for (int i = 0; i < notes.length; i++) {
			float pitch = (float) Math.pow(2, (notes[i] - 12) / 12.0);
			int note = i;
			com.brewanything.Effects.later(note * 2 + 1, () -> Fx.sound(e, SoundEvents.NOTE_BLOCK_PLING, 1, pitch));
		}
	}

	static DamageSource attack(LivingEntity e) {
		return e instanceof Player p ? e.damageSources().playerAttack(p) : e.damageSources().mobAttack(e);
	}

	private static void gameModeFor(Active a, GameType mode) {
		ServerPlayer p = a.player();
		if (p == null) {
			return;
		}
		GameType previous = p.gameMode.getGameModeForPlayer();
		if (previous == mode) {
			return;
		}
		a.state = previous;
		p.setGameMode(mode);
	}

	private static void restoreGameMode(Active a) {
		ServerPlayer p = a.player();
		if (p == null || !(a.state instanceof GameType previous)) {
			return;
		}
		p.setGameMode(previous);
		// Don't leave anyone stuck inside a wall.
		for (int i = 0; i < 64 && !p.level().noCollision(p); i++) {
			p.teleportTo(p.getX(), p.getY() + 1, p.getZ());
		}
	}

	public static void register() {
		Brews.register(BEDROCK, Items.BEDROCK);
		Brews.register(FEATHER, Items.FEATHER);
		Brews.register(ELYTRA, Items.ELYTRA);
		Brews.register(SLIME, Items.SLIME_BALL);
		Brews.register(GREASED, Items.PACKED_ICE);
		Brews.register(NEWTON, Items.APPLE);
		Brews.register(SUPER_MUSHROOM, Items.RED_MUSHROOM);
		Brews.register(MINI_MUSHROOM, Items.BROWN_MUSHROOM);
		Brews.register(GLASS_CANNON, Items.GLASS);
		Brews.register(GOLDEN_HEARTS, Items.GOLDEN_APPLE);
		Brews.register(EVERYTHING_GOOD, Items.ENCHANTED_GOLDEN_APPLE);
		Brews.register(NINE_LIVES, Items.TOTEM_OF_UNDYING);
		Brews.register(PUFFED, Items.PUFFERFISH_BUCKET);
		Brews.register(CACTUS, Items.CACTUS);
		Brews.register(SUGAR_RUSH, Items.COOKIE);
		Brews.register(MAD_HATTER, Items.CINNABAR);
		Brews.register(GHOST, Items.SOUL_LANTERN);
		Brews.register(GODHOOD, Items.NETHER_STAR);
		Brews.register(FISH, Items.COD, Items.SALMON, Items.TROPICAL_FISH);
		Brews.register(HEAVY, Items.NETHERITE_BLOCK);
		Brews.register(FINAL_BOSS, Items.DRAGON_EGG);
		Brews.register(COUCH_POTATO, Items.POISONOUS_POTATO);
		Brews.register(SNEEZE, Items.MILK_BUCKET);
		Brews.register(SPONGE, Items.SPONGE);
	}
}
