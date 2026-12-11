package za.co.neroland.neroships.fleet;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

import za.co.neroland.neroships.ship.crew.Role;

/**
 * Who sees which ship outside the world itself (map layers, the companion app), and the course line. Pure.
 *
 * <p>A ship is shown only to the people on it: its owner, captains and crew. An unowned ship has nobody on it, so it
 * is shown to nobody; in the world it is seen like any build by players near it, and that is all. Operators get no
 * wider view here: the remote surfaces follow the lists, never the permission level.
 */
public final class FleetRules {

    /** Length of the course line ahead of the bow, in blocks. */
    public static final int COURSE_LENGTH = 48;

    private FleetRules() {
    }

    /** {@code player}'s role on {@code ship} for the remote surfaces: {@link Role#NONE} on an unowned ship. */
    public static Role roleOf(FleetView ship, UUID player) {
        if (player == null || !ship.crew().owned()) {
            return Role.NONE;
        }
        return ship.crew().roleOf(player);
    }

    /** The ships {@code player} is on, in id order. */
    public static List<FleetView> visibleTo(Collection<FleetView> ships, UUID player) {
        List<FleetView> out = new ArrayList<>();
        for (FleetView v : ships) {
            if (roleOf(v, player) != Role.NONE) {
                out.add(v);
            }
        }
        out.sort((a, b) -> Integer.compare(a.id(), b.id()));
        return out;
    }

    /** The owner of {@code ship}, or {@code null} when it is unowned. */
    public static UUID ownerOf(FleetView ship) {
        return ship.crew().owner().orElse(null);
    }

    /** The point {@code length} blocks ahead of the pivot along the bearing: {@code {x, z}}. */
    public static int[] ahead(FleetView ship, int length) {
        double rad = Math.toRadians(ship.bearing());
        int x = (int) Math.round(ship.x() + Math.sin(rad) * length);
        int z = (int) Math.round(ship.z() - Math.cos(rad) * length);
        return new int[] {x, z};
    }
}
