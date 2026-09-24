package com.effectroulette;

import java.util.List;

import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;

/**
 * One entry in the roulette pool: an effect plus the amplifier range it may roll at.
 *
 * <p>Effects whose only impact is on loot tables (luck, unluck) or on world events the player
 * can't see happening (the omens) are left out of {@link #POOL} entirely -- rolling one would
 * look like the roulette did nothing at all.
 */
public record RouletteEffect(Holder<MobEffect> effect, int minAmplifier, int maxAmplifier, int weight) {
	private static RouletteEffect of(Holder<MobEffect> effect, int minAmplifier, int maxAmplifier, int weight) {
		return new RouletteEffect(effect, minAmplifier, maxAmplifier, weight);
	}

	/**
	 * The effects the roulette can roll, with common/harmless ones weighted above the nastier
	 * ones so a run doesn't turn into a pile-up of wither and blindness.
	 */
	public static final List<RouletteEffect> POOL = List.of(
			// Movement and utility -- the bread and butter of the pool.
			of(MobEffects.SPEED, 0, 2, 10),
			of(MobEffects.SLOWNESS, 0, 1, 8),
			of(MobEffects.HASTE, 0, 1, 8),
			of(MobEffects.MINING_FATIGUE, 0, 1, 6),
			of(MobEffects.JUMP_BOOST, 0, 2, 8),
			of(MobEffects.SLOW_FALLING, 0, 0, 6),
			of(MobEffects.DOLPHINS_GRACE, 0, 0, 4),
			of(MobEffects.CONDUIT_POWER, 0, 1, 4),

			// Combat.
			of(MobEffects.STRENGTH, 0, 1, 8),
			of(MobEffects.WEAKNESS, 0, 0, 6),
			of(MobEffects.RESISTANCE, 0, 1, 6),
			of(MobEffects.HEALTH_BOOST, 0, 2, 6),
			of(MobEffects.ABSORPTION, 0, 2, 6),
			of(MobEffects.REGENERATION, 0, 1, 6),
			of(MobEffects.FIRE_RESISTANCE, 0, 0, 6),
			of(MobEffects.WATER_BREATHING, 0, 0, 5),

			// Vision and sustenance.
			of(MobEffects.NIGHT_VISION, 0, 0, 6),
			of(MobEffects.INVISIBILITY, 0, 0, 5),
			of(MobEffects.GLOWING, 0, 0, 5),
			of(MobEffects.SATURATION, 0, 0, 4),
			of(MobEffects.HUNGER, 0, 1, 5),
			of(MobEffects.NAUSEA, 0, 0, 3),
			of(MobEffects.BLINDNESS, 0, 0, 3),
			of(MobEffects.DARKNESS, 0, 0, 2),

			// Damage over time -- rare, and capped low so they stay survivable.
			of(MobEffects.POISON, 0, 0, 3),
			of(MobEffects.WITHER, 0, 0, 2),

			// Situational chaos.
			of(MobEffects.LEVITATION, 0, 0, 2),
			of(MobEffects.WIND_CHARGED, 0, 0, 3),
			of(MobEffects.WEAVING, 0, 0, 3),
			of(MobEffects.OOZING, 0, 0, 3),
			of(MobEffects.INFESTED, 0, 0, 3),

			// Instant effects -- these ignore duration and fire once.
			of(MobEffects.INSTANT_HEALTH, 0, 1, 4),
			of(MobEffects.INSTANT_DAMAGE, 0, 0, 2)
	);

	public static final int TOTAL_WEIGHT = POOL.stream().mapToInt(RouletteEffect::weight).sum();
}
