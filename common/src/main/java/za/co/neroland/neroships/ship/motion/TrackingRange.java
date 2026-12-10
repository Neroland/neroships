package za.co.neroland.neroships.ship.motion;

/**
 * Who is sent a ship: a player in the ship's dimension whose horizontal distance to the ship's pivot is within the
 * range. Tracking starts inside {@code range} and stops only beyond {@code range + }{@value #HYSTERESIS}, so a player
 * on the edge is not started and stopped every tick. Pure.
 */
public final class TrackingRange {

    /** Extra blocks a tracked ship may be away before tracking stops. */
    public static final double HYSTERESIS = 8.0;

    private TrackingRange() {
    }

    /** Whether a player {@code (px, pz)} should track a ship whose pivot is at {@code (sx, sz)}. */
    public static boolean shouldTrack(boolean tracking, double px, double pz, double sx, double sz, double range) {
        double dx = px - sx;
        double dz = pz - sz;
        double limit = tracking ? range + HYSTERESIS : range;
        return dx * dx + dz * dz <= limit * limit;
    }

    /** The range for a server view distance in chunks: that many chunks, in blocks. */
    public static double forViewDistance(int chunks) {
        return Math.max(2, chunks) * 16.0;
    }
}
