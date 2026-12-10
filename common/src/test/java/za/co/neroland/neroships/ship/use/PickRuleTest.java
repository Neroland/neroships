package za.co.neroland.neroships.ship.use;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import za.co.neroland.neroships.ship.hull.Cell;
import za.co.neroland.neroships.ship.pose.Point3;
import za.co.neroland.neroships.ship.pose.ShipPose;
import za.co.neroland.neroships.ship.pose.ShipTransform;

class PickRuleTest {

    private static final Cell ORIGIN = new Cell(20_000_000, 200, 20_000_000);
    private static final Point3 PIVOT = new Point3(2.5, 1.5, 2.5);

    @Test
    void thePlotRayKeepsItsLengthAndHitsTheSameShipPoint() {
        ShipTransform t = new ShipTransform(new ShipPose(100.5, 64.5, 200.5, 75), PIVOT);
        Point3 target = t.toWorld(new Point3(5.5, 1.5, 1.5));
        Point3 eye = target.plus(new Point3(-2, 1, 1));
        Point3 d = target.minus(eye);
        double len = Math.sqrt(d.x() * d.x() + d.y() * d.y() + d.z() * d.z());
        Point3 dir = new Point3(d.x() / len, d.y() / len, d.z() / len);
        PickRule.Ray ray = PickRule.toPlot(t, ORIGIN, eye, dir, 4.5);
        assertEquals(4.5, ray.length(), 1e-9);
        // Walking len along the plot ray lands on the plot point of the target.
        Point3 pd = ray.to().minus(ray.from());
        Point3 at = new Point3(ray.from().x() + pd.x() * len / 4.5, ray.from().y() + pd.y() * len / 4.5,
                ray.from().z() + pd.z() * len / 4.5);
        Point3 expected = new Point3(ORIGIN.x() + 5.5, ORIGIN.y() + 1.5, ORIGIN.z() + 1.5);
        assertTrue(at.near(expected, 1e-6));
    }

    @Test
    void theNearerHitWinsAndTiesGoToTheWorld() {
        assertTrue(PickRule.shipWins(2, 3, 4.5));
        assertTrue(PickRule.shipWins(2, Double.POSITIVE_INFINITY, 4.5));
        assertFalse(PickRule.shipWins(3, 3, 4.5));
        assertFalse(PickRule.shipWins(3, 2, 4.5));
        assertFalse(PickRule.shipWins(5, Double.POSITIVE_INFINITY, 4.5));
    }
}
