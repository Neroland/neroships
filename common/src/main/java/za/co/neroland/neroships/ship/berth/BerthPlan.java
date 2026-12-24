package za.co.neroland.neroships.ship.berth;

/**
 * What a berth marker is set to: how a ship lies there, the longest and widest ship the berth takes, and how many
 * blocks of water stay clear between the marker's front and the berth. Every value is held within its limits. Pure.
 *
 * @param length the berth's length along the ship, in blocks
 * @param beam   the berth's width across the ship, in blocks
 * @param offset clear blocks between the marker and the berth's near edge
 */
public record BerthPlan(Lie lie, int length, int beam, int offset) {

    public static final int MIN_LENGTH = 3;
    public static final int MAX_LENGTH = 128;
    public static final int MIN_BEAM = 3;
    public static final int MAX_BEAM = 64;
    public static final int MAX_OFFSET = 8;

    public static final BerthPlan DEFAULT = new BerthPlan(Lie.BOW_LEFT, 16, 8, 0);

    public BerthPlan {
        length = clamp(length, MIN_LENGTH, MAX_LENGTH);
        beam = clamp(beam, MIN_BEAM, MAX_BEAM);
        offset = clamp(offset, 0, MAX_OFFSET);
    }

    public BerthPlan withLie(Lie next) {
        return new BerthPlan(next, length, beam, offset);
    }

    public BerthPlan withLength(int next) {
        return new BerthPlan(lie, next, beam, offset);
    }

    public BerthPlan withBeam(int next) {
        return new BerthPlan(lie, length, next, offset);
    }

    public BerthPlan withOffset(int next) {
        return new BerthPlan(lie, length, beam, next);
    }

    private static int clamp(int v, int min, int max) {
        return Math.max(min, Math.min(max, v));
    }
}
