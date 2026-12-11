package za.co.neroland.neroships.ship.fitting;

import java.util.Locale;
import java.util.function.IntFunction;

/**
 * The deck instruments' arithmetic, pure: the depth sounder's count of water blocks and the sextant's and binnacle's
 * bearing of a facing. Neither ever names a coordinate.
 */
public final class Soundings {

    /** The deepest the sounder counts. */
    public static final int MAX_DEPTH = 64;

    /** What one block under the sounder holds. */
    public enum Under { WATER, OTHER, UNLOADED }

    /** {@code blocks} of water, then: the bottom, the counting limit or a block that is not loaded. */
    public record Depth(int blocks, End end) {
    }

    public enum End { BOTTOM, TOO_DEEP, UNLOADED }

    private Soundings() {
    }

    /** Counts water downward: {@code under.apply(i)} is the block {@code i} below the first one sounded. */
    public static Depth sound(IntFunction<Under> under, int max) {
        for (int i = 0; i < max; i++) {
            Under u = under.apply(i);
            if (u == Under.UNLOADED) {
                return new Depth(i, End.UNLOADED);
            }
            if (u != Under.WATER) {
                return new Depth(i, End.BOTTOM);
            }
        }
        return new Depth(max, End.TOO_DEEP);
    }

    /**
     * The water under a keel at height {@code keelY}, in blocks: from the keel down to the top of the bottom that
     * {@code depth} found, sounding from the block at {@code startY} (the one the keel is in). It is the water's depth
     * less the ship's draft. Never negative; 0 unless {@code depth} ended at the bottom.
     */
    public static double underKeel(double keelY, int startY, Depth depth) {
        if (depth.end() != End.BOTTOM) {
            return 0;
        }
        double bottomTop = startY - depth.blocks() + 1;
        return Math.max(0, keelY - bottomTop);
    }

    /** A depth to one decimal place, rounded down so the sounder never promises more water than there is. */
    public static String format(double blocks) {
        double tenths = Math.floor(blocks * 10 + 1.0E-9) / 10;
        return String.format(Locale.ROOT, "%.1f", tenths);
    }

    /**
     * The bearing of an entity's facing, clockwise whole degrees from north in [0, 360): Minecraft's yaw is measured
     * from south, growing toward west.
     */
    public static int bearing(float yRot) {
        return Math.floorMod(Math.round(yRot) + 180, 360);
    }
}
