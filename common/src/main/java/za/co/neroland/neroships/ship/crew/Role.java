package za.co.neroland.neroships.ship.crew;

/** A player's place on one ship. Pure. */
public enum Role {
    /** Launched or claimed the ship; manages its roles, name and boarding. */
    OWNER,
    /** May take the wheel, anchor, moor and change the ship's blocks. */
    CAPTAIN,
    /** May use the blocks aboard, containers included. */
    CREW,
    /** Not on the ship's lists. */
    NONE;

    /** The lang key of this role's name. */
    public String langKey() {
        return "neroships.role." + name().toLowerCase(java.util.Locale.ROOT);
    }
}
