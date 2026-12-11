package za.co.neroland.neroships.command;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import za.co.neroland.neroships.command.GalleryContentLayout.Exhibit;
import za.co.neroland.neroships.command.GalleryLayout.Kind;
import za.co.neroland.neroships.command.GalleryLayout.Offset;
import za.co.neroland.neroships.registry.ContentTable;

class GalleryContentLayoutTest {

    @Test
    void everyBlockAndItemIsShownExactlyOnce() {
        Map<String, Integer> shown = new HashMap<>();
        for (Exhibit e : GalleryContentLayout.EXHIBITS) {
            shown.merge(e.id(), 1, Integer::sum);
        }
        for (ContentTable.Row row : ContentTable.ROWS) {
            assertEquals(1, shown.getOrDefault(row.id(), 0), row.id() + " must be in the gallery exactly once");
        }
        assertEquals(ContentTable.ROWS.size(), GalleryContentLayout.EXHIBITS.size());
        for (Exhibit e : GalleryContentLayout.EXHIBITS) {
            assertEquals(!ContentTable.row(e.id()).orElseThrow().isBlock(), e.item(), e.id());
        }
    }

    @Test
    void groupsStayTogetherInTableOrder() {
        List<String> order = GalleryContentLayout.EXHIBITS.stream().map(Exhibit::id).toList();
        List<String> table = ContentTable.ROWS.stream().map(ContentTable.Row::id).toList();
        for (String group : ContentTable.groups()) {
            List<String> ids = ContentTable.group(group).stream().map(ContentTable.Row::id).toList();
            int first = order.indexOf(ids.get(0));
            assertEquals(ids, order.subList(first, first + ids.size()), group + " is split or reordered");
            assertTrue(table.containsAll(ids));
        }
    }

    @Test
    void everyExhibitStandsAloneOnTheQuayInsideTheFootprint() {
        Set<Offset> taken = new HashSet<>();
        for (Exhibit e : GalleryContentLayout.EXHIBITS) {
            for (Offset c : e.cells()) {
                assertTrue(GalleryLayout.inFootprint(c.dx(), c.dz()), e.id() + " leaves the footprint");
                assertTrue(c.dy() >= 0 && c.dy() < GalleryLayout.CLEAR_TOP_Y, e.id());
                assertEquals(Kind.AIR, GalleryLayout.shell(c.dx(), c.dy(), c.dz()), e.id() + " is not on the quay");
                assertEquals(Kind.QUAY, GalleryLayout.shell(c.dx(), GalleryLayout.FLOOR_Y, c.dz()), e.id());
                assertFalse(GalleryContentLayout.isWall(c.dx(), c.dy(), c.dz()), e.id() + " is inside a wall");
                assertTrue(taken.add(c), e.id() + " shares a cell");
            }
        }
    }

    @Test
    void wallFittingsAndFramesHaveTheWallBehindThem() {
        for (Exhibit e : GalleryContentLayout.EXHIBITS) {
            assertTrue(GalleryContentLayout.isWall(e.at().dx() - 1, 0, e.at().dz()), e.id());
            assertFalse(GalleryContentLayout.isWall(e.at().dx() + 1, 0, e.at().dz()), e.id() + " has no walkway");
        }
    }

    @Test
    void theWallIsTheFootprintsWestEdgeAndClearOfTheHarbour() {
        assertEquals(GalleryLayout.MIN_X, GalleryContentLayout.WEST_X);
        for (Exhibit e : GalleryContentLayout.EXHIBITS) {
            assertTrue(e.at().dx() < GalleryLayout.BASIN_MIN_X - 1, e.id() + " is on the basin's quay");
        }
        for (Offset cell : GalleryLayout.boatCells(GalleryLayout.MOORED_BOAT, 0)) {
            assertTrue(cell.dx() > GalleryContentLayout.exhibitX(0) + 1);
        }
    }

    @Test
    void eachGroupIsLabelledInsideTheFootprint() {
        Set<String> keys = new HashSet<>();
        for (GalleryLayout.Label l : GalleryContentLayout.LABELS) {
            assertTrue(GalleryLayout.inFootprint(l.at().dx(), l.at().dz()));
            assertTrue(l.at().dy() <= GalleryLayout.CLEAR_TOP_Y);
            keys.add(l.key());
        }
        for (String group : ContentTable.groups()) {
            assertTrue(keys.contains("neroships.gallery.group." + group), group);
        }
    }
}
