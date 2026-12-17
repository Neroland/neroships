package za.co.neroland.neroships.ship.deck;

import za.co.neroland.neroships.ship.pose.Point3;

/**
 * Where a seat puts its rider. A seat's rider sits at the centre of the seat block, at the seat's height; aboard an
 * afloat ship that point lives in the ship's plot and is carried to the ship's pose every tick, so the rider moves and
 * turns with the deck. Nothing about a seat is stored. Pure.
 */
public final class SeatRules {

    /** The usual seat height (the Captain's Chair, the Deck Bench), in blocks. */
    public static final double SEAT_Y = 8.0 / 16.0;
    /** The Deck Chair's lower seat, in blocks. */
    public static final double LOW_SEAT_Y = 6.0 / 16.0;
    /** How far (blocks) a client looks around its first guess for the seat block a seat belongs to. */
    public static final int SEARCH = 1;

    private SeatRules() {
    }

    /** The seat height of the seat block with content id {@code id}. */
    public static double seatHeight(String id) {
        return "deck_chair".equals(id) ? LOW_SEAT_Y : SEAT_Y;
    }

    /** The rider's point on seat block {@code (x, y, z)} of seat height {@code seatY}. */
    public static Point3 seatPoint(int x, int y, int z, double seatY) {
        return new Point3(x + 0.5, y + seatY, z + 0.5);
    }

    /** The block a seat point lies on: the cell holding {@code point} (seat heights are under a block). */
    public static int[] cellOf(Point3 point) {
        return new int[] {(int) Math.floor(point.x()), (int) Math.floor(point.y()), (int) Math.floor(point.z())};
    }

    /**
     * The cells around {@code cell} to try, nearest first: the cell itself, then the 26 around it. A client guesses a
     * seat's block from where the server last put it, which may be up to a block off while the ship moves.
     */
    public static int[][] candidates(int[] cell) {
        int side = 2 * SEARCH + 1;
        int[][] out = new int[side * side * side][];
        int i = 0;
        out[i++] = cell.clone();
        for (int d = 1; d <= SEARCH * 3; d++) {
            for (int dx = -SEARCH; dx <= SEARCH; dx++) {
                for (int dy = -SEARCH; dy <= SEARCH; dy++) {
                    for (int dz = -SEARCH; dz <= SEARCH; dz++) {
                        if (Math.abs(dx) + Math.abs(dy) + Math.abs(dz) == d) {
                            out[i++] = new int[] {cell[0] + dx, cell[1] + dy, cell[2] + dz};
                        }
                    }
                }
            }
        }
        return out;
    }
}
