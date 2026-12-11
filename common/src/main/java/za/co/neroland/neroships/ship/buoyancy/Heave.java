package za.co.neroland.neroships.ship.buoyancy;

/**
 * A ship's gentle rise and fall on the water (heave; ships never pitch or roll). Pure: the offset is a function of the
 * level's game time, the ship's id and its mass only, so the server and every client compute the same offset with no
 * packet per tick.
 *
 * <p>With {@code s = sqrt(R / max(m, R))} (see {@link Handling#factor}), the amplitude is {@code 0.06 + 0.06 s} blocks
 * (0.12 for a light ship, towards 0.06 for a heavy one) and the period {@code 60 + 40 (1 - s)} ticks (three seconds,
 * towards five). The motion is a main swell plus a small second wave so it does not look mechanical:
 *
 * <pre>offset(t) = k * a * (0.8 sin(2 pi (t / P + phase)) + 0.2 sin(2 pi (t / (0.37 P) + 2 phase)))</pre>
 *
 * where {@code k} is the server's {@code shipBobbing} setting (0 to 1) and {@code phase} comes from the ship's id, so
 * neighbouring ships do not bob in step. {@code |offset| <= k * a}.
 */
public final class Heave {

    public static final double MIN_AMPLITUDE = 0.06;
    public static final double MAX_AMPLITUDE = 0.12;
    public static final double MIN_PERIOD_TICKS = 60;
    public static final double MAX_PERIOD_TICKS = 100;

    /** One ship's swell: amplitude in blocks, period in ticks, phase in [0, 1). */
    public record Swell(double amplitude, double period, double phase) {

        /** The vertical offset at game time {@code t} (ticks, with the partial tick) scaled by {@code bobbing}. */
        public double offset(double t, double bobbing) {
            if (bobbing <= 0 || amplitude <= 0) {
                return 0;
            }
            double k = Math.min(1.0, bobbing);
            double main = Math.sin(2 * Math.PI * (t / period + phase));
            double small = Math.sin(2 * Math.PI * (t / (0.37 * period) + 2 * phase));
            return k * amplitude * (0.8 * main + 0.2 * small);
        }
    }

    private Heave() {
    }

    /** The swell of ship {@code shipId} weighing {@code tonnes}. */
    public static Swell swell(int shipId, double tonnes) {
        double s = Math.sqrt(Handling.factor(tonnes));
        double amplitude = MIN_AMPLITUDE + (MAX_AMPLITUDE - MIN_AMPLITUDE) * s;
        double period = MIN_PERIOD_TICKS + (MAX_PERIOD_TICKS - MIN_PERIOD_TICKS) * (1 - s);
        return new Swell(amplitude, period, phase(shipId));
    }

    /** A phase in [0, 1) spread by the ship's id (Fibonacci hashing). */
    public static double phase(int shipId) {
        long h = (shipId * 0x9E3779B97F4A7C15L) >>> 40;
        return (h & 0xFFFF) / 65536.0;
    }
}
