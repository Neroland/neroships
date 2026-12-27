package za.co.neroland.neroships.ship.star;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;

import org.junit.jupiter.api.Test;

import za.co.neroland.neroships.ship.pose.ShipPose;

class StarRulesTest {

    @Test
    void aJourneyCostsByWeightWithAFloorAndMayBeFree() {
        assertEquals(StarRules.LEAST_COST, StarRules.cost(3, 1000));
        assertEquals(400_000, StarRules.cost(400, 1000));
        assertEquals(0, StarRules.cost(400, 0));
    }

    @Test
    void sheSetsOffNearTheCeilingOrAnywhereInTheOpenVoid() {
        assertEquals(0, StarRules.climb(300 - StarRules.DOOR, 300, false));
        assertEquals(1, StarRules.climb(299.5 - StarRules.DOOR, 300, false));
        assertEquals(0, StarRules.climb(70, 300, true));
        assertEquals(0, StarRules.climb(300 - StarRules.ARRIVAL_DROP, 300, false), "an arrival may leave again");
    }

    @Test
    void sheComesOutAboveWhereSheLeftInsideTheWorldBorder() {
        List<ShipPose> far = StarRules.overWorld(5000, -20, 90, 300, 2.5, 1000);
        assertEquals(new ShipPose(1000, 300 - StarRules.ARRIVAL_DROP + 2.5, -20, 90), far.get(0));
        assertTrue(far.stream().allMatch(p -> Math.abs(p.x()) <= 1000 && Math.abs(p.z()) <= 1000));
        List<ShipPose> open = StarRules.overWorld(0, 0, 0, 300, 2.5, 1000);
        assertEquals(open.size(), new HashSet<>(open).size(), "every choice is another place");
        assertTrue(open.stream().allMatch(p -> StarRules.climb(p.y() - 2.5, 300, false) == 0));
    }

    @Test
    void sheKeepsClearOfAStation() {
        double reach = 12;
        for (ShipPose p : StarRules.besideStation(100, 70, 200, 45, reach, 100, 200)) {
            assertTrue(Math.max(Math.abs(p.x() - 100), Math.abs(p.z() - 200)) >= StarRules.BERTHING + reach);
            assertEquals(70, p.y());
            assertTrue(Math.abs(p.x() - 100) / 16 < 10 && Math.abs(p.z() - 200) / 16 < 10, "within the ticket");
        }
    }

    @Test
    void sheComesOutOnTheSideOfTheStationHerBerthIsOn() {
        ShipPose west = StarRules.besideStation(100, 70, 200, 0, 12, 60, 205).get(0);
        assertTrue(west.x() < 100 && west.z() == 200, "west of it: " + west);
        ShipPose south = StarRules.besideStation(100, 70, 200, 0, 12, 90, 240).get(0);
        assertTrue(south.z() > 200 && south.x() == 100, "south of it: " + south);
    }

    @Test
    void twoShipsNeverComeOutInOnePlace() {
        ShipPose a = new ShipPose(0, 100, 0, 0);
        assertTrue(StarRules.near(a, 8, new ShipPose(15, 100, 0, 0), 8));
        assertFalse(StarRules.near(a, 8, new ShipPose(19, 100, 0, 0), 8));
    }
}
