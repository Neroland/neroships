package za.co.neroland.neroships.server;

import net.minecraft.server.MinecraftServer;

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
        ShipTransfer.recover(server);
        ShipTransfer.holdAfloatPlots(server);
    }
}
