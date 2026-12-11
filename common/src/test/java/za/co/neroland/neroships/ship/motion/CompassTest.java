package za.co.neroland.neroships.ship.motion;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import za.co.neroland.neroships.ship.Heading;

class CompassTest {

    @Test
    void bearingIsTheLaunchHeadingTurnedByTheYaw() {
        assertEquals(0.0, Compass.bearing(Heading.NORTH, 0), 1e-9);
        assertEquals(90.0, Compass.bearing(Heading.EAST, 0), 1e-9);
        assertEquals(0.0, Compass.bearing(Heading.EAST, 270), 1e-9);
        assertEquals(315.0, Compass.bearing(Heading.NORTH, -45), 1e-9);
    }

    @Test
    void pointsAreTheNearestOfEight() {
        assertEquals("n", Compass.point(0));
        assertEquals("n", Compass.point(359));
        assertEquals("n", Compass.point(22.4));
        assertEquals("ne", Compass.point(22.6));
        assertEquals("s", Compass.point(180));
        assertEquals("w", Compass.point(-90));
        assertEquals("neroships.compass.e", Compass.pointKey(90));
    }
}
