package za.co.neroland.neroships.ship.combat;

/**
 * Two ships on one line: how hard it pulls, and when it lets go. Pure.
 *
 * @param from    the ship that threw the hook
 * @param to      the ship it caught
 * @param expires the tick it lets go by itself
 */
public record Grapple(int from, int to, long expires) {

    public static final int TICKS = 800;
    public static final double LENGTH = 40;
    /** Closest approach of the two pivots along the line that still pulls, and the pull at full stretch. */
    private static final double SLACK = 2;
    private static final double PULL = 0.05;

    /** Whether the line parted: too long a stretch between the hulls, or too long a time. */
    public boolean parted(double gap, long now) {
        return now >= expires || gap > LENGTH;
    }

    /** Blocks per tick each ship is drawn toward the other over a gap of {@code gap} blocks between their hulls. */
    public static double pull(double gap) {
        return gap <= SLACK ? 0 : Math.min(PULL, 0.01 + (gap - SLACK) * 0.004);
    }

    public boolean holds(int ship) {
        return ship == from || ship == to;
    }

    public int other(int ship) {
        return ship == from ? to : from;
    }
}
