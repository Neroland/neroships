package za.co.neroland.neroships.command.fixture;

import za.co.neroland.neroships.command.fixture.ShipPlan.Facing;
import za.co.neroland.neroships.command.fixture.ShipPlan.Part;

/**
 * The two-deck coaster: a 21 by 7 hull of caulked planks with a hold of cargo crates under an oiled main deck, a
 * wheelhouse aft with brass portholes and the Brass Helm, brass railings, and one short mast with a sail. Its solid
 * bottom reaches up to {@link #BILGE_TOP}, so the hold floor lies above the waterline. Pure.
 */
public final class Coaster {

    public static final int LENGTH = 21;
    public static final int BEAM = 7;
    /** The top layer of the solid bottom. */
    public static final int BILGE_TOP = 3;
    /** The main deck's layer. */
    public static final int DECK_Y = BILGE_TOP + 4;

    private Coaster() {
    }

    public static ShipPlan plan() {
        ShipPlan p = new ShipPlan("neroships.gallery.fleet.coaster", LENGTH, BEAM, FixtureStyle.coaster());
        int c = p.centre();
        int hold = BILGE_TOP + 1;
        int up = DECK_Y + 1;
        p.hull(DECK_Y, BILGE_TOP, DECK_Y);
        // The hold: two rows of chests along the sides with a walkway between, lit from the deck above.
        for (int x = 4; x <= 12; x++) {
            p.set(x, hold, c - 1, Part.CHEST, Facing.SOUTH);
            p.set(x, hold, c + 1, Part.CHEST, Facing.NORTH);
        }
        for (int x = 4; x <= 16; x += 4) {
            p.light(x, DECK_Y, c);
        }
        p.ladder(14, c, hold, DECK_Y, Facing.EAST);
        // The wheelhouse aft: walls, windows, a door to the bow, a lantern and the helm.
        p.walls(1, up, c - 2, 5, up + 2, c + 2, Part.WALL);
        p.box(1, up + 3, c - 2, 5, up + 3, c + 2, Part.ROOF);
        p.set(5, up + 1, c - 1, Part.WINDOW).set(5, up + 1, c + 1, Part.WINDOW).set(3, up + 1, c - 2, Part.WINDOW)
                .set(3, up + 1, c + 2, Part.WINDOW).set(1, up + 1, c, Part.WINDOW);
        p.clear(5, up, c).clear(5, up + 1, c);
        p.set(3, up, c, Part.HELM, Facing.EAST);
        p.set(2, up, c - 1, Part.LANTERN);
        // The mast and its sail, fore of the hold hatch.
        for (int y = up; y <= up + 8; y++) {
            p.set(16, y, c, Part.MAST);
        }
        for (int y = up + 3; y <= up + 7; y++) {
            for (int z = c - 2; z <= c + 2; z++) {
                p.set(17, y, z, Part.SAIL);
            }
        }
        p.rail(up);
        return p;
    }
}
