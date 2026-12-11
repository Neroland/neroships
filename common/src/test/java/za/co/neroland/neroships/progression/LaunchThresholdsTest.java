package za.co.neroland.neroships.progression;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.Test;

class LaunchThresholdsTest {

    @Test
    void crossesEachThresholdOnceOnTheWayUp() {
        assertEquals(List.of(1L), LaunchThresholds.crossed(0, 1));
        assertEquals(List.of(), LaunchThresholds.crossed(1, 9));
        assertEquals(List.of(10L, 25L), LaunchThresholds.crossed(9, 30));
        assertEquals(List.of(), LaunchThresholds.crossed(30, 30));
        assertEquals(List.of(), LaunchThresholds.crossed(30, 5));
    }
}
