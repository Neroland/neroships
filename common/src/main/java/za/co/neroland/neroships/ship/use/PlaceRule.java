package za.co.neroland.neroships.ship.use;

import java.util.List;

import za.co.neroland.neroships.ship.hull.Cell;

/**
 * Where a block may be placed aboard. A ship is the box of its recorded size in its plot: only blocks inside that box
 * are drawn, collided and moored with it. A placement against a ship block that would put any of the new block's cells
 * outside the box (on top of the highest layer, past the bow) is refused; one inside it is ordinary. Pure.
 */
public final class PlaceRule {

    /** The answer for one placement. */
    public enum Verdict {
        /** None of the cells is at a ship: not this rule's business. */
        NOT_SHIP,
        /** Every cell is inside the ship's box. */
        ALLOW,
        /** At the ship, but at least one cell is outside its box: refused. */
        OUTSIDE_HULL
    }

    private PlaceRule() {
    }

    /**
     * The verdict for a block that would occupy plot {@code cells} (the clicked cell first, then any second half),
     * against a ship of {@code size} stored at {@code plotOrigin}. A cell counts as at the ship within one block of its
     * box: the only way to reach such a cell in the plot is to click a ship block.
     */
    public static Verdict check(Cell plotOrigin, Cell size, List<Cell> cells) {
        boolean atShip = false;
        boolean allInside = true;
        for (Cell c : cells) {
            atShip |= PlotSpace.nearHull(plotOrigin, size, c.x(), c.y(), c.z(), 1);
            allInside &= PlotSpace.inHull(plotOrigin, size, c.x(), c.y(), c.z());
        }
        if (!atShip) {
            return Verdict.NOT_SHIP;
        }
        return allInside ? Verdict.ALLOW : Verdict.OUTSIDE_HULL;
    }
}
