package za.co.neroland.neroships.ship.hull;

import java.util.LinkedHashSet;
import java.util.Set;

import za.co.neroland.neroships.ship.Heading;

/**
 * What a player chose in the launch preview: cells cut out of the hull, a box the hull must stay inside, and how far the
 * bow is turned from the way the helm faces. A cut cell stays behind, and so does everything that hung on the hull only
 * through it. Pure.
 *
 * @param cuts     cells left out of the hull
 * @param min      lowest corner of the box ({@link Integer#MIN_VALUE} on an axis without a bound)
 * @param max      highest corner of the box ({@link Integer#MAX_VALUE} on an axis without a bound)
 * @param bowTurns clockwise quarter turns from the helm's facing to the bow, 0 to 3
 */
public record HullOptions(Set<Cell> cuts, Cell min, Cell max, int bowTurns) {

    /** Most cells a player may cut. */
    public static final int MAX_CUTS = 64;

    private static final int LOW = Integer.MIN_VALUE;
    private static final int HIGH = Integer.MAX_VALUE;

    /** Nothing cut or trimmed, the bow where the helm faces. */
    public static final HullOptions NONE = new HullOptions(Set.of(), new Cell(LOW, LOW, LOW),
            new Cell(HIGH, HIGH, HIGH), 0);

    /** A side of the ship, seen from her helm. */
    public enum Side {
        FORE, AFT, PORT, STARBOARD, TOP, KEEL;

        /** The outward step of this side for a ship whose bow points {@code bow}. */
        public Cell outward(Heading bow) {
            return switch (this) {
                case FORE -> step(bow);
                case AFT -> step(bow.rotate(2));
                case PORT -> step(bow.rotate(-1));
                case STARBOARD -> step(bow.rotate(1));
                case TOP -> new Cell(0, 1, 0);
                case KEEL -> new Cell(0, -1, 0);
            };
        }

        private static Cell step(Heading h) {
            return new Cell(h.stepX(), 0, h.stepZ());
        }

        /** The side with this ordinal, or null. */
        public static Side byOrdinal(int ordinal) {
            Side[] all = values();
            return ordinal >= 0 && ordinal < all.length ? all[ordinal] : null;
        }
    }

    public HullOptions {
        cuts = Set.copyOf(cuts);
        bowTurns = Math.floorMod(bowTurns, 4);
    }

    /** Whether these options leave out nothing (the bow may still be turned). */
    public boolean whole() {
        return cuts.isEmpty() && min.equals(NONE.min) && max.equals(NONE.max);
    }

    /** Whether a hull may include cell {@code (x, y, z)}. */
    public boolean allows(int x, int y, int z) {
        return x >= min.x() && y >= min.y() && z >= min.z() && x <= max.x() && y <= max.y() && z <= max.z()
                && (cuts.isEmpty() || !cuts.contains(new Cell(x, y, z)));
    }

    /** {@code inner} seen through these options: a cell they leave out is outside. */
    public HullProbe over(HullProbe inner) {
        if (whole()) {
            return inner;
        }
        return (x, y, z) -> allows(x, y, z) ? inner.at(x, y, z) : HullProbe.Kind.OUTSIDE;
    }

    /** These options with every cell of {@code group} cut, or uncut when {@code cut} is false. */
    public HullOptions withCut(Set<Cell> group, boolean cut) {
        Set<Cell> next = new LinkedHashSet<>(cuts);
        if (cut) {
            next.addAll(group);
        } else {
            next.removeAll(group);
        }
        return new HullOptions(next, min, max, bowTurns);
    }

    public HullOptions withBowTurned() {
        return new HullOptions(cuts, min, max, bowTurns + 1);
    }

    /** The whole hull again, with the bow as it is. */
    public HullOptions reset() {
        return new HullOptions(Set.of(), NONE.min, NONE.max, bowTurns);
    }

    /**
     * Moves the box's side that faces {@code outward} in by {@code amount} blocks (out when negative), measured from
     * the hull's present extent {@code hullMin}..{@code hullMax}. The box always keeps the helm; a side let out beyond
     * the hull has no bound any more.
     */
    public HullOptions trimmed(Cell outward, int amount, Cell helm, Cell hullMin, Cell hullMax) {
        int[] lo = {min.x(), min.y(), min.z()};
        int[] hi = {max.x(), max.y(), max.z()};
        int[] hullLo = {hullMin.x(), hullMin.y(), hullMin.z()};
        int[] hullHi = {hullMax.x(), hullMax.y(), hullMax.z()};
        int[] keep = {helm.x(), helm.y(), helm.z()};
        int[] step = {outward.x(), outward.y(), outward.z()};
        for (int a = 0; a < 3; a++) {
            if (step[a] > 0) {
                hi[a] = side(hi[a], hullHi[a], amount, HIGH);
                hi[a] = Math.max(hi[a], keep[a]);
            } else if (step[a] < 0) {
                // The low side is the high side mirrored; negate through long so that LOW stays unbounded.
                int mirrored = side(lo[a] == LOW ? HIGH : -lo[a], -hullLo[a], amount, HIGH);
                lo[a] = mirrored == HIGH ? LOW : Math.min(-mirrored, keep[a]);
            }
        }
        return new HullOptions(cuts, new Cell(lo[0], lo[1], lo[2]), new Cell(hi[0], hi[1], hi[2]), bowTurns);
    }

    private static int side(int bound, int extent, int amount, int none) {
        if (amount >= 0) {
            return Math.min(bound, extent) - amount;
        }
        // Let out: only a bound that holds the hull back has anything to give.
        return bound == none || bound > extent ? none : bound - amount;
    }
}
