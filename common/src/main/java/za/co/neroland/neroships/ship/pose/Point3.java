package za.co.neroland.neroships.ship.pose;

/** A point or vector in three dimensions (doubles). Pure value; adapters convert to and from {@code Vec3}. */
public record Point3(double x, double y, double z) {

    public static final Point3 ZERO = new Point3(0, 0, 0);

    public Point3 plus(Point3 o) {
        return new Point3(x + o.x, y + o.y, z + o.z);
    }

    public Point3 minus(Point3 o) {
        return new Point3(x - o.x, y - o.y, z - o.z);
    }

    /** True when every component is within {@code epsilon} of {@code o}'s. */
    public boolean near(Point3 o, double epsilon) {
        return Math.abs(x - o.x) <= epsilon && Math.abs(y - o.y) <= epsilon && Math.abs(z - o.z) <= epsilon;
    }
}
