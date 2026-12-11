package za.co.neroland.neroships.ship.motion;

import java.util.Locale;

/**
 * The engine-room telegraph: six steps from full astern to full ahead. A tap of the forward key moves it one step
 * ahead, a tap of the back key one step astern; the ship then eases to that speed ({@link Steering#stepToward}). Pure.
 */
public enum Throttle {
    FULL_ASTERN(-0.5),
    SLOW_ASTERN(-0.25),
    STOP(0.0),
    SLOW_AHEAD(1.0 / 3.0),
    HALF_AHEAD(2.0 / 3.0),
    FULL_AHEAD(1.0);

    private final double fraction;

    Throttle(double fraction) {
        this.fraction = fraction;
    }

    /** The share of the ship's top speed this step asks for; negative is astern. */
    public double fraction() {
        return fraction;
    }

    /** One step ahead (full ahead stays full ahead). */
    public Throttle ahead() {
        return values()[Math.min(ordinal() + 1, values().length - 1)];
    }

    /** One step astern (full astern stays full astern). */
    public Throttle astern() {
        return values()[Math.max(ordinal() - 1, 0)];
    }

    /** The step for a wire ordinal; anything out of range is {@link #STOP}. */
    public static Throttle byOrdinal(int ordinal) {
        return ordinal >= 0 && ordinal < values().length ? values()[ordinal] : STOP;
    }

    /** The lang key of this step's name. */
    public String langKey() {
        return "neroships.throttle." + name().toLowerCase(Locale.ROOT);
    }
}
