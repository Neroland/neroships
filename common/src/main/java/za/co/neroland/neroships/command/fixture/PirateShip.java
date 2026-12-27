package za.co.neroland.neroships.command.fixture;

import java.util.ArrayList;
import java.util.List;

import za.co.neroland.neroships.command.fixture.ShipPlan.Facing;
import za.co.neroland.neroships.command.fixture.ShipPlan.Part;
import za.co.neroland.neroships.ship.combat.PirateKind;
import za.co.neroland.neroships.ship.hull.Cell;

/**
 * The pirate ships: dark hulls under black sails, guns along both rails of an open deck, a cabin aft with the helm on
 * its roof and a ladder up to it, and a hold reached from inside the cabin. Pure.
 */
public final class PirateShip {

    /** The top layer of the solid, ballasted bottom: her hold lies below the waterline, so a hole there sinks her. */
    static final int BILGE_TOP = 1;

    private PirateShip() {
    }

    /** Where the masts stand, and how high above the deck each is. */
    private static int[][] masts(PirateKind kind) {
        return switch (kind) {
            case CUTTER -> new int[][] {{13, 12}};
            case BRIG -> new int[][] {{11, 15}, {20, 13}};
            case GALLEON -> new int[][] {{13, 15}, {22, 19}, {30, 15}};
        };
    }

    /** Where a gun stands on each side. */
    static int[] guns(PirateKind kind) {
        return switch (kind) {
            case CUTTER -> new int[] {8, 11};
            case BRIG -> new int[] {9, 13, 16, 19};
            case GALLEON -> new int[] {11, 14, 17, 20, 23, 26};
        };
    }

    /** The bow end of the cabin. */
    private static int cabin(PirateKind kind) {
        return kind == PirateKind.CUTTER ? 5 : kind == PirateKind.BRIG ? 6 : 8;
    }

    private static int holdHeight(PirateKind kind) {
        return kind == PirateKind.CUTTER ? 5 : 6;
    }

    /** The layer everybody stands on: one above the open deck's planks. */
    static int deck(PirateKind kind) {
        return BILGE_TOP + holdHeight(kind) + (kind == PirateKind.GALLEON ? 4 : 0) + 1;
    }

    public static ShipPlan plan(PirateKind kind) {
        ShipPlan p = new ShipPlan("neroships.gallery.fleet.pirate_" + kind.id(), kind.length(), kind.beam(),
                FixtureStyle.pirate());
        int c = p.centre();
        int bilge = BILGE_TOP;
        int up = deck(kind);
        int wide = kind.beam() - 2;
        int fore = cabin(kind);
        int[][] masts = masts(kind);
        boolean gunDeck = kind == PirateKind.GALLEON;
        if (gunDeck) {
            p.hull(up - 1, bilge, bilge + holdHeight(kind), up - 1);
        } else {
            p.hull(up - 1, bilge, up - 1);
        }
        hold(p, kind);
        // The cabin, and the helm on top of it.
        p.walls(1, up, 1, fore, up + 2, wide, Part.WALL);
        p.box(1, up + 3, 1, fore, up + 3, wide, Part.DECK);
        p.clear(fore, up, c).clear(fore, up + 1, c);
        for (int z : new int[] {c - 1, c + 1}) {
            p.set(1, up + 1, z, Part.WINDOW);
        }
        p.set(3, up + 1, 1, Part.WINDOW).set(3, up + 1, wide, Part.WINDOW);
        p.set(fore - 1, up, 2, Part.LANTERN);
        p.set(fore - 1, up, wide - 1, Part.CHEST, Facing.WEST);
        p.ladder(fore + 1, 2, up, up + 3, Facing.WEST);
        int top = up + 4;
        p.set(3, top, c, Part.HELM, Facing.EAST);
        for (int x = 1; x <= fore; x++) {
            p.set(x, top, 1, Part.RAIL).set(x, top, wide, Part.RAIL);
        }
        for (int z = 1; z <= wide; z++) {
            p.set(1, top, z, Part.RAIL);
        }
        p.set(1, top, c, Part.LANTERN);
        // Down from the cabin to the hold.
        p.ladder(2, c, bilge + 1, up - 1, Facing.EAST);
        for (int[] mast : masts) {
            mast(p, mast[0], up, up + mast[1]);
        }
        int[] main = masts[masts.length / 2];
        p.set(main[0], up + main[1], c, Part.MASTHEAD);
        p.set(main[0] - 1, up + main[1], c, Part.PENNANT, Facing.WEST);
        if (kind != PirateKind.CUTTER) {
            p.set(masts[masts.length - 1][0], up + masts[masts.length - 1][1] + 1, c, Part.CROWS_NEST);
        }
        p.set(kind.length() - 1, up - 1, c, Part.FIGUREHEAD, Facing.EAST);
        p.rail(up);
        for (int x : guns(kind)) {
            p.set(x, up, 1, Part.CANNON, Facing.NORTH).clear(x, up, 0);
            p.set(x, up, wide, Part.CANNON, Facing.SOUTH).clear(x, up, kind.beam() - 1);
        }
        return p;
    }

    private static void hold(ShipPlan p, PirateKind kind) {
        int c = p.centre();
        int floor = BILGE_TOP + 1;
        p.cells().entrySet().stream().filter(e -> e.getKey().y() == 1 && e.getValue().part() == Part.BILGE)
                .map(e -> e.getKey()).toList().forEach(cell -> p.set(cell.x(), cell.y(), cell.z(), Part.BALLAST));
        int last = kind.length() - kind.beam() - 2;
        for (int x = 6; x <= last; x += kind == PirateKind.CUTTER ? 3 : 4) {
            p.set(x, floor, c - 2, Part.BARREL);
            p.set(x, floor, c + 2, Part.CHEST, Facing.NORTH);
        }
        for (int x = 4; x <= last; x += 5) {
            p.light(x, floor + holdHeight(kind) - 1, c + 1);
            if (kind == PirateKind.GALLEON) {
                p.light(x, floor + holdHeight(kind) + 3, c + 1);
            }
        }
    }

    private static void mast(ShipPlan p, int x, int from, int top) {
        int c = p.centre();
        for (int y = from; y <= top; y++) {
            p.set(x, y, c, Part.MAST);
        }
        for (int z = 1; z <= p.beam() - 2; z++) {
            p.set(x + 1, top - 1, z, Part.YARD);
            for (int y = from + 4; y <= top - 2; y++) {
                p.set(x + 1, y, z, Part.SAIL);
            }
        }
    }

    /** Where her crew stands when she comes: the captain beside the helm first, then along the open deck. */
    public static List<Cell> stations(PirateKind kind) {
        ShipPlan p = plan(kind);
        int up = deck(kind);
        List<Cell> out = new ArrayList<>();
        out.add(new Cell(4, up + 4, p.centre()));
        for (int pass = 0; pass < 3; pass++) {
            for (int x = cabin(kind) + 2 + pass; x < kind.length() - kind.beam(); x += 3) {
                for (int z : new int[] {p.centre() - 1, p.centre() + 1}) {
                    if (p.filled(x, up - 1, z) && !p.filled(x, up, z) && !p.filled(x, up + 1, z)) {
                        out.add(new Cell(x, up, z));
                    }
                }
            }
        }
        return out;
    }
}
