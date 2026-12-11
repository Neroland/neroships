package za.co.neroland.neroships.link;

import java.util.List;
import java.util.UUID;

import za.co.neroland.neroships.fleet.FleetView;

/**
 * Where the link module reads ships and acts: the live server ({@link ServerShipLinkSource}) or a fake in tests. A
 * source returns every afloat ship, whoever owns it; {@link ShipLinkSnapshots} and {@link ShipLinkActions} do the
 * scoping.
 */
public interface ShipLinkSource {

    /** What an anchor request came to. */
    enum AnchorOutcome {
        /** The anchor goes down once the ship stops (at once if it is at rest). */
        ANCHORING,
        /** It was already at anchor. */
        ALREADY_ANCHORED,
        /** The game refused it (rights changed, or the ship is mid-transfer). */
        REFUSED,
        /** The ship is no longer afloat. */
        GONE
    }

    /** Every afloat ship. */
    List<FleetView> ships();

    /** Whether {@code player} is online. */
    boolean online(UUID player);

    /** Drops ship {@code shipId}'s anchor for online {@code player}, through the helm's own path. */
    AnchorOutcome anchor(UUID player, int shipId);
}
