package com.cushionfix;

public final class CushionFix {
	/**
	 * How far, in blocks, each side of a cushion is pulled in from the block edge.
	 * Vanilla only pulls it in by 0.005 model pixels (about 0.0003 blocks), which
	 * is below what the depth buffer can tell apart, so cushion sides flicker
	 * through any block face in the same spot.
	 */
	public static final float DEFAULT_INSET = 0.002F;

	/** Current inset; the tests change it to compare values. */
	public static float inset = DEFAULT_INSET;

	/** Lets the tests compare vanilla and fixed rendering in one run. */
	public static boolean enabled = true;

	private CushionFix() {
	}
}
