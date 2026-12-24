package de.nohand;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.world.entity.player.Player;

/** Einstieg der Mod. */
public final class NoHand implements ClientModInitializer {
    /** In diesem Tick hat die eigene Figur zuletzt an einem Block abgebaut. */
    private static int lastMiningTick = -1;

    @Override
    public void onInitializeClient() {
        Settings.load(FabricLoader.getInstance().getConfigDir().resolve("nohand.properties"));
    }

    public static void onMining(Player player) {
        lastMiningTick = player.tickCount;
    }

    /** Das Spiel schwingt die Hand direkt nach dem Abbauen, also noch im selben Tick. */
    public static boolean isMining(Player player) {
        return player.tickCount == lastMiningTick;
    }
}
