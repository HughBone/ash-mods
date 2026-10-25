package com.advancementabilities;

public enum Ability {
	BREAK_BLOCKS("Breaking Blocks", 1),
	MOVE("Moving", 1),
	JUMP("Jumping", 1),
	PLACE_BLOCKS("Placing Blocks", 2),
	USE_BLOCKS("Using Blocks", 2),
	EAT("Eating & Drinking", 3),
	ATTACK("Attacking", 4),
	STAND("Standing Up", 5),
	CROUCH("Crouching", 6),
	SWIM("Swimming", 7),
	CLIMB("Climbing", 8),
	SLEEP("Sleeping", 9),
	USE_TOOLS("Using Tools", 10),
	INTERACT_MOBS("Interacting with Mobs", 11),
	USE_ITEMS("Using Items", 12),
	SPRINT("Sprinting", 13),
	TRADE("Trading", 14),
	RIDE("Riding", 15),
	WORKSTATIONS("Workstations", 16);

	public final String name;
	public final int requiredCount;

	Ability(String name, int requiredCount) {
		this.name = name;
		this.requiredCount = requiredCount;
	}
}
