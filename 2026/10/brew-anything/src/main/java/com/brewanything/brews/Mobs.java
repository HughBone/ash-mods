package com.brewanything.brews;

import static com.brewanything.Brew.sec;

import com.brewanything.Active;
import com.brewanything.Brew;
import com.brewanything.Brews;
import com.brewanything.Fx;
import com.brewanything.TempBlocks;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.ShriekParticleOption;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.clock.ClockTimeMarkers;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityReference;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.bee.Bee;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.throwableitemprojectile.Snowball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FrostedIceBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Brews that mess with the mobs around you. */
public final class Mobs {
	private Mobs() {
	}

	public static final Brew CELEBRITY = new Brew("celebrity", 0x17c544, sec(60),
		"Celebrity: every villager within 64 blocks drops what they're doing to come and see you. Prices are great.") {
		@Override
		public void start(Active a) {
			Fx.effect(a.entity, MobEffects.HERO_OF_THE_VILLAGE, a.duration, 4);
		}

		@Override
		public void tick(Active a) {
			if (!a.every(20)) {
				return;
			}
			LivingEntity e = a.entity;
			for (LivingEntity o : Fx.nearby(e, 64, o -> o instanceof AbstractVillager)) {
				AbstractVillager v = (AbstractVillager) o;
				if (v instanceof Villager villager) {
					villager.getBrain().setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(e, 0.7f, 2));
				} else {
					v.getNavigation().moveTo(e, 0.7);
				}
				v.getLookControl().setLookAt(e);
				Fx.particles(v, ParticleTypes.HAPPY_VILLAGER, 3, 0);
				if (v.getRandom().nextInt(4) == 0) {
					Fx.sound(v, SoundEvents.VILLAGER_YES, 1, 0.9f + v.getRandom().nextFloat() * 0.3f);
				}
			}
		}
	};

	public static final Brew LOVE = new Brew("love", 0xf2d16b, sec(5),
		"Love Is in the Air: every animal within 32 blocks falls in love at once.") {
		@Override
		public void start(Active a) {
			Player player = a.entity instanceof Player p ? p : a.source instanceof Player p ? p : null;
			int n = 0;
			for (LivingEntity o : Fx.nearby(a.entity, 32, o -> o instanceof Animal)) {
				Animal animal = (Animal) o;
				if (animal.isBaby()) {
					continue;
				}
				animal.setAge(0);
				animal.setInLove(player);
				n++;
			}
			a.say("§d" + n + " animals are in love.");
		}

		@Override
		public void tick(Active a) {
			Fx.particles(a.entity, ParticleTypes.HEART, 1, 0.1);
		}
	};

	public static final Brew WOLF_PACK = new Brew("wolf_pack", 0xe3dfd1, 1,
		"Who Let the Dogs Out: six tame wolves appear around you.") {
		@Override
		public void start(Active a) {
			LivingEntity e = a.entity;
			Player owner = e instanceof Player p ? p : a.source instanceof Player p ? p : null;
			for (int i = 0; i < 6; i++) {
				double ang = i * Math.PI / 3;
				BlockPos pos = BlockPos.containing(e.getX() + Math.cos(ang) * 2, e.getY(), e.getZ() + Math.sin(ang) * 2);
				Wolf wolf = EntityTypes.WOLF.spawn(a.level(), pos, EntitySpawnReason.MOB_SUMMONED);
				if (wolf != null && owner != null) {
					wolf.tame(owner);
				}
			}
			Fx.particles(e, ParticleTypes.HEART, 10, 0.1);
		}
	};

	public static final Brew BEE_GUARD = new Brew("bee_guard", 0xf7b52a, sec(60),
		"Bodyguard Swarm: eight bees follow you around and sting anything that attacks you, or any monster nearby.") {
		@Override
		public void start(Active a) {
			List<Bee> bees = new ArrayList<>();
			LivingEntity e = a.entity;
			for (int i = 0; i < 8; i++) {
				Bee bee = EntityTypes.BEE.spawn(a.level(), e.blockPosition().above(2), EntitySpawnReason.MOB_SUMMONED);
				if (bee != null) {
					bees.add(bee);
				}
			}
			a.state = bees;
			a.onCleanup(() -> bees.forEach(b -> {
				if (b.isAlive()) {
					Fx.particles(b, ParticleTypes.POOF, 4, 0.02);
					b.discard();
				}
			}));
		}

		@Override
		@SuppressWarnings("unchecked")
		public void tick(Active a) {
			if (!a.every(10)) {
				return;
			}
			LivingEntity e = a.entity;
			LivingEntity target = e.getLastHurtByMob();
			if (target == null || !target.isAlive() || target.distanceToSqr(e) > 32 * 32) {
				List<LivingEntity> enemies = Fx.nearby(e, 16, o -> o instanceof Enemy);
				target = enemies.isEmpty() ? null : enemies.get(0);
			}
			for (Bee bee : (List<Bee>) a.state) {
				if (!bee.isAlive()) {
					continue;
				}
				if (target != null && target != e) {
					bee.setTarget(target);
					bee.setPersistentAngerTarget(EntityReference.of(target));
					bee.startPersistentAngerTimer();
				} else {
					bee.setTarget(null);
					if (bee.distanceToSqr(e) > 16) {
						bee.getNavigation().moveTo(e.getX(), e.getY() + 1.5, e.getZ(), 1.2);
					}
				}
			}
		}
	};

	public static final Brew LEASH = new Brew("leash", 0x8f6d43, 1,
		"Leash Everything: every mob within nine blocks is now on a leash, held by you. Yes, that one too.") {
		@Override
		public void start(Active a) {
			LivingEntity holder = a.source instanceof LivingEntity l ? l : a.entity;
			int n = 0;
			for (LivingEntity o : Fx.nearby(holder, 9, o -> o instanceof Mob)) {
				Mob m = (Mob) o;
				if (!m.isLeashed()) {
					m.setLeashedTo(holder, true);
					n++;
				}
			}
			if (holder instanceof ServerPlayer p) {
				p.sendOverlayMessage(Component.literal("§eYou now have " + n + " pets."));
			}
		}
	};

	public static final Brew DINNERBONE = new Brew("dinnerbone", 0xd8d8d8, 1,
		"Dinnerbone: every mob within 32 blocks is renamed Dinnerbone, and flips upside down. Some sheep become jeb_.") {
		@Override
		public void start(Active a) {
			int n = 0;
			for (LivingEntity o : Fx.nearby(a.entity, 32, o -> o instanceof Mob)) {
				String name = o instanceof Sheep && o.getRandom().nextInt(3) == 0 ? "jeb_" : "Dinnerbone";
				o.setCustomName(Component.literal(name));
				n++;
			}
			a.say("§7Renamed " + n + " mobs.");
		}
	};

	public static final Brew RIDE_ANYTHING = new Brew("ride_anything", 0x8b5a2b, sec(120),
		"Ride Anything: right-click any mob to climb on. Creepers, ghasts, the Warden...") {
		@Override
		public boolean useEntity(Active a, Entity target) {
			if (target == a.entity || a.entity.isPassenger() || target.isPassengerOfSameVehicle(a.entity)) {
				return false;
			}
			return a.entity.startRiding(target, true, true);
		}
	};

	public static final Brew BULLSEYE = new Brew("bullseye", 0xe0312f, sec(30),
		"Bullseye: every monster within 48 blocks wants you, specifically, dead.") {
		@Override
		public void start(Active a) {
			Fx.effect(a.entity, MobEffects.GLOWING, a.duration, 0);
		}

		@Override
		public void tick(Active a) {
			if (a.every(10) && !Fx.isCreativeOrSpectator(a.entity)) {
				for (LivingEntity o : Fx.nearby(a.entity, 48, o -> o instanceof Enemy && o instanceof Mob)) {
					((Mob) o).setTarget(a.entity);
				}
			}
		}
	};

	public static final Brew PARANOIA = new Brew("paranoia", 0x6c6c6c, sec(45),
		"Paranoia: every mob within 32 blocks stops what it's doing and stares at you. Silently.") {
		@Override
		public void tick(Active a) {
			LivingEntity e = a.entity;
			for (LivingEntity o : Fx.nearby(e, 32, o -> o instanceof Mob)) {
				Mob m = (Mob) o;
				m.getNavigation().stop();
				m.getLookControl().setLookAt(e, 360, 360);
				m.setYBodyRot(m.getYHeadRot());
			}
			if (a.every(sec(8))) {
				String[] lines = {"§7They're watching.", "§7Don't turn around.", "§7Why are they all looking at you?", "§7...", "§7It's fine. Everything is fine."};
				a.say(lines[e.getRandom().nextInt(lines.length)]);
				if (e instanceof ServerPlayer p) {
					p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.AMBIENT_CAVE, p.getSoundSource(), 1, 1);
				}
			}
		}
	};

	public static final Brew EAGLE_EYE = new Brew("eagle_eye", 0xb07b3e, sec(60),
		"Eagle Eye: every living thing within 128 blocks glows through walls.") {
		@Override
		public void start(Active a) {
			Fx.effect(a.entity, MobEffects.NIGHT_VISION, a.duration, 0);
		}

		@Override
		public void tick(Active a) {
			if (a.every(100)) {
				for (LivingEntity o : Fx.nearby(a.entity, 128)) {
					Fx.effect(o, MobEffects.GLOWING, 110, 0);
				}
			}
		}
	};

	public static final Brew HALLOWEEN = new Brew("halloween", 0xff8c1a, sec(60),
		"Happy Halloween: it becomes midnight, every mob nearby puts on a pumpkin, and the bats come out.") {
		@Override
		public void start(Active a) {
			ServerLevel level = a.level();
			level.dimensionType().defaultClock().ifPresent(clock -> level.getServer().clockManager().moveToTimeMarker(clock, ClockTimeMarkers.MIDNIGHT));
			LivingEntity e = a.entity;
			for (LivingEntity o : Fx.nearby(e, 32, o -> o instanceof Mob)) {
				Mob m = (Mob) o;
				if (m.getItemBySlot(EquipmentSlot.HEAD).isEmpty()) {
					m.setItemSlot(EquipmentSlot.HEAD, new ItemStack(m.getRandom().nextBoolean() ? Items.CARVED_PUMPKIN : Items.JACK_O_LANTERN));
					m.setDropChance(EquipmentSlot.HEAD, 0);
				}
			}
			for (int i = 0; i < 10; i++) {
				EntityTypes.BAT.spawn(level, e.blockPosition().above(2), EntitySpawnReason.MOB_SUMMONED);
			}
			Fx.sound(e, SoundEvents.WITCH_CELEBRATE, 2, 0.7f);
			a.say("§6§lHappy Halloween!");
		}

		@Override
		public void tick(Active a) {
			LivingEntity e = a.entity;
			if (a.every(10)) {
				Fx.particles(a.level(), ParticleTypes.SOUL, e.position().add(0, 1, 0), 3, 3, 0.02);
			}
			if (a.every(sec(10))) {
				for (LivingEntity o : Fx.nearby(e, 32, o -> o instanceof Player)) {
					Fx.effect(o, MobEffects.DARKNESS, sec(3), 0);
				}
				e.level().playSound(null, e.getX(), e.getY(), e.getZ(), SoundEvents.AMBIENT_CAVE, e.getSoundSource(), 2, 0.8f);
			}
		}
	};

	// "Happy Birthday", as MIDI notes and lengths in sixteenths.
	private static final int[] SONG_NOTES = {
		67, 67, 69, 67, 72, 71,
		67, 67, 69, 67, 74, 72,
		67, 67, 79, 76, 72, 71, 69,
		77, 77, 76, 72, 74, 72};
	private static final int[] SONG_LENGTHS = {
		3, 1, 4, 4, 4, 8,
		3, 1, 4, 4, 4, 8,
		3, 1, 4, 4, 4, 4, 8,
		3, 1, 4, 4, 4, 8};

	public static final Brew BIRTHDAY = new Brew("birthday", 0xf7e2c6, sec(10.5),
		"Happy Birthday: a note block band plays you the song, with fireworks. Then you get a cake.") {
		@Override
		public void start(Active a) {
			int tick = 0;
			int[] at = new int[SONG_NOTES.length];
			for (int i = 0; i < SONG_NOTES.length; i++) {
				at[i] = tick;
				tick += SONG_LENGTHS[i] * 2;
			}
			a.state = at;
		}

		@Override
		public void tick(Active a) {
			int[] at = (int[]) a.state;
			LivingEntity e = a.entity;
			for (int i = 0; i < at.length; i++) {
				if (at[i] == a.age) {
					float pitch = (float) Math.pow(2, (SONG_NOTES[i] - 56 - 12) / 12.0);
					e.level().playSound(null, e.getX(), e.getY(), e.getZ(), SoundEvents.NOTE_BLOCK_HARP, e.getSoundSource(), 2, pitch);
					e.level().playSound(null, e.getX(), e.getY(), e.getZ(), SoundEvents.NOTE_BLOCK_BELL, e.getSoundSource(), 0.6f, pitch);
					Fx.particles(a.level(), ParticleTypes.NOTE, e.getEyePosition().add(0, 0.8, 0), 1, 0.3, 1);
				}
			}
			if (a.age % 40 == 20) {
				RandomSource r = e.getRandom();
				Mayhem.burst(a.level(), e.position().add(r.nextInt(9) - 4, 4 + r.nextInt(3), r.nextInt(9) - 4), e);
			}
		}

		@Override
		public void end(Active a) {
			BlockPos feet = a.entity.blockPosition();
			ServerLevel level = a.level();
			for (Direction d : Direction.Plane.HORIZONTAL) {
				BlockPos pos = feet.relative(d);
				if (level.getBlockState(pos).canBeReplaced() && level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)) {
					level.setBlock(pos, Blocks.CANDLE_CAKE.defaultBlockState().setValue(net.minecraft.world.level.block.CandleCakeBlock.LIT, true), 3);
					return;
				}
			}
		}
	};

	private static final List<EntityType<? extends Mob>> SPAWNER_POOL = List.of(
		EntityTypes.ZOMBIE, EntityTypes.SKELETON, EntityTypes.SPIDER, EntityTypes.CREEPER, EntityTypes.WITCH, EntityTypes.CAVE_SPIDER,
		EntityTypes.HUSK, EntityTypes.STRAY, EntityTypes.BOGGED, EntityTypes.SLIME, EntityTypes.ENDERMAN, EntityTypes.PILLAGER,
		EntityTypes.VINDICATOR, EntityTypes.BLAZE, EntityTypes.BREEZE, EntityTypes.SILVERFISH);

	public static final Brew SPAWNER = new Brew("spawner", 0x1f3a52, sec(30),
		"Monster Spawner: you are one. A random monster appears near you every two seconds.") {
		@Override
		public void tick(Active a) {
			LivingEntity e = a.entity;
			Fx.particles(a.level(), ParticleTypes.FLAME, e.position().add(0, 1, 0), 2, 0.4, 0.01);
			if (!a.every(40)) {
				return;
			}
			RandomSource r = e.getRandom();
			for (int tries = 0; tries < 10; tries++) {
				BlockPos pos = e.blockPosition().offset(r.nextInt(9) - 4, r.nextInt(3) - 1, r.nextInt(9) - 4);
				if (pos.closerThan(e.blockPosition(), 2) || !a.level().getBlockState(pos).isAir() || !a.level().getBlockState(pos.above()).isAir()
					|| !a.level().getBlockState(pos.below()).isFaceSturdy(a.level(), pos.below(), Direction.UP)) {
					continue;
				}
				EntityType<? extends Mob> type = SPAWNER_POOL.get(r.nextInt(SPAWNER_POOL.size()));
				Mob m = type.spawn(a.level(), pos, EntitySpawnReason.SPAWNER);
				if (m != null) {
					m.spawnAnim();
					a.level().levelEvent(2004, pos, 0);
				}
				return;
			}
		}
	};

	public static final Brew ECHOLOCATION = new Brew("echolocation", 0x0f6a73, sec(60),
		"Echolocation: you're blind, but every few seconds you click and see every creature within 48 blocks through the walls.") {
		@Override
		public void start(Active a) {
			if (a.entity instanceof Player) {
				Fx.effect(a.entity, MobEffects.BLINDNESS, a.duration, 0);
				a.onCleanup(() -> a.entity.removeEffect(MobEffects.BLINDNESS));
			}
		}

		@Override
		public void tick(Active a) {
			if (!a.every(40)) {
				return;
			}
			LivingEntity e = a.entity;
			Fx.sound(e, SoundEvents.SCULK_CLICKING, 1.5f, 1);
			for (LivingEntity o : Fx.nearby(e, 48)) {
				Fx.effect(o, MobEffects.GLOWING, 25, 0);
			}
			for (int i = 0; i < 16; i++) {
				double ang = i * Math.PI / 8;
				Fx.particles(a.level(), ParticleTypes.SCULK_CHARGE_POP, e.position().add(Math.cos(ang) * 1.5, 1, Math.sin(ang) * 1.5), 1, 0, 0);
			}
		}
	};

	public static final Brew SHRIEK = new Brew("shriek", 0x052a32, 1,
		"Shriek: you let out a sculk shriek. Something answers.") {
		@Override
		public void start(Active a) {
			LivingEntity e = a.entity;
			ServerLevel level = a.level();
			Fx.sound(e, SoundEvents.SCULK_SHRIEKER_SHRIEK, 3, 1);
			for (int i = 0; i < 5; i++) {
				level.sendParticles(new ShriekParticleOption(i * 5), e.getX(), e.getY() + 0.5, e.getZ(), 1, 0, 0, 0, 0);
			}
			for (LivingEntity o : Fx.nearby(e, 40, o -> o instanceof Player)) {
				Fx.effect(o, MobEffects.DARKNESS, sec(12), 0);
			}
			if (e instanceof Player) {
				Fx.effect(e, MobEffects.DARKNESS, sec(12), 0);
			}
			RandomSource r = e.getRandom();
			for (int tries = 0; tries < 20; tries++) {
				BlockPos pos = e.blockPosition().offset(r.nextInt(11) - 5, r.nextInt(5) - 2, r.nextInt(11) - 5);
				if (pos.closerThan(e.blockPosition(), 3) || !level.getBlockState(pos).isAir()
					|| !level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)) {
					continue;
				}
				Warden w = EntityTypes.WARDEN.spawn(level, pos, EntitySpawnReason.TRIGGERED);
				if (w != null) {
					w.increaseAngerAt(e, 80, false);
				}
				return;
			}
		}
	};

	public static final Brew ZERO_G = new Brew("zero_g", 0x9a6f9a, sec(30),
		"Zero-G Zone: everything within 16 blocks of you floats off into the sky. Except you.") {
		@Override
		public void tick(Active a) {
			if (a.every(20)) {
				for (LivingEntity o : Fx.nearby(a.entity, 16)) {
					Fx.effect(o, MobEffects.LEVITATION, 30, 1);
				}
			}
		}
	};

	public static final Brew MIDAS = new Brew("midas", 0xffd700, sec(60),
		"Midas Touch: anything you hit turns into solid gold, and so does the ground under your feet. Your food too, sadly.") {
		@Override
		public void start(Active a) {
			if (a.entity instanceof Player p) {
				var inv = p.getInventory();
				for (int i = 0; i < inv.getContainerSize(); i++) {
					ItemStack s = inv.getItem(i);
					if (s.has(DataComponents.FOOD) && !s.is(Items.GOLDEN_APPLE) && !s.is(Items.ENCHANTED_GOLDEN_APPLE) && !s.is(Items.GOLDEN_CARROT)) {
						inv.setItem(i, new ItemStack(Items.GOLD_NUGGET, s.getCount()));
					}
				}
			}
			Fx.sound(a.entity, SoundEvents.PLAYER_LEVELUP, 1, 1.6f);
		}

		@Override
		public void tick(Active a) {
			LivingEntity e = a.entity;
			if (!e.onGround()) {
				return;
			}
			ServerLevel level = a.level();
			BlockPos below = Fx.feet(e).below();
			BlockState state = level.getBlockState(below);
			if (!state.isAir() && !state.is(Blocks.GOLD_BLOCK) && state.isCollisionShapeFullBlock(level, below) && state.getDestroySpeed(level, below) >= 0) {
				TempBlocks.place(level, below, Blocks.GOLD_BLOCK.defaultBlockState(), sec(10));
			}
		}

		@Override
		public void attack(Active a, Entity target) {
			ServerLevel level = a.level();
			if (target instanceof Player p) {
				Fx.effect(p, MobEffects.SLOWNESS, sec(3), 255);
				Fx.particles(p, ParticleTypes.WAX_ON, 20, 0.5);
				return;
			}
			if (!(target instanceof LivingEntity) || Fx.isBoss(target)) {
				return;
			}
			AABB box = target.getBoundingBox();
			for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(box.minX + 0.1, box.minY + 0.1, box.minZ + 0.1),
				BlockPos.containing(box.maxX - 0.1, box.maxY - 0.1, box.maxZ - 0.1))) {
				if (level.getBlockState(pos).canBeReplaced()) {
					level.setBlock(pos, Blocks.GOLD_BLOCK.defaultBlockState(), 3);
				}
			}
			Fx.particles(target, ParticleTypes.WAX_ON, 30, 0.5);
			Fx.sound(target, SoundEvents.AMETHYST_BLOCK_CHIME, 1.5f, 0.6f);
			target.discard();
		}
	};

	public static final Brew DEATH_AURA = new Brew("death_aura", 0x1a1a1a, sec(30),
		"Death Aura: everything within six blocks withers, and flowers you walk past turn into wither roses.") {
		@Override
		public void tick(Active a) {
			LivingEntity e = a.entity;
			if (a.every(5)) {
				Fx.particles(a.level(), ParticleTypes.LARGE_SMOKE, e.position().add(0, 0.5, 0), 3, 1.5, 0.01);
			}
			if (a.every(20)) {
				for (LivingEntity o : Fx.nearby(e, 6)) {
					Fx.effect(o, MobEffects.WITHER, 40, 1);
				}
			}
			BlockPos feet = Fx.feet(e);
			for (BlockPos pos : BlockPos.betweenClosed(feet.offset(-1, 0, -1), feet.offset(1, 0, 1))) {
				BlockState state = a.level().getBlockState(pos);
				if (state.is(BlockTags.SMALL_FLOWERS) && !state.is(Blocks.WITHER_ROSE)) {
					a.level().setBlock(pos, Blocks.WITHER_ROSE.defaultBlockState(), 3);
				}
			}
		}
	};

	private static Brew stench(String id, int color, String description, double radius, int poison) {
		return new Brew(id, color, sec(60), description) {
			@Override
			public void tick(Active a) {
				if (!a.every(10)) {
					return;
				}
				LivingEntity e = a.entity;
				a.level().sendParticles(ParticleTypes.NOXIOUS_GAS, e.getX(), e.getY() + 1, e.getZ(), (int) radius, radius / 3, 0.6, radius / 3, 0.01);
				for (LivingEntity o : Fx.nearby(e, radius)) {
					Fx.effect(o, MobEffects.NAUSEA, 100, 0);
					Fx.effect(o, MobEffects.POISON, 60, poison);
					if (o instanceof Mob m) {
						Vec3 away = o.position().subtract(e.position()).normalize().scale(8);
						m.getNavigation().moveTo(o.getX() + away.x, o.getY(), o.getZ() + away.z, 1.5);
					}
				}
			}
		};
	}

	public static final Brew STENCH = stench("stench", 0xd9d24a,
		"Stench: you smell like rotten eggs. Anything within six blocks gets nauseous, poisoned, and runs away.", 6, 0);
	public static final Brew TOXIC_STENCH = stench("toxic_stench", 0xb8c22b,
		"Toxic Stench: like sulfur, but potent. Twelve blocks of choking yellow cloud.", 12, 1);

	public static final Brew SNOW_GOLEM = new Brew("snow_golem", 0xf5ffff, sec(60),
		"Snow Golem: you leave a trail of snow and pelt every monster in sight with snowballs.") {
		@Override
		public void tick(Active a) {
			LivingEntity e = a.entity;
			ServerLevel level = a.level();
			BlockPos feet = Fx.feet(e);
			if (level.getBlockState(feet).isAir() && level.getBlockState(feet.below()).isFaceSturdy(level, feet.below(), Direction.UP)) {
				level.setBlock(feet, Blocks.SNOW.defaultBlockState(), 3);
			}
			if (!a.every(8)) {
				return;
			}
			List<LivingEntity> enemies = Fx.nearby(e, 16, o -> o instanceof Enemy);
			if (enemies.isEmpty()) {
				return;
			}
			LivingEntity t = enemies.get(e.getRandom().nextInt(enemies.size()));
			Snowball ball = new Snowball(level, e, new ItemStack(Items.SNOWBALL));
			Vec3 from = e.getEyePosition();
			ball.setPos(from.x, from.y, from.z);
			Vec3 to = t.getEyePosition().subtract(from);
			ball.shoot(to.x, to.y + to.horizontalDistance() * 0.15, to.z, 1.6f, 1);
			level.addFreshEntity(ball);
			Fx.sound(e, SoundEvents.SNOW_GOLEM_SHOOT, 1, 1);
		}
	};

	public static final Brew FROZONE = new Brew("frozone", 0x74b4f0, sec(60),
		"Frozone: water freezes under your feet, and anything you hit is frozen solid in a block of ice.") {
		@Override
		public void tick(Active a) {
			LivingEntity e = a.entity;
			ServerLevel level = a.level();
			BlockPos below = Fx.feet(e).below();
			int r = 4;
			for (BlockPos pos : BlockPos.betweenClosed(below.offset(-r, -1, -r), below.offset(r, 0, r))) {
				if (pos.distSqr(below) > r * r) {
					continue;
				}
				if (level.getFluidState(pos).is(Fluids.WATER) && level.getBlockState(pos).is(Blocks.WATER) && level.getBlockState(pos.above()).isAir()) {
					level.setBlock(pos, Blocks.FROSTED_ICE.defaultBlockState(), 3);
					level.scheduleTick(pos.immutable(), Blocks.FROSTED_ICE, 60 + e.getRandom().nextInt(60));
				}
			}
			if (a.every(3)) {
				Fx.particles(level, ParticleTypes.SNOWFLAKE, e.position(), 3, 0.4, 0.01);
			}
		}

		@Override
		public void attack(Active a, Entity target) {
			if (!(target instanceof LivingEntity l)) {
				return;
			}
			ServerLevel level = a.level();
			l.setTicksFrozen(400);
			Fx.effect(l, MobEffects.SLOWNESS, sec(5), 255);
			AABB box = l.getBoundingBox().inflate(0.5);
			BlockPos min = BlockPos.containing(box.minX, box.minY, box.minZ).offset(-1, 0, -1);
			BlockPos max = BlockPos.containing(box.maxX, box.maxY, box.maxZ).offset(1, 1, 1);
			for (BlockPos pos : BlockPos.betweenClosed(min, max)) {
				boolean shell = pos.getX() == min.getX() || pos.getX() == max.getX() || pos.getZ() == min.getZ() || pos.getZ() == max.getZ() || pos.getY() == max.getY();
				if (shell && level.getBlockState(pos).isAir()) {
					TempBlocks.place(level, pos, Blocks.ICE.defaultBlockState(), sec(6));
				}
			}
			Fx.sound(l, SoundEvents.PLAYER_HURT_FREEZE, 1.5f, 1);
		}
	};

	public static void register() {
		Brews.register(CELEBRITY, Items.EMERALD);
		Brews.register(LOVE, Items.WHEAT);
		Brews.register(WOLF_PACK, Items.BONE);
		Brews.register(BEE_GUARD, Items.HONEY_BOTTLE, Items.HONEYCOMB);
		Brews.register(LEASH, Items.LEAD);
		Brews.register(DINNERBONE, Items.NAME_TAG);
		Brews.register(RIDE_ANYTHING, Items.SADDLE);
		Brews.register(BULLSEYE, Items.TARGET);
		Brews.register(PARANOIA, Items.OBSERVER);
		Brews.register(EAGLE_EYE, Items.SPYGLASS);
		Brews.register(HALLOWEEN, Items.CARVED_PUMPKIN, Items.JACK_O_LANTERN);
		Brews.register(BIRTHDAY, Items.CAKE);
		Brews.register(SPAWNER, Items.SPAWNER);
		Brews.register(ECHOLOCATION, Items.SCULK_SENSOR, Items.CALIBRATED_SCULK_SENSOR);
		Brews.register(SHRIEK, Items.SCULK_SHRIEKER);
		Brews.register(ZERO_G, Items.SHULKER_SHELL);
		Brews.register(MIDAS, Items.GOLD_BLOCK);
		Brews.register(DEATH_AURA, Items.WITHER_ROSE);
		Brews.register(STENCH, Items.SULFUR);
		Brews.register(TOXIC_STENCH, Items.POTENT_SULFUR);
		Brews.register(SNOW_GOLEM, Items.SNOW_BLOCK);
		Brews.register(FROZONE, Items.BLUE_ICE);
	}
}
