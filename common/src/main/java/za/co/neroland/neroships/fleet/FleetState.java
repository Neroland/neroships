package za.co.neroland.neroships.fleet;

import java.util.Locale;

/** What a ship is doing, as the map and the companion app show it. Pure. */
public enum FleetState {
    /** Afloat and moving. */
    SAILING,
    /** Afloat, at rest, anchor up. */
    AT_REST,
    /** Lying at anchor. */
    ANCHORED,
    /** Being launched or moored. */
    IN_TRANSFER;

    /** The wire value: the lower-case name. */
    public String wire() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** The lang key of the state's word. */
    public String langKey() {
        return "neroships.fleet.state." + wire();
    }
}
