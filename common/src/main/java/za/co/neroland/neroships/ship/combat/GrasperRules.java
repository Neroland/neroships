package za.co.neroland.neroships.ship.combat;

import za.co.neroland.neroships.ship.pose.Point3;

/** A Grasper's arms: how many, where they stand round a hull, what each does next, and when a ship is held. Pure. */
public final class GrasperRules {

    /** Arms that must have hold of a ship before she stops. */
    public static final int HOLDERS = 2;
    public static final int RISE_TICKS = 30;
    public static final int SINK_TICKS = 30;
    /** Ticks an arm needs to close round the hull once it takes hold. */
    public static final int GRIP_TICKS = 12;
    /** How long an arm keeps hold before it lets go by itself. */
    public static final int HOLD_TICKS = 400;
    /** Ticks between two squeezes of one holding arm. */
    public static final int SQUEEZE_TICKS = 120;
    /** How far outside the hull's box an arm stands, in blocks. */
    public static final double OUTBOARD = 1.2;

    /** What an arm does after it has swayed. */
    public enum Next {
        SLAM,
        HOLD
    }

    /** Where an arm stands, in ship space, and which way the hull is from there. */
    public record Foot(double x, double z, int inX, int inZ) {
    }

    private GrasperRules() {
    }

    /** Arms for a hull {@code sizeX} by {@code sizeZ}: four for a small boat, eight at most. */
    public static int arms(int sizeX, int sizeZ) {
        return Math.max(4, Math.min(8, 3 + (sizeX + sizeZ) / 10));
    }

    /** Arm {@code n} of {@code of}: turn about on the two long sides, spread evenly, clear of the ends. */
    public static Foot foot(int n, int of, int sizeX, int sizeZ) {
        boolean alongX = sizeX >= sizeZ;
        int length = alongX ? sizeX : sizeZ;
        int beam = alongX ? sizeZ : sizeX;
        int side = n % 2;
        int onSide = (of + 1 - side) / 2;
        double along = length * (n / 2 + 0.75) / (onSide + 0.5);
        double across = side == 0 ? -OUTBOARD : beam + OUTBOARD;
        int in = side == 0 ? 1 : -1;
        return alongX ? new Foot(along, across, 0, in) : new Foot(across, along, in, 0);
    }

    /** Whether {@code holding} arms stop a ship. */
    public static boolean held(int holding) {
        return holding >= HOLDERS;
    }

    /** Whether it comes up to fight: half its arms or more are gone. */
    public static boolean angry(int arms, int left) {
        return left * 2 <= arms;
    }

    /**
     * What an arm does after swaying; {@code roll} from 0 up to 1. While too few arms hold the ship most take hold;
     * after that at most half of them do, so the rest go on slamming.
     */
    public static Next next(int holding, int left, double roll) {
        if (holding >= Math.max(HOLDERS, left / 2)) {
            return Next.SLAM;
        }
        return roll < (held(holding) ? 0.3 : 0.65) ? Next.HOLD : Next.SLAM;
    }

    /** Ticks an arm sways before it does something. */
    public static int swayTicks(double roll) {
        return 40 + (int) (roll * 50);
    }

    /**
     * A point on an arm that stands at the origin and ends at {@code reach}: {@code t} 0 at its foot, 1 at its tip. It
     * goes up first and bends over, the higher the further it reaches.
     */
    public static Point3 bend(Point3 reach, double t) {
        double up = Math.max(reach.y(), 0) / 2 + Math.hypot(reach.x(), reach.z()) * 0.6;
        double a = 2 * (1 - t) * t;
        double b = t * t;
        return new Point3(reach.x() * b, up * a + reach.y() * b, reach.z() * b);
    }
}
