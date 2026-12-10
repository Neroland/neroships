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

    /** Whether this box and {@code o} overlap by more than a touch (like {@code AABB.intersects}). */
    public boolean intersects(Box3 o) {
        return minX < o.maxX && maxX > o.minX && minY < o.maxY && maxY > o.minY && minZ < o.maxZ && maxZ > o.minZ;
    }

    /** This box moved by {@code (dx, dy, dz)}. */
    public Box3 move(double dx, double dy, double dz) {
        return new Box3(minX + dx, minY + dy, minZ + dz, maxX + dx, maxY + dy, maxZ + dz);
    }

    public boolean near(Box3 o, double epsilon) {
        return min().near(o.min(), epsilon) && max().near(o.max(), epsilon);
    }
}
