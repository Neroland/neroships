package za.co.neroland.neroships.ship.fitting;

/**
 * Which frame a Propeller is drawn with. The world always holds frame 0; a propeller aboard a ship that is under way
 * is drawn with the frame stepped by the client's own tick count, one step every {@value #TICKS_PER_FRAME} ticks (a
 * quarter turn of a four-bladed screw each {@value #FRAMES} steps). Nothing is stored and the server keeps no timer.
 * Pure.
 */
public final class PropellerSpin {

    /** The frames of the {@code frame} block-state property (0, 22.5, 45 and 67.5 degrees). */
    public static final int FRAMES = 4;
    /** Client ticks each frame is shown for. */
    public static final int TICKS_PER_FRAME = 2;
    /** Speed (blocks a tick) at or above which a ship counts as under way. */
    public static final double UNDER_WAY_SPEED = 0.005;

    private PropellerSpin() {
    }

    /** The frame to draw at client tick {@code clientTicks}: 0 unless the ship is under way. */
    public static int frame(long clientTicks, boolean underWay) {
        if (!underWay) {
            return 0;
        }
        return (int) Math.floorMod(clientTicks / TICKS_PER_FRAME, (long) FRAMES);
    }

    /** Whether a ship moving {@code speed} blocks a tick (either way) is under way. */
    public static boolean underWay(double speed) {
        return Math.abs(speed) >= UNDER_WAY_SPEED;
    }
}
