package za.co.neroland.neroships.ship.combat;

import za.co.neroland.neroships.ship.pose.Point3;

/** How a swimming creature keeps to the water and goes round what it hunts. Pure. */
public final class Swim {

    /** Where there is water; false for a place that is not loaded. */
    @FunctionalInterface
    public interface Water {
        boolean at(double x, double y, double z);
    }

    private Swim() {
    }

    /** Whether a creature {@code height} tall with its feet at {@code at} is wholly in the water. */
    public static boolean covered(Water water, Point3 at, double height) {
        return water.at(at.x(), at.y() + 0.05, at.z()) && water.at(at.x(), at.y() + height, at.z());
    }

    /**
     * The part of {@code want} that keeps the creature covered: all of it, then without its rise or fall, then along
     * one side only, else nothing.
     */
    public static Point3 step(Water water, Point3 at, Point3 want, double height) {
        Point3[] tries = {want, new Point3(want.x(), 0, want.z()), new Point3(want.x(), 0, 0),
                new Point3(0, 0, want.z()), new Point3(0, want.y(), 0)};
        for (Point3 t : tries) {
            // Look a little further than one step, so it turns before the shore and not on it.
            double flat = Math.hypot(t.x(), t.z());
            double ahead = flat < 1.0e-6 ? 0 : 0.6 / flat;
            if (covered(water, at.plus(t), height) && covered(water,
                    new Point3(at.x() + t.x() * (1 + ahead), at.y() + t.y(), at.z() + t.z() * (1 + ahead)), height)) {
                return t;
            }
        }
        return new Point3(0, 0, 0);
    }

    /**
     * The level direction (length 1) that takes something at {@code at} round {@code centre}, {@code radius} away:
     * {@code way} 1 clockwise from above, -1 the other way. Further out it bends in, closer it bends out.
     */
    public static Point3 round(Point3 at, Point3 centre, double radius, int way) {
        double dx = at.x() - centre.x();
        double dz = at.z() - centre.z();
        double d = Math.hypot(dx, dz);
        if (d < 1.0e-6) {
            return new Point3(1, 0, 0);
        }
        double ox = dx / d;
        double oz = dz / d;
        double in = Math.max(-1.5, Math.min(1.5, (d - radius) / 4));
        double x = -oz * way - ox * in;
        double z = ox * way - oz * in;
        double l = Math.hypot(x, z);
        return new Point3(x / l, 0, z / l);
    }

    /** {@code yaw} turned toward {@code want} by at most {@code most} degrees, the short way round. */
    public static double turn(double yaw, double want, double most) {
        double d = (want - yaw) % 360;
        d = d >= 180 ? d - 360 : d < -180 ? d + 360 : d;
        return yaw + Math.max(-most, Math.min(most, d));
    }

    /** The yaw, as Minecraft counts it, of level direction {@code x}, {@code z}. */
    public static double yaw(double x, double z) {
        return Math.toDegrees(Math.atan2(-x, z));
    }

    /** The level direction of {@code yaw}. */
    public static Point3 ahead(double yaw) {
        double r = Math.toRadians(yaw);
        return new Point3(-Math.sin(r), 0, Math.cos(r));
    }
}
