package za.co.neroland.neroships.ship.combat;

import java.util.Locale;

/**
 * The three pirate ships: how big, how many guns a side, how many hands, and how often a gun is ready. Pure; the ship
 * itself is {@code command.fixture.PirateShip}.
 */
public enum PirateKind {
    /** One mast, two guns a side: what comes for a small boat. */
    CUTTER(21, 7, 5, 55),
    /** Two masts, four guns a side. */
    BRIG(31, 9, 8, 38),
    /** Three masts, six guns a side. */
    GALLEON(41, 11, 13, 26);

    private final int length;
    private final int beam;
    private final int crew;
    private final int fireTicks;

    PirateKind(int length, int beam, int crew, int fireTicks) {
        this.length = length;
        this.beam = beam;
        this.crew = crew;
        this.fireTicks = fireTicks;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public int length() {
        return length;
    }

    public int beam() {
        return beam;
    }

    /** Everybody aboard, the captain and the bosuns among them. */
    public int crew() {
        return crew;
    }

    /** Bosuns among the crew. */
    public int bosuns() {
        return ordinal();
    }

    /** Ticks between two of her shots, whichever gun fires them. */
    public int fireTicks() {
        return fireTicks;
    }

    public static PirateKind byId(String id) {
        for (PirateKind k : values()) {
            if (k.id().equals(id)) {
                return k;
            }
        }
        return CUTTER;
    }

    /**
     * What comes for a ship of {@code blocks} blocks with {@code guns} guns: never a far bigger ship than she can
     * answer. {@code roll} is from 0 to 1; now and then one bolder than usual comes.
     */
    public static PirateKind against(int blocks, int guns, double roll) {
        double might = blocks / 1500.0 + guns / 6.0 + (roll > 0.85 ? 0.5 : 0);
        return might >= 2 ? GALLEON : might >= 1 ? BRIG : CUTTER;
    }
}
