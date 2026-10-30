package com.brewanything;

import net.minecraft.core.BlockPos;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * One potion effect. Every hook is optional. A brew runs for {@link #duration} ticks
 * on whoever drank it (or got splashed), and gets a fresh {@link Active} each time.
 */
public abstract class Brew {
	public final String id;
	public final int color;
	public final int duration;
	public final String description;

	protected Brew(String id, int color, int duration, String description) {
		this.id = id;
		this.color = color;
		this.duration = Math.max(duration, 1);
		this.description = description;
	}

	/** Fixed color, or derived from the ingredient for the catch-all brews. */
	public int color(Active a) {
		return this.color;
	}

	public String description(Active a) {
		return this.description;
	}

	public void start(Active a) {
	}

	public void tick(Active a) {
	}

	public void end(Active a) {
	}

	/** Return false to cancel the damage. */
	public boolean allowDamage(Active a, DamageSource source, float amount) {
		return true;
	}

	/** Return false to cancel the death. */
	public boolean allowDeath(Active a, DamageSource source) {
		return true;
	}

	/** The drinker (a player) is about to hit something. */
	public void attack(Active a, Entity target) {
	}

	/** The drinker (a player) right-clicked an entity. Return true to swallow the click. */
	public boolean useEntity(Active a, Entity target) {
		return false;
	}

	/** The drinker (a player) broke a block. */
	public void blockBroken(Active a, BlockPos pos, BlockState state) {
	}

	public static int sec(double seconds) {
		return (int) Math.round(seconds * 20);
	}
}
