package za.co.neroland.neroships.ship;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class HeadingTest {

    @Test
    void clockwiseQuarterTurnsCycleThroughAllFourHeadings() {
        assertEquals(Heading.EAST, Heading.NORTH.rotate(1));
        assertEquals(Heading.SOUTH, Heading.EAST.rotate(1));
        assertEquals(Heading.WEST, Heading.SOUTH.rotate(1));
        assertEquals(Heading.NORTH, Heading.WEST.rotate(1));
        for (Heading h : Heading.values()) {
            assertEquals(h, h.rotate(4));
            assertEquals(h.rotate(3), h.rotate(-1));
            assertEquals(h, h.rotate(2).rotate(2));
        }
    }

    @Test
    void turnsToIsTheInverseOfRotate() {
        for (Heading from : Heading.values()) {
            for (int q = 0; q < 4; q++) {
                assertEquals(q, from.turnsTo(from.rotate(q)));
            }
        }
    }

    @Test
    void stepsPointAlongMinecraftAxes() {
        assertEquals(-1, Heading.NORTH.stepZ());
        assertEquals(1, Heading.EAST.stepX());
        assertEquals(1, Heading.SOUTH.stepZ());
        assertEquals(-1, Heading.WEST.stepX());
    }
}
