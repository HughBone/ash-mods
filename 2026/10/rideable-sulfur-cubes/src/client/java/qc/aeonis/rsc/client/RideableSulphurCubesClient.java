package qc.aeonis.rsc.client;

import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.player.LocalPlayer;
import qc.aeonis.rsc.RiderInput;

public class RideableSulphurCubesClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		RiderInput.sprintHeld = player -> player instanceof LocalPlayer local ? local.input.keyPresses.sprint() : player.isSprinting();
	}
}
