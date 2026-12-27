package za.co.neroland.neroships.server;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.AABB;

import za.co.neroland.neroships.deck.ShipBodies;
import za.co.neroland.neroships.ship.ShipRecord;
import za.co.neroland.neroships.ship.motion.HullContact;
import za.co.neroland.neroships.ship.motion.MoveRule;
import za.co.neroland.neroships.ship.pose.ShipPose;

/**
 * Keeps ships out of each other: the move test's {@link MoveRule.Obstacles} made of the other afloat ships near one
 * ship. A ship whose bounds are clear of every other costs one box test a tick.
 */
final class ShipContact {

    /** How far round a ship's bounds others are looked for: more than a ship moves or turns in a tick. */
    private static final double MARGIN = 2.0;

    private record Other(HullContact.Columns columns, ShipBodies.Body body, int now) { }

    private ShipContact() {
    }

    static MoveRule.Obstacles around(ServerLevel level, ShipRecord ship, ShipBuoyancy.State buoy, ShipPose pose) {
        ShipBodies.Body[] bodies = ShipBodies.bodies(level);
        if (bodies.length < 2 || buoy.hull() == null) {
            return MoveRule.Obstacles.NONE;
        }
        AABB near = null;
        for (ShipBodies.Body b : bodies) {
            if (b.shipId() == ship.id()) {
                near = b.bounds().inflate(MARGIN);
            }
        }
        if (near == null) {
            return MoveRule.Obstacles.NONE;
        }
        List<Other> others = new ArrayList<>(1);
        for (ShipBodies.Body b : bodies) {
            ShipBuoyancy.State s = b.shipId() == ship.id() || !b.bounds().intersects(near) ? null
                    : ShipBuoyancy.known(b.shipId());
            if (s != null && s.columns() != null) {
                others.add(new Other(s.columns(), b, HullContact.overlap(buoy.hull(), ship.pivot(), pose, s.columns(),
                        b.transform().pivot(), b.transform().pose())));
            }
        }
        if (others.isEmpty()) {
            return MoveRule.Obstacles.NONE;
        }
        return to -> {
            for (Other o : others) {
                if (HullContact.overlap(buoy.hull(), ship.pivot(), to, o.columns(), o.body().transform().pivot(),
                        o.body().transform().pose()) > o.now()) {
                    return true;
                }
            }
            return false;
        };
    }
}
