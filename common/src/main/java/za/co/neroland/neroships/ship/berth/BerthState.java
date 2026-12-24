package za.co.neroland.neroships.ship.berth;

/** What a pilot (or someone setting a marker) is told about a berth. Sent by index, so new ones go last. Pure. */
public enum BerthState {
    /** The outline of a berth being set at its marker; no ship. */
    PLAN,
    /** The ship fits and has yet to come close. */
    OPEN,
    /** Close and square enough: it is taken in once the telegraph is at Stop and it has slowed. */
    READY,
    /** The ship is being eased in. */
    DOCKING,
    /** The ship lies in the berth. */
    DOCKED,
    /** Another ship lies there. */
    OCCUPIED,
    /** Something stands where the ship would lie. */
    BLOCKED,
    /** The water there is too shallow for the ship. */
    SHALLOW,
    /** The ship is longer or wider than the berth. */
    TOO_LARGE;

    /** Whether a ship may dock here. */
    public boolean free() {
        return this == OPEN || this == READY;
    }

    public static BerthState byIndex(int i) {
        return i >= 0 && i < values().length ? values()[i] : OPEN;
    }

    /** The lang key of its line in the pilot panel. */
    public String key() {
        return "neroships.berth.state." + name().toLowerCase(java.util.Locale.ROOT);
    }
}
