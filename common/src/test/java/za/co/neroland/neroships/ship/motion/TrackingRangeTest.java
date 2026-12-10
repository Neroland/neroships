package za.co.neroland.neroships.ship.motion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class TrackingRangeTest {

    @Test
    void startsInsideTheRange() {
        assertTrue(TrackingRange.shouldTrack(false, 0, 0, 30, 40, 50));
        assertFalse(TrackingRange.shouldTrack(false, 0, 0, 30, 41, 50));
    }

    @Test
    void stopsOnlyBeyondTheMargin() {
        assertTrue(TrackingRange.shouldTrack(true, 0, 0, 0, 50 + TrackingRange.HYSTERESIS, 50));
        assertFalse(TrackingRange.shouldTrack(true, 0, 0, 0, 50.01 + TrackingRange.HYSTERESIS, 50));
    }

    @Test
    void ignoresHeight() {
        // Only horizontal distance counts; the signature carries no Y at all.
        assertTrue(TrackingRange.shouldTrack(false, -10, -10, 10, 10, 30));
    }

    @Test
    void rangeFollowsViewDistance() {
        assertEquals(160, TrackingRange.forViewDistance(10), 0);
        assertEquals(32, TrackingRange.forViewDistance(0), 0);
    }
}
