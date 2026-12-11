package za.co.neroland.neroships.link;

import java.util.UUID;

import com.google.gson.JsonObject;

import za.co.neroland.nerolandcore.link.LinkEvent;
import za.co.neroland.nerolandcore.link.NeroLinkRegistry;
import za.co.neroland.neroships.fleet.FleetView;
import za.co.neroland.neroships.fleet.ShipHandles;
import za.co.neroland.neroships.telemetry.NeroShipsTelemetry;

/**
 * The link module's events, each for one ship's owner only: {@code ship_anchored}, {@code ship_weighed} and
 * {@code ship_moored}. The payload is the ship's handle and its crew count: no name, no position, no UUID. A failure
 * to publish never reaches gameplay.
 */
public final class ShipLinkEvents {

    private ShipLinkEvents() {
    }

    /** The payload for {@code ship}. */
    public static JsonObject payload(FleetView ship) {
        JsonObject o = new JsonObject();
        o.addProperty("ship", ShipHandles.of(ship.id()));
        o.addProperty("crew", ship.crewCount());
        return o;
    }

    /** Publishes {@code topic} about {@code ship} to {@code owner}. */
    public static void publish(UUID owner, String topic, FleetView ship) {
        if (owner == null || !ShipLinkModule.TOPICS.contains(topic)) {
            return;
        }
        try {
            NeroLinkRegistry.eventBus().publish(LinkEvent.forPlayer(ShipLinkModule.MODULE_ID, topic, owner,
                    payload(ship)));
        } catch (RuntimeException | LinkageError e) {
            NeroShipsTelemetry.captureHandledException(e, "link-module", "publish");
        }
    }
}
