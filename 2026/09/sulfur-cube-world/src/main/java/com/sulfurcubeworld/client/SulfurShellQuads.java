package com.sulfurcubeworld.client;

import com.mojang.blaze3d.platform.Transparency;
import com.sulfurcubeworld.SulfurCubeWorld;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.builders.UVPair;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.Identifier;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.client.resources.model.sprite.SpriteId;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/**
 * Builds the six faces of the sulfur casing that is drawn around every block.
 *
 * <p>The quads span the full block, 0..1, because the block inside has already been
 * shrunk to 16/18 of its cell. Each casing is therefore exactly one block wide and
 * two neighbouring casings meet flush instead of overlapping, which is what an
 * oversized shell could never do.
 *
 * <p>The quads are built once, on first use, and then reused for every block in the
 * world: they are identical everywhere, and Indigo applies the per-position
 * lighting, shading and culling as it emits them.
 */
public final class SulfurShellQuads {
	private static final Identifier TEXTURE = SulfurCubeWorld.id("block/sulfur_shell");

	private static volatile BakedQuad[] quads;
	private static volatile boolean warned;

	private SulfurShellQuads() {
	}

	/** Appends the casing's faces for the block at {@code pos}. */
	public static void emit(
		final QuadEmitter emitter,
		final BlockAndTintGetter level,
		final BlockPos pos
	) {
		BakedQuad[] faces = quads();
		if (faces == null) {
			return;
		}

		for (BakedQuad quad : faces) {
			emitter.fromBakedQuad(quad);

			// A casing face between two cased blocks is sandwiched against its
			// neighbour's and can never be seen. Handing the direction to the
			// emitter as a cull face lets Indigo drop it with the same test it
			// uses for every other block face, including its neighbour lookups.
			// This works only because BlockShapeMixin leaves the occlusion shape
			// at full size, so a solid block still reports as occluding.
			emitter.cullFace(quad.direction());

			// Indigo's transform tints every quad from the block's own colour
			// provider, which would dye the casing grass-green on grass and
			// water-blue on water. The casing is sulfur everywhere.
			emitter.tintIndex(-1);

			emitter.chunkLayer(ChunkSectionLayer.TRANSLUCENT);
			emitter.emit();
		}
	}

	/** Builds the casing's six faces, or returns null until the atlas is ready. */
	private static BakedQuad[] quads() {
		if (quads != null) {
			return quads;
		}

		Minecraft client = Minecraft.getInstance();
		if (client == null || client.getAtlasManager() == null) {
			return null;
		}

		// Look the sprite up by SpriteId rather than fetching the atlas first.
		// AtlasManager keys its atlases by atlas id (AtlasIds.BLOCKS, "minecraft:blocks"),
		// not by the texture path TextureAtlas.LOCATION_BLOCKS
		// ("minecraft:textures/atlas/blocks.png"), and getAtlasOrThrow takes the
		// former. Passing the texture path throws "Invalid atlas id" on every call.
		// SpriteId carries both halves, so there is nothing left to get wrong.
		TextureAtlasSprite sprite =
			client.getAtlasManager().get(new SpriteId(TextureAtlas.LOCATION_BLOCKS, TEXTURE));

		if (sprite == null) {
			// The atlas is not stitched yet. Return null without caching, so the
			// next chunk build tries again instead of leaving the world bare.
			return null;
		}

		// The lookup falls back to the missing-texture sprite rather than failing,
		// so an unstitched casing would silently render as the magenta checker.
		// Treat that as "not ready" and complain once, because it means the atlas
		// source list in assets/minecraft/atlases/blocks.json did not take.
		if (sprite.contents().name().equals(MissingTextureAtlasSprite.getLocation())) {
			if (!warned) {
				warned = true;
				SulfurCubeWorld.LOGGER.error(
					"Sulfur casing texture {} is not on the block atlas; no casing will be drawn.", TEXTURE
				);
			}
			return null;
		}

		// force_translucent, so the casing's alpha survives instead of being cut
		// away on the solid layer.
		BakedQuad.MaterialInfo material = BakedQuad.MaterialInfo.of(
			new Material.Baked(sprite, true), Transparency.TRANSLUCENT, -1, true, 0
		);

		BakedQuad[] built = new BakedQuad[Direction.values().length];
		ShellBuild.set(true);
		try {
			for (Direction direction : Direction.values()) {
				built[direction.ordinal()] = face(direction, sprite, material);
			}
		} finally {
			ShellBuild.set(false);
		}

		quads = built;
		return quads;
	}

	/** Drops the cached faces so they are rebuilt against the new atlas. */
	public static void invalidate() {
		quads = null;
		warned = false;
	}

	/** One full-block face of the casing, wound so it faces outward. */
	private static BakedQuad face(
		final Direction direction,
		final TextureAtlasSprite sprite,
		final BakedQuad.MaterialInfo material
	) {
		Vector3fc[] corners = corners(direction);
		long uv0 = UVPair.pack(sprite.getU(0.0F), sprite.getV(0.0F));
		long uv1 = UVPair.pack(sprite.getU(0.0F), sprite.getV(1.0F));
		long uv2 = UVPair.pack(sprite.getU(1.0F), sprite.getV(1.0F));
		long uv3 = UVPair.pack(sprite.getU(1.0F), sprite.getV(0.0F));

		return new BakedQuad(
			corners[0], corners[1], corners[2], corners[3],
			uv0, uv1, uv2, uv3,
			direction, material
		);
	}

	/**
	 * The four corners of a full-block face, counter-clockwise seen from outside
	 * so the face is not back-face culled.
	 */
	private static Vector3fc[] corners(final Direction direction) {
		return switch (direction) {
			case DOWN -> new Vector3fc[] {
				v(0, 0, 0), v(1, 0, 0), v(1, 0, 1), v(0, 0, 1),
			};
			case UP -> new Vector3fc[] {
				v(0, 1, 1), v(1, 1, 1), v(1, 1, 0), v(0, 1, 0),
			};
			case NORTH -> new Vector3fc[] {
				v(1, 1, 0), v(1, 0, 0), v(0, 0, 0), v(0, 1, 0),
			};
			case SOUTH -> new Vector3fc[] {
				v(0, 1, 1), v(0, 0, 1), v(1, 0, 1), v(1, 1, 1),
			};
			case WEST -> new Vector3fc[] {
				v(0, 1, 0), v(0, 0, 0), v(0, 0, 1), v(0, 1, 1),
			};
			case EAST -> new Vector3fc[] {
				v(1, 1, 1), v(1, 0, 1), v(1, 0, 0), v(1, 1, 0),
			};
		};
	}

	private static Vector3fc v(final float x, final float y, final float z) {
		return new Vector3f(x, y, z);
	}
}
