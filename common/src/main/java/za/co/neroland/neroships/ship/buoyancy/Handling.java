package za.co.neroland.neroships.ship.buoyancy;

/**
 * How a ship's mass changes the way it answers the wheel. Pure.
 *
 * <p>With {@code f = R / max(m, R)}, where {@code m} is the ship's mass and {@code R} the reference mass
 * {@value #REFERENCE_TONNES} tonnes (about a laden workboat), a ship no heavier than {@code R} handles exactly as the
 * server's settings say, and a heavier one is scaled down smoothly:
 *
 * <ul>
 *   <li>top speed: {@code f^(1/4)}, at least {@value #MIN_SPEED};</li>
 *   <li>acceleration and coasting: {@code f^(1/2)}, at least {@value #MIN_ACCEL} (a heavy ship gathers way slowly and
 *       carries it longer);</li>
 *   <li>turn rate: {@code f^(1/3)}, at least {@value #MIN_TURN}.</li>
 * </ul>
 *
 * An overloaded ship's top speed is halved on top of that.
 */
public final class Handling {

    /** The mass, in tonnes, up to which a ship handles at the configured rates. */
    public static final double REFERENCE_TONNES = 40.0;
    public static final double MIN_SPEED = 0.35;
    public static final double MIN_ACCEL = 0.1;
    public static final double MIN_TURN = 0.25;
    /** The overloaded ship's top speed, as a share of what it would otherwise be. */
    public static final double OVERLOADED_SPEED = 0.5;

    /**
     * A ship's scales.
     *
     * @param speed top speed, as a share of the configured top speed
     * @param accel acceleration and coasting, as a share of the base rates
     * @param turn  turn rate, as a share of the configured turn rate
     */
    public record Scales(double speed, double accel, double turn) {
        public static final Scales UNIT = new Scales(1, 1, 1);
    }

    private Handling() {
    }

    /** {@code R / max(m, R)}: 1 for a light ship, falling towards 0 as it gets heavier. */
    public static double factor(double tonnes) {
        if (!(tonnes > REFERENCE_TONNES)) {
            return 1.0;
        }
        return REFERENCE_TONNES / tonnes;
    }

    public static Scales scales(double tonnes, boolean overloaded) {
        double f = factor(tonnes);
        double speed = Math.max(MIN_SPEED, Math.pow(f, 0.25));
        if (overloaded) {
            speed *= OVERLOADED_SPEED;
        }
        return new Scales(speed, Math.max(MIN_ACCEL, Math.sqrt(f)), Math.max(MIN_TURN, Math.cbrt(f)));
    }
}
