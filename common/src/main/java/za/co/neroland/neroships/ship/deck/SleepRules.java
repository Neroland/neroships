package za.co.neroland.neroships.ship.deck;

import za.co.neroland.neroships.ship.pose.Point3;

/**
 * Where a sleeper in a bed aboard lies and wakes: the bed's block is in the ship's plot, the sleeper is at the ship.
 * Points here are in plot space; {@code deck.SleepAboard} carries them to the ship. Pure.
 */
public final class SleepRules {

    /** How far above the bed's top a sleeper lies (vanilla's figure). */
    public static final double ABOVE_BED = 0.125;
    /** The top of a vanilla bed, which other mods' beds share. */
    public static final double BED_TOP = 0.5625;
    /** How far a hammock's canvas hangs below the top of its shape, where the sleeper lies in it. */
    public static final double SAG = 0.25;
    /**
     * A bed further than this from its sleeper, and in no ship known here, is one whose ship has gone (or that this
     * client was never told of): the sleeper stays where they are instead of being put at it.
     */
    public static final double STRAY_DISTANCE = 64;
    /** Monsters this near the hammock, sideways and up or down, keep a player awake (vanilla's figures). */
    public static final double MONSTERS_SIDE = 8;
    public static final double MONSTERS_HEIGHT = 5;

    private SleepRules() {
    }

    /** The point a sleeper lies at in the bed whose head block is {@code (x, y, z)} and whose top is {@code height}. */
    public static Point3 lie(int x, int y, int z, double height) {
        return new Point3(x + 0.5, y + height + ABOVE_BED, z + 0.5);
    }

    /** Whether bed block {@code (x, y, z)}, in no known ship, is too far from its sleeper to be a bed on land. */
    public static boolean stray(double sleeperX, double sleeperY, double sleeperZ, int x, int y, int z) {
        double dx = x + 0.5 - sleeperX;
        double dy = y + 0.5 - sleeperY;
        double dz = z + 0.5 - sleeperZ;
        return dx * dx + dy * dy + dz * dz > STRAY_DISTANCE * STRAY_DISTANCE;
    }

    /** The yaw (degrees, -180 to 180) that looks from {@code from} to {@code to}, sideways; 0 when they coincide. */
    public static float lookYaw(Point3 from, Point3 to) {
        double dx = to.x() - from.x();
        double dz = to.z() - from.z();
        if (dx * dx + dz * dz < 1.0e-12) {
            return 0;
        }
        double yaw = Math.toDegrees(Math.atan2(dz, dx)) - 90.0;
        return (float) (yaw < -180.0 ? yaw + 360.0 : yaw);
    }
}
