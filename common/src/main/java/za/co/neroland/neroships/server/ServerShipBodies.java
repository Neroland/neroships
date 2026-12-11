package za.co.neroland.neroships.server;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

import za.co.neroland.neroships.deck.ShipBodies;
import za.co.neroland.neroships.ship.ShipLifecycle;
import za.co.neroland.neroships.ship.ShipRecord;
import za.co.neroland.neroships.ship.pose.ShipPose;
import za.co.neroland.neroships.ship.pose.ShipTransform;
import za.co.neroland.neroships.ship.storage.ShipStore;
import za.co.neroland.neroships.ship.transfer.ShipTransfer;

/**
 * Hands {@link ShipBodies} the server's ships (afloat, mooring, or launching once their plot is written), each at its
 * presented pose: its live pose raised by its bob.
 */
public final class ServerShipBodies {

    private ServerShipBodies() {
    }

    /**
     * Refreshes every server level's ships. Called each server tick after the ships have moved, on server start, and
     * after a launch, a mooring or a pose change, so an entity never ticks against a ship that is not where it is.
     */
    public static void refresh(MinecraftServer server) {
        Map<ServerLevel, List<ShipBodies.Body>> byLevel = new HashMap<>();
        ShipStore store = ShipStore.get(server);
        for (ShipRecord ship : store.snapshot()) {
            if (!ShipTransfer.present(store, ship)) {
                continue;
            }
            ServerLevel level = ShipTransfer.levelOf(server, ship.dimension());
            if (level != null) {
                ShipPose pose = ShipSailing.presented(ship, level.getGameTime());
                ShipBuoyancy.State buoy = ShipBuoyancy.known(ship.id());
                byte[] water = buoy == null ? null : buoy.waterClasses();
                byLevel.computeIfAbsent(level, l -> new ArrayList<>()).add(ShipBodies.Body.of(ship.id(),
                        ship.plotOrigin(), ship.size(), new ShipTransform(pose, ship.pivot()), water));
            }
        }
        for (ServerLevel level : server.getAllLevels()) {
            ShipBodies.set(level, byLevel.getOrDefault(level, List.of()));
        }
    }
}
