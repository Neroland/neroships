package za.co.neroland.neroships.server;

import net.minecraft.server.MinecraftServer;

import za.co.neroland.neroships.ship.storage.ShipStore;
import za.co.neroland.neroships.ship.transfer.ShipTransfer;

/** Server lifecycle hooks, called from each loader's own server events. */
public final class ShipServer {

    private ShipServer() {
    }

    /**
     * On server start: finish a transfer the last session left open (completed or rolled back from its journal entry,
     * so one copy of every block remains), then make sure every afloat ship's plot is held loaded.
     */
    public static void onServerStarted(MinecraftServer server) {
        clearSession();
        ShipTransfer.recover(server);
        ShipTransfer.holdAfloatPlots(server);
    }

    /** Each server tick, after the world has ticked: pilots, then motion, then what each player is sent. */
    public static void onServerTick(MinecraftServer server) {
        ShipPilots.tick(server);
        ShipSailing.tick(server);
        ShipSailing.prune(ShipStore.get(server));
        ShipTracking.tick(server);
    }

    /** When the server stops: write every moving ship's pose, then forget all session memory. */
    public static void onServerStopping(MinecraftServer server) {
        ShipSailing.settleAll(server);
        clearSession();
    }

    /** Moors a ship at its live pose: its motion is settled into its record first, then {@link ShipTransfer#moor}. */
    public static ShipTransfer.Result moor(MinecraftServer server, int shipId) {
        ShipSailing.settle(server, shipId);
        return ShipTransfer.moor(server, shipId);
    }

    private static void clearSession() {
        ShipPilots.clear();
        ShipSailing.clear();
        ShipTracking.clear();
    }
}
