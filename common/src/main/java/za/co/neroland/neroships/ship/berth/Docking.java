package za.co.neroland.neroships.ship.berth;

import za.co.neroland.neroships.ship.Heading;
import za.co.neroland.neroships.ship.pose.ShipPose;

/**
 * Easing a ship into its berth. While it still has to turn, it is held off the pier by as much as its hull swings,
 * and it slides in as the turn comes off, so its ends never sweep across the pier. It slows as it closes and ends
 * exactly on the grid, square to it. At a tower berth an airship first comes to the berth's height where she is, then
 * eases in. Pure.
 */
public final class Docking {

    /** How far off its place a ship may be for the berth to take it in, in blocks. */
    public static final double CAPTURE_DISTANCE = 8.0;
    /** How far above or below its place an airship may be, in blocks. */
    public static final double CAPTURE_RISE = 4.0;
    /** How far off its heading it may be, in degrees. */
    public static final double CAPTURE_TURN = 30.0;
    /** The fastest it may still be moving, in blocks a tick. */
    public static final double CAPTURE_SPEED = 0.02;
    /** The fastest it is moved, in blocks a tick. */
    static final double SPEED = 0.06;
    /** The slowest, so that it always arrives. */
    static final double CREEP = 0.01;
    /** The fastest it is turned, in degrees a tick. */
    static final double TURN = 1.0;
    /** The fastest the end of its hull swings, in blocks a tick. */
    static final double SWING = 0.12;
    /** The slowest it is turned, so that it always comes square. */
    static final double TURN_CREEP = 0.05;

    private Docking() {
    }

    /**
     * How a ship lies against its place in a berth, as its pilot sees it.
     *
     * @param ahead blocks still to go ahead (negative: astern)
     * @param side  blocks still to go to starboard (negative: to port)
     * @param turn  degrees still to turn to starboard (negative: to port)
     * @param up    blocks still to climb (negative: to descend); 0 on the water
     */
    public record Offsets(double ahead, double side, double turn, double up) {

        /** How a ship on the water lies. */
        public Offsets(double ahead, double side, double turn) {
            this(ahead, side, turn, 0);
        }

        /** Blocks still to go over the ground. */
        public double distance() {
            return Math.hypot(ahead, side);
        }

        /** Whether the ship lies in its place. */
        public boolean there() {
            return distance() < 0.05 && Math.abs(up) < 0.05 && Math.abs(turn) < 0.5;
        }

        /** Whether the ship lies exactly in its place, on the grid and square to it. */
        public boolean arrived() {
            return distance() < 1.0e-6 && Math.abs(up) < 1.0e-6 && Math.abs(turn) < 1.0e-6;
        }

        /** Whether a ship moving at {@code speed} is close and square enough to be taken in. */
        public boolean inReach(double speed) {
            return distance() <= CAPTURE_DISTANCE && Math.abs(up) <= CAPTURE_RISE && Math.abs(turn) <= CAPTURE_TURN
                    && Math.abs(speed) <= CAPTURE_SPEED;
        }
    }

    /** How far {@code pose} is from {@code place}, for a ship launched with its bow {@code launched}. */
    public static Offsets offsets(ShipPose pose, Heading launched, Berth.Place place) {
        double dx = place.x() - pose.x();
        double dz = place.z() - pose.z();
        double yaw = Math.toRadians(pose.yaw());
        double cos = Math.cos(yaw);
        double sin = Math.sin(yaw);
        double bowX = launched.stepX() * cos - launched.stepZ() * sin;
        double bowZ = launched.stepX() * sin + launched.stepZ() * cos;
        return new Offsets(dx * bowX + dz * bowZ, dz * bowX - dx * bowZ, turnTo(pose, place),
                place.tower() ? place.y() - pose.y() : 0);
    }

    /** The shortest turn from {@code pose} to {@code place}'s heading, in (-180, 180]. */
    private static double turnTo(ShipPose pose, Berth.Place place) {
        double d = (place.turns() * 90.0 - pose.yaw()) % 360.0;
        if (d > 180) {
            d -= 360;
        } else if (d <= -180) {
            d += 360;
        }
        return d;
    }

    /**
     * The pose one tick closer to {@code place}; on the water its height is left alone. The same pose once it is there.
     */
    public static ShipPose next(ShipPose pose, Berth.Place place) {
        if (place.tower() && pose.y() != place.y()) {
            double up = place.y() - pose.y();
            double rise = Math.min(SPEED, Math.max(CREEP, Math.abs(up) * 0.1));
            return new ShipPose(pose.x(), Math.abs(up) <= rise ? place.y() : pose.y() + Math.copySign(rise, up),
                    pose.z(), pose.yaw());
        }
        double turn = turnTo(pose, place);
        double yaw;
        double most = Math.min(TURN, Math.toDegrees(SWING / Math.max(1, place.reach())));
        double step = Math.min(most, Math.max(TURN_CREEP, Math.abs(turn) * 0.1));
        if (Math.abs(turn) <= step) {
            yaw = Math.rint((pose.yaw() + turn) / 90.0) * 90.0;
        } else {
            yaw = pose.yaw() + Math.copySign(step, turn);
        }
        yaw = (yaw % 360.0 + 360.0) % 360.0;
        double off = place.reach() * Math.sin(Math.toRadians(Math.min(90, Math.abs(turn))));
        double tx = place.x() + place.out().stepX() * off;
        double tz = place.z() + place.out().stepZ() * off;
        double dx = tx - pose.x();
        double dz = tz - pose.z();
        double dist = Math.hypot(dx, dz);
        double go = Math.min(SPEED, Math.max(CREEP, dist * 0.1));
        if (dist <= go) {
            return new ShipPose(tx, pose.y(), tz, yaw);
        }
        return new ShipPose(pose.x() + dx / dist * go, pose.y(), pose.z() + dz / dist * go, yaw);
    }
}
