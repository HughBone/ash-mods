package com.brewanything;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.ChatFormatting;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** Tracks every running brew, ticks them and hands out the event hooks. */
public final class Effects {
	private static final Map<LivingEntity, List<Active>> ACTIVE = new IdentityHashMap<>();
	private static final List<Delayed> LATER = new ArrayList<>();
	private static boolean ticking;
	private static int failures;
	private static final List<Active> PENDING = new ArrayList<>();

	private record Delayed(int[] ticks, Runnable task) {
	}

	private Effects() {
	}

	public static void apply(LivingEntity target, Brew brew, ItemStack ingredient, @Nullable Entity source) {
		if (target.level().isClientSide() || !target.isAlive()) {
			return;
		}
		// Drinking the same brew again restarts it rather than stacking.
		List<Active> list = ACTIVE.get(target);
		if (list != null) {
			for (Iterator<Active> it = list.iterator(); it.hasNext(); ) {
				Active old = it.next();
				if (old.brew == brew) {
					it.remove();
					stop(old);
				}
			}
		}
		Active a = new Active(brew, target, ingredient.copyWithCount(1), source);
		if (target instanceof ServerPlayer p) {
			p.sendSystemMessage(Component.empty()
				.append(Brewing.potionName(ingredient.getItem(), "Potion").withStyle(s -> s.withColor(brew.color(a) & 0xFFFFFF).withBold(true)))
				.append(Component.literal(" " + brew.description(a)).withStyle(ChatFormatting.GRAY)));
		}
		if (ticking) {
			PENDING.add(a);
		} else {
			ACTIVE.computeIfAbsent(target, k -> new ArrayList<>()).add(a);
		}
		try {
			brew.start(a);
		} catch (RuntimeException e) {
			BrewAnything.LOGGER.error("Brew {} failed to start", brew.id, e);
			failures++;
			a.finish();
		}
	}

	/** How many times a brew has thrown. Only the game tests look at this. */
	public static int failures() {
		return failures;
	}

	public static void later(int ticks, Runnable task) {
		LATER.add(new Delayed(new int[] {ticks}, task));
	}

	static void tick() {
		ticking = true;
		for (Iterator<Map.Entry<LivingEntity, List<Active>>> it = ACTIVE.entrySet().iterator(); it.hasNext(); ) {
			Map.Entry<LivingEntity, List<Active>> e = it.next();
			LivingEntity entity = e.getKey();
			List<Active> list = e.getValue();
			boolean gone = entity.isRemoved() || !entity.isAlive();
			for (Iterator<Active> li = list.iterator(); li.hasNext(); ) {
				Active a = li.next();
				if (!gone && a.age < a.duration) {
					try {
						a.brew.tick(a);
					} catch (RuntimeException ex) {
						BrewAnything.LOGGER.error("Brew {} failed to tick", a.brew.id, ex);
						failures++;
						a.finish();
					}
					a.age++;
				}
				if (gone || a.age >= a.duration) {
					li.remove();
					stop(a);
				}
			}
			if (list.isEmpty()) {
				it.remove();
			}
		}
		ticking = false;
		for (Active a : PENDING) {
			ACTIVE.computeIfAbsent(a.entity, k -> new ArrayList<>()).add(a);
		}
		PENDING.clear();

		List<Delayed> due = new ArrayList<>();
		for (Iterator<Delayed> it = LATER.iterator(); it.hasNext(); ) {
			Delayed d = it.next();
			if (--d.ticks[0] <= 0) {
				it.remove();
				due.add(d);
			}
		}
		for (Delayed d : due) {
			try {
				d.task.run();
			} catch (RuntimeException ex) {
				BrewAnything.LOGGER.error("Delayed brew task failed", ex);
				failures++;
			}
		}
	}

	private static void stop(Active a) {
		try {
			if (a.entity.isAlive() && !a.entity.isRemoved()) {
				a.brew.end(a);
			}
		} catch (RuntimeException e) {
			BrewAnything.LOGGER.error("Brew {} failed to end", a.brew.id, e);
			failures++;
		}
		a.runCleanups();
	}

	public static void endAll(LivingEntity entity) {
		List<Active> list = ACTIVE.remove(entity);
		if (list != null) {
			for (Active a : list) {
				stop(a);
			}
		}
	}

	public static void endEverything() {
		for (LivingEntity e : new ArrayList<>(ACTIVE.keySet())) {
			endAll(e);
		}
		LATER.clear();
	}

	/** Running brews on an entity. Copy, so hooks can start new brews safely. */
	public static List<Active> on(Entity entity) {
		List<Active> list = entity instanceof LivingEntity l ? ACTIVE.get(l) : null;
		return list == null ? List.of() : List.copyOf(list);
	}

	public static boolean has(Entity entity, Brew brew) {
		return find(entity, a -> a.brew == brew) != null;
	}

	public static @Nullable Active find(Entity entity, Predicate<Active> test) {
		for (Active a : on(entity)) {
			if (test.test(a)) {
				return a;
			}
		}
		return null;
	}
}
