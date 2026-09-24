package com.sulfurcubeworld.client;

/**
 * Marks the thread that is currently building the casing's own quads.
 *
 * <p>The casing is built from {@link net.minecraft.client.resources.model.geometry.BakedQuad}s
 * like anything else, so without this it would be caught by the same mixin that
 * shrinks every block to 16/18 of its cell and would come out the same size as the
 * block it is supposed to enclose. The casing must stay a full 0..1 block.
 */
public final class ShellBuild {
	private static final ThreadLocal<Boolean> ACTIVE = ThreadLocal.withInitial(() -> false);

	private ShellBuild() {
	}

	public static boolean active() {
		return ACTIVE.get();
	}

	public static void set(final boolean value) {
		ACTIVE.set(value);
	}
}
