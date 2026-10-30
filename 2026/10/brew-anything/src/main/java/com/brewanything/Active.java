package com.brewanything;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** A brew running on one entity. */
public final class Active {
	public final Brew brew;
	public final LivingEntity entity;
	/** One of whatever was brewed in. */
	public final ItemStack ingredient;
	/** Whoever threw the splash potion, or the drinker. */
	public final @Nullable Entity source;
	public int age;
	public int duration;

	// Scratch space for brews.
	public int counter;
	public double number;
	public boolean flag;
	public @Nullable Object state;

	private final List<Runnable> cleanups = new ArrayList<>();
	private int modifiers;

	Active(Brew brew, LivingEntity entity, ItemStack ingredient, @Nullable Entity source) {
		this.brew = brew;
		this.entity = entity;
		this.ingredient = ingredient;
		this.source = source;
		this.duration = brew.duration;
	}

	public ServerLevel level() {
		return (ServerLevel) this.entity.level();
	}

	public @Nullable ServerPlayer player() {
		return this.entity instanceof ServerPlayer p ? p : null;
	}

	public int remaining() {
		return this.duration - this.age;
	}

	public boolean every(int ticks) {
		return this.age % ticks == 0;
	}

	/** End early. */
	public void finish() {
		this.duration = this.age;
	}

	public void onCleanup(Runnable r) {
		this.cleanups.add(r);
	}

	void runCleanups() {
		for (int i = this.cleanups.size() - 1; i >= 0; i--) {
			try {
				this.cleanups.get(i).run();
			} catch (RuntimeException e) {
				BrewAnything.LOGGER.warn("Cleanup for {} failed", this.brew.id, e);
			}
		}
		this.cleanups.clear();
	}

	/** Adds an attribute modifier that is removed when the brew ends. */
	public void modifier(Holder<Attribute> attribute, double amount, AttributeModifier.Operation op) {
		AttributeInstance inst = this.entity.getAttribute(attribute);
		if (inst == null) {
			return;
		}
		Identifier id = BrewAnything.id(this.brew.id + "_" + this.modifiers++);
		inst.addOrUpdateTransientModifier(new AttributeModifier(id, amount, op));
		this.onCleanup(() -> inst.removeModifier(id));
	}

	/** Multiplies the final attribute value by {@code factor}. */
	public void multiply(Holder<Attribute> attribute, double factor) {
		this.modifier(attribute, factor - 1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
	}

	public void add(Holder<Attribute> attribute, double amount) {
		this.modifier(attribute, amount, AttributeModifier.Operation.ADD_VALUE);
	}

	public void say(String message) {
		ServerPlayer p = this.player();
		if (p != null) {
			p.sendOverlayMessage(Component.literal(message));
		}
	}

	public void say(Component message) {
		ServerPlayer p = this.player();
		if (p != null) {
			p.sendOverlayMessage(message);
		}
	}
}
