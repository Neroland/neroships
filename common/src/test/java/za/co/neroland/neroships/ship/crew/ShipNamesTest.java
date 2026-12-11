package za.co.neroland.neroships.ship.crew;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class ShipNamesTest {

    @Test
    void formattingAndControlsAreRemovedAndSpacesCollapsed() {
        assertEquals("Sea Wren", ShipNames.clean("  §4Sea\t\n   Wren\u0007 "));
        assertEquals("", ShipNames.clean("§l§k"));
        assertEquals("", ShipNames.clean(null));
        assertEquals("AB", ShipNames.clean("A​B"));
    }

    @Test
    void namesAreCut() {
        String n = ShipNames.clean("x".repeat(100));
        assertEquals(ShipNames.MAX_LENGTH, n.codePointCount(0, n.length()));
        String spaced = ShipNames.clean("a ".repeat(40));
        assertEquals(spaced.trim(), spaced);
        assertEquals(true, spaced.codePointCount(0, spaced.length()) <= ShipNames.MAX_LENGTH);
    }
}
