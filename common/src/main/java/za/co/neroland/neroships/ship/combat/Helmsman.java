package za.co.neroland.neroships.ship.combat;

import za.co.neroland.neroships.ship.motion.Steering;
import za.co.neroland.neroships.ship.motion.Throttle;

/**
 * How a pirate ship is steered: straight at her prey from afar, then round her at a distance her guns like, with a side
 * turned to her. Aground, or stopped by anything else, she backs off for a while. Pure.
 */
public final class Helmsman {

    /** The telegraph and the turn keys for one tick. */
    public record Order(Throttle throttle, int turn) {
    }

    /** How far she likes to lie from her prey, hull to hull. */
    public static final double NEAR = 12;
    public static final double FAR = 24;
    /** Beyond this she steers straight at her. */
    static final double CHASE = 42;
    /** A course this close to the wanted one is held, in degrees. */
    private static final double SLACK = 4;

    private Helmsman() {
    }

    /**
     * The order for a ship heading {@code heading} (degrees, clockwise, 0 toward +X) whose prey lies {@code dx},
     * {@code dz} away with {@code gap} blocks between the hulls. {@code tied}: a grapple joins the two.
     * {@code stuck}: she wanted to move and didn't.
     */
    public static Order steer(double heading, double dx, double dz, double gap, boolean tied, boolean stuck) {
        double bearing = Math.toDegrees(Math.atan2(dz, dx));
        if (tied) {
            return new Order(Throttle.STOP, 0);
        }
        if (stuck) {
            return new Order(Throttle.SLOW_ASTERN, wrap(bearing - heading) > 0 ? Steering.LEFT : Steering.RIGHT);
        }
        if (gap > CHASE) {
            return new Order(Throttle.FULL_AHEAD, turn(wrap(bearing - heading)));
        }
        // The side that needs the smaller turn, angled in when far off and out when too close.
        double off = wrap(bearing - heading);
        double lean = gap > FAR ? 50 : gap < NEAR ? 125 : 90;
        double wanted = off >= 0 ? off - lean : off + lean;
        return new Order(gap < NEAR ? Throttle.FULL_AHEAD : Throttle.HALF_AHEAD, turn(wrap(wanted)));
    }

    /** Away from everybody: a ship that has lost her prey. */
    public static Order leave(double heading, double dx, double dz, boolean stuck) {
        double away = wrap(Math.toDegrees(Math.atan2(dz, dx)) + 180 - heading);
        return stuck ? new Order(Throttle.SLOW_ASTERN, Steering.RIGHT) : new Order(Throttle.FULL_AHEAD, turn(away));
    }

    private static int turn(double by) {
        return Math.abs(by) < SLACK ? 0 : by > 0 ? Steering.RIGHT : Steering.LEFT;
    }

    static double wrap(double degrees) {
        double d = degrees % 360;
        return d >= 180 ? d - 360 : d < -180 ? d + 360 : d;
    }
}
