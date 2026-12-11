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

    @Test
    void underTheKeelIsTheDepthLessTheDraft() {
        // Water from y 51 to 62 (12 blocks, surface at 63), a keel at 60.4 (draft 2.6): sounded from block 60, ten
        // water blocks (60 down to 51); the bottom block is 50, its top 51, so 9.4 blocks of water under the keel.
        Depth d = Soundings.sound(i -> 60 - i >= 51 ? Under.WATER : Under.OTHER, 64);
        assertEquals(new Depth(10, End.BOTTOM), d);
        assertEquals(9.4, Soundings.underKeel(60.4, 60, d), 1.0E-9);
        assertEquals("9.4", Soundings.format(Soundings.underKeel(60.4, 60, d)));
        assertEquals("2.9", Soundings.format(2.96));
        // Aground, too deep or unloaded: nothing to promise.
        assertEquals(0, Soundings.underKeel(60.4, 60, new Depth(0, End.BOTTOM)), 1.0E-9);
        assertEquals(0, Soundings.underKeel(60.4, 60, new Depth(64, End.TOO_DEEP)), 1.0E-9);
    }
}
