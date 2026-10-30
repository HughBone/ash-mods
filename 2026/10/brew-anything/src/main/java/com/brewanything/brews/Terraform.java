package com.brewanything.brews;

import static com.brewanything.Brew.sec;

import com.brewanything.Active;
import com.brewanything.Brew;
import com.brewanything.Brews;
import com.brewanything.Fx;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.block.BambooStalkBlock;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BambooLeaves;
import net.minecraft.world.phys.Vec3;

/** Brews that rebuild the world around you, plus a few that rework your inventory. */
public final class Terraform {
	private Terraform() {
	}

	public static final Brew GIANT_TREE = new Brew("giant_tree", 0x4caf50, 1,
		"A colossal tree erupts out of the ground right where you're standing, and you ride it to the top.") {
		@Override
		public void start(Active a) {
			growTree(a.level(), Fx.feet(a.entity), a.ingredient, a.entity);
		}
	};

	public static final Brew HARVEST = new Brew("harvest", 0xc9a227, 1,
		"Harvest Festival: the ground around you turns into a field of fully grown crops.") {
		@Override
		public void start(Active a) {
			ServerLevel level = a.level();
			BlockPos feet = Fx.feet(a.entity);
			RandomSource r = a.entity.getRandom();
			Block[] crops = {Blocks.WHEAT, Blocks.CARROTS, Blocks.POTATOES, Blocks.BEETROOTS};
			int r2 = 6;
			for (int dx = -r2; dx <= r2; dx++) {
				for (int dz = -r2; dz <= r2; dz++) {
					for (int dy = 1; dy >= -2; dy--) {
						BlockPos ground = feet.offset(dx, dy - 1, dz);
						BlockPos above = ground.above();
						BlockState g = level.getBlockState(ground);
						if ((g.is(BlockTags.DIRT) || g.is(Blocks.FARMLAND) || g.is(Blocks.DIRT_PATH)) && level.getBlockState(above).canBeReplaced()
							&& !level.getBlockState(above).liquid()) {
							level.setBlock(ground, Blocks.FARMLAND.defaultBlockState().setValue(FarmlandBlock.MOISTURE, 7), 3);
							CropBlock crop = (CropBlock) crops[r.nextInt(crops.length)];
							level.setBlock(above, crop.getStateForAge(crop.getMaxAge()), 3);
							break;
						}
					}
				}
			}
			Fx.particles(level, ParticleTypes.HAPPY_VILLAGER, a.entity.position(), 60, 5, 0);
			Fx.sound(a.entity, SoundEvents.BONE_MEAL_USE, 1.5f, 0.8f);
		}
	};

	public static final Brew BAMBOO_FOREST = new Brew("bamboo_forest", 0x5c9e31, 1,
		"Bamboo Forest: a dense jungle of bamboo shoots up all around you in an instant.") {
		@Override
		public void start(Active a) {
			ServerLevel level = a.level();
			BlockPos feet = Fx.feet(a.entity);
			RandomSource r = a.entity.getRandom();
			for (int i = 0; i < 140; i++) {
				int dx = r.nextInt(21) - 10;
				int dz = r.nextInt(21) - 10;
				if (Math.abs(dx) <= 1 && Math.abs(dz) <= 1) {
					continue;
				}
				for (int dy = 4; dy >= -4; dy--) {
					BlockPos pos = feet.offset(dx, dy, dz);
					if (level.getBlockState(pos).isAir() && level.getBlockState(pos.below()).is(BlockTags.SUPPORTS_BAMBOO)) {
						int h = 8 + r.nextInt(9);
						for (int y = 0; y < h; y++) {
							BlockPos p = pos.above(y);
							if (!level.getBlockState(p).isAir()) {
								break;
							}
							BambooLeaves leaves = y >= h - 2 ? BambooLeaves.LARGE : y >= h - 4 ? BambooLeaves.SMALL : BambooLeaves.NONE;
							level.setBlock(p, Blocks.BAMBOO.defaultBlockState().setValue(BambooStalkBlock.AGE, 1)
								.setValue(BambooStalkBlock.LEAVES, leaves), Block.UPDATE_CLIENTS);
						}
						break;
					}
				}
			}
			Fx.sound(a.entity, SoundEvents.BAMBOO_PLACE, 2, 0.6f);
		}
	};

	private static final Block[] FLOWERS = {Blocks.POPPY, Blocks.DANDELION, Blocks.BLUE_ORCHID, Blocks.ALLIUM, Blocks.AZURE_BLUET,
		Blocks.RED_TULIP, Blocks.ORANGE_TULIP, Blocks.WHITE_TULIP, Blocks.PINK_TULIP, Blocks.OXEYE_DAISY, Blocks.CORNFLOWER,
		Blocks.LILY_OF_THE_VALLEY};

	public static final Brew FLOWER_POWER = new Brew("flower_power", 0xe8423f, sec(60),
		"Flower Power: flowers bloom in your footsteps, everywhere you walk.") {
		@Override
		public void tick(Active a) {
			ServerLevel level = a.level();
			BlockPos feet = Fx.feet(a.entity);
			RandomSource r = a.entity.getRandom();
			for (BlockPos pos : BlockPos.betweenClosed(feet.offset(-1, 0, -1), feet.offset(1, 0, 1))) {
				if (r.nextInt(5) == 0 && level.getBlockState(pos).isAir() && level.getBlockState(pos.below()).is(BlockTags.DIRT)) {
					level.setBlock(pos, FLOWERS[r.nextInt(FLOWERS.length)].defaultBlockState(), 3);
				}
			}
		}
	};

	public static final Brew FERTILITY = new Brew("fertility", 0xf5f5e9, sec(30),
		"Fertility: you're walking bone meal. Crops, grass and saplings around you grow like crazy.") {
		@Override
		public void tick(Active a) {
			if (!a.every(3)) {
				return;
			}
			ServerLevel level = a.level();
			BlockPos feet = Fx.feet(a.entity);
			RandomSource r = a.entity.getRandom();
			for (int i = 0; i < 5; i++) {
				BlockPos pos = feet.offset(r.nextInt(13) - 6, r.nextInt(5) - 2, r.nextInt(13) - 6);
				if (BoneMealItem.growCrop(new ItemStack(Items.BONE_MEAL), level, pos)) {
					level.levelEvent(1505, pos, 15);
				}
			}
		}
	};

	public static final Brew SCULK_BLOOM = new Brew("sculk_bloom", 0x0b3b44, sec(60),
		"Sculk Bloom: the Deep Dark spreads from your feet. Everywhere you walk turns to sculk.") {
		@Override
		public void tick(Active a) {
			if (!a.every(2)) {
				return;
			}
			ServerLevel level = a.level();
			BlockPos below = Fx.feet(a.entity).below();
			RandomSource r = a.entity.getRandom();
			for (int i = 0; i < 5; i++) {
				BlockPos pos = i == 0 ? below : below.offset(r.nextInt(7) - 3, r.nextInt(3) - 1, r.nextInt(7) - 3);
				BlockState s = level.getBlockState(pos);
				if (!s.isAir() && !s.is(Blocks.SCULK) && s.isCollisionShapeFullBlock(level, pos) && s.getDestroySpeed(level, pos) >= 0
					&& level.getBlockEntity(pos) == null && level.getBlockState(pos.above()).canBeReplaced()) {
					level.setBlock(pos, Blocks.SCULK.defaultBlockState(), 3);
					level.sendParticles(ParticleTypes.SCULK_SOUL, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 1, 0.2, 0, 0.2, 0.02);
				}
			}
			if (a.every(20)) {
				Fx.sound(a.entity, SoundEvents.SCULK_BLOCK_SPREAD, 1, 1);
			}
		}
	};

	public static final Brew HIGH_NOTE = new Brew("high_note", 0xb57edc, 1,
		"High Note: you sing a note so high that every pane of glass within 24 blocks shatters.") {
		@Override
		public void start(Active a) {
			ServerLevel level = a.level();
			BlockPos c = a.entity.blockPosition();
			int r = 24;
			int n = 0;
			for (BlockPos pos : BlockPos.betweenClosed(c.offset(-r, -r, -r), c.offset(r, r, r))) {
				if (pos.distSqr(c) > r * r) {
					continue;
				}
				BlockState s = level.getBlockState(pos);
				if (!s.isAir() && BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath().contains("glass")) {
					level.destroyBlock(pos, false);
					n++;
				}
			}
			for (float pitch : new float[] {1.5f, 1.8f, 2f}) {
				Fx.sound(a.entity, SoundEvents.AMETHYST_BLOCK_CHIME, 3, pitch);
			}
			a.say("§dYou hit a high note. " + n + " blocks of glass shattered.");
		}
	};

	public static final Brew JAIL = new Brew("jail", 0x8c8c8c, 1,
		"Jail: a cage of iron bars slams down around you. Better as a splash potion.") {
		@Override
		public void start(Active a) {
			ServerLevel level = a.level();
			var box = a.entity.getBoundingBox();
			BlockPos min = BlockPos.containing(box.minX, box.minY, box.minZ).offset(-1, 0, -1);
			BlockPos max = BlockPos.containing(box.maxX, box.maxY, box.maxZ).offset(1, 1, 1);
			for (BlockPos pos : BlockPos.betweenClosed(min, max)) {
				boolean wall = pos.getX() == min.getX() || pos.getX() == max.getX() || pos.getZ() == min.getZ() || pos.getZ() == max.getZ() || pos.getY() == max.getY();
				if (wall && level.getBlockState(pos).canBeReplaced()) {
					level.setBlock(pos, Blocks.IRON_BARS.defaultBlockState(), 3);
				}
			}
			Fx.sound(a.entity, SoundEvents.ANVIL_PLACE, 1, 0.7f);
		}
	};

	public static final Brew LIGHTBULB = new Brew("lightbulb", 0xffe27a, sec(120),
		"Walking Lightbulb: you give off light. Real light, the kind that lights up caves.") {
		@Override
		public void tick(Active a) {
			ServerLevel level = a.level();
			BlockPos pos = BlockPos.containing(a.entity.getEyePosition());
			BlockPos last = a.state instanceof BlockPos p ? p : null;
			if (pos.equals(last)) {
				return;
			}
			clear(level, last);
			BlockState here = level.getBlockState(pos);
			if (here.isAir()) {
				level.setBlock(pos, Blocks.LIGHT.defaultBlockState(), 3);
				a.state = pos.immutable();
			} else {
				a.state = null;
			}
		}

		@Override
		public void start(Active a) {
			a.onCleanup(() -> clear(a.level(), a.state instanceof BlockPos p ? p : null));
		}

		private void clear(ServerLevel level, BlockPos pos) {
			if (pos != null && level.getBlockState(pos).is(Blocks.LIGHT)) {
				level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
			}
		}
	};

	public static final Brew PYROMANIAC = new Brew("pyromaniac", 0xff5a1f, sec(20),
		"Pyromaniac: you're fireproof, you leave a trail of fire, and anything you touch catches alight.") {
		@Override
		public void start(Active a) {
			Fx.effect(a.entity, MobEffects.FIRE_RESISTANCE, a.duration + sec(10), 0);
		}

		@Override
		public void tick(Active a) {
			LivingEntity e = a.entity;
			ServerLevel level = a.level();
			e.setRemainingFireTicks(40);
			BlockPos behind = Fx.feet(e).relative(e.getDirection().getOpposite());
			if (level.getBlockState(behind).isAir() && level.getBlockState(behind.below()).isFaceSturdy(level, behind.below(), Direction.UP)) {
				level.setBlock(behind, BaseFireBlock.getState(level, behind), 3);
			}
			for (Entity o : level.getEntities(e, e.getBoundingBox().inflate(0.5))) {
				o.igniteForSeconds(5);
			}
		}
	};

	public static final Brew RAIN_CLOUD = new Brew("rain_cloud", 0x3f76e4, sec(60),
		"Personal Rain Cloud: it rains on you, and only you. Endermen and blazes nearby really don't like it.") {
		@Override
		public void tick(Active a) {
			LivingEntity e = a.entity;
			ServerLevel level = a.level();
			level.sendParticles(ParticleTypes.CLOUD, e.getX(), e.getY() + e.getBbHeight() + 2.5, e.getZ(), 2, 0.8, 0.1, 0.8, 0);
			level.sendParticles(ParticleTypes.FALLING_WATER, e.getX(), e.getY() + e.getBbHeight() + 2.3, e.getZ(), 6, 0.8, 0.1, 0.8, 0);
			e.clearFire();
			if (a.every(10)) {
				for (LivingEntity o : Fx.nearby(e, 4, LivingEntity::isSensitiveToWater)) {
					o.hurtServer(level, e.damageSources().drown(), 1);
				}
				BlockPos feet = Fx.feet(e);
				for (BlockPos pos : BlockPos.betweenClosed(feet.offset(-2, -1, -2), feet.offset(2, 2, 2))) {
					if (level.getBlockState(pos).is(BlockTags.FIRE)) {
						level.removeBlock(pos, false);
					}
				}
			}
		}
	};

	public static final Brew VACUUM = new Brew("vacuum", 0x4a4a4a, sec(30),
		"Vacuum: every dropped item and XP orb within 24 blocks flies straight to you.") {
		@Override
		public void tick(Active a) {
			LivingEntity e = a.entity;
			Vec3 c = e.position().add(0, 0.5, 0);
			for (Entity o : e.level().getEntities(e, e.getBoundingBox().inflate(24), o -> o instanceof ItemEntity || o instanceof ExperienceOrb)) {
				Vec3 to = c.subtract(o.position());
				if (to.lengthSqr() > 1) {
					Fx.velocity(o, to.normalize().scale(Math.min(1.2, 0.3 + to.length() * 0.05)));
				}
			}
		}
	};

	public static final Brew INNER_FURNACE = new Brew("inner_furnace", 0x6b6b6b, 1,
		"Inner Furnace: everything in your inventory that can be smelted, is. You also catch fire.") {
		@Override
		public void start(Active a) {
			LivingEntity e = a.entity;
			e.igniteForSeconds(4);
			Fx.sound(e, SoundEvents.FIRECHARGE_USE, 1, 0.8f);
			if (!(e instanceof Player p)) {
				return;
			}
			ServerLevel level = a.level();
			var inv = p.getInventory();
			int n = 0;
			for (int i = 0; i < inv.getContainerSize(); i++) {
				ItemStack stack = inv.getItem(i);
				if (stack.isEmpty()) {
					continue;
				}
				SingleRecipeInput input = new SingleRecipeInput(stack);
				Optional<RecipeHolder<SmeltingRecipe>> recipe = level.recipeAccess().getRecipeFor(RecipeType.SMELTING, input, level);
				if (recipe.isEmpty()) {
					continue;
				}
				ItemStack out = recipe.get().value().assemble(input);
				int total = out.getCount() * stack.getCount();
				n += stack.getCount();
				out.setCount(Math.min(total, out.getMaxStackSize()));
				int extra = total - out.getCount();
				inv.setItem(i, out);
				while (extra > 0) {
					ItemStack more = out.copyWithCount(Math.min(extra, out.getMaxStackSize()));
					extra -= more.getCount();
					if (!inv.add(more)) {
						p.drop(more, false, net.minecraft.util.Prediction.SERVER_ONLY);
					}
				}
			}
			a.say("§6Smelted " + n + " items.");
		}
	};

	public static final Brew WILD_MAGIC = new Brew("wild_magic", 0xa35cff, 1,
		"Wild Magic: everything you're carrying gets random enchantments up to level X. Curses included. Dirt included.") {
		@Override
		public void start(Active a) {
			LivingEntity e = a.entity;
			List<Holder.Reference<Enchantment>> all = a.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).listElements().toList();
			RandomSource r = e.getRandom();
			int n = 0;
			if (e instanceof Player p) {
				var inv = p.getInventory();
				for (int i = 0; i < inv.getContainerSize(); i++) {
					n += enchantRandomly(inv.getItem(i), all, r) ? 1 : 0;
				}
			} else {
				for (EquipmentSlot slot : EquipmentSlot.values()) {
					n += enchantRandomly(e.getItemBySlot(slot), all, r) ? 1 : 0;
				}
			}
			Fx.sound(e, SoundEvents.ENCHANTMENT_TABLE_USE, 1.5f, 0.7f);
			Fx.particles(e, ParticleTypes.ENCHANT, 80, 1);
			a.say("§5Enchanted " + n + " stacks.");
		}
	};

	static boolean enchantRandomly(ItemStack stack, List<Holder.Reference<Enchantment>> all, RandomSource r) {
		if (stack.isEmpty() || all.isEmpty()) {
			return false;
		}
		int count = 1 + r.nextInt(3);
		for (int i = 0; i < count; i++) {
			stack.enchant(all.get(r.nextInt(all.size())), 1 + r.nextInt(10));
		}
		return true;
	}

	private static Block block(String id, Block fallback) {
		return BuiltInRegistries.BLOCK.getOptional(Identifier.withDefaultNamespace(id)).orElse(fallback);
	}

	private static BlockState leafState(Block leaves) {
		BlockState s = leaves.defaultBlockState();
		return s.hasProperty(LeavesBlock.PERSISTENT) ? s.setValue(LeavesBlock.PERSISTENT, true) : s;
	}

	static void growTree(ServerLevel level, BlockPos base, ItemStack sapling, LivingEntity rider) {
		String path = BuiltInRegistries.ITEM.getKey(sapling.getItem()).getPath();
		RandomSource r = level.getRandom();
		boolean nether = path.endsWith("_fungus");
		String wood = path.replace("_sapling", "").replace("_propagule", "").replace("_fungus", "");
		Block log;
		Block[] leaves;
		if (nether) {
			log = block(wood + "_stem", Blocks.CRIMSON_STEM);
			leaves = new Block[] {wood.equals("warped") ? Blocks.WARPED_WART_BLOCK : Blocks.NETHER_WART_BLOCK};
		} else if (wood.contains("azalea")) {
			log = Blocks.OAK_LOG;
			leaves = new Block[] {Blocks.AZALEA_LEAVES, Blocks.FLOWERING_AZALEA_LEAVES};
		} else if (wood.equals("poplar")) {
			log = block("poplar_log", Blocks.BIRCH_LOG);
			leaves = new Block[] {Blocks.RED_POPLAR_LEAVES, Blocks.ORANGE_POPLAR_LEAVES, Blocks.YELLOW_POPLAR_LEAVES};
		} else {
			log = block(wood + "_log", Blocks.OAK_LOG);
			leaves = new Block[] {block(wood + "_leaves", Blocks.OAK_LEAVES)};
		}
		BlockState logState = log.defaultBlockState();
		int height = 28 + r.nextInt(12);
		int flags = Block.UPDATE_CLIENTS;

		// Trunk, with a flared base.
		for (int y = -2; y <= height; y++) {
			double radius = y < 3 ? 2.6 - y * 0.3 : y > height * 0.7 ? 1.1 : 1.6;
			int ri = (int) Math.ceil(radius);
			for (int dx = -ri; dx <= ri; dx++) {
				for (int dz = -ri; dz <= ri; dz++) {
					if (dx * dx + dz * dz <= radius * radius) {
						BlockPos p = base.offset(dx, y, dz);
						BlockState s = level.getBlockState(p);
						if (s.canBeReplaced() || s.is(BlockTags.LEAVES) || y <= 0 && s.getDestroySpeed(level, p) >= 0 && level.getBlockEntity(p) == null) {
							level.setBlock(p, logState, flags);
						}
					}
				}
			}
		}
		// Branches, each ending in a ball of leaves.
		int branches = 4 + r.nextInt(3);
		for (int i = 0; i < branches; i++) {
			double angle = i * Math.PI * 2 / branches + r.nextDouble() * 0.6;
			int startY = (int) (height * (0.45 + r.nextDouble() * 0.35));
			int length = 6 + r.nextInt(5);
			Vec3 dir = new Vec3(Math.cos(angle), 0.45, Math.sin(angle)).normalize();
			Vec3 at = Vec3.atCenterOf(base.above(startY));
			for (int s = 0; s < length; s++) {
				at = at.add(dir);
				BlockPos p = BlockPos.containing(at);
				if (level.getBlockState(p).canBeReplaced() || level.getBlockState(p).is(BlockTags.LEAVES)) {
					level.setBlock(p, logState, flags);
				}
			}
			blob(level, BlockPos.containing(at), 3.5, 2.5, leaves, r, flags);
		}
		blob(level, base.above(height), 8, 5, leaves, r, flags);
		if (nether) {
			for (int i = 0; i < 30; i++) {
				BlockPos p = base.offset(r.nextInt(15) - 7, height - 3 + r.nextInt(6), r.nextInt(15) - 7);
				if (level.getBlockState(p).is(leaves[0])) {
					level.setBlock(p, Blocks.SHROOMLIGHT.defaultBlockState(), flags);
				}
			}
		}
		int top = base.getY() + height + 6;
		while (top > base.getY() && level.getBlockState(new BlockPos(base.getX(), top, base.getZ())).isAir()) {
			top--;
		}
		rider.stopRiding();
		rider.teleportTo(rider.getX(), top + 1.1, rider.getZ());
		rider.resetFallDistance();
		level.playSound(null, base, nether ? SoundEvents.NETHER_WOOD_PLACE : SoundEvents.WOOD_PLACE, rider.getSoundSource(), 3, 0.5f);
		level.levelEvent(1505, base, 15);
	}

	private static void blob(ServerLevel level, BlockPos center, double rh, double rv, Block[] leaves, RandomSource r, int flags) {
		int ih = (int) Math.ceil(rh);
		int iv = (int) Math.ceil(rv);
		for (int dx = -ih; dx <= ih; dx++) {
			for (int dy = -iv; dy <= iv; dy++) {
				for (int dz = -ih; dz <= ih; dz++) {
					double d = (dx * dx + dz * dz) / (rh * rh) + dy * dy / (rv * rv);
					if (d > 1 || d > 0.75 && r.nextInt(3) == 0) {
						continue;
					}
					BlockPos p = center.offset(dx, dy, dz);
					if (level.getBlockState(p).canBeReplaced()) {
						level.setBlock(p, leafState(leaves[r.nextInt(leaves.length)]), flags);
					}
				}
			}
		}
	}

	public static void register() {
		Brews.register(BAMBOO_FOREST, Items.BAMBOO);
		Brews.register(FLOWER_POWER, Items.POPPY);
		Brews.register(FERTILITY, Items.BONE_MEAL);
		Brews.register(SCULK_BLOOM, Items.SCULK_CATALYST, Items.SCULK);
		Brews.register(HIGH_NOTE, Items.AMETHYST_SHARD);
		Brews.register(JAIL, Items.IRON_BARS);
		Brews.register(LIGHTBULB, Items.TORCH, Items.GLOW_BERRIES, Items.GLOWSTONE, Items.SHROOMLIGHT, Items.LANTERN, Items.SEA_LANTERN);
		Brews.register(PYROMANIAC, Items.FLINT_AND_STEEL);
		Brews.register(RAIN_CLOUD, Items.WATER_BUCKET);
		Brews.register(VACUUM, Items.HOPPER);
		Brews.register(INNER_FURNACE, Items.FURNACE, Items.BLAST_FURNACE, Items.SMOKER);
		Brews.register(WILD_MAGIC, Items.ENCHANTED_BOOK, Items.ENCHANTING_TABLE);
	}
}
