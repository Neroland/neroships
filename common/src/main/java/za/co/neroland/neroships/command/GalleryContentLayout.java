package za.co.neroland.neroships.command;

import java.util.ArrayList;
import java.util.List;

import za.co.neroland.neroships.command.GalleryLayout.Label;
import za.co.neroland.neroships.command.GalleryLayout.Offset;
import za.co.neroland.neroships.registry.ContentTable;

/**
 * The content wall of {@code /neroships gallery}: every NeroShips block once, and every item in a frame, on the quay
 * west of the harbour basin, grouped as in the content table. Eight north-south columns, each three blocks wide from
 * east to west: a walkway, the exhibits (one every {@link #STEP} blocks, facing east toward the walkway) and a
 * two-high back wall that wall fittings, ladders and the item frames hang on. A label floats over the first exhibit
 * of each group. Pure: offsets from the gallery's origin, as in {@link GalleryLayout}.
 */
public final class GalleryContentLayout {

    public static final int COLUMNS = 8;
    /** Exhibits per column, one every {@link #STEP} blocks from the footprint's north edge. */
    public static final int SLOTS = 19;
    public static final int STEP = 2;
    /** The back wall's height above the quay. */
    public static final int WALL_HEIGHT = 2;
    /** The label's height over a group's first exhibit. */
    public static final int LABEL_Y = 2;
    /** The westmost column's back wall: the gallery footprint's west edge. */
    public static final int WEST_X = wallX(COLUMNS - 1);

    /** A run of one group's rows in a column. */
    record Segment(String group, int from, int to) {
    }

    /** Each column's segments, top (north) to bottom; the hull and the deck fittings are split over more than one column. */
    static final List<List<Segment>> PLAN = List.of(
            List.of(all("helms"), all("rigging")),
            List.of(all("planking")),
            List.of(new Segment("hull", 0, 19)),
            List.of(new Segment("hull", 19, 24), all("harbour")),
            List.of(all("access")),
            List.of(all("items"), new Segment("deck_fittings", 0, 6)),
            List.of(new Segment("deck_fittings", 6, 25)),
            List.of(new Segment("deck_fittings", 25, 26), all("decor")));

    /**
     * One exhibit: a block or an item frame at {@code at}, in {@code column}. {@code cells} are every cell the exhibit
     * fills (a door's upper half, a hammock's head to the north).
     */
    public record Exhibit(Offset at, String id, boolean item, String archetype, int column, List<Offset> cells) {
    }

    public static final List<Exhibit> EXHIBITS;
    public static final List<Label> LABELS;

    static {
        List<Exhibit> exhibits = new ArrayList<>();
        List<Label> labels = new ArrayList<>();
        for (int column = 0; column < PLAN.size(); column++) {
            int slot = 0;
            for (Segment segment : PLAN.get(column)) {
                if (slot > 0) {
                    slot++;
                }
                List<ContentTable.Row> rows = ContentTable.group(segment.group()).subList(segment.from(), segment.to());
                labels.add(new Label(slotAt(column, slot).plus(0, LABEL_Y, 0),
                        "neroships.gallery.group." + segment.group()));
                for (ContentTable.Row row : rows) {
                    Offset at = slotAt(column, slot++);
                    exhibits.add(new Exhibit(at, row.id(), !row.isBlock(), row.archetype(), column, cellsOf(at, row)));
                }
            }
        }
        EXHIBITS = List.copyOf(exhibits);
        LABELS = List.copyOf(labels);
    }

    private GalleryContentLayout() {
    }

    private static Segment all(String group) {
        return new Segment(group, 0, ContentTable.group(group).size());
    }

    /** The exhibits' column of column {@code k} (k = 0 is the eastmost, next to the basin's quay). */
    public static int exhibitX(int column) {
        return -17 - 3 * column;
    }

    /** The back wall of column {@code k}, one block west of its exhibits. */
    public static int wallX(int column) {
        return exhibitX(column) - 1;
    }

    static Offset slotAt(int column, int slot) {
        return new Offset(exhibitX(column), 0, GalleryLayout.MIN_Z + slot * STEP);
    }

    private static List<Offset> cellsOf(Offset at, ContentTable.Row row) {
        return switch (row.archetype()) {
            case "door" -> List.of(at, at.plus(0, 1, 0));
            case "two_cell" -> List.of(at, at.plus(0, 0, -1));
            default -> List.of(at);
        };
    }

    /** Whether a cell is part of a column's back wall (the quay's surface is under it). */
    public static boolean isWall(int dx, int dy, int dz) {
        if (dy < 0 || dy >= WALL_HEIGHT || dz < GalleryLayout.MIN_Z || dz > GalleryLayout.MAX_Z) {
            return false;
        }
        for (int column = 0; column < COLUMNS; column++) {
            if (dx == wallX(column)) {
                return true;
            }
        }
        return false;
    }
}
