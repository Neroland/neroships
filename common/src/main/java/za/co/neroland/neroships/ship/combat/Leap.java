package za.co.neroland.neroships.ship.combat;

import za.co.neroland.neroships.ship.pose.Point3;

/** A leap from one deck to another: how hard to jump so that vanilla's own fall lands on the spot. Pure. */
public final class Leap {

    /** The longest leap, in blocks. */
    public static final double REACH = 20;
    /** Vanilla's fall in the air: what gravity takes, and what is left of the speed after each tick. */
    static final double GRAVITY = 0.08;
    static final double FALL_DRAG = 0.98;
    static final double AIR_DRAG = 0.91;
    /** How far above the spot the leap comes in. */
    private static final double CLEARANCE = 0.6;

    private Leap() {
    }

    static int ticks(double flat) {
        return (int) Math.round(Math.max(8, Math.min(22, 8 + flat * 0.7)));
    }

    /** The speed to leave {@code from} with to come down at {@code to}, blocks per tick. */
    public static Point3 speed(Point3 from, Point3 to) {
        double dx = to.x() - from.x();
        double dz = to.z() - from.z();
        int ticks = ticks(Math.hypot(dx, dz));
        double flat = 0;
        double rise = 0;
        double fallen = 0;
        double h = 1;
        double v = 1;
        double fall = 0;
        for (int t = 0; t < ticks; t++) {
            flat += h;
            rise += v;
            fallen += fall;
            h *= AIR_DRAG;
            v *= FALL_DRAG;
            fall = (fall - GRAVITY) * FALL_DRAG;
        }
        return new Point3(dx / flat, (to.y() - from.y() + CLEARANCE - fallen) / rise, dz / flat);
    }
}
