package gravity_changer.command;

import gravity_changer.api.GravityChangerAPI;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;

/**
 * Periodically randomizes the base gravity direction of every player.
 */
public class GravityChaosMode {
    public static final int DEFAULT_INTERVAL_TICKS = 20 * 60; // 60 seconds
    
    private static boolean enabled = false;
    private static int intervalTicks = DEFAULT_INTERVAL_TICKS;
    private static int tickCounter = 0;
    
    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(GravityChaosMode::onServerTick);
    }
    
    public static boolean isEnabled() {
        return enabled;
    }
    
    public static int getIntervalTicks() {
        return intervalTicks;
    }
    
    public static void setEnabled(boolean newEnabled, int newIntervalTicks) {
        enabled = newEnabled;
        intervalTicks = newIntervalTicks;
        tickCounter = 0;
    }
    
    private static void onServerTick(MinecraftServer server) {
        if (!enabled) {
            return;
        }
        
        tickCounter++;
        if (tickCounter < intervalTicks) {
            return;
        }
        tickCounter = 0;
        
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            RandomSource random = player.serverLevel().random;
            GravityChangerAPI.setBaseGravityDirection(player, Direction.getRandom(random));
        }
    }
}
