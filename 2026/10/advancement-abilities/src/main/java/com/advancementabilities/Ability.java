package com.advancementabilities;

import java.util.List;

import net.minecraft.core.Holder;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;

public enum Ability {
	// Restored: you start the run without these
	SPRINT("Sprinting", "You can sprint again", Rarity.RESTORED),
	CROUCH("Crouching", "You can sneak again", Rarity.RESTORED),
	SWIM("Swimming", "No more sinking like a rock", Rarity.RESTORED),
	CLIMB("Climbing", "Ladders, vines and scaffolding work again", Rarity.RESTORED),
	SLEEP("Sleeping", "Beds and respawn anchors work again", Rarity.RESTORED),
	USE_TOOLS("Using Tools", "Hoes, axes, shovels, flint & steel, bone meal", Rarity.RESTORED),
	INTERACT_MOBS("Interacting with Mobs", "Breed, tame, shear, leash and milk", Rarity.RESTORED),
	USE_ITEMS("Using Items", "Bows, shields, buckets, ender pearls and more", Rarity.RESTORED),
	TRADE("Trading", "Villagers will talk to you", Rarity.RESTORED),
	RIDE("Riding", "Boats, minecarts, horses and pigs", Rarity.RESTORED),
	WORKSTATIONS("Workstations", "Enchanting, anvils, brewing, smithing, grindstones, beacons", Rarity.RESTORED),

	// Boons: powers you'd never normally have
	QUICK_HANDS("Quick Hands", "Mine 30% faster", Rarity.COMMON,
		mod(Attributes.BLOCK_BREAK_SPEED, 0.3, Operation.ADD_MULTIPLIED_BASE)),
	LONG_ARMS("Long Arms", "Reach 2 blocks further", Rarity.COMMON,
		mod(Attributes.BLOCK_INTERACTION_RANGE, 2, Operation.ADD_VALUE),
		mod(Attributes.ENTITY_INTERACTION_RANGE, 2, Operation.ADD_VALUE)),
	MOUNTAIN_GOAT("Mountain Goat", "Walk up full blocks without jumping", Rarity.COMMON,
		mod(Attributes.STEP_HEIGHT, 0.4, Operation.ADD_VALUE)),
	HEART_CONTAINER("Heart Container", "+1 max heart", Rarity.COMMON, 5,
		mod(Attributes.MAX_HEALTH, 2, Operation.ADD_VALUE)),
	IRON_STOMACH("Iron Stomach", "Get hungry half as fast", Rarity.COMMON),
	CAT_EYES("Cat Eyes", "See in the dark", Rarity.COMMON),
	BRAWLER("Brawler", "Hit 1 heart harder", Rarity.COMMON,
		mod(Attributes.ATTACK_DAMAGE, 2, Operation.ADD_VALUE)),
	THICK_SKIN("Thick Skin", "+4 armor, always", Rarity.COMMON,
		mod(Attributes.ARMOR, 4, Operation.ADD_VALUE)),

	GILLS("Gills", "Breathe underwater", Rarity.RARE),
	MERFOLK("Merfolk", "Move and mine underwater at full speed", Rarity.RARE,
		mod(Attributes.WATER_MOVEMENT_EFFICIENCY, 1, Operation.ADD_VALUE),
		mod(Attributes.SUBMERGED_MINING_SPEED, 0.8, Operation.ADD_VALUE)),
	MOON_BOOTS("Moon Boots", "Lower gravity: jump higher, fall slower", Rarity.RARE,
		mod(Attributes.GRAVITY, -0.35, Operation.ADD_MULTIPLIED_BASE),
		mod(Attributes.SAFE_FALL_DISTANCE, 3, Operation.ADD_VALUE)),
	FROST_WALKER("Frost Walker", "Water freezes under your feet", Rarity.RARE),
	MAGNET("Magnet", "Nearby items fly to you", Rarity.RARE),
	FIREPROOF("Fireproof", "Fire and lava can't hurt you", Rarity.RARE),
	SIXTH_SENSE("Sixth Sense", "See monsters through walls", Rarity.RARE),

	SPIDER_CLIMB("Spider Climb", "Climb any wall", Rarity.EPIC),
	DOUBLE_JUMP("Double Jump", "Jump again in mid-air", Rarity.EPIC),
	MOLTEN_TOUCH("Molten Touch", "Ores drop already smelted", Rarity.EPIC),
	TIMBER("Timber!", "Chop one log to fell the whole tree", Rarity.EPIC),
	VEIN_MINER("Vein Miner", "Mine one ore to mine the whole vein", Rarity.EPIC),
	VAMPIRE("Vampire", "Heal 1 heart for every kill", Rarity.EPIC),
	CAT_LANDING("Cat's Landing", "Never take fall damage", Rarity.EPIC,
		mod(Attributes.FALL_DAMAGE_MULTIPLIER, -1, Operation.ADD_MULTIPLIED_TOTAL)),

	WINGS("Phantom Wings", "Glide without an elytra", Rarity.LEGENDARY),
	EXTRA_LIFE("Extra Life", "Cheat death once every 10 minutes", Rarity.LEGENDARY);

	public record Mod(Holder<Attribute> attribute, double amountPerLevel, Operation operation) {}

	public final String name;
	public final String description;
	public final Rarity rarity;
	/** How many times it can be rolled; each roll adds a level. */
	public final int maxLevel;
	public final List<Mod> mods;

	Ability(String name, String description, Rarity rarity, Mod... mods) {
		this(name, description, rarity, 1, mods);
	}

	Ability(String name, String description, Rarity rarity, int maxLevel, Mod... mods) {
		this.name = name;
		this.description = description;
		this.rarity = rarity;
		this.maxLevel = maxLevel;
		this.mods = List.of(mods);
	}

	public boolean isRestore() {
		return this.rarity == Rarity.RESTORED;
	}

	private static Mod mod(Holder<Attribute> attribute, double amountPerLevel, Operation operation) {
		return new Mod(attribute, amountPerLevel, operation);
	}
}
