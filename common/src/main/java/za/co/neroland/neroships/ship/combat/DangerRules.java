package za.co.neroland.neroships.ship.combat;

/**
 * How danger finds a ship: it builds up with the way she makes over open sea, faster at night and in a thunderstorm, and
 * not at all near a harbour, close to land or at anchor. Pure.
 */
public final class DangerRules {

    /** What may come. */
    public enum Danger {
        RAZORFINS,
        PIRATES,
        GRASPER,
        TIDEWYRM
    }

    /** Blocks over deep ocean by day before the first danger, at a rate of 1. */
    public static final double BLOCKS = 1100;
    /** Water this deep under a ship is open sea. */
    public static final int DEPTH = 9;
    /** The share of the danger that is left over open water that is no deep ocean. */
    static final double COASTAL = 0.6;
    static final double NIGHT = 1.6;
    static final double STORM = 1.5;

    private DangerRules() {
    }

    /** How much {@code blocks} of way add; danger comes at 1. */
    public static double gain(double blocks, boolean deepOcean, boolean night, boolean storm, double rate) {
        return Math.abs(blocks) / BLOCKS * (deepOcean ? 1 : COASTAL) * (night ? NIGHT : 1) * (storm ? STORM : 1)
                * Math.max(0, rate);
    }

    /** What the count starts from after a danger came: a little ahead or behind, so nobody can tell. */
    public static double afresh(double roll) {
        return 0.35 - roll * 0.7;
    }

    /**
     * What comes, for {@code roll} from 0 to 1. The great ones want a ship worth their while: a Grasper one of 150
     * blocks, the Tidewyrm one of 400, and it comes far more often in a storm. Null when nothing that is allowed would.
     */
    public static Danger choose(double roll, int blocks, boolean storm, boolean monsters, boolean pirates) {
        double[] w = {monsters ? 42 : 0, pirates ? 38 : 0, monsters && blocks >= 150 ? 14 : 0,
                monsters && blocks >= 400 ? storm ? 18 : 6 : 0};
        double all = w[0] + w[1] + w[2] + w[3];
        double at = roll * all;
        for (Danger d : Danger.values()) {
            at -= w[d.ordinal()];
            if (all > 0 && w[d.ordinal()] > 0 && at < 0) {
                return d;
            }
        }
        return null;
    }
}
