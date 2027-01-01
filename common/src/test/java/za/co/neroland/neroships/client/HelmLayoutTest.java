package za.co.neroland.neroships.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.function.ToIntFunction;

import org.junit.jupiter.api.Test;

import za.co.neroland.neroships.client.HelmLayout.Chip;
import za.co.neroland.neroships.client.HelmLayout.Dimensions;
import za.co.neroland.neroships.client.HelmLayout.Fit;

class HelmLayoutTest {

    /** Six pixels a character, like most of the default font. */
    private static final ToIntFunction<String> SIX = s -> s.length() * 6;

    @Test
    void threeEqualColumnsFillTheInnerWidth() {
        assertEquals(260, HelmLayout.INNER);
        assertEquals(84, HelmLayout.COLUMN);
        assertEquals(10, HelmLayout.columnX(0));
        assertEquals(98, HelmLayout.columnX(1));
        assertEquals(186, HelmLayout.columnX(2));
        assertEquals(HelmLayout.WIDTH - HelmLayout.PAD, HelmLayout.columnX(2) + HelmLayout.COLUMN);
        assertEquals(172, HelmLayout.span(2));
        assertEquals(HelmLayout.INNER, HelmLayout.span(3));
        assertEquals(HelmLayout.columnX(1) + HelmLayout.COLUMN, HelmLayout.columnX(0) + HelmLayout.span(2));
    }

    @Test
    void thePanelIsAsTallAsTheRowsShown() {
        int visitor = HelmLayout.mainHeight(HelmLayout.shipRows(false, false, true));
        int owner = HelmLayout.mainHeight(HelmLayout.shipRows(true, false, true));
        int claim = HelmLayout.mainHeight(HelmLayout.shipRows(false, true, true));
        assertTrue(visitor < claim && claim < owner);
        // The footer row ends one padding above the bottom edge.
        int divider = HelmLayout.footerDivider(3);
        assertEquals(owner, HelmLayout.footerY(divider) + HelmLayout.ROW + HelmLayout.PAD);
        assertTrue(divider > HelmLayout.SHIP_Y + 3 * HelmLayout.ROW);
        assertTrue(HelmLayout.MAX_HEIGHT >= HelmLayout.mainHeight(3));
        assertTrue(HelmLayout.MAX_HEIGHT >= HelmLayout.CREW_HEIGHT);
        assertTrue(HelmLayout.CREW_PAGER_Y >= HelmLayout.CREW_LIST_Y + HelmLayout.PER_PAGE * HelmLayout.LIST_ROW);
    }

    @Test
    void theRouteRowsColumnsDoNotOverlap() {
        assertTrue(HelmLayout.PAD + 4 < HelmLayout.ROUTE_NAME_X && HelmLayout.ROUTE_NAME_X + 60 < HelmLayout.ROUTE_WAY_X);
        assertTrue(HelmLayout.ROUTE_WAY_X < HelmLayout.ROUTE_CARGO_X);
        assertTrue(HelmLayout.ROUTE_CARGO_X + HelmLayout.ROUTE_CARGO_W < HelmLayout.ROUTE_SAIL_X);
        assertTrue(HelmLayout.ROUTE_SAIL_X + HelmLayout.ROUTE_SAIL_W < HelmLayout.ROUTE_REMOVE_X);
        assertTrue(HelmLayout.ROUTE_REMOVE_X + HelmLayout.ROUTE_REMOVE_W <= HelmLayout.WIDTH - HelmLayout.PAD);
        assertTrue(HelmLayout.ROUTE_BUTTON_Y + HelmLayout.SMALL_ROW < HelmLayout.DIVIDER_2);
    }

    @Test
    void aLabelThatFitsIsDrawnWhole() {
        assertEquals(new Fit("Moor", 1.0f), HelmLayout.fit("Moor", 76, SIX));
        assertEquals(1.0f, HelmLayout.fitScale(76, 76));
    }

    @Test
    void aSlightlyLongLabelIsShrunkNotCut() {
        // "Take the wheel": 14 characters, 84 px into 76.
        Fit fit = HelmLayout.fit("Take the wheel", 76, SIX);
        assertEquals("Take the wheel", fit.text());
        assertTrue(fit.scale() < 1.0f && fit.scale() >= HelmLayout.MIN_SCALE);
        assertTrue(84 * fit.scale() <= 76.001f);
    }

    @Test
    void aVeryLongLabelIsShrunkToTheFloorThenCut() {
        Fit fit = HelmLayout.fit("A very long ship name indeed", 60, SIX);
        assertEquals(HelmLayout.MIN_SCALE, fit.scale());
        assertTrue(fit.text().endsWith(HelmLayout.ELLIPSIS));
        assertTrue(SIX.applyAsInt(fit.text()) * HelmLayout.MIN_SCALE <= 60);
    }

    @Test
    void ellipsizeKeepsAsMuchAsFits() {
        assertEquals("Short", HelmLayout.ellipsize("Short", 60, SIX));
        assertEquals("Abcd...", HelmLayout.ellipsize("Abcdefghij", 42, SIX));
        assertEquals("", HelmLayout.ellipsize("Abcdefghij", 10, SIX));
    }

    @Test
    void wrapBreaksAtSpacesAndEndsWithAnEllipsis() {
        assertEquals(List.of("one two", "three"), HelmLayout.wrap("one two three", 42, 2, SIX));
        List<String> cut = HelmLayout.wrap("one two three four five six", 42, 2, SIX);
        assertEquals(2, cut.size());
        assertEquals("one two", cut.get(0));
        assertTrue(cut.get(1).endsWith(HelmLayout.ELLIPSIS));
        assertTrue(SIX.applyAsInt(cut.get(1)) <= 42);
        assertEquals(List.of(), HelmLayout.wrap("  ", 42, 2, SIX));
    }

    @Test
    void theStateChipPutsDangerFirst() {
        assertEquals(Chip.ANCHORED, HelmLayout.stateChip(true, false, false, false));
        assertEquals(Chip.ANCHORING, HelmLayout.stateChip(false, true, false, false));
        assertEquals(Chip.UNDER_WAY, HelmLayout.stateChip(false, false, false, false));
        assertEquals(Chip.FLOODING, HelmLayout.stateChip(true, false, true, false));
        assertEquals(Chip.SINKING, HelmLayout.stateChip(true, false, true, true));
        assertTrue(HelmLayout.overloadChip(true, false));
        assertFalse(HelmLayout.overloadChip(true, true));
        assertFalse(HelmLayout.overloadChip(false, false));
        assertEquals(HelmLayout.DANGER, Chip.SINKING.fill());
        assertEquals(HelmLayout.GOOD, Chip.UNDER_WAY.text());
    }

    @Test
    void theLongerHorizontalSideIsTheLength() {
        assertEquals(new Dimensions(41, 11, 29), HelmLayout.dimensions(41, 29, 11));
        assertEquals(new Dimensions(41, 11, 29), HelmLayout.dimensions(11, 29, 41));
        assertFalse(HelmLayout.compactSize(150, 172));
        assertTrue(HelmLayout.compactSize(180, 172));
    }

    @Test
    void renameNeedsANewNonBlankName() {
        assertFalse(HelmLayout.canRename("", ""));
        assertTrue(HelmLayout.canRename("   ", "Old"));
        assertFalse(HelmLayout.canRename("Old", "Old"));
        assertFalse(HelmLayout.canRename(" Old ", "Old"));
        assertTrue(HelmLayout.canRename(null, "Old"));
        assertTrue(HelmLayout.canRename("New", "Old"));
        assertTrue(HelmLayout.canRename("New", ""));
    }

    @Test
    void theFerryPageFitsAndTheFareStaysInRange() {
        int last = HelmLayout.FERRY_STEPS.length - 1;
        assertTrue(HelmLayout.ferryStepX(last) + HelmLayout.FERRY_STEP_W <= HelmLayout.WIDTH - HelmLayout.PAD);
        assertTrue(HelmLayout.ferryStepX(0) >= HelmLayout.columnX(0) + HelmLayout.COLUMN);
        assertTrue(HelmLayout.FERRY_HINT_Y + HelmLayout.FERRY_HINT_LINES * 10 <= HelmLayout.CREW_DIVIDER);
        assertTrue(HelmLayout.FERRY_HINT_LOW_Y + HelmLayout.FERRY_HINT_LINES * 10 <= HelmLayout.CREW_DIVIDER);
        assertEquals(0, HelmLayout.fareAfter(5, -10, 1000));
        assertEquals(1000, HelmLayout.fareAfter(995, 10, 1000));
        assertEquals(15, HelmLayout.fareAfter(5, 10, 1000));
        assertEquals(40, HelmLayout.fareAfter(500, -10, 50), "a fare over the server's highest starts from that");
    }
}
