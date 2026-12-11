package za.co.neroland.neroships.ship.buoyancy;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import za.co.neroland.neroships.ship.hull.Cell;

/**
 * How deep a ship floats. Pure.
 *
 * <p>Water weighs one tonne a block. Every column of the hull (an {@code (x, z)} it occupies) is taken to be watertight
 * from its lowest block upwards, so a hull with a hold displaces the hold's air as well as its planks. With the keel at
 * height 0 and the waterline at height {@code d}, the displaced volume is
 *
 * <pre>V(d) = sum over columns c of max(0, d - bottom(c))</pre>
 *
 * which is piecewise linear in {@code d}: between two whole heights it grows by the number of columns whose bottom is
 * below the waterline (the waterplane area). The draft is the {@code d} at which {@code V(d)} equals the mass. It is
 * kept between {@value #MIN_DRAFT} and the hull's height less {@value #FREEBOARD} (a ship always shows some freeboard);
 * a ship heavier than {@code V} at that height is <b>overloaded</b>: it floats at the limit, slowed, and never sinks.
 */
public final class Hydrostatics {

    /** The shallowest draft: even a raft of wool sits a little in the water. */
    public static final double MIN_DRAFT = 0.25;
    /** The least freeboard, in blocks: the deepest a ship floats is its height less this. */
    public static final double FREEBOARD = 0.5;
    /** How fast the shown draft follows the computed one, in blocks per tick (one block in two and a half seconds). */
    public static final double EASE_PER_TICK = 0.02;

    /**
     * A hull's underwater shape: for each layer {@code k} (0 is the keel), how many columns have their lowest block in
     * that layer.
     *
     * @param height     the hull's height in blocks
     * @param bottomsAt  columns whose lowest block is in layer {@code k}, for {@code k} in {@code [0, height)}
     */
    public record Profile(int height, int[] bottomsAt) {

        public Profile {
            if (height < 1 || bottomsAt.length != height) {
                throw new IllegalArgumentException("a profile needs one count per layer");
            }
            bottomsAt = bottomsAt.clone();
        }

        /** The profile of a hull given as its cells (ship space, any origin). */
        public static Profile of(List<Cell> cells) {
            if (cells.isEmpty()) {
                return new Profile(1, new int[] {0});
            }
            int minY = Integer.MAX_VALUE;
            int maxY = Integer.MIN_VALUE;
            Map<Long, Integer> bottom = new HashMap<>();
            for (Cell c : cells) {
                minY = Math.min(minY, c.y());
                maxY = Math.max(maxY, c.y());
                long key = ((long) c.x() << 32) ^ (c.z() & 0xffffffffL);
                bottom.merge(key, c.y(), Math::min);
            }
            int height = maxY - minY + 1;
            int[] at = new int[height];
            for (int b : bottom.values()) {
                at[b - minY]++;
            }
            return new Profile(height, at);
        }

        /** How many columns the hull has. */
        public int columns() {
            int n = 0;
            for (int c : bottomsAt) {
                n += c;
            }
            return n;
        }

        /** The volume, in blocks, displaced with the waterline {@code d} blocks above the keel. */
        public double displaced(double d) {
            double v = 0;
            for (int k = 0; k < height; k++) {
                if (d > k) {
                    v += bottomsAt[k] * (d - k);
                }
            }
            return v;
        }

        /** The deepest allowed draft: the height less the freeboard, but never below {@link #MIN_DRAFT}. */
        public double maxDraft() {
            return Math.max(MIN_DRAFT, height - FREEBOARD);
        }
    }

    /**
     * How a ship floats.
     *
     * @param draft      blocks from the keel to the waterline, clamped (see the class comment)
     * @param overloaded whether the mass is more than the hull can carry with its freeboard
     * @param capacity   the mass, in tonnes, the hull carries at its deepest allowed draft
     */
    public record Floating(double draft, boolean overloaded, double capacity) {
    }

    private Hydrostatics() {
    }

    /** The draft at which {@code profile} displaces {@code tonnes} of water. */
    public static Floating solve(Profile profile, double tonnes) {
        double max = profile.maxDraft();
        double capacity = profile.displaced(max);
        if (tonnes > capacity) {
            return new Floating(max, true, capacity);
        }
        // Walk the layers: in [k, k + 1) the volume grows by the number of columns with their bottom at or below k.
        double v = 0;
        int area = 0;
        double draft = max;
        for (int k = 0; k < profile.height(); k++) {
            area += profile.bottomsAt()[k];
            double next = v + area;
            if (area > 0 && next >= tonnes) {
                draft = k + (tonnes - v) / area;
                break;
            }
            v = next;
        }
        draft = Math.max(MIN_DRAFT, Math.min(max, draft));
        return new Floating(draft, false, capacity);
    }

    /** {@code shown} moved towards {@code target} by at most {@link #EASE_PER_TICK}. */
    public static double ease(double shown, double target) {
        if (Double.isNaN(shown)) {
            return target;
        }
        double d = target - shown;
        if (Math.abs(d) <= EASE_PER_TICK) {
            return target;
        }
        return shown + Math.copySign(EASE_PER_TICK, d);
    }
}
