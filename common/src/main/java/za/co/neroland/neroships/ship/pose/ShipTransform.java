package za.co.neroland.neroships.ship.pose;

/**
 * Maps between ship space and world space for one pose. Ship space is the ship's storage plot, relative to the plot
 * origin (block units, doubles). The ship turns about its pivot, a fixed point in ship space (the helm cell's
 * centre); the pose says where in the world that pivot is and the ship's yaw. Yaw only: Y is translated, never
 * turned.
 *
 * <p>{@code world = R(yaw) * (ship - pivot) + pose}, and the inverse. {@code R} turns clockwise as seen from above:
 * {@code x' = x cos - z sin}, {@code z' = x sin + z cos}. Whole quarter turns use exact sines so grid points map onto
 * grid points with no rounding drift. Pure and immutable.
 */
public final class ShipTransform {

    private final ShipPose pose;
    private final Point3 pivot;
    private final double cos;
    private final double sin;

    public ShipTransform(ShipPose pose, Point3 pivot) {
        this.pose = pose;
        this.pivot = pivot;
        double yaw = pose.normalisedYaw();
        if (yaw % 90.0 == 0.0) {
            int q = (int) (yaw / 90.0);
            this.cos = q == 0 ? 1 : q == 2 ? -1 : 0;
            this.sin = q == 1 ? 1 : q == 3 ? -1 : 0;
        } else {
            double r = Math.toRadians(yaw);
            this.cos = Math.cos(r);
            this.sin = Math.sin(r);
        }
    }

    public ShipPose pose() {
        return pose;
    }

    public Point3 pivot() {
        return pivot;
    }

    /** A point in ship space to world space. */
    public Point3 toWorld(Point3 ship) {
        Point3 turned = turn(ship.minus(pivot), cos, sin);
        return turned.plus(pose.position());
    }

    /** A point in world space to ship space. */
    public Point3 toShip(Point3 world) {
        Point3 turned = turn(world.minus(pose.position()), cos, -sin);
        return turned.plus(pivot);
    }

    /** A direction or displacement in ship space to world space (turned, never translated). */
    public Point3 vectorToWorld(Point3 shipVector) {
        return turn(shipVector, cos, sin);
    }

    /** A direction or displacement in world space to ship space. */
    public Point3 vectorToShip(Point3 worldVector) {
        return turn(worldVector, cos, -sin);
    }

    /**
     * The world-space box enclosing a ship-space box. Exact for whole quarter turns; for other yaws the enclosing
     * axis-aligned box of the turned corners (it is larger than the turned box itself).
     */
    public Box3 boxToWorld(Box3 ship) {
        return enclose(ship, true);
    }

    /** The ship-space box enclosing a world-space box (see {@link #boxToWorld}). */
    public Box3 boxToShip(Box3 world) {
        return enclose(world, false);
    }

    private Box3 enclose(Box3 box, boolean toWorld) {
        double minX = Double.POSITIVE_INFINITY;
        double minZ = Double.POSITIVE_INFINITY;
        double maxX = Double.NEGATIVE_INFINITY;
        double maxZ = Double.NEGATIVE_INFINITY;
        double[] xs = {box.minX(), box.maxX()};
        double[] zs = {box.minZ(), box.maxZ()};
        double y0 = 0;
        double y1 = 0;
        for (double cx : xs) {
            for (double cz : zs) {
                Point3 lo = new Point3(cx, box.minY(), cz);
                Point3 hi = new Point3(cx, box.maxY(), cz);
                Point3 a = toWorld ? toWorld(lo) : toShip(lo);
                Point3 b = toWorld ? toWorld(hi) : toShip(hi);
                minX = Math.min(minX, a.x());
                maxX = Math.max(maxX, a.x());
                minZ = Math.min(minZ, a.z());
                maxZ = Math.max(maxZ, a.z());
                y0 = a.y();
                y1 = b.y();
            }
        }
        return new Box3(minX, Math.min(y0, y1), minZ, maxX, Math.max(y0, y1), maxZ);
    }

    private static Point3 turn(Point3 v, double cos, double sin) {
        return new Point3(v.x() * cos - v.z() * sin, v.y(), v.x() * sin + v.z() * cos);
    }
}
