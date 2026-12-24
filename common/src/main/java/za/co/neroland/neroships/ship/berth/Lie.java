package za.co.neroland.neroships.ship.berth;

import za.co.neroland.neroships.ship.Heading;

/**
 * Which way a ship lies in a berth, as seen by someone at the marker who looks out over the water: along the pier
 * with the bow to the left or right, or end on with the bow or the stern to the pier. Pure.
 */
public enum Lie {
    BOW_LEFT(-1),
    BOW_RIGHT(1),
    BOW_IN(2),
    STERN_IN(0);

    private final int turns;

    Lie(int turns) {
        this.turns = turns;
    }

    /** Whether the ship lies along the pier (else end on to it). */
    public boolean alongside() {
        return this == BOW_LEFT || this == BOW_RIGHT;
    }

    /** The world heading of the bow in a berth whose marker faces {@code outward}. */
    public Heading bow(Heading outward) {
        return outward.rotate(turns);
    }

    /** The lie with ordinal {@code i}; {@link #BOW_LEFT} for one there is not (saved data, payloads). */
    public static Lie byIndex(int i) {
        return i >= 0 && i < values().length ? values()[i] : BOW_LEFT;
    }
}
