package za.co.neroland.neroships.ship.combat;

import za.co.neroland.neroships.ship.pose.Point3;

/** Where a gun can point: along the look of whoever fires it, but only so far from the side it faces. Pure. */
public final class Aim {

    /** Degrees to either side of the facing side. */
    public static final double YAW = 35;
    public static final double DOWN = -10;
    public static final double UP = 35;
    /** How fast a shot leaves the muzzle, blocks per tick, and what slows and drops it each tick. */
    public static final double SPEED = 2.2;
    public static final double GRAVITY = 0.05;
    public static final double DRAG = 0.99;

    private Aim() {
    }

    /** {@code look} brought within the gun's reach; a unit vector. {@code facingX}, {@code facingZ}: the gun's side. */
    public static Point3 clamp(Point3 look, double facingX, double facingZ) {
        double flat = Math.hypot(look.x(), look.z());
        double pitch = Math.toDegrees(Math.atan2(look.y(), flat));
        double gun = Math.toDegrees(Math.atan2(facingX, facingZ));
        double yaw = flat < 1.0e-6 ? 0 : wrap(Math.toDegrees(Math.atan2(look.x(), look.z())) - gun);
        return direction(gun + Math.max(-YAW, Math.min(YAW, yaw)), Math.max(DOWN, Math.min(UP, pitch)));
    }

    /** Whether {@code look} is roughly toward the side the gun faces, within 60 degrees. */
    public static boolean toward(Point3 look, double facingX, double facingZ) {
        double flat = Math.hypot(look.x(), look.z());
        return flat > 1.0e-6 && (look.x() * facingX + look.z() * facingZ) / flat > 0.5;
    }

    private static Point3 direction(double yaw, double pitch) {
        double y = Math.toRadians(yaw);
        double p = Math.toRadians(pitch);
        return new Point3(Math.sin(y) * Math.cos(p), Math.sin(p), Math.cos(y) * Math.cos(p));
    }

    /**
     * The direction that brings a shot from {@code from} to {@code to}, aiming over the drop; for guns nobody aims.
     * Steps the flight at a few pitches and keeps the best, so it agrees with what the shot does.
     */
    public static Point3 lob(Point3 from, Point3 to) {
        double dx = to.x() - from.x();
        double dz = to.z() - from.z();
        double flat = Math.hypot(dx, dz);
        double yaw = Math.toDegrees(Math.atan2(dx, dz));
        double best = Double.MAX_VALUE;
        double pitch = 0;
        for (double p = DOWN; p <= UP; p += 0.5) {
            double miss = Math.abs(heightAt(p, flat) - (to.y() - from.y()));
            if (miss < best) {
                best = miss;
                pitch = p;
            }
        }
        return direction(yaw, pitch);
    }

    /** How high above the muzzle a shot at {@code pitch} is once it has flown {@code flat} blocks; far below if never. */
    static double heightAt(double pitch, double flat) {
        double vx = Math.cos(Math.toRadians(pitch)) * SPEED;
        double vy = Math.sin(Math.toRadians(pitch)) * SPEED;
        double x = 0;
        double y = 0;
        for (int t = 0; t < 120; t++) {
            if (x + vx >= flat) {
                return y + vy * (flat - x) / vx;
            }
            x += vx;
            y += vy;
            vx *= DRAG;
            vy = vy * DRAG - GRAVITY;
        }
        return -1.0e6;
    }

    private static double wrap(double degrees) {
        double d = degrees % 360;
        return d >= 180 ? d - 360 : d < -180 ? d + 360 : d;
    }
}
