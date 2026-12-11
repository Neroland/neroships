package za.co.neroland.neroships.command.fixture;

import za.co.neroland.neroships.command.fixture.ShipPlan.Facing;
import za.co.neroland.neroships.command.fixture.ShipPlan.Part;

/**
 * The four-deck steamer: a 57 by 13 hull with an engine hold (rows of furnaces either side of iron-block boilers), a
 * cargo deck of crates and barrel racks, a passenger deck with a row of portholes down each side, and a top deck
 * carrying the bridge (with the Steel Helm) and a plated stack capped by a funnel. Black steel plating runs above the
 * waterline. Its solid bottom reaches up to {@link #BILGE_TOP}, so the engine hold's floor lies above the waterline.
 * Pure.
 */
public final class Steamer {

    public static final int LENGTH = 57;
    public static final int BEAM = 13;
    public static final int BILGE_TOP = 6;
    public static final int CARGO_DECK_Y = BILGE_TOP + 4;
    public static final int PASSENGER_DECK_Y = CARGO_DECK_Y + 4;
    public static final int TOP_DECK_Y = PASSENGER_DECK_Y + 4;

    private Steamer() {
    }

    public static ShipPlan plan() {
        ShipPlan p = new ShipPlan("neroships.gallery.fleet.steamer", LENGTH, BEAM, FixtureStyle.steamer());
        int c = p.centre();
        int engine = BILGE_TOP + 1;
        int cargo = CARGO_DECK_Y + 1;
        int passengers = PASSENGER_DECK_Y + 1;
        int up = TOP_DECK_Y + 1;
        p.hull(TOP_DECK_Y, BILGE_TOP, CARGO_DECK_Y, PASSENGER_DECK_Y, TOP_DECK_Y);
        // The engine hold: boilers of iron blocks amidships, furnaces along both sides.
        p.box(22, engine, c - 2, 32, engine + 1, c + 2, Part.BOILER);
        for (int x = 20; x <= 34; x++) {
            p.set(x, engine, c - 4, Part.FURNACE, Facing.SOUTH);
            p.set(x, engine, c + 4, Part.FURNACE, Facing.NORTH);
        }
        // The cargo deck: chests and barrels in rows.
        for (int x = 6; x <= 46; x += 2) {
            p.set(x, cargo, c - 3, Part.CHEST, Facing.SOUTH);
            p.set(x, cargo, c + 3, Part.BARREL);
        }
        // The passenger deck: a row of windows down each side, cabins at both ends.
        for (int x = 2; x <= 50; x++) {
            if (x % 5 != 0) {
                for (int z : new int[] {0, BEAM - 1}) {
                    if (p.insideHull(x, passengers + 1, z)) {
                        p.set(x, passengers + 1, z, Part.WINDOW);
                    }
                }
            }
        }
        p.walls(12, passengers, 1, 12, passengers + 2, BEAM - 2, Part.WALL);
        p.walls(40, passengers, 1, 40, passengers + 2, BEAM - 2, Part.WALL);
        p.clear(12, passengers, c).clear(12, passengers + 1, c).clear(40, passengers, c)
                .clear(40, passengers + 1, c);
        for (int x = 4; x <= 48; x += 4) {
            p.light(x, CARGO_DECK_Y, c + 1);
            p.light(x, PASSENGER_DECK_Y, c - 1);
            p.light(x, TOP_DECK_Y, c + 2);
        }
        p.set(6, passengers, c - 3, Part.TABLE).set(6, passengers, c + 3, Part.TABLE).set(46, passengers, c,
                Part.TABLE);
        p.ladder(15, c, engine, CARGO_DECK_Y, Facing.WEST);
        p.ladder(17, c, cargo, PASSENGER_DECK_Y, Facing.WEST);
        p.ladder(19, c, passengers, TOP_DECK_Y, Facing.WEST);
        // The bridge forward on the top deck, windows to the bow, the helm inside.
        p.walls(40, up, 2, 46, up + 2, BEAM - 3, Part.WALL);
        p.box(40, up + 3, 2, 46, up + 3, BEAM - 3, Part.ROOF);
        for (int z = 3; z <= BEAM - 4; z++) {
            p.set(46, up + 1, z, Part.WINDOW);
        }
        p.clear(40, up, c).clear(40, up + 1, c);
        p.set(44, up, c, Part.HELM, Facing.EAST);
        p.set(42, up, c - 2, Part.LANTERN).set(42, up, c + 2, Part.LANTERN);
        // The funnel amidships: a hollow plated stack capped by a funnel block.
        p.walls(27, up, c - 1, 29, up + 8, c + 1, Part.FUNNEL);
        p.set(28, up + 8, c, Part.FUNNEL_TOP);
        p.rail(up);
        return p;
    }
}
