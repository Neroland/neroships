package za.co.neroland.neroships.ship.fitting;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import za.co.neroland.neroships.ship.fitting.Soundings.Depth;
import za.co.neroland.neroships.ship.fitting.Soundings.End;
import za.co.neroland.neroships.ship.fitting.Soundings.Under;

class SoundingsTest {

    @Test
    void countsWaterDownToTheBottom() {
        assertEquals(new Depth(3, End.BOTTOM), Soundings.sound(i -> i < 3 ? Under.WATER : Under.OTHER, 64));
        assertEquals(new Depth(0, End.BOTTOM), Soundings.sound(i -> Under.OTHER, 64));
    }

    @Test
    void stopsAtTheLimitAndAtUnloadedBlocks() {
        assertEquals(new Depth(64, End.TOO_DEEP), Soundings.sound(i -> Under.WATER, Soundings.MAX_DEPTH));
        assertEquals(new Depth(5, End.UNLOADED), Soundings.sound(i -> i < 5 ? Under.WATER : Under.UNLOADED, 64));
    }

    @Test
    void bearingsAreClockwiseFromNorth() {
        assertEquals(0, Soundings.bearing(180F));
        assertEquals(90, Soundings.bearing(-90F));
        assertEquals(180, Soundings.bearing(0F));
        assertEquals(270, Soundings.bearing(90F));
        assertEquals(0, Soundings.bearing(-180F));
        assertEquals(45, Soundings.bearing(-135.4F));
        assertEquals(359, Soundings.bearing(539F));
    }
}
