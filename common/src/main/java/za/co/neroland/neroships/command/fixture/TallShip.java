package za.co.neroland.neroships.command.fixture;

import java.util.Map;

import za.co.neroland.neroships.command.fixture.ShipPlan.Facing;
import za.co.neroland.neroships.command.fixture.ShipPlan.Part;

/**
 * The three-deck tall ship: a 41 by 11 hull with a hold (barrel racks, cargo crates, and stone ballast in the bottom
 * of the bilge and along the keel), a gun deck of cabins with portholes in the hull, a weather deck with a stern cabin
 * under the quarterdeck, the wooden Ship Helm before it, three wooden masts with spars and sails, a pennant on the main
 * mast, a crow's nest on the fore mast, shrouds for its ladders and a lion figurehead. Its solid bottom reaches up to
 * {@link #BILGE_TOP}, so the hold floor lies above the waterline. Pure.
 */
public final class TallShip {

    public static final int LENGTH = 41;
    public static final int BEAM = 11;
    public static final int BILGE_TOP = 4;
    public static final int GUN_DECK_Y = BILGE_TOP + 4;
    public static final int WEATHER_DECK_Y = GUN_DECK_Y + 4;
    /** Each mast's position along the hull and its height above the weather deck. */
    static final int[][] MASTS = {{12, 12}, {21, 16}, {30, 13}};

    private TallShip() {
    }

    public static ShipPlan plan() {
        ShipPlan p = new ShipPlan("neroships.gallery.fleet.tall_ship", LENGTH, BEAM, FixtureStyle.tallShip());
        int c = p.centre();
        int hold = BILGE_TOP + 1;
        int gun = GUN_DECK_Y + 1;
        int up = WEATHER_DECK_Y + 1;
        p.hull(WEATHER_DECK_Y, BILGE_TOP, GUN_DECK_Y, WEATHER_DECK_Y);
        // Stone ballast across the bottom of the bilge and along the keel; barrel racks and crates to either side.
        p.cells().entrySet().stream().filter(e -> e.getKey().y() == 1 && e.getValue().part() == Part.BILGE)
                .map(Map.Entry::getKey).toList().forEach(cell -> p.set(cell.x(), cell.y(), cell.z(), Part.BALLAST));
        for (int x = 6; x <= 32; x++) {
            p.set(x, hold, c, Part.BALLAST);
        }
        for (int x = 6; x <= 30; x += 2) {
            p.set(x, hold, c - 2, Part.BARREL);
            p.set(x, hold, c + 2, Part.CHEST, Facing.NORTH);
        }
        // The gun deck: windows in the hull, two cabin bulkheads with doors, tables, lit from the deck above.
        for (int x = 3; x <= 34; x += 3) {
            if (p.insideHull(x, gun + 1, 0)) {
                p.set(x, gun + 1, 0, Part.WINDOW).set(x, gun + 1, BEAM - 1, Part.WINDOW);
            }
        }
        p.walls(8, gun, 1, 8, gun + 2, BEAM - 2, Part.WALL);
        p.walls(28, gun, 1, 28, gun + 2, BEAM - 2, Part.WALL);
        p.clear(8, gun, c).clear(8, gun + 1, c).clear(28, gun, c).clear(28, gun + 1, c);
        p.set(4, gun, c - 2, Part.TABLE).set(4, gun, c + 2, Part.TABLE).set(32, gun, c, Part.TABLE);
        for (int x = 4; x <= 36; x += 4) {
            p.light(x, GUN_DECK_Y, c + 3);
            p.light(x, WEATHER_DECK_Y, c - 3);
        }
        p.ladder(18, c - 1, hold, GUN_DECK_Y, Facing.EAST);
        p.ladder(24, c + 1, gun, WEATHER_DECK_Y, Facing.EAST);
        // The stern cabin under the quarterdeck, with the helm before its door.
        p.walls(1, up, 1, 8, up + 2, BEAM - 2, Part.WALL);
        p.box(1, up + 3, 1, 8, up + 3, BEAM - 2, Part.ROOF);
        p.set(1, up + 1, c - 2, Part.WINDOW).set(1, up + 1, c + 2, Part.WINDOW).set(4, up + 1, 1, Part.WINDOW)
                .set(4, up + 1, BEAM - 2, Part.WINDOW);
        p.clear(8, up, c).clear(8, up + 1, c);
        p.set(3, up, c, Part.TABLE).set(6, up, c - 2, Part.LANTERN).set(6, up, c + 2, Part.LANTERN);
        p.set(10, up, c, Part.HELM, Facing.EAST);
        // The masts and their sails: a spar for a yard and one course of sail on each, fore of the mast.
        for (int[] mast : MASTS) {
            int x = mast[0];
            int top = WEATHER_DECK_Y + mast[1];
            for (int y = up; y <= top; y++) {
                p.set(x, y, c, Part.MAST);
            }
            for (int z = 1; z <= BEAM - 2; z++) {
                p.set(x + 1, top - 1, z, Part.YARD);
            }
            for (int y = up + 3; y <= top - 2; y++) {
                for (int z = 1; z <= BEAM - 2; z++) {
                    p.set(x + 1, y, z, Part.SAIL);
                }
            }
        }
        // The figurehead on the bow between the decks, and a pennant flying aft from the main mast's head.
        p.set(LENGTH - 1, GUN_DECK_Y + 1, c, Part.FIGUREHEAD, Facing.EAST);
        int mainTop = WEATHER_DECK_Y + MASTS[1][1];
        p.set(MASTS[1][0], mainTop, c, Part.MASTHEAD);
        p.set(MASTS[1][0] - 1, mainTop, c, Part.PENNANT, Facing.WEST);
        // A crow's nest set on the fore mast's top.
        p.set(MASTS[0][0], WEATHER_DECK_Y + MASTS[0][1] + 1, c, Part.CROWS_NEST);
        p.rail(up);
        return p;
    }
}
