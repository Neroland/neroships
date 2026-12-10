package za.co.neroland.neroships.ship.pose;

/**
 * An axis-aligned box (min inclusive, max inclusive as doubles, like Minecraft's {@code AABB}). Pure value; adapters
 * convert to and from {@code AABB}.
 */
public record Box3(double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {

    public Box3 {
        if (minX > maxX || minY > maxY || minZ > maxZ) {
            throw new IllegalArgumentException("box min must not exceed max");
        }
    }

    /** The box spanning two corner points in any order. */
    public static Box3 of(Point3 a, Point3 b) {
        return new Box3(Math.min(a.x(), b.x()), Math.min(a.y(), b.y()), Math.min(a.z(), b.z()),
                Math.max(a.x(), b.x()), Math.max(a.y(), b.y()), Math.max(a.z(), b.z()));
    }

    public Point3 min() {
        return new Point3(minX, minY, minZ);
    }

    public Point3 max() {
        return new Point3(maxX, maxY, maxZ);
    }

    public boolean near(Box3 o, double epsilon) {
        return min().near(o.min(), epsilon) && max().near(o.max(), epsilon);
    }
}
