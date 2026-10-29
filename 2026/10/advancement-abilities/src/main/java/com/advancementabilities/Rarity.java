package com.advancementabilities;

import net.minecraft.ChatFormatting;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

public enum Rarity {
	// something you'd normally be able to do, given back
	RESTORED("Restored", ChatFormatting.GREEN, 4.0, 0, SoundEvents.PLAYER_LEVELUP),
	COMMON("Common", ChatFormatting.WHITE, 3.0, 0, SoundEvents.PLAYER_LEVELUP),
	RARE("Rare", ChatFormatting.AQUA, 2.0, 3, SoundEvents.AMETHYST_BLOCK_CHIME),
	EPIC("Epic", ChatFormatting.LIGHT_PURPLE, 1.5, 8, SoundEvents.BEACON_POWER_SELECT),
	LEGENDARY("Legendary", ChatFormatting.GOLD, 1.0, 15, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE);

	public final String label;
	public final ChatFormatting color;
	/** Relative chance of being rolled compared to the other abilities still in the pool. */
	public final double weight;
	/** How many advancements you need before this rarity can show up at all. */
	public final int minAdvancements;
	public final SoundEvent sound;

	Rarity(String label, ChatFormatting color, double weight, int minAdvancements, SoundEvent sound) {
		this.label = label;
		this.color = color;
		this.weight = weight;
		this.minAdvancements = minAdvancements;
		this.sound = sound;
	}
}
