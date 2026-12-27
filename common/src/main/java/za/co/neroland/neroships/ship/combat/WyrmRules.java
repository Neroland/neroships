package za.co.neroland.neroships.ship.combat;

import za.co.neroland.neroships.ship.pose.Point3;

/** How the Tidewyrm fights: how far off it circles, what it does next, and where its brine goes. Pure. */
public final class WyrmRules {

    /** What it does after a while of circling. */
    public enum Move {
        SPIT,
        RAM,
        DIVE
    }

    /** What pulls a ball of brine down, blocks per tick each tick, and how fast it goes about level. */
    public static final double BRINE_GRAVITY = 0.05;
    private static final double BRINE_SPEED = 0.95;
    /** The leap out of the water: its speed at the start and what gravity takes each tick. */
    public static final double LEAP = 1.0;
    public static final double LEAP_GRAVITY = 0.045;
    /** Water it needs, in blocks, to dive and leap. */
    public static final int DEPTH = 7;

    private WyrmRules() {
    }

    /** How far from the middle of a hull {@code sizeX} by {@code sizeZ} it circles. */
    public static double radius(int sizeX, int sizeZ) {
        return Math.hypot(sizeX, sizeZ) / 2 + 9;
    }

    /** Ticks of circling before the next move, shorter the more it is hurt; {@code health} and {@code roll} 0 to 1. */
    public static int circleTicks(double health, double roll) {
        return (int) (60 + 60 * health + 40 * roll);
    }

    /** The next move; never the same twice, and {@code roll} from 0 up to 1. */
    public static Move next(Move last, double roll) {
        Move[] all = Move.values();
        if (last == null) {
            return all[(int) (roll * all.length) % all.length];
        }
        return all[(last.ordinal() + 1 + (roll < 0.5 ? 0 : 1)) % all.length];
    }

    /** Balls of brine in one go: three once it is down to half its health. */
    public static int brine(double health) {
        return health <= 0.5 ? 3 : 1;
    }

    /** The speed that takes a ball of brine from {@code from} to {@code to}, falling by {@link #BRINE_GRAVITY}. */
    public static Point3 lob(Point3 from, Point3 to) {
        Point3 d = to.minus(from);
        int ticks = Math.max(8, (int) Math.ceil(Math.hypot(d.x(), d.z()) / BRINE_SPEED));
        // Each tick moves first and falls after, so ticks * (ticks - 1) / 2 steps of gravity have added up.
        return new Point3(d.x() / ticks, d.y() / ticks + BRINE_GRAVITY * (ticks - 1) / 2, d.z() / ticks);
    }

    /** How thick the body is at segment {@code n} of {@code of} (0 the head), as a radius in blocks. */
    public static double girth(int n, int of) {
        return n == 0 ? 1.9 : 1.6 - 0.9 * n / of;
    }

    /**
     * How far along the way from {@code from} to {@code to} (0 to 1) it first comes within {@code radius} of
     * {@code middle}; {@link Double#NaN} if it never does.
     */
    public static double meets(Point3 from, Point3 to, Point3 middle, double radius) {
        Point3 d = to.minus(from);
        Point3 m = from.minus(middle);
        double c = dot(m, m) - radius * radius;
        if (c <= 0) {
            return 0;
        }
        double a = dot(d, d);
        double b = dot(m, d);
        double root = b * b - a * c;
        if (a < 1.0e-12 || root < 0) {
            return Double.NaN;
        }
        double t = (-b - Math.sqrt(root)) / a;
        return t >= 0 && t <= 1 ? t : Double.NaN;
    }

    private static double dot(Point3 a, Point3 b) {
        return a.x() * b.x() + a.y() * b.y() + a.z() * b.z();
    }
}
