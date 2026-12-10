package za.co.neroland.neroships.ship.use;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.Test;

import za.co.neroland.neroships.ship.hull.Cell;

class PlaceRuleTest {

    private static final Cell ORIGIN = new Cell(20_000_000, 200, 20_000_000);
    private static final Cell SIZE = new Cell(11, 2, 5);

    private static Cell at(int x, int y, int z) {
        return ORIGIN.offset(x, y, z);
    }

    @Test
    void aBlockInsideTheShipIsAllowed() {
        assertEquals(PlaceRule.Verdict.ALLOW, PlaceRule.check(ORIGIN, SIZE, List.of(at(4, 1, 3))));
    }

    @Test
    void aBlockJustOutsideTheShipIsRefused() {
        assertEquals(PlaceRule.Verdict.OUTSIDE_HULL, PlaceRule.check(ORIGIN, SIZE, List.of(at(8, 2, 3))));
        assertEquals(PlaceRule.Verdict.OUTSIDE_HULL, PlaceRule.check(ORIGIN, SIZE, List.of(at(-1, 0, 0))));
    }

    @Test
    void aDoorWhoseTopWouldStickOutIsRefused() {
        assertEquals(PlaceRule.Verdict.OUTSIDE_HULL,
                PlaceRule.check(ORIGIN, SIZE, List.of(at(4, 1, 3), at(4, 2, 3))));
        assertEquals(PlaceRule.Verdict.ALLOW, PlaceRule.check(ORIGIN, SIZE, List.of(at(4, 0, 3), at(4, 1, 3))));
    }

    @Test
    void placementsAwayFromAnyShipAreNotTheShipsBusiness() {
        assertEquals(PlaceRule.Verdict.NOT_SHIP, PlaceRule.check(ORIGIN, SIZE, List.of(new Cell(100, 64, 200))));
        assertEquals(PlaceRule.Verdict.NOT_SHIP, PlaceRule.check(ORIGIN, SIZE, List.of(at(-2, 0, 0))));
    }
}
