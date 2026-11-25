package com.centeredplants.test;

import com.centeredplants.CenteredPlants;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** A real client: singleplayer reload, dedicated server, and a server without the mod. */
public class ClientTests implements FabricClientGameTest {
	private static final BlockPos GROUND = new BlockPos(0, 99, 2);
	private static final BlockPos PLANT = GROUND.above();

	private static void check(boolean ok, String what) {
		if (!ok) {
			throw new AssertionError(what);
		}
		System.out.println("[client test] ok: " + what);
	}

	private static BlockState seen(ClientGameTestContext context, BlockPos pos) {
		return context.computeOnClient(mc -> mc.level.getBlockState(pos));
	}

	private static void setUp(TestServerContext server) {
		server.runCommand("gamemode creative @a");
		server.runCommand("fill -3 99 -3 3 99 5 grass_block");
		server.runCommand("item replace entity @a weapon.mainhand with poppy 64");
		server.runCommand("tp @a 0.5 100 0.5 0 45");
	}

	private static void sneakPlace(ClientGameTestContext context) {
		context.waitTicks(20);
		context.getInput().holdKey(o -> o.keyShift);
		context.waitTicks(5);
		context.getInput().lookAt(0f, 32.4f); // the top of GROUND, from sneaking eye height
		context.waitTicks(2);
		context.getInput().pressKey(o -> o.keyUse);
		context.waitTicks(1);
		context.getInput().releaseKey(o -> o.keyShift);
		context.waitTicks(20);
	}

	@Override
	public void runTest(ClientGameTestContext context) {
		TestWorldSave save;
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			save = world.getWorldSave();
			setUp(world.getServer());
			sneakPlace(context);
			world.getServer().runCommand("setblock 1 100 2 poppy");
			world.getServer().runCommand("setblock -1 100 3 lilac[half=lower,offset=false] strict");
			world.getServer().runCommand("setblock -1 101 3 lilac[half=upper,offset=false] strict");
			context.waitTicks(10);
			check(CenteredPlants.serverHasMod, "singleplayer counts as a server with the mod");
			BlockState server = world.getServer().computeOnServer(s -> s.overworld().getBlockState(PLANT));
			check(CenteredPlants.isCentered(server), "placed centered on the server: " + server);
			check(seen(context, PLANT) == server, "client agrees");
			check(!CenteredPlants.isCentered(seen(context, PLANT.east())), "normal poppy is not centered");
			world.getConnection().waitForChunksRender();
			context.takeScreenshot("centered-plants-placed");
		}

		try (TestSingleplayerContext world = save.open()) {
			world.getConnection().waitForChunksRender();
			check(CenteredPlants.isCentered(seen(context, PLANT)), "still centered after leaving and reopening the world");
			check(CenteredPlants.isCentered(seen(context, new BlockPos(-1, 101, 3))), "top half too");
			context.waitTicks(20);
			context.takeScreenshot("centered-plants-reopened");
		}

		try (TestDedicatedServerContext server = context.worldBuilder().createServer(); var connection = server.connect()) {
			setUp(server);
			sneakPlace(context);
			check(CenteredPlants.isCentered(seen(context, PLANT)), "centered on a dedicated server");
		}

		String address = System.getProperty("centeredplants.vanillaServer");
		if (address == null) {
			System.out.println("[client test] no vanilla server given, skipping");
			return;
		}
		context.runOnClient(mc -> ConnectScreen.startConnecting(new TitleScreen(), mc, ServerAddress.parseString(address),
			new ServerData("vanilla", address, ServerData.Type.OTHER), false, null));
		context.waitFor(mc -> mc.level != null && mc.player != null && mc.level.getBlockState(new BlockPos(0, 99, 5)).is(Blocks.GRASS_BLOCK), 1200);
		context.waitTicks(40);
		check(!CenteredPlants.serverHasMod, "vanilla server is recognised");
		// world_test.py puts these there; with shifted ids they'd look like something else.
		Block[] expected = {Blocks.CHEST, Blocks.BAMBOO_PLANKS, Blocks.DRIPSTONE_BLOCK, Blocks.SPRUCE_STAIRS};
		for (int i = 0; i < expected.length; i++) {
			BlockState state = seen(context, new BlockPos(i - 2, 100, 5));
			check(state.is(expected[i]), "vanilla server sent " + expected[i] + ", client sees " + state);
		}
		sneakPlace(context);
		BlockState placed = seen(context, PLANT);
		check(placed.is(Blocks.POPPY) && !CenteredPlants.isCentered(placed), "sneak-placing on a vanilla server is plain vanilla: " + placed);
		context.waitTicks(20);
		check(context.computeOnClient(mc -> mc.getConnection() != null && mc.getConnection().getConnection().isConnected()), "still connected");
		context.takeScreenshot("centered-plants-vanilla-server");
		context.runOnClient(mc -> mc.disconnectFromWorld(net.minecraft.network.chat.Component.literal("bye")));
		context.waitFor(mc -> mc.level == null);
		context.setScreen(TitleScreen::new);
	}
}
