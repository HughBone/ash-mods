package com.sulfurcubeworld;

/**
 * The one measurement the whole mod is built on.
 *
 * <p>A sulfur cube entity is an 18x18x18 shell around a 16x16x16 inner box
 * ({@code SulfurCubeModel}). Rather than grow blocks to 18 - which cannot work,
 * because blocks sit on a fixed 16 px lattice and would overlap their
 * neighbours - every block is shrunk to 16/18 of its cell and the shell is
 * drawn at the full cell. The proportions a player sees are then exactly the
 * entity's, and the shells tile perfectly because each one is precisely one
 * block wide.
 */
public final class SulfurShell {
	/** The entity's inner box as a fraction of its shell: 16/18. */
	public static final float SCALE = 16.0F / 18.0F;

	/** How far each face of a block is inset, in block units. */
	public static final float INSET = (1.0F - SCALE) / 2.0F;

	private SulfurShell() {
	}

	/** Scales a block-local coordinate toward the block centre. */
	public static float shrink(final float value) {
		return 0.5F + (value - 0.5F) * SCALE;
	}

	/** Scales a block-local coordinate toward the block centre. */
	public static double shrink(final double value) {
		return 0.5 + (value - 0.5) * SCALE;
	}
}
