package za.co.neroland.neroships.ship.motion;

/**
 * How an airship rises and falls, and what its lift drives burn. A lift drive holds up a set weight; a ship whose
 * drives hold less than it weighs, or have no energy, sinks slowly while its pilot can still steer it. Pure.
 *
 * <p>Vertical speed is in blocks per tick, positive upwards.
 */
public final class Flight {

    /** Where a ship is, as far as flight goes. */
    public enum Phase {
        /** On the water, or a ship that has never flown. */
        WATER,
        /** In the air, held up by its lift drives (or sinking for want of them). */
        AIRBORNE,
        /** Set down on land. */
        LANDED
    }

    /** What an airborne ship does this tick. */
    public enum Order {
        CLIMB,
        HOVER,
        DESCEND,
        /** Its drives cannot hold it: down, slowly, whatever the pilot asks. */
        SINK
    }

    /** Top climbing speed. */
    public static final double CLIMB_SPEED = 0.12;
    /** Top descending speed. */
    public static final double DESCEND_SPEED = 0.15;
    /** The speed at which a ship its drives cannot hold sinks. */
    public static final double SINK_SPEED = 0.05;
    /** Change of vertical speed a tick. */
    public static final double STEP = 0.01;

    /** What climbing burns, against hovering. */
    public static final double CLIMB_BURN = 3.0;
    /** What descending burns, against hovering. */
    public static final double DESCEND_BURN = 0.5;

    /** The share of the drives' energy at which the pilot is warned. */
    public static final double LOW_ENERGY = 0.2;

    /** How far below its keel ground may be to carry a ship that has set down, in blocks. */
    public static final double FOOTING = 1.0;
    /** The share of the keel's columns that must have ground under them for a ship to land. */
    public static final double FOOTPRINT = 0.5;

    private Flight() {
    }

    /** Whether {@code lift} tonnes of lift hold up a ship of {@code tonnes}. */
    public static boolean holds(double lift, double tonnes) {
        return lift > 0 && tonnes <= lift;
    }

    /**
     * The order for the held keys ({@link Steering#STOP}, the jump key, climbs; {@link Steering#DESCEND} descends; both
     * or neither hover). An anchored ship hovers. A ship that is not {@code held} up sinks.
     */
    public static Order order(int flags, boolean held, boolean anchored) {
        if (!held) {
            return Order.SINK;
        }
        boolean up = (flags & Steering.STOP) != 0;
        boolean down = (flags & Steering.DESCEND) != 0;
        if (anchored || up == down) {
            return Order.HOVER;
        }
        return up ? Order.CLIMB : Order.DESCEND;
    }

    /** One tick of vertical speed towards what {@code order} asks for. */
    public static double next(double rise, Order order) {
        double target = switch (order) {
            case CLIMB -> CLIMB_SPEED;
            case HOVER -> 0;
            case DESCEND -> -DESCEND_SPEED;
            case SINK -> -SINK_SPEED;
        };
        return Steering.approach(rise, target, STEP);
    }

    /** Energy burned a tick by a ship of {@code tonnes}, at {@code perTonne} a tick while it hovers; whole units. */
    public static long burn(double tonnes, double perTonne, Order order) {
        double share = switch (order) {
            case CLIMB -> CLIMB_BURN;
            case HOVER -> 1;
            case DESCEND -> DESCEND_BURN;
            case SINK -> 0;
        };
        return (long) Math.ceil(Math.max(0, tonnes) * Math.max(0, perTonne) * share - 1.0e-9);
    }

    /** Whether a keel with ground close under {@code near} of its {@code columns} columns can set down. */
    public static boolean footprint(int near, int columns) {
        return columns > 0 && near >= columns * FOOTPRINT;
    }

    /**
     * The next lower height to try when a ship cannot go down by a whole step: from {@code bottom} (the keel's world
     * height) with {@code step} left to go (positive), the whole block height on the way when there is one, else
     * {@code bottom} itself. Ground is mostly whole blocks, so a landing ship meets it exactly.
     */
    public static double wholeBlockBelow(double bottom, double step) {
        double floor = Math.floor(bottom + 1.0e-6);
        return floor >= bottom - step - 1.0e-9 ? Math.min(bottom, floor) : bottom;
    }
}
