package com.cushionfix.test;

import com.cushionfix.CushionFix;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javax.imageio.ImageIO;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.Camera;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.decoration.Cushion;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Reproduces cushion z-fighting by actually rendering it.
 *
 * <p>Each scene puts a cushion where a block face lines up with a cushion side:
 * inside full blocks and slabs, inside wall arms, and dropped into a composter,
 * cauldron or hopper (vanilla places cushions there by collision shape, so they
 * sink inside the outer walls). Correct rendering shows only the block face there.
 * Every camera is shot twice, with and without the cushion, and any pixel inside
 * that face that changed is the cushion bleeding through. Cameras look at all four
 * sides from 3 to 32 blocks, head-on and at grazing angles, near spawn and at
 * x=100000.
 *
 * <p>Modes (see {@link #applyMode}): vanilla, flush (cushion sides exactly on the
 * block faces, the geometry behind the reported bug), and fixed. The test fails
 * if flush does not z-fight (the scene can't detect the bug) or if fixed does.
 * Vanilla is logged for comparison.
 *
 * <p>A control scene with no block checks the face projection: the open-air
 * cushion side must come out magenta.
 */
public class CushionZFightTest implements FabricClientGameTest {
	private static final Logger LOGGER = LoggerFactory.getLogger("cushionfix-test");
	private static final int Y = 150;
	private static final double CUSHION_HEIGHT = 0.25;
	/** World-space margin kept away from face edges, so silhouette pixels don't count. */
	private static final double MARGIN = 0.03;
	private static final Path OUT = Path.of("cushion-zfight");
	private static final boolean QUICK = System.getenv("CUSHIONFIX_QUICK") != null;
	private static final double[] DISTANCES = QUICK ? new double[] {3} : new double[] {3, 12, 32};
	/** Degrees the camera swings around the face; large values look along the face at a grazing angle. */
	private static final int[] YAW_OFFSETS = QUICK ? new int[] {0, 60} : new int[] {0, 70};
	private static final int[] ELEVATIONS = QUICK ? new int[] {0} : new int[] {0, 25};
	private static final int[] ORIGINS = QUICK ? new int[] {0} : new int[] {0, 100_000};
	/** Render modes to compare, see {@link #applyMode}; override with CUSHIONFIX_MODES. */
	private static final String[] MODES = java.util.Objects.requireNonNullElse(System.getenv("CUSHIONFIX_MODES"), "vanilla,flush,fixed").split(",");
	/** Comma-separated scene names to run, from the CUSHIONFIX_SCENES env var, or all. */
	private static final String ONLY = java.util.Objects.requireNonNullElse(System.getenv("CUSHIONFIX_SCENES"), "");

	private record Scene(String name, String support, String block, String[] extra, float yaw) {
	}

	private record Result(String scene, String mode, int originX, Direction side, double dist, int yawOff, int elev, int px, int magenta) {
	}

	private static final Scene[] SCENES = {
		// cushion on the floor, inside the cell of a block
		new Scene("inside_stone", "stone", "stone", new String[0], 0),
		new Scene("inside_planks", "stone", "oak_planks", new String[0], 90),
		new Scene("inside_slab", "stone", "smooth_stone_slab[type=bottom]", new String[0], 180),
		// Walls with arms reaching every edge but nothing beyond, so the arm ends are exposed
		// ("strict" skips the neighbour update that would pull the arms back in).
		new Scene("inside_cobble_wall", "stone", "cobblestone_wall[north=low,south=low,east=low,west=low] strict", new String[0], 270),
		new Scene("inside_mud_brick_wall", "stone", "mud_brick_wall[north=tall,south=tall,east=tall,west=tall] strict", new String[0], 0),
		// cushion placed into blocks that vanilla places by collision shape: it sinks inside their outer walls
		new Scene("in_composter", "composter", null, new String[0], 0),
		new Scene("in_cauldron", "cauldron", null, new String[0], 90),
		new Scene("in_hopper", "hopper", null, new String[0], 180),
	};

	@Override
	public void runTest(ClientGameTestContext context) {
		context.runOnClient(mc -> {
			if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle();
			mc.options.bobView().set(false);
			mc.options.fov().set(70);
		});
		List<Result> results = new ArrayList<>();
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			var server = world.getServer();
			server.runCommand("gamerule advance_time false");
			server.runCommand("gamerule advance_weather false");
			server.runCommand("time set noon");
			server.runCommand("gamemode spectator @p");

			for (int originX : ORIGINS) {
				server.runCommand("forceload add " + (originX - 32) + " -32 " + (originX + 32) + " 32");
				server.runCommand("tp @p " + originX + " " + (Y + 2) + " -6");
				context.waitTicks(40);
				context.waitFor(mc -> mc.levelRenderer.hasRenderedAllSections(), 600);

				controlScene(context, world, originX);
				for (Scene scene : SCENES) {
					if (!ONLY.isEmpty() && !List.of(ONLY.split(",")).contains(scene.name)) continue;
					for (String mode : MODES) {
						runScene(context, world, scene, mode, originX, results);
					}
				}
			}
		}
		context.runOnClient(mc -> {
			CushionFix.enabled = true;
			CushionFix.inset = CushionFix.DEFAULT_INSET;
		});
		report(results);
	}

	/** No block at all: the cushion side must show up as magenta, or the detector is broken. */
	private static void controlScene(ClientGameTestContext context, TestSingleplayerContext world, int originX) {
		BlockPos cell = new BlockPos(originX, Y, 0);
		build(context, world, cell, new Scene("control", "stone", null, new String[0], 0));
		for (Direction side : Direction.Plane.HORIZONTAL) {
			Vec3[] quad = faceOf(cell, side, 0, CUSHION_HEIGHT);
			int[] c = count(shoot(context, side, 3.0, 0, 0, quad, "control_" + originX + "_" + side.getName()), null, quad);
			Shot shot = new Shot(c[0], c[1]);
			double frac = shot.magenta / (double)Math.max(1, shot.px);
			LOGGER.info(String.format(Locale.ROOT, "[cushion] control x=%d side=%s px=%d magenta=%.1f%%", originX, side.getName(), shot.px, frac * 100));
			if (shot.px < 200 || frac < 0.95) {
				throw new AssertionError("control failed: open-air cushion side not detected (" + side + ", " + shot.magenta + "/" + shot.px + ")");
			}
		}
		world.getServer().runCommand("kill @e[type=minecraft:cushion]");
	}

	private static void runScene(ClientGameTestContext context, TestSingleplayerContext world, Scene scene, String mode, int originX, List<Result> results) {
		applyMode(context, mode);
		BlockPos cell = new BlockPos(originX, Y, 0);
		double cushionY = build(context, world, cell, scene);

		record View(Direction side, double dist, int yawOff, int elev, Vec3[] quad, String name) {
		}
		List<View> views = new ArrayList<>();
		for (Direction side : Direction.Plane.HORIZONTAL) {
			// The part of this side where a block face and the cushion side overlap.
			double[] overlap = overlapOnSide(context, cell, side, cushionY);
			if (overlap == null) {
				continue;
			}
			Vec3[] quad = faceOf(cell, side, overlap[0], overlap[1], overlap[2], overlap[3]);
			for (double dist : DISTANCES) {
				for (int yawOff : YAW_OFFSETS) {
					for (int elev : ELEVATIONS) {
						views.add(new View(side, dist, yawOff, elev, quad,
								String.format(Locale.ROOT, "%s_%s_x%d_%s_d%.0f_y%d_e%d", scene.name, mode, originX, side.getName(), dist, yawOff, elev)));
					}
				}
			}
		}
		List<Frame> withCushion = new ArrayList<>();
		for (View v : views) {
			withCushion.add(shoot(context, v.side, v.dist, v.yawOff, v.elev, v.quad, v.name));
		}
		// Same cameras again with the cushion gone: what the block faces should look like.
		world.getServer().runCommand("kill @e[type=minecraft:cushion]");
		context.waitFor(mc -> mc.level.getEntitiesOfClass(Cushion.class, new AABB(cell).inflate(1)).isEmpty(), 100);
		for (int i = 0; i < views.size(); i++) {
			View v = views.get(i);
			Frame base = shoot(context, v.side, v.dist, v.yawOff, v.elev, v.quad, v.name + "_base");
			Frame shot = withCushion.get(i);
			int[] c = count(shot, base, v.quad);
			results.add(new Result(scene.name, mode, originX, v.side, v.dist, v.yawOff, v.elev, c[0], c[1]));
			deleteQuietly(base.file);
			if (c[1] == 0 && !QUICK) {
				deleteQuietly(shot.file);
			}
		}
	}

	/** Builds the scene and returns the world Y of the cushion's bottom. */
	private static double build(ClientGameTestContext context, TestSingleplayerContext world, BlockPos cell, Scene scene) {
		var server = world.getServer();
		int x = cell.getX(), z = cell.getZ();
		server.runCommand("tick unfreeze");
		server.runCommand("kill @e[type=minecraft:cushion]");
		server.runCommand(String.format("fill %d %d %d %d %d %d air", x - 20, Y - 2, z - 20, x + 20, Y + 20, z + 20));
		server.runCommand(String.format("fill %d %d %d %d %d %d smooth_stone", x - 20, Y - 2, z - 20, x + 20, Y - 2, z + 20));
		server.runCommand(String.format("setblock %d %d %d %s", x, Y - 1, z, scene.support));
		context.waitTicks(2);

		double cushionY = Y - 1 + context.computeOnClient(mc -> {
			BlockPos below = new BlockPos(x, Y - 1, z);
			// Highest collision surface under the cushion's center, like CushionItem uses for composters, cauldrons and hoppers.
			double top = 0;
			for (AABB box : mc.level.getBlockState(below).getCollisionShape(mc.level, below).toAabbs()) {
				if (box.minX <= 0.5 && box.maxX >= 0.5 && box.minZ <= 0.5 && box.maxZ >= 0.5) top = Math.max(top, box.maxY);
			}
			return top;
		});
		server.runCommand(String.format(Locale.ROOT, "summon minecraft:cushion %.4f %.6f %.4f {Rotation:[%.1ff,0f],color:\"magenta\",block_pos:[I;%d,%d,%d]}",
				x + 0.5, cushionY, z + 0.5, scene.yaw, x, (int)Math.floor(cushionY), z));
		if (scene.block != null) {
			server.runCommand(String.format("setblock %d %d %d %s", x, Y, z, scene.block));
		}
		for (String extra : scene.extra) {
			// Neighbours on all four sides so walls grow an arm towards every face.
			for (Direction d : Direction.Plane.HORIZONTAL) {
				BlockPos n = cell.relative(d);
				server.runCommand(String.format("setblock %d %d %d %s", n.getX(), n.getY(), n.getZ(), extra));
			}
		}
		context.waitTicks(3);
		// Freeze so the cushion's survival check (every 100 ticks) can't remove it once a block shares its space.
		// Only after the blocks reached the client: a frozen server stops sending block changes.
		server.runCommand("tick freeze");
		context.waitFor(mc -> !mc.level.getEntitiesOfClass(Cushion.class, new AABB(cell).inflate(1)).isEmpty(), 100);
		context.waitFor(mc -> mc.levelRenderer.hasRenderedAllSections(), 200);
		return cushionY;
	}

	/**
	 * Returns {u0, u1, y0, y1}: the region of {@code side} (u runs along the face
	 * from 0 to 1, y is world Y) where a block face sits right on top of a cushion
	 * side, or null if no block face lines up there.
	 */
	private static double[] overlapOnSide(ClientGameTestContext context, BlockPos cell, Direction side, double cushionY) {
		return context.computeOnClient(mc -> {
			double best = 0;
			double[] found = null;
			for (BlockPos p : new BlockPos[] {cell, cell.below()}) {
				BlockState state = mc.level.getBlockState(p);
				// Only the shape's boxes that touch this side of the cell count.
				for (AABB box : state.getShape(mc.level, p).toAabbs()) {
					boolean touches = switch (side) {
						case NORTH -> box.minZ <= 1e-6;
						case SOUTH -> box.maxZ >= 1 - 1e-6;
						case WEST -> box.minX <= 1e-6;
						case EAST -> box.maxX >= 1 - 1e-6;
						default -> false;
					};
					if (!touches) {
						continue;
					}
					double y0 = Math.max(p.getY() + box.minY, cushionY);
					double y1 = Math.min(p.getY() + box.maxY, cushionY + CUSHION_HEIGHT);
					boolean alongX = side.getAxis() == Direction.Axis.Z;
					double u0 = alongX ? box.minX : box.minZ;
					double u1 = alongX ? box.maxX : box.maxZ;
					double area = (y1 - y0) * (u1 - u0);
					if (y1 - y0 > 2 * MARGIN + 0.01 && area > best) {
						best = area;
						found = new double[] {u0, u1, y0, y1};
					}
				}
			}
			return found;
		});
	}

	private static Vec3[] faceOf(BlockPos cell, Direction side, double y0, double y1) {
		return faceOf(cell, side, 0, 1, y0 + cell.getY(), y1 + cell.getY());
	}

	/** Corners of a rectangle on the outside plane of {@code side}, pulled in by {@link #MARGIN}. */
	private static Vec3[] faceOf(BlockPos cell, Direction side, double u0, double u1, double y0, double y1) {
		u0 += MARGIN;
		u1 -= MARGIN;
		y0 += MARGIN;
		y1 -= MARGIN;
		double x = cell.getX(), z = cell.getZ();
		Vec3[] q = new Vec3[4];
		double[][] uy = {{u0, y0}, {u1, y0}, {u1, y1}, {u0, y1}};
		for (int i = 0; i < 4; i++) {
			double u = uy[i][0], y = uy[i][1];
			q[i] = switch (side) {
				case NORTH -> new Vec3(x + u, y, z);
				case SOUTH -> new Vec3(x + u, y, z + 1);
				case WEST -> new Vec3(x, y, z + u);
				default -> new Vec3(x + 1, y, z + u);
			};
		}
		return q;
	}

	private record Shot(int px, int magenta) {
	}

	private record Frame(BufferedImage img, double[] cam, Path file) {
	}

	/** Puts the camera {@code dist} blocks out from the face center, looking at it, and counts magenta in the face. */
	private static Frame shoot(ClientGameTestContext context, Direction side, double dist, int yawOff, int elev, Vec3[] quad, String name) {
		Vec3 target = quad[0].add(quad[2]).scale(0.5);
		double out = Math.toRadians(side.toYRot()) + Math.toRadians(yawOff);
		// side.toYRot() is the yaw of something looking towards that side; a camera outside looks back.
		Vec3 dir = new Vec3(-Math.sin(out), 0, Math.cos(out));
		double h = Math.cos(Math.toRadians(elev)) * dist;
		Vec3 eye = target.add(dir.x * h, Math.sin(Math.toRadians(elev)) * dist, dir.z * h);
		Vec3 look = target.subtract(eye).normalize();
		float yaw = (float)Math.toDegrees(Math.atan2(-look.x, look.z));
		float pitch = (float)Math.toDegrees(-Math.asin(look.y));

		context.runOnClient(mc -> {
			mc.player.snapTo(eye.x, eye.y - mc.player.getEyeHeight(), eye.z, yaw, pitch);
			mc.player.setDeltaMovement(Vec3.ZERO);
		});
		context.waitTicks(2);
		Path file = context.takeScreenshot(TestScreenshotOptions.of(name).withDestinationDir(OUT).disableCounterPrefix());

		double[] cam = context.computeOnClient(mc -> {
			Camera c = mc.gameRenderer.mainCamera();
			Vec3 p = c.position();
			return new double[] {p.x, p.y, p.z, c.yRot(), c.xRot(), c.getFov()};
		});
		BufferedImage img;
		try {
			img = ImageIO.read(file.toFile());
		} catch (IOException e) {
			throw new RuntimeException(e);
		}
		return new Frame(img, cam, file);
	}

	/**
	 * Returns {pixels inside the face, pixels where the cushion shows}. With a baseline
	 * (same camera, no cushion), any pixel that changed is the cushion showing through,
	 * whatever its color: a cushion inside a block is lit by that block's (zero) light
	 * and renders almost black. Without one, magenta pixels are counted.
	 */
	private static int[] count(Frame frame, Frame baseline, Vec3[] quad) {
		BufferedImage img = frame.img;
		double[] cam = frame.cam;
		Vec3 eye = new Vec3(cam[0], cam[1], cam[2]);
		double yaw = Math.toRadians(cam[3]), pitch = Math.toRadians(cam[4]);
		Vec3 f = new Vec3(-Math.sin(yaw) * Math.cos(pitch), -Math.sin(pitch), Math.cos(yaw) * Math.cos(pitch));
		Vec3 right = f.cross(new Vec3(0, 1, 0)).normalize();
		Vec3 up = right.cross(f);
		int w = img.getWidth(), hgt = img.getHeight();
		double focal = (hgt / 2.0) / Math.tan(Math.toRadians(cam[5]) / 2);
		double[] sx = new double[4], sy = new double[4];
		for (int i = 0; i < 4; i++) {
			Vec3 v = quad[i].subtract(eye);
			double depth = v.dot(f);
			sx[i] = w / 2.0 + v.dot(right) / depth * focal;
			sy[i] = hgt / 2.0 - v.dot(up) / depth * focal;
		}
		int minX = Math.max(0, (int)Math.floor(min(sx))), maxX = Math.min(w - 1, (int)Math.ceil(max(sx)));
		int minY = Math.max(0, (int)Math.floor(min(sy))), maxY = Math.min(hgt - 1, (int)Math.ceil(max(sy)));
		int px = 0, magenta = 0;
		for (int y = minY; y <= maxY; y++) {
			for (int x = minX; x <= maxX; x++) {
				if (!inside(sx, sy, x + 0.5, y + 0.5)) {
					continue;
				}
				px++;
				int rgb = img.getRGB(x, y);
				int r = (rgb >> 16) & 255, g = (rgb >> 8) & 255, b = rgb & 255;
				if (baseline != null) {
					int o = baseline.img.getRGB(x, y);
					int diff = Math.abs(r - ((o >> 16) & 255)) + Math.abs(g - ((o >> 8) & 255)) + Math.abs(b - (o & 255));
					if (diff > 40) magenta++;
				} else if (r > 50 && r > g * 1.5 && b > g * 1.4) {
					magenta++;
				}
			}
		}
		return new int[] {px, magenta};
	}

	private static boolean inside(double[] xs, double[] ys, double x, double y) {
		boolean in = false;
		for (int i = 0, j = 3; i < 4; j = i++) {
			if ((ys[i] > y) != (ys[j] > y) && x < (xs[j] - xs[i]) * (y - ys[i]) / (ys[j] - ys[i]) + xs[i]) {
				in = !in;
			}
		}
		return in;
	}

	private static double min(double[] a) {
		double m = a[0];
		for (double v : a) m = Math.min(m, v);
		return m;
	}

	private static double max(double[] a) {
		double m = a[0];
		for (double v : a) m = Math.max(m, v);
		return m;
	}

	private static void deleteQuietly(Path p) {
		try {
			Files.deleteIfExists(p);
		} catch (IOException ignored) {
		}
	}

	private static void report(List<Result> results) {
		StringBuilder csv = new StringBuilder("scene,mode,origin_x,side,dist,yaw_off,elev,face_px,magenta_px\n");
		for (Result r : results) {
			csv.append(String.format(Locale.ROOT, "%s,%s,%d,%s,%.0f,%d,%d,%d,%d%n", r.scene, r.mode, r.originX, r.side.getName(), r.dist, r.yawOff, r.elev, r.px, r.magenta));
		}
		try {
			Files.createDirectories(OUT);
			Files.writeString(OUT.resolve("results.csv"), csv);
		} catch (IOException e) {
			throw new RuntimeException(e);
		}

		List<String> failures = new ArrayList<>();
		java.util.Map<String, Long> badByMode = new java.util.LinkedHashMap<>();
		for (Scene scene : SCENES) {
			if (!ONLY.isEmpty() && !List.of(ONLY.split(",")).contains(scene.name)) continue;
			for (String mode : MODES) {
				StringBuilder sides = new StringBuilder();
				int shots = 0, bad = 0;
				for (Direction side : Direction.Plane.HORIZONTAL) {
					int sideBad = 0, sideShots = 0;
					long mag = 0, px = 0;
					for (Result r : results) {
						if (r.scene.equals(scene.name) && r.mode.equals(mode) && r.side == side) {
							sideShots++;
							mag += r.magenta;
							px += r.px;
							if (r.magenta > 0) sideBad++;
						}
					}
					shots += sideShots;
					bad += sideBad;
					sides.append(String.format(Locale.ROOT, " %s=%d/%d(%.1f%%)", side.getName(), sideBad, sideShots, 100.0 * mag / Math.max(1, px)));
				}
				LOGGER.info(String.format(Locale.ROOT, "[cushion] %-22s %-8s shots_with_bleed=%d/%d %s", scene.name, mode, bad, shots, sides));
				badByMode.merge(mode, (long)bad, Long::sum);
				if (mode.equals("fixed") && bad > 0) failures.add(scene.name + " still z-fights with the fix (" + bad + " shots)");
				if (mode.equals("flush") && bad == 0) failures.add(scene.name + ": a flush cushion did not z-fight, so this scene can't detect the bug");
				if (shots == 0) failures.add(scene.name + " had no overlapping faces to check");
			}
		}
		LOGGER.info("[cushion] shots with bleed per mode: {}", badByMode);
		if (!failures.isEmpty()) {
			throw new AssertionError(String.join("\n", failures));
		}
	}

	/**
	 * vanilla: mod off. flush: cushion exactly one block wide, so its sides are exactly
	 * on the block faces (what z-fighting needs). fixed: the mod's inset. A number: that inset in blocks.
	 */
	private static void applyMode(ClientGameTestContext context, String mode) {
		context.runOnClient(mc -> {
			CushionFix.enabled = !mode.equals("vanilla");
			CushionFix.inset = switch (mode) {
				case "vanilla", "fixed" -> CushionFix.DEFAULT_INSET;
				case "flush" -> 0.0F;
				default -> Float.parseFloat(mode);
			};
		});
	}
}
