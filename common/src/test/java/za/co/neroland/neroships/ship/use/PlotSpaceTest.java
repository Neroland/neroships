package za.co.neroland.neroships.ship.use;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import za.co.neroland.neroships.ship.hull.Cell;
import za.co.neroland.neroships.ship.pose.Point3;
import za.co.neroland.neroships.ship.pose.ShipPose;
import za.co.neroland.neroships.ship.pose.ShipTransform;

class PlotSpaceTest {

    private static final Cell ORIGIN = new Cell(20_000_000, 200, 20_000_000);
    private static final Cell SIZE = new Cell(11, 2, 5);
    private static final Point3 PIVOT = new Point3(2.5, 1.5, 2.5);

    private static ShipTransform at(double yaw) {
        return new ShipTransform(new ShipPose(100.5, 64.5, 200.5, yaw), PIVOT);
    }

    @Test
    void thePivotSitsAtThePoseInEveryHeading() {
        for (double yaw : new double[] {0, 37, 90, -135, 270}) {
            Point3 plotPivot = new Point3(ORIGIN.x() + PIVOT.x(), ORIGIN.y() + PIVOT.y(), ORIGIN.z() + PIVOT.z());
            assertTrue(PlotSpace.toWorld(at(yaw), ORIGIN, plotPivot).near(new Point3(100.5, 64.5, 200.5), 1e-6));
        }
    }

    @Test
    void worldAndPlotRoundTrip() {
        ShipTransform t = at(60);
        Point3 world = new Point3(103.2, 65.7, 198.1);
        Point3 plot = PlotSpace.toPlot(t, ORIGIN, world);
        assertTrue(PlotSpace.toWorld(t, ORIGIN, plot).near(world, 1e-6));
        assertTrue(plot.x() > ORIGIN.x() - 20 && plot.x() < ORIGIN.x() + 20);
    }

    @Test
    void inHullIsTheSizeBoxOnly() {
        assertTrue(PlotSpace.inHull(ORIGIN, SIZE, ORIGIN.x(), ORIGIN.y(), ORIGIN.z()));
        assertTrue(PlotSpace.inHull(ORIGIN, SIZE, ORIGIN.x() + 10, ORIGIN.y() + 1, ORIGIN.z() + 4));
        assertFalse(PlotSpace.inHull(ORIGIN, SIZE, ORIGIN.x() + 11, ORIGIN.y(), ORIGIN.z()));
        assertFalse(PlotSpace.inHull(ORIGIN, SIZE, ORIGIN.x(), ORIGIN.y() + 2, ORIGIN.z()));
        assertFalse(PlotSpace.inHull(ORIGIN, SIZE, ORIGIN.x(), ORIGIN.y(), ORIGIN.z() - 1));
    }

    @Test
    void nearHullAddsTheMargin() {
        assertTrue(PlotSpace.nearHull(ORIGIN, SIZE, ORIGIN.x() - 1, ORIGIN.y() + 2, ORIGIN.z() + 5, 1));
        assertFalse(PlotSpace.nearHull(ORIGIN, SIZE, ORIGIN.x() - 2, ORIGIN.y(), ORIGIN.z(), 1));
        assertFalse(PlotSpace.nearHull(ORIGIN, SIZE, ORIGIN.x() - 1, ORIGIN.y(), ORIGIN.z(), 0));
    }

    /** Minecraft's horizontal look vector for a yaw: x = -sin, z = cos. */
    private static Point3 look(double yRotDegrees) {
        double r = Math.toRadians(yRotDegrees);
        return new Point3(-Math.sin(r), 0, Math.cos(r));
    }

    @Test
    void thePlotYawLooksTheSameWayAsTheWorldYawCarriedAboard() {
        for (double shipYaw : new double[] {0, 30, 90, 180, -60, 217}) {
            ShipTransform t = at(shipYaw);
            for (float yRot : new float[] {0f, 45f, -90f, 135f, 300f}) {
                Point3 carried = t.vectorToShip(look(yRot));
                Point3 plotLook = look(PlotSpace.yawToPlot(yRot, shipYaw));
                assertTrue(carried.near(plotLook, 1e-5), "ship " + shipYaw + " look " + yRot);
            }
        }
    }

    @Test
    void yawRoundTrips() {
        assertEquals(45f, PlotSpace.yawToWorld(PlotSpace.yawToPlot(45f, 120), 120), 1e-4);
    }
}
