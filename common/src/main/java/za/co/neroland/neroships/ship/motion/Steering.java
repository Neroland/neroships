package za.co.neroland.neroships.ship.motion;

import za.co.neroland.neroships.ship.pose.ShipPose;

/**
 * The steering integrator: how a ship's speed and turn rate follow the pilot's held keys, one server tick at a time.
 * Gentle on purpose: full ahead takes {@value #ACCEL_TICKS} ticks to reach top speed, and with no key held the ship
 * coasts to a stop over {@value #COAST_TICKS} ticks. Pure.
 *
 * <p>Speed is in blocks per tick along the bow (negative is astern; astern tops out at half speed). Turn is in degrees
 * per tick, positive clockwise as seen from above (a right turn).
 */
public final class Steering {

    /** Input flag: ahead (the forward movement key). */
    public static final int FORWARD = 1;
    /** Input flag: astern (the back movement key). */
    public static final int BACK = 2;
    /** Input flag: turn left, anticlockwise (the left strafe key). */
    public static final int LEFT = 4;
    /** Input flag: turn right, clockwise (the right strafe key). */
    public static final int RIGHT = 8;
    /** Input flag: brake (the jump key). Overrides the others. */
    public static final int STOP = 16;
    /** Input flag: descend (the sprint key), on a ship with a lift drive. There {@link #STOP} climbs instead. */
    public static final int DESCEND = 64;
    /** Every steering flag; anything else in a received byte is ignored. */
    public static final int MASK = FORWARD | BACK | LEFT | RIGHT | STOP | DESCEND;
    /** Input flag outside {@link #MASK}: leave the wheel (the sneak key). */
    public static final int RELEASE = 32;
    /** The broadside key: never held as steering, answered once per press. */
    public static final int FIRE = 128;

    /** Ticks from rest to top speed. */
    public static final int ACCEL_TICKS = 40;
    /** Ticks from top speed to rest with no key held. */
    public static final int COAST_TICKS = 80;
    /** Ticks from top speed to rest while braking. */
    public static final int BRAKE_TICKS = 10;
    /** Ticks from no turn to the full turn rate, and back. */
    public static final int TURN_TICKS = 8;

    /** Speed (blocks per tick, along the bow) and turn (degrees per tick, clockwise). */
    public record State(double speed, double turn) {

        public static final State REST = new State(0, 0);

        public boolean atRest() {
            return speed == 0 && turn == 0;
        }

        public State withSpeed(double next) {
            return new State(next, turn);
        }

        public State withTurn(double next) {
            return new State(speed, next);
        }
    }

    private Steering() {
    }

    /** One tick of steering: the next speed and turn for the held {@code flags}. */
    public static State step(State now, int flags, double topSpeed, double turnRate) {
        int f = flags & MASK;
        double top = Math.max(0, topSpeed);
        double rate = Math.max(0, turnRate);
        double targetSpeed;
        double speedStep;
        double targetTurn;
        if ((f & STOP) != 0) {
            targetSpeed = 0;
            speedStep = top / BRAKE_TICKS;
            targetTurn = 0;
        } else {
            boolean ahead = (f & FORWARD) != 0;
            boolean astern = (f & BACK) != 0;
            if (ahead == astern) {
                targetSpeed = 0;
                speedStep = top / COAST_TICKS;
            } else {
                targetSpeed = ahead ? top : -top / 2;
                // Speeding up along the current direction accelerates; anything else (slowing, reversing) brakes.
                boolean sameWay = now.speed() == 0 || Math.signum(now.speed()) == Math.signum(targetSpeed);
                speedStep = sameWay && Math.abs(targetSpeed) >= Math.abs(now.speed())
                        ? top / ACCEL_TICKS : top / BRAKE_TICKS;
            }
            boolean left = (f & LEFT) != 0;
            boolean right = (f & RIGHT) != 0;
            targetTurn = left == right ? 0 : right ? rate : -rate;
        }
        double speed = approach(now.speed(), targetSpeed, speedStep);
        double turn = approach(now.turn(), targetTurn, rate / TURN_TICKS);
        return new State(speed, turn);
    }

    /**
     * One tick of steering towards a telegraph speed: {@code targetSpeed} in blocks per tick (negative astern), with
     * the held turn keys in {@code flags} ({@link #LEFT}, {@link #RIGHT}) and {@link #STOP} to brake to rest. Gaining
     * speed the same way takes {@value #ACCEL_TICKS} ticks from rest to top, easing off the same way
     * {@value #COAST_TICKS}, and reversing or braking {@value #BRAKE_TICKS}.
     */
    public static State stepToward(State now, double targetSpeed, int flags, double topSpeed, double turnRate) {
        return stepToward(now, targetSpeed, flags, topSpeed, turnRate, 1.0);
    }

    /** The least share of the brake a heavy ship keeps. */
    public static final double MIN_BRAKE = 0.4;

    /**
     * {@link #stepToward(State, double, int, double, double)} for a ship whose mass scales its acceleration by
     * {@code accel} (0 to 1, see {@code Handling}): gaining and easing off speed take {@code 1 / accel} times as long,
     * braking and reversing {@code 1 / max(accel, }{@value #MIN_BRAKE}{@code )} times.
     */
    public static State stepToward(State now, double targetSpeed, int flags, double topSpeed, double turnRate,
            double accel) {
        double a = Math.max(1.0e-3, Math.min(1.0, accel));
        double brake = Math.max(MIN_BRAKE, a);
        int f = flags & MASK;
        double top = Math.max(0, topSpeed);
        double rate = Math.max(0, turnRate);
        double target;
        double speedStep;
        double targetTurn;
        if ((f & STOP) != 0) {
            target = 0;
            speedStep = top / BRAKE_TICKS * brake;
            targetTurn = 0;
        } else {
            target = Math.max(-top, Math.min(top, targetSpeed));
            boolean sameWay = now.speed() == 0 || target == 0
                    ? now.speed() == 0 : Math.signum(now.speed()) == Math.signum(target);
            if (sameWay && Math.abs(target) >= Math.abs(now.speed())) {
                speedStep = top / ACCEL_TICKS * a;
            } else if (sameWay || target == 0) {
                speedStep = top / COAST_TICKS * a;
            } else {
                speedStep = top / BRAKE_TICKS * brake;
            }
            boolean left = (f & LEFT) != 0;
            boolean right = (f & RIGHT) != 0;
            targetTurn = left == right ? 0 : right ? rate : -rate;
        }
        return new State(approach(now.speed(), target, speedStep), approach(now.turn(), targetTurn, rate / TURN_TICKS));
    }

    /**
     * Where one tick of {@code state} takes a ship from {@code pose}: turned by {@code state.turn()}, then moved
     * {@code state.speed()} blocks along its bow at the new yaw. {@code bowX}/{@code bowZ} is the bow's direction at
     * yaw 0 (the launch heading's step). Y never changes. The yaw is kept in [0, 360).
     */
    public static ShipPose advance(ShipPose pose, int bowX, int bowZ, State state) {
        double yaw = pose.yaw() + state.turn();
        yaw = yaw % 360.0;
        if (yaw < 0) {
            yaw += 360.0;
        }
        double cos;
        double sin;
        if (yaw % 90.0 == 0.0) {
            // Exact on whole quarter turns, so a ship sailing a cardinal heading does not drift sideways.
            int q = (int) (yaw / 90.0);
            cos = q == 0 ? 1 : q == 2 ? -1 : 0;
            sin = q == 1 ? 1 : q == 3 ? -1 : 0;
        } else {
            double r = Math.toRadians(yaw);
            cos = Math.cos(r);
            sin = Math.sin(r);
        }
        double dx = (bowX * cos - bowZ * sin) * state.speed();
        double dz = (bowX * sin + bowZ * cos) * state.speed();
        return new ShipPose(pose.x() + dx, pose.y(), pose.z() + dz, yaw);
    }

    /**
     * {@code value} moved towards {@code target} by at most {@code step}, landing on it exactly. A remainder within a
     * rounding error of one step counts as one step, so a whole number of steps always arrives.
     */
    static double approach(double value, double target, double step) {
        if (step <= 0 || Math.abs(target - value) <= step * (1 + 1e-9)) {
            return target;
        }
        return value + Math.copySign(step, target - value);
    }
}
