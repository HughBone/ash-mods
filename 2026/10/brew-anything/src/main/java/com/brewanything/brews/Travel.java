package com.brewanything.brews;

import static com.brewanything.Brew.sec;

import com.brewanything.Active;
import com.brewanything.Brew;
import com.brewanything.Brews;
import com.brewanything.Fx;
import com.brewanything.TempBlocks;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.StructureTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.PlayerEnderChestContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.level.block.ScaffoldingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Brews that move you, or move the world around you. */
public final class Travel {
	private Travel() {
	}

	public static final Brew TELEPORTITIS = new Brew("teleportitis", 0x1d6b5c, sec(30),
		"Teleportitis: you blink to a random spot nearby every two seconds, whether you like it or not.") {
		@Override
		public void tick(Active a) {
			if (a.age > 0 && a.every(40)) {
				LivingEntity e = a.entity;
				RandomSource r = e.getRandom();
				for (int i = 0; i < 16; i++) {
					double x = e.getX() + (r.nextDouble() - 0.5) * 32;
					double y = Mth.clamp(e.getY() + r.nextInt(16) - 8, e.level().getMinY(), e.level().getMaxY());
					double z = e.getZ() + (r.nextDouble() - 0.5) * 32;
					if (e.isPassenger()) {
						e.stopRiding();
					}
					if (e.randomTeleport(x, y, z, true, BlockTags.CONSUMABLE_DOES_NOT_TELEPORT_TO)) {
						Fx.sound(e, SoundEvents.ENDERMAN_TELEPORT, 1, 1);
						break;
					}
				}
			}
		}
	};

	public static final Brew SWAP = new Brew("swap", 0x8e5d9e, sec(30),
		"Body Swap: every three seconds you trade places with a random creature within 32 blocks.") {
		@Override
		public void tick(Active a) {
			if (a.age == 0 || !a.every(60)) {
				return;
			}
			LivingEntity e = a.entity;
			List<LivingEntity> others = Fx.nearby(e, 32, o -> !o.isPassenger() && !Fx.isBoss(o));
			if (others.isEmpty()) {
				return;
			}
			LivingEntity o = others.get(e.getRandom().nextInt(others.size()));
			Vec3 mine = e.position();
			Vec3 theirs = o.position();
			e.stopRiding();
			e.teleportTo(theirs.x, theirs.y, theirs.z);
			o.teleportTo(mine.x, mine.y, mine.z);
			Fx.particles(e, ParticleTypes.PORTAL, 30, 0.5);
			Fx.particles(o, ParticleTypes.PORTAL, 30, 0.5);
			Fx.sound(e, SoundEvents.CHORUS_FRUIT_TELEPORT, 1, 1);
			Fx.sound(o, SoundEvents.CHORUS_FRUIT_TELEPORT, 1, 1);
		}
	};

	public static final Brew EYE_OF_ENDER = new Brew("eye_of_ender", 0x2e8b57, sec(60),
		"Eye of Ender: you ARE the eye. You fly through the sky to the nearest stronghold.") {
		@Override
		public void start(Active a) {
			LivingEntity e = a.entity;
			BlockPos target = a.level().findNearestMapStructure(StructureTags.EYE_OF_ENDER_LOCATED, e.blockPosition(), 100, false);
			if (target == null) {
				a.say("§5The eye shatters. There's nothing to find here.");
				Fx.sound(e, SoundEvents.GLASS_BREAK, 1, 0.6f);
				a.finish();
				return;
			}
			a.state = target;
			Fx.sound(e, SoundEvents.ENDER_EYE_LAUNCH, 2, 0.8f);
		}

		@Override
		public void tick(Active a) {
			if (!(a.state instanceof BlockPos target)) {
				return;
			}
			LivingEntity e = a.entity;
			ServerLevel level = a.level();
			Vec3 flat = new Vec3(target.getX() + 0.5 - e.getX(), 0, target.getZ() + 0.5 - e.getZ());
			double dist = flat.length();
			e.resetFallDistance();
			if (dist < 6 || a.remaining() <= 1) {
				int x = target.getX();
				int z = target.getZ();
				level.getChunk(x >> 4, z >> 4);
				int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
				e.stopRiding();
				e.teleportTo(x + 0.5, y + 0.1, z + 0.5);
				Fx.velocity(e, Vec3.ZERO);
				Fx.effect(e, MobEffects.SLOW_FALLING, sec(5), 0);
				Fx.sound(e, SoundEvents.END_PORTAL_SPAWN, 1, 1);
				a.say("§2The stronghold is right beneath your feet.");
				a.state = null;
				a.finish();
				return;
			}
			double cruise = Math.max(level.getSeaLevel() + 70, Math.min(e.getY(), level.getMaxY() - 10));
			double vy = Mth.clamp((cruise - e.getY()) * 0.1, -1, 1);
			Vec3 v = flat.normalize().scale(Math.min(2.5, dist * 0.2 + 0.3)).add(0, vy, 0);
			Fx.velocity(e, v);
			Fx.particles(level, ParticleTypes.PORTAL, e.position(), 10, 0.3, 0.5);
			if (a.every(20)) {
				a.say("§2" + (int) dist + " blocks to go");
			}
		}
	};

	public static final Brew LOST = new Brew("lost", 0xe8dcb5, 1,
		"Lost: you're dropped somewhere between 2,000 and 8,000 blocks away. Good luck getting home.") {
		@Override
		public void start(Active a) {
			LivingEntity e = a.entity;
			ServerLevel level = a.level();
			if (level.dimensionType().hasCeiling()) {
				a.say("§7The map is blank. It doesn't work down here.");
				return;
			}
			RandomSource r = e.getRandom();
			double angle = r.nextDouble() * Math.PI * 2;
			double dist = 2000 + r.nextDouble() * 6000;
			int x = Mth.floor(e.getX() + Math.cos(angle) * dist);
			int z = Mth.floor(e.getZ() + Math.sin(angle) * dist);
			level.getChunk(x >> 4, z >> 4);
			int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
			e.stopRiding();
			if (e instanceof ServerPlayer p) {
				p.teleportTo(level, x + 0.5, y + 40, z + 0.5, Set.of(), p.getYRot(), p.getXRot(), true);
			} else {
				e.teleportTo(x + 0.5, y + 40, z + 0.5);
			}
			Fx.effect(e, MobEffects.SLOW_FALLING, sec(40), 0);
			a.say("§eYou are " + (int) dist + " blocks from where you were.");
		}
	};

	public static final Brew RETURN = new Brew("return", 0x2b8078, 1,
		"Return to Sender: you're teleported to where you last died. Even across dimensions.") {
		@Override
		public void start(Active a) {
			if (!(a.entity instanceof ServerPlayer p)) {
				return;
			}
			Optional<GlobalPos> death = p.getLastDeathLocation();
			ServerLevel level = death.map(d -> p.level().getServer().getLevel(d.dimension())).orElse(null);
			if (death.isEmpty() || level == null) {
				a.say("§7You've never died. Lucky you.");
				return;
			}
			BlockPos pos = death.get().pos();
			p.stopRiding();
			p.teleportTo(level, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, Set.of(), p.getYRot(), p.getXRot(), true);
			Fx.sound(p, SoundEvents.PORTAL_TRAVEL, 0.4f, 1.5f);
		}
	};

	public static final Brew TIMELAPSE = new Brew("timelapse", 0xf2c14e, sec(20),
		"Time-lapse: time runs 72 times faster for 20 seconds. Watch a whole day go by.") {
		@Override
		public void start(Active a) {
			ServerLevel level = a.level();
			level.dimensionType().defaultClock().ifPresent(clock -> {
				var clocks = level.getServer().clockManager();
				clocks.setRate(clock, 72);
				a.onCleanup(() -> clocks.setRate(clock, 1));
			});
		}
	};

	public static final Brew NETHER_PORTAL = new Brew("nether_portal", 0x5b2a8a, 1,
		"A lit Nether portal materializes around you. You're already standing in it.") {
		@Override
		public void start(Active a) {
			LivingEntity e = a.entity;
			ServerLevel level = a.level();
			Direction facing = e.getDirection();
			Direction.Axis axis = facing.getAxis() == Direction.Axis.Z ? Direction.Axis.X : Direction.Axis.Z;
			Direction along = axis == Direction.Axis.X ? Direction.EAST : Direction.SOUTH;
			BlockPos base = Fx.feet(e);
			for (int w = -1; w <= 2; w++) {
				for (int h = -1; h <= 3; h++) {
					BlockPos pos = base.relative(along, w).above(h);
					if (level.getBlockState(pos).getDestroySpeed(level, pos) < 0 || level.getBlockEntity(pos) != null) {
						continue;
					}
					boolean frame = w == -1 || w == 2 || h == -1 || h == 3;
					if (frame) {
						level.setBlock(pos, Blocks.OBSIDIAN.defaultBlockState(), Block.UPDATE_CLIENTS);
					}
				}
			}
			for (int w = 0; w <= 1; w++) {
				for (int h = 0; h <= 2; h++) {
					BlockPos pos = base.relative(along, w).above(h);
					if (level.getBlockState(pos).getDestroySpeed(level, pos) < 0 || level.getBlockEntity(pos) != null) {
						continue;
					}
					level.setBlock(pos, Blocks.NETHER_PORTAL.defaultBlockState().setValue(NetherPortalBlock.AXIS, axis),
						Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
				}
			}
			Fx.sound(e, SoundEvents.PORTAL_TRIGGER, 1, 1);
		}
	};

	public static final Brew END_PORTAL = new Brew("end_portal", 0x0f1a2b, 1,
		"The floor under you turns into an End portal for five seconds. Bon voyage.") {
		@Override
		public void start(Active a) {
			LivingEntity e = a.entity;
			ServerLevel level = a.level();
			BlockPos below = Fx.feet(e).below();
			for (BlockPos pos : BlockPos.betweenClosed(below.offset(-1, 0, -1), below.offset(1, 0, 1))) {
				if (level.getBlockState(pos).getDestroySpeed(level, pos) >= 0) {
					TempBlocks.place(level, pos.immutable(), Blocks.END_PORTAL.defaultBlockState(), sec(5));
				}
			}
			Fx.sound(e, SoundEvents.END_PORTAL_SPAWN, 1, 1);
		}
	};

	public static final Brew NERD_POLE = new Brew("nerd_pole", 0xd9b56b, sec(4),
		"Nerd Pole: a scaffolding tower shoots up beneath you, carrying you 25 blocks into the air.") {
		@Override
		public void start(Active a) {
			a.multiply(Attributes.FALL_DAMAGE_MULTIPLIER, 0);
		}

		@Override
		public void tick(Active a) {
			if (!a.every(3)) {
				return;
			}
			LivingEntity e = a.entity;
			ServerLevel level = a.level();
			BlockPos feet = Fx.feet(e);
			if (!level.getBlockState(feet.above(2)).canBeReplaced() || !level.getBlockState(feet).canBeReplaced()) {
				a.finish();
				return;
			}
			e.stopRiding();
			e.teleportTo(e.getX(), feet.getY() + 1, e.getZ());
			level.setBlock(feet, Blocks.SCAFFOLDING.defaultBlockState().setValue(ScaffoldingBlock.DISTANCE, 0), 3);
			Fx.sound(e, SoundEvents.SCAFFOLDING_PLACE, 1, 1);
		}
	};

	public static final Brew ICE_ROAD = new Brew("ice_road", 0x9cd3ff, sec(30),
		"Ice Road: you're put in a boat, and blue ice paves itself under you wherever you steer. Even on land.") {
		@Override
		public void start(Active a) {
			LivingEntity e = a.entity;
			EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getValue(BuiltInRegistries.ITEM.getKey(a.ingredient.getItem()));
			Entity boat = type == null ? null : type.create(a.level(), EntitySpawnReason.TRIGGERED);
			if (boat != null) {
				boat.snapTo(e.getX(), e.getY(), e.getZ(), e.getYRot(), 0);
				a.level().addFreshEntity(boat);
				e.stopRiding();
				e.startRiding(boat, true, true);
			}
		}

		@Override
		public void tick(Active a) {
			LivingEntity e = a.entity;
			Entity base = e.getVehicle() != null ? e.getVehicle() : e;
			ServerLevel level = a.level();
			BlockPos below = BlockPos.containing(base.getX(), base.getY() - 0.3, base.getZ());
			for (BlockPos pos : BlockPos.betweenClosed(below.offset(-1, 0, -1), below.offset(1, 0, 1))) {
				BlockState state = level.getBlockState(pos);
				if (!state.isAir() && state.isCollisionShapeFullBlock(level, pos) && state.getDestroySpeed(level, pos) >= 0 && !state.is(Blocks.BLUE_ICE)) {
					TempBlocks.place(level, pos.immutable(), Blocks.BLUE_ICE.defaultBlockState(), sec(15));
				} else if (state.is(Blocks.WATER) && level.getFluidState(pos).isSource()) {
					TempBlocks.place(level, pos.immutable(), Blocks.BLUE_ICE.defaultBlockState(), sec(15));
				}
			}
		}
	};

	public static final Brew CHOO_CHOO = new Brew("choo_choo", 0x5c5c5c, sec(20),
		"Choo Choo: you're a steam locomotive. Full speed ahead, no brakes, and anything in your way gets flattened.") {
		@Override
		public void start(Active a) {
			a.add(Attributes.STEP_HEIGHT, 1.5);
			a.add(Attributes.KNOCKBACK_RESISTANCE, 1);
			whistle(a.entity);
		}

		@Override
		public void tick(Active a) {
			LivingEntity e = a.entity;
			if (e.isPassenger()) {
				return;
			}
			Vec3 dir = Fx.horizontalLook(e);
			double vy = e.onGround() ? 0 : (e instanceof Player ? -0.5 : e.getDeltaMovement().y);
			Fx.velocity(e, dir.scale(0.75).add(0, vy, 0));
			if (a.every(2)) {
				Fx.particles(a.level(), ParticleTypes.CAMPFIRE_COSY_SMOKE, e.getEyePosition().add(0, 0.8, 0), 1, 0.1, 0.03);
			}
			for (LivingEntity o : e.level().getEntitiesOfClass(LivingEntity.class, e.getBoundingBox().inflate(0.5).move(dir),
				o -> o != e && o.isAlive() && o.hurtTime == 0)) {
				o.hurtServer(a.level(), Body.attack(e), 5);
				Vec3 side = new Vec3(-dir.z, 0, dir.x).scale(e.getRandom().nextBoolean() ? 1.5 : -1.5);
				Fx.velocity(o, dir.scale(1.5).add(side).add(0, 0.8, 0));
			}
			if (a.every(sec(5))) {
				whistle(e);
			}
		}

		private void whistle(LivingEntity e) {
			for (float pitch : new float[] {0.75f, 0.94f, 1.12f}) {
				e.level().playSound(null, e.getX(), e.getY(), e.getZ(), SoundEvents.NOTE_BLOCK_DIDGERIDOO, e.getSoundSource(), 2, pitch);
			}
			if (e instanceof Player) {
				((ServerPlayer) e).sendOverlayMessage(net.minecraft.network.chat.Component.literal("§lCHOO CHOO"));
			}
		}
	};

	public static final Brew MOSES = new Brew("moses", 0x2266cc, sec(60),
		"Moses: the sea parts around you. Walk straight down to the ocean floor and the water closes up behind you.") {
		@Override
		public void start(Active a) {
			Map<BlockPos, BlockState> parted = new HashMap<>();
			a.state = parted;
			Fx.effect(a.entity, MobEffects.WATER_BREATHING, a.duration, 0);
			a.onCleanup(() -> {
				for (Map.Entry<BlockPos, BlockState> en : parted.entrySet()) {
					if (a.level().getBlockState(en.getKey()).isAir()) {
						a.level().setBlock(en.getKey(), en.getValue(), 3);
					}
				}
			});
		}

		@Override
		@SuppressWarnings("unchecked")
		public void tick(Active a) {
			if (!a.every(2)) {
				return;
			}
			Map<BlockPos, BlockState> parted = (Map<BlockPos, BlockState>) a.state;
			ServerLevel level = a.level();
			BlockPos c = a.entity.blockPosition();
			int r = 5;
			for (int dx = -r; dx <= r; dx++) {
				for (int dz = -r; dz <= r; dz++) {
					if (dx * dx + dz * dz > r * r) {
						continue;
					}
					for (int dy = -16; dy <= 20; dy++) {
						BlockPos pos = c.offset(dx, dy, dz);
						BlockState state = level.getBlockState(pos);
						if (isSea(state)) {
							parted.putIfAbsent(pos, state);
							level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
						}
					}
				}
			}
			List<BlockPos> close = new ArrayList<>();
			for (BlockPos pos : parted.keySet()) {
				double dx = pos.getX() - c.getX();
				double dz = pos.getZ() - c.getZ();
				if (dx * dx + dz * dz > (r + 1.5) * (r + 1.5) || Math.abs(pos.getY() - c.getY()) > 22) {
					close.add(pos);
				}
			}
			for (BlockPos pos : close) {
				BlockState original = parted.remove(pos);
				if (level.getBlockState(pos).isAir()) {
					level.setBlock(pos, original, 3);
				}
			}
		}

		private boolean isSea(BlockState state) {
			return state.is(Blocks.WATER) || state.is(Blocks.KELP) || state.is(Blocks.KELP_PLANT) || state.is(Blocks.SEAGRASS)
				|| state.is(Blocks.TALL_SEAGRASS) || state.is(Blocks.BUBBLE_COLUMN);
		}
	};

	public static final Brew WATER_WALKER = new Brew("water_walker", 0x3d8a2a, sec(60),
		"Water Walker: lily pads appear under your feet, so you can walk across lakes and oceans.") {
		@Override
		public void tick(Active a) {
			LivingEntity e = a.entity;
			ServerLevel level = a.level();
			BlockPos feet = Fx.feet(e);
			if (e.isInWater() && level.getBlockState(feet.above()).isAir()) {
				Vec3 v = e.getDeltaMovement();
				Fx.velocity(e, new Vec3(v.x, 0.55, v.z));
			}
			for (int dy = 0; dy <= 1; dy++) {
				for (BlockPos pos : BlockPos.betweenClosed(feet.offset(-1, dy, -1), feet.offset(1, dy, 1))) {
					if (level.getBlockState(pos).isAir() && level.getBlockState(pos.below()).is(Blocks.WATER) && level.getFluidState(pos.below()).isSource()) {
						TempBlocks.place(level, pos.immutable(), Blocks.LILY_PAD.defaultBlockState(), sec(4));
					}
				}
			}
		}
	};

	public static final Brew SPIDER_MAN = new Brew("spider_man", 0xdcdcdc, sec(60),
		"Spider-Man: walk up walls, and sneak to fire a web line that yanks you towards whatever you're looking at.") {
		@Override
		public void start(Active a) {
			a.multiply(Attributes.FALL_DAMAGE_MULTIPLIER, 0.2);
		}

		@Override
		public void tick(Active a) {
			LivingEntity e = a.entity;
			if (e.horizontalCollision && !e.isShiftKeyDown()) {
				Vec3 v = e.getDeltaMovement();
				Fx.velocity(e, new Vec3(v.x, 0.3, v.z));
				if (a.every(6)) {
					Fx.sound(e, SoundEvents.SPIDER_STEP, 0.5f, 1);
				}
			}
			boolean sneaking = e.isShiftKeyDown();
			boolean swing = sneaking && !a.flag;
			a.flag = sneaking;
			if (!swing) {
				return;
			}
			Vec3 eye = e.getEyePosition();
			BlockHitResult hit = e.level().clip(new ClipContext(eye, eye.add(e.getLookAngle().scale(48)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, e));
			if (hit.getType() != HitResult.Type.BLOCK) {
				return;
			}
			Vec3 to = hit.getLocation().subtract(eye);
			for (double t = 0; t < to.length(); t += 0.7) {
				Fx.particles(a.level(), ParticleTypes.ITEM_COBWEB, eye.add(to.normalize().scale(t)), 1, 0, 0);
			}
			Fx.velocity(e, to.normalize().scale(Math.min(2.6, to.length() * 0.12 + 0.8)).add(0, 0.35, 0));
			Fx.sound(e, SoundEvents.FISHING_BOBBER_THROW, 1, 0.6f);
		}
	};

	public static final Brew SWAP_SPACE = new Brew("swap_space", 0x143d3a, 1,
		"Swap Space: your inventory and your Ender Chest trade places. Your hotbar stays put.") {
		@Override
		public void start(Active a) {
			if (!(a.entity instanceof Player p)) {
				return;
			}
			PlayerEnderChestContainer chest = p.getEnderChestInventory();
			var inv = p.getInventory();
			for (int i = 0; i < chest.getContainerSize() && 9 + i < 36; i++) {
				ItemStack mine = inv.getItem(9 + i);
				inv.setItem(9 + i, chest.getItem(i));
				chest.setItem(i, mine);
			}
			Fx.sound(p, SoundEvents.ENDER_CHEST_OPEN, 1, 1);
		}
	};

	public static void register() {
		Brews.register(TELEPORTITIS, Items.ENDER_PEARL);
		Brews.register(SWAP, Items.CHORUS_FRUIT, Items.POPPED_CHORUS_FRUIT);
		Brews.register(EYE_OF_ENDER, Items.ENDER_EYE);
		Brews.register(LOST, Items.MAP, Items.FILLED_MAP);
		Brews.register(RETURN, Items.RECOVERY_COMPASS);
		Brews.register(TIMELAPSE, Items.CLOCK);
		Brews.register(NETHER_PORTAL, Items.OBSIDIAN, Items.CRYING_OBSIDIAN);
		Brews.register(END_PORTAL, Items.END_PORTAL_FRAME);
		Brews.register(NERD_POLE, Items.SCAFFOLDING);
		Brews.register(CHOO_CHOO, Items.FURNACE_MINECART);
		Brews.register(MOSES, Items.HEART_OF_THE_SEA);
		Brews.register(WATER_WALKER, Items.LILY_PAD);
		Brews.register(SPIDER_MAN, Items.STRING, Items.COBWEB);
		Brews.register(SWAP_SPACE, Items.ENDER_CHEST);
	}
}
