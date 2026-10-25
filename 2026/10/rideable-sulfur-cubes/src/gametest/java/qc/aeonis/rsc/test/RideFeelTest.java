package qc.aeonis.rsc.test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.TestInput;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.cubemob.SulfurCube;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import qc.aeonis.rsc.SulfurCubeState;

/**
 * Rides a planks-filled sulfur cube through a few scripted runs and logs how it
 * moves each tick, so riding feel can be measured instead of guessed.
 *
 * <p>Runs on a stone platform high in the sky with a wall at the far end. Each run
 * writes a CSV to {@code ride-feel/} in the run directory and logs a summary line.
 */
public class RideFeelTest implements FabricClientGameTest {
	private static final Logger LOGGER = LoggerFactory.getLogger("rideable-sulfur-cubes-test");
	private static final int FLOOR_Y = 150;
	private static final int WALL_Z = 120;

	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getServer().runCommand("difficulty easy");
			world.getServer().runCommand("gamerule advance_time false");
			world.getServer().runCommand("forceload add -64 -32 64 " + (WALL_Z + 16));
			world.getServer().runCommand("fill -40 " + FLOOR_Y + " -20 40 " + FLOOR_Y + " " + WALL_Z + " minecraft:smooth_stone");
			world.getServer().runCommand("fill -40 " + (FLOOR_Y + 1) + " " + WALL_Z + " 40 " + (FLOOR_Y + 8) + " " + WALL_Z + " minecraft:stone");
			world.getServer().runCommand("tp @p 0 " + (FLOOR_Y + 1) + " 0 0 0");
			world.getServer().runCommand("summon minecraft:sulfur_cube 0 " + (FLOOR_Y + 1) + " 2 {Tags:[\"ride\"],equipment:{body:{id:\"minecraft:oak_planks\",count:1}}}");
			context.waitTicks(40);

			world.getServer().runOnServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				SulfurCube cube = player.level().getEntitiesOfClass(SulfurCube.class, player.getBoundingBox().inflate(10), e -> e.entityTags().contains("ride")).getFirst();
				SulfurCubeState.setTamed(cube, true);
				SulfurCubeState.setOwnerUuid(cube, player.getUUID());
				player.startRiding(cube, true, true);
			});
			context.waitFor(mc -> mc.player != null && mc.player.getVehicle() instanceof SulfurCube);
			context.waitTicks(20);

			String info = context.computeOnClient(mc -> {
				LivingEntity cube = (LivingEntity)mc.player.getVehicle();
				return String.format(Locale.ROOT, "controller=%s local_authority=%b size=%d bounciness=%.2f friction_mod=%.3f air_drag_mod=%.3f body=%s",
						cube.getControllingPassenger(), cube.isLocalInstanceAuthoritative(),
						((SulfurCube)cube).getSize(),
						cube.getAttributeValue(Attributes.BOUNCINESS),
						cube.getAttributeValue(Attributes.FRICTION_MODIFIER),
						cube.getAttributeValue(Attributes.AIR_DRAG_MODIFIER),
						cube.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.BODY));
			});
			LOGGER.info("[ride-feel] cube {}", info);

			TestInput input = context.getInput();
			run(context, "drive", 0, input2 -> {}, step -> {
				if (step == 0) input.holdKey(o -> o.keyUp);
				if (step == 60) input.releaseKey(o -> o.keyUp);
			}, 100);
			run(context, "standing_jump", 0, input2 -> {}, step -> {
				if (step == 5) input.holdKey(o -> o.keyJump);
				if (step == 25) input.releaseKey(o -> o.keyJump);
			}, 90);
			run(context, "moving_jump", 0, input2 -> {}, step -> {
				if (step == 0) input.holdKey(o -> o.keyUp);
				if (step == 20) input.holdKey(o -> o.keyJump);
				if (step == 40) input.releaseKey(o -> o.keyJump);
				if (step == 90) input.releaseKey(o -> o.keyUp);
			}, 120);
			run(context, "wall", WALL_Z - 30, input2 -> {}, step -> {
				if (step == 0) {
					input.holdKey(o -> o.keyUp);
					input.holdKey(o -> o.keySprint);
				}
				if (step == 50) {
					input.releaseKey(o -> o.keyUp);
					input.releaseKey(o -> o.keySprint);
				}
			}, 90);
		}
	}

	private record Sample(int tick, Vec3 pos, Vec3 motion, boolean onGround) {
	}

	private static void run(ClientGameTestContext context, String name, int startZ, Consumer<TestInput> unused, java.util.function.IntConsumer script, int ticks) {
		context.runOnClient(mc -> {
			Entity cube = mc.player.getVehicle();
			cube.setPos(0.5, FLOOR_Y + 1, startZ + 0.5);
			cube.setDeltaMovement(Vec3.ZERO);
			mc.player.setYRot(0.0F);
			mc.player.setXRot(10.0F);
		});
		context.waitTicks(30);

		List<Sample> samples = new ArrayList<>();
		for (int step = 0; step < ticks; step++) {
			script.accept(step);
			context.waitTick();
			final int tick = step;
			samples.add(context.computeOnClient(mc -> {
				Entity cube = mc.player.getVehicle();
				return new Sample(tick, cube.position(), cube.getDeltaMovement(), cube.onGround());
			}));
		}
		report(name, startZ, samples);
	}

	private static void report(String name, int startZ, List<Sample> samples) {
		StringBuilder csv = new StringBuilder("tick,x,y,z,vx,vy,vz,hspeed,on_ground\n");
		double topSpeed = 0;
		double peakY = 0;
		int groundToggles = 0;
		int airTicks = 0;
		Boolean lastGround = null;
		double floor = FLOOR_Y + 1;
		for (Sample s : samples) {
			double h = Math.hypot(s.motion.x, s.motion.z);
			topSpeed = Math.max(topSpeed, h);
			peakY = Math.max(peakY, s.pos.y - floor);
			if (!s.onGround) airTicks++;
			if (lastGround != null && lastGround != s.onGround) groundToggles++;
			lastGround = s.onGround;
			csv.append(String.format(Locale.ROOT, "%d,%.3f,%.3f,%.3f,%.3f,%.3f,%.3f,%.3f,%b%n",
					s.tick, s.pos.x, s.pos.y, s.pos.z, s.motion.x, s.motion.y, s.motion.z, h, s.onGround));
		}
		Sample last = samples.getLast();
		double distance = last.pos.z - (startZ + 0.5);
		try {
			Path dir = Path.of("ride-feel");
			Files.createDirectories(dir);
			Files.writeString(dir.resolve(name + ".csv"), csv);
		} catch (IOException e) {
			throw new RuntimeException(e);
		}
		LOGGER.info(String.format(Locale.ROOT,
				"[ride-feel] %-13s distance=%.2f top_hspeed=%.3f peak_height=%.2f air_ticks=%d/%d ground_toggles=%d final_z=%.2f",
				name, distance, topSpeed, peakY, airTicks, samples.size(), groundToggles, last.pos.z));
	}
}
