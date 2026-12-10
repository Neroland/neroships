package za.co.neroland.neroships.ship.pose;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import za.co.neroland.neroships.ship.Heading;
import za.co.neroland.neroships.ship.hull.Cell;

class GridRotationTest {

    @Test
    void aQuarterTurnMovesNorthToEast() {
        Cell north = new Cell(Heading.NORTH.stepX(), 0, Heading.NORTH.stepZ());
        for (int q = 0; q < 4; q++) {
            Heading h = Heading.NORTH.rotate(q);
            assertEquals(new Cell(h.stepX(), 0, h.stepZ()), GridRotation.rotateOffset(north, q));
        }
    }

    @Test
    void fourQuarterTurnsAreTheIdentityAndHeightIsKept() {
        Cell c = new Cell(3, 7, -2);
        Cell turned = c;
        for (int i = 0; i < 4; i++) {
            turned = GridRotation.rotateOffset(turned, 1);
            assertEquals(7, turned.y());
        }
        assertEquals(c, turned);
        assertEquals(GridRotation.rotateOffset(c, 3), GridRotation.rotateOffset(c, -1));
        assertEquals(GridRotation.rotateOffset(c, 1), GridRotation.rotateOffset(c, 5));
    }

    @Test
    void everyHeadingMapsAHullOntoDistinctCellsAroundThePivot() {
        List<Cell> hull = new ArrayList<>();
        for (int x = 0; x < 11; x++) {
            for (int z = 0; z < 5; z++) {
                hull.add(new Cell(x, 0, z));
            }
        }
        Cell pivotShip = new Cell(2, 1, 2);
        Cell pivotWorld = new Cell(100, 64, -40);
        for (int q = 0; q < 4; q++) {
            Set<Cell> placed = new HashSet<>();
            for (Cell c : hull) {
                placed.add(GridRotation.toWorld(c, pivotShip, pivotWorld, q));
            }
            assertEquals(hull.size(), placed.size(), "heading " + q + " must not fold cells together");
            // The pivot itself always lands on its world cell.
            assertEquals(pivotWorld, GridRotation.toWorld(pivotShip, pivotShip, pivotWorld, q));
        }
    }

    @Test
    void gridRotationAgreesWithTheTransformOnCellCentres() {
        Cell pivotShip = new Cell(2, 1, 2);
        Cell pivotWorld = new Cell(-17, 70, 33);
        for (int q = 0; q < 4; q++) {
            ShipTransform t = new ShipTransform(
                    ShipPose.atCellCentre(pivotWorld.x(), pivotWorld.y(), pivotWorld.z(), q),
                    new Point3(pivotShip.x() + 0.5, pivotShip.y() + 0.5, pivotShip.z() + 0.5));
            for (int x = -3; x <= 8; x++) {
                for (int z = -2; z <= 4; z++) {
                    Cell c = new Cell(x, 0, z);
                    Point3 w = t.toWorld(new Point3(x + 0.5, 0.5, z + 0.5));
                    Cell viaTransform = new Cell((int) Math.floor(w.x()), (int) Math.floor(w.y()),
                            (int) Math.floor(w.z()));
                    assertEquals(GridRotation.toWorld(c, pivotShip, pivotWorld, q), viaTransform);
                }
            }
        }
    }
}
