package za.co.neroland.neroships.ship.motion;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import za.co.neroland.neroships.ship.pose.Point3;
import za.co.neroland.neroships.ship.pose.ShipPose;
import za.co.neroland.neroships.ship.pose.ShipTransform;

/**
 * Whether two hulls touch: how many of one hull's block runs overlap the other hull at given poses. A move is refused
 * only when it would push a hull further into another, so two ships that already overlap (a launch beside a ship, an old
 * world) can always sail apart. Ships only bump; nothing is damaged. Pure.
 */
public final class HullContact {

    /** A hull's runs by column, for looking up what stands at a place. */
    public static final class Columns {
        private final Map<Long, List<MoveRule.Segment>> byColumn = new HashMap<>();

        public Columns(MoveRule.Hull hull) {
            for (MoveRule.Segment s : hull.segments()) {
                byColumn.computeIfAbsent(key(s.x(), s.z()), k -> new ArrayList<>(1)).add(s);
            }
        }

        List<MoveRule.Segment> at(int x, int z) {
            return byColumn.getOrDefault(key(x, z), List.of());
        }

        private static long key(int x, int z) {
            return ((long) x << 32) ^ (z & 0xffffffffL);
        }
    }

    /** Overlaps smaller than this are a touch, not a push. */
    private static final double SKIN = 0.05;

    private HullContact() {
    }

    /** How many runs of {@code hull} at {@code pose} overlap {@code other} at {@code otherPose}. */
    public static int overlap(MoveRule.Hull hull, Point3 pivot, ShipPose pose, Columns other, Point3 otherPivot,
            ShipPose otherPose) {
        ShipTransform mine = new ShipTransform(pose, pivot);
        ShipTransform theirs = new ShipTransform(otherPose, otherPivot);
        // This hull's block sides, seen from the other ship: there its own blocks are axis-aligned unit squares.
        Point3 axis = theirs.vectorToShip(mine.vectorToWorld(new Point3(1, 0, 0)));
        double h = 0.5 - SKIN;
        int count = 0;
        for (MoveRule.Segment s : hull.segments()) {
            Point3 c = theirs.toShip(mine.toWorld(new Point3(s.x() + 0.5, s.y0(), s.z() + 0.5)));
            double top = c.y() + (s.y1() - s.y0() + 1);
            if (meets(other, c, top, axis, h)) {
                count++;
            }
        }
        return count;
    }

    private static boolean meets(Columns other, Point3 c, double top, Point3 axis, double h) {
        int cx = (int) Math.floor(c.x());
        int cz = (int) Math.floor(c.z());
        for (int x = cx - 1; x <= cx + 1; x++) {
            for (int z = cz - 1; z <= cz + 1; z++) {
                for (MoveRule.Segment o : other.at(x, z)) {
                    if (c.y() + SKIN < o.y1() + 1 && top - SKIN > o.y0()
                            && MoveRule.overlaps(c.x(), c.z(), axis.x(), axis.z(), h, x + SKIN, z + SKIN, x + 1 - SKIN,
                                    z + 1 - SKIN)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }
}
