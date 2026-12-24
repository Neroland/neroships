package za.co.neroland.neroships.ship.motion;

import za.co.neroland.neroships.ship.Heading;

/** The pilot panel's compass: a ship's bearing in degrees from north, and its nearest of the eight points. Pure. */
public final class Compass {

    private static final String[] POINTS = {"n", "ne", "e", "se", "s", "sw", "w", "nw"};

    private Compass() {
    }

    /** The bow's bearing, clockwise degrees from north in [0, 360): the launch heading turned by the pose's yaw. */
    public static double bearing(Heading bow, double yaw) {
        double b = (bow.yawFromNorth() + yaw) % 360.0;
        return b < 0 ? b + 360.0 : b;
    }

    /** The shortest turn from bearing {@code from} to {@code to}, in (-180, 180]; positive is to starboard. */
    public static double turn(double from, double to) {
        double d = (to - from) % 360.0;
        return d > 180.0 ? d - 360.0 : d <= -180.0 ? d + 360.0 : d;
    }

    /** The nearest compass point's short name ({@code n}, {@code ne}, ...) for a bearing in degrees. */
    public static String point(double bearing) {
        double b = bearing % 360.0;
        if (b < 0) {
            b += 360.0;
        }
        return POINTS[(int) Math.floor((b + 22.5) / 45.0) % 8];
    }

    /** The lang key of the point for {@code bearing}. */
    public static String pointKey(double bearing) {
        return "neroships.compass." + point(bearing);
    }
}
