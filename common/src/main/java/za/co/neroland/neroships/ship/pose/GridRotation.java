package za.co.neroland.neroships.ship.pose;

import za.co.neroland.neroships.ship.hull.Cell;

/**
 * Quarter turns of block cells about a pivot cell on the grid, clockwise as seen from above (+X east, +Z south: a
 * clockwise quarter turn maps {@code (dx, dz)} to {@code (-dz, dx)}). Rotating about a cell's centre keeps cells on
 * the grid, which is how a ship's blocks are placed when it moors. Pure.
 */
public final class GridRotation {

    private GridRotation() {
    }

    /** Normalises any number of quarter turns into 0..3. */
    public static int normalise(int quarterTurns) {
        return Math.floorMod(quarterTurns, 4);
    }

    /** The horizontal offset {@code (dx, dz)} turned {@code quarterTurns} clockwise; {@code dy} unchanged. */
    public static Cell rotateOffset(Cell offset, int quarterTurns) {
        int dx = offset.x();
        int dz = offset.z();
        return switch (normalise(quarterTurns)) {
            case 1 -> new Cell(-dz, offset.y(), dx);
            case 2 -> new Cell(-dx, offset.y(), -dz);
            case 3 -> new Cell(dz, offset.y(), -dx);
            default -> offset;
        };
    }

    /**
     * Where a ship-space cell lands in the world: the cell's offset from the ship's pivot cell, turned and added to
     * the pivot's world cell.
     *
     * @param shipCell       the block's cell in ship space (its plot, relative to the plot origin)
     * @param pivotShipCell  the pivot cell in ship space (the helm)
     * @param pivotWorldCell the world cell the pivot lands on
     * @param quarterTurns   clockwise quarter turns of the ship relative to how it was launched
     */
    public static Cell toWorld(Cell shipCell, Cell pivotShipCell, Cell pivotWorldCell, int quarterTurns) {
        return pivotWorldCell.plus(rotateOffset(shipCell.minus(pivotShipCell), quarterTurns));
    }
}
