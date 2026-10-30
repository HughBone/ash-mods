package com.brewanything.brews;

import static com.brewanything.Brew.sec;

import com.brewanything.Active;
import com.brewanything.Brew;
import com.brewanything.Fx;
import com.mojang.math.Transformation;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Brightness;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.JukeboxSong;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Brews for whole families of items (every spawn egg, every ore, every pickaxe...),
 * and the fallbacks so that literally any item or block brews into something.
 */
public final class Catchall {
	private Catchall() {
	}

	/** Any block without its own brew. */
	public static final Brew DISGUISE = new Brew("disguise", 0, sec(60),
		"Prop Hunt: you turn into this block. Stand still and nobody will ever find you.") {
		@Override
		public int color(Active a) {
			if (a.ingredient.getItem() instanceof BlockItem b) {
				int c = b.getBlock().defaultMapColor().col;
				return c == 0 ? 0x888888 : c;
			}
			return 0x888888;
		}

		@Override
		public void start(Active a) {
			BlockState state = a.ingredient.getItem() instanceof BlockItem b ? b.getBlock().defaultBlockState() : null;
			if (state == null) {
				return;
			}
			Display.BlockDisplay d = new Display.BlockDisplay(EntityTypes.BLOCK_DISPLAY, a.level());
			d.setBlockState(state);
			d.setTransformation(new Transformation(new Vector3f(-0.5f, 0, -0.5f), null, null, null));
			follow(a, d);
		}

		@Override
		public void tick(Active a) {
			keepUp(a);
		}
	};

	/** Any item without its own brew. */
	public static final Brew ITEM_RAIN = new Brew("item_rain", 0, sec(30),
		"Item Rain: a personal storm of this item pours down around you. They melt away when they land.") {
		@Override
		public int color(Active a) {
			return hashColor(BuiltInRegistries.ITEM.getKey(a.ingredient.getItem()).toString());
		}

		@Override
		public void start(Active a) {
			a.state = new ArrayList<ItemEntity>();
		}

		@Override
		@SuppressWarnings("unchecked")
		public void tick(Active a) {
			List<ItemEntity> drops = (List<ItemEntity>) a.state;
			drops.removeIf(i -> {
				if (i.isRemoved()) {
					return true;
				}
				if (i.onGround() || i.isInWater() || i.tickCount > 80) {
					Fx.particles((ServerLevel) i.level(), ParticleTypes.POOF, i.position(), 1, 0, 0);
					i.discard();
					return true;
				}
				return false;
			});
			if (drops.size() > 150 || !a.every(2)) {
				return;
			}
			LivingEntity e = a.entity;
			RandomSource r = e.getRandom();
			for (int n = 0; n < 3; n++) {
				double ang = r.nextDouble() * Math.PI * 2;
				double dist = r.nextDouble() * 6;
				ItemEntity item = new ItemEntity(e.level(), e.getX() + Math.cos(ang) * dist, e.getY() + 7 + r.nextDouble() * 4,
					e.getZ() + Math.sin(ang) * dist, a.ingredient.copy());
				item.setPickUpDelay(Short.MAX_VALUE);
				item.setDeltaMovement(0, -0.3, 0);
				e.level().addFreshEntity(item);
				drops.add(item);
			}
		}

		@Override
		@SuppressWarnings("unchecked")
		public void end(Active a) {
			((List<ItemEntity>) a.state).forEach(Entity::discard);
		}
	};

	/** Every spawn egg. */
	public static final Brew LAY_EGGS = new Brew("lay_eggs", 0xe9dcc0, sec(24),
		"Egg Layer: every three seconds you lay an egg, and a baby version of whatever this egg spawns hatches out.") {
		@Override
		public int color(Active a) {
			EntityType<?> type = SpawnEggItem.getType(a.ingredient);
			return type == null ? this.color : hashColor(EntityType.getKey(type).toString());
		}

		@Override
		public void tick(Active a) {
			if (!a.every(60)) {
				return;
			}
			EntityType<?> type = SpawnEggItem.getType(a.ingredient);
			if (type == null) {
				a.finish();
				return;
			}
			LivingEntity e = a.entity;
			Entity spawned = type.spawn(a.level(), Fx.feet(e), EntitySpawnReason.SPAWN_ITEM_USE);
			if (spawned instanceof Mob m) {
				m.setBaby(true);
			}
			Fx.sound(e, SoundEvents.CHICKEN_EGG, 1.5f, 0.8f + e.getRandom().nextFloat() * 0.4f);
			Fx.particles(a.level(), ParticleTypes.EGG_CRACK, e.position(), 8, 0.2, 0.05);
			// One of these is plenty.
			if (spawned != null && (Fx.isBoss(spawned) || type == EntityTypes.WARDEN || type == EntityTypes.ELDER_GUARDIAN)) {
				a.finish();
			}
		}
	};

	/** The jukebox and every music disc. */
	public static final Brew JUKEBOX = new Brew("jukebox", 0x6b3f2a, sec(180),
		"Walking Jukebox: the song plays out of you, and every mob around you starts dancing.") {
		@Override
		public void start(Active a) {
			ServerLevel level = a.level();
			Optional<Holder<JukeboxSong>> song = JukeboxSong.fromStack(a.ingredient);
			if (song.isEmpty()) {
				List<Holder.Reference<JukeboxSong>> all = level.registryAccess().lookupOrThrow(Registries.JUKEBOX_SONG).listElements().toList();
				if (all.isEmpty()) {
					a.finish();
					return;
				}
				song = Optional.of(all.get(a.entity.getRandom().nextInt(all.size())));
			}
			JukeboxSong s = song.get().value();
			a.duration = Math.min(sec(180), (int) (s.lengthInSeconds() * 20) + 10);
			level.playSound(null, a.entity, s.soundEvent(), SoundSource.RECORDS, 4, 1);
			a.onCleanup(() -> {
				ClientboundStopSoundPacket stop = new ClientboundStopSoundPacket(s.soundEvent().value().location(), SoundSource.RECORDS);
				for (ServerPlayer p : level.players()) {
					if (p.distanceToSqr(a.entity) < 128 * 128) {
						p.connection.send(stop);
					}
				}
			});
		}

		@Override
		public void tick(Active a) {
			if (!a.every(10)) {
				return;
			}
			LivingEntity e = a.entity;
			Fx.particles(a.level(), ParticleTypes.NOTE, e.getEyePosition().add(0, 0.7, 0), 1, 0.4, 1);
			for (LivingEntity o : Fx.nearby(e, 12, o -> o instanceof Mob)) {
				if (o.onGround()) {
					Vec3 v = o.getDeltaMovement();
					Fx.velocity(o, new Vec3(v.x, 0.42, v.z));
				}
				o.setYRot(o.getYRot() + 90);
				o.setYBodyRot(o.getYRot());
				o.setYHeadRot(o.getYRot());
			}
		}
	};

	/** Every ore. */
	public static final Brew XRAY = new Brew("xray", 0, sec(60),
		"Ore Sense: every block of this ore within 32 blocks lights up through the walls for a minute.") {
		@Override
		public int color(Active a) {
			return switch (mineral(a.ingredient)) {
				case "diamond" -> 0x5decf5;
				case "emerald" -> 0x17dd62;
				case "gold" -> 0xfcee4b;
				case "iron" -> 0xd8af93;
				case "copper" -> 0xe0734d;
				case "redstone" -> 0xff2020;
				case "lapis" -> 0x345ec3;
				case "coal" -> 0x505050;
				case "quartz" -> 0xeae5de;
				case "ancient_debris" -> 0x8a5a44;
				default -> 0xffffff;
			};
		}

		@Override
		public void start(Active a) {
			String mineral = mineral(a.ingredient);
			ServerLevel level = a.level();
			BlockPos c = a.entity.blockPosition();
			int r = 32;
			int color = this.color(a);
			List<Display.BlockDisplay> marks = new ArrayList<>();
			a.onCleanup(() -> marks.forEach(Entity::discard));
			for (BlockPos pos : BlockPos.betweenClosed(c.offset(-r, -r, -r), c.offset(r, r, r))) {
				BlockState s = level.getBlockState(pos);
				if (s.isAir()) {
					continue;
				}
				String path = BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath();
				if (!(path.endsWith(mineral + "_ore") || path.equals(mineral))) {
					continue;
				}
				Display.BlockDisplay d = new Display.BlockDisplay(EntityTypes.BLOCK_DISPLAY, level);
				d.setBlockState(s);
				d.setPos(pos.getX(), pos.getY(), pos.getZ());
				d.setTransformation(new Transformation(new Vector3f(-0.01f), null, new Vector3f(1.02f), null));
				d.setGlowingTag(true);
				d.setGlowColorOverride(color);
				d.setBrightnessOverride(Brightness.FULL_BRIGHT);
				level.addFreshEntity(d);
				marks.add(d);
				if (marks.size() >= 400) {
					break;
				}
			}
			a.say("§bFound " + marks.size() + " ore blocks.");
			Fx.sound(a.entity, SoundEvents.AMETHYST_BLOCK_CHIME, 1, 0.5f);
		}

		private String mineral(ItemStack stack) {
			String path = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
			return path.replace("deepslate_", "").replace("nether_", "").replace("_ore", "");
		}
	};

	/** Every pickaxe and shovel. */
	public static final Brew EXCAVATOR = new Brew("excavator", 0x7a7a7a, sec(60),
		"Excavator: every block you mine takes the blocks around it with it.") {
		@Override
		public String description(Active a) {
			int size = radius(a.ingredient) * 2 + 1;
			return "Excavator: every block you mine takes out a " + size + "x" + size + "x" + size + " cube with it.";
		}

		@Override
		public void blockBroken(Active a, BlockPos pos, BlockState state) {
			if (a.flag || !(a.entity instanceof Player p)) {
				return;
			}
			a.flag = true;
			try {
				ServerLevel level = a.level();
				int r = radius(a.ingredient);
				for (BlockPos o : BlockPos.betweenClosed(pos.offset(-r, -r, -r), pos.offset(r, r, r))) {
					BlockState s = level.getBlockState(o);
					if (!s.isAir() && s.getFluidState().isEmpty() && s.getDestroySpeed(level, o) >= 0) {
						level.destroyBlock(o, !p.isCreative(), p);
					}
				}
			} finally {
				a.flag = false;
			}
		}

		private int radius(ItemStack tool) {
			String path = BuiltInRegistries.ITEM.getKey(tool.getItem()).getPath();
			if (path.startsWith("netherite") || path.startsWith("golden")) {
				return 3;
			}
			if (path.startsWith("diamond") || path.startsWith("iron")) {
				return 2;
			}
			return 1;
		}
	};

	/** Every axe. */
	public static final Brew TIMBER = new Brew("timber", 0x9c6b30, sec(60),
		"Timber: chop a single log and the entire tree comes down with it.") {
		@Override
		public void blockBroken(Active a, BlockPos pos, BlockState state) {
			if (a.flag || !state.is(BlockTags.LOGS) || !(a.entity instanceof Player p)) {
				return;
			}
			a.flag = true;
			try {
				ServerLevel level = a.level();
				Set<BlockPos> seen = new HashSet<>();
				ArrayDeque<BlockPos> queue = new ArrayDeque<>();
				queue.add(pos.immutable());
				seen.add(pos.immutable());
				int broken = 0;
				while (!queue.isEmpty() && broken < 400) {
					BlockPos at = queue.poll();
					for (BlockPos n : BlockPos.betweenClosed(at.offset(-1, -1, -1), at.offset(1, 1, 1))) {
						BlockPos ni = n.immutable();
						if (seen.add(ni) && level.getBlockState(ni).is(BlockTags.LOGS)) {
							level.destroyBlock(ni, !p.isCreative(), p);
							queue.add(ni);
							broken++;
						}
					}
				}
			} finally {
				a.flag = false;
			}
		}
	};

	/** Turns the entity invisible and has an item model follow it around. */
	static void disguiseAsItem(Active a, ItemStack stack, float scale) {
		Display.ItemDisplay d = new Display.ItemDisplay(EntityTypes.ITEM_DISPLAY, a.level());
		d.setItemStack(stack);
		d.setTransformation(new Transformation(new Vector3f(0, scale / 2, 0), null, new Vector3f(scale), null));
		follow(a, d);
	}

	private static void follow(Active a, Display d) {
		LivingEntity e = a.entity;
		d.setPosRotInterpolationDuration(1);
		d.setPos(e.position());
		a.level().addFreshEntity(d);
		a.state = d;
		Fx.effect(e, MobEffects.INVISIBILITY, a.duration, 0);
		a.onCleanup(() -> {
			d.discard();
			e.removeEffect(MobEffects.INVISIBILITY);
		});
		Fx.particles(e, ParticleTypes.POOF, 20, 0.05);
	}

	/** Moves the follower from {@link #follow} to where its owner is. */
	static void keepUp(Active a) {
		if (a.state instanceof Display d && !d.isRemoved()) {
			if (d.level() != a.entity.level()) {
				a.finish();
				return;
			}
			d.snapTo(a.entity.getX(), a.entity.getY(), a.entity.getZ(), 0, 0);
		}
	}

	static int hashColor(String s) {
		float hue = (s.hashCode() & 0xffff) / 65535f;
		return java.awt.Color.HSBtoRGB(hue, 0.6f, 0.9f) & 0xffffff;
	}

	public static void register() {
		// The fallbacks are picked by Brews.forItem, nothing to register.
	}
}
