package za.co.neroland.neroships.command.fixture;

import za.co.neroland.neroships.command.fixture.ShipPlan.Facing;
import za.co.neroland.neroships.command.fixture.ShipPlan.Part;

/**
 * The holed launch: a small open boat, 13 by 7, with a heavy cobblestone bottom that floats it deep, caulked plank
 * sides up to the trim and the Brass Helm aft. With {@code holed} it has a hole two blocks tall knocked through its
 * port side, below the waterline, so water comes in through it, the launch settles as it fills and, once it is
 * swamped, goes down to the bottom. Pure.
 */
public final class Launch {

    public static final int LENGTH = 13;
    public static final int BEAM = 7;
    /** The trim's layer: the top of the open hull. */
    public static final int TOP_Y = 4;
    /** Where the hole goes: two hull cells on the port side, one above the other, from one layer above the bottom. */
    public static final int HOLE_X = 6;
    public static final int HOLE_Y = 1;
    public static final int HOLE_HEIGHT = 2;

    private Launch() {
    }

    public static ShipPlan plan(boolean holed) {
        ShipPlan p = new ShipPlan(holed ? "neroships.gallery.fleet.holed_launch" : "neroships.gallery.fleet.launch",
                LENGTH, BEAM, FixtureStyle.coaster());
        int c = p.centre();
        p.hull(TOP_Y, 0);
        // The bottom layer, keel included, is heavy ballast: it puts the launch's waterline above its lower planks.
        for (int x = 0; x < LENGTH; x++) {
            for (int z = 0; z < BEAM; z++) {
                if (p.filled(x, 0, z)) {
                    p.set(x, 0, z, Part.BALLAST);
                }
            }
        }
        // Chines: where the hull widens a layer up, a plank inside the step joins its sides to the bottom.
        for (int y = 1; y <= 2; y++) {
            for (int x = 0; x < LENGTH; x++) {
                int h = p.halfBeam(x, y - 1);
                if (h < 0) {
                    continue;
                }
                for (int z : new int[] {c - h, c + h}) {
                    if (p.insideHull(x, y, z) && !p.filled(x, y, z)) {
                        p.set(x, y, z, Part.HULL);
                    }
                }
            }
        }
        p.set(2, 1, c, Part.HELM, Facing.EAST);
        if (holed) {
            for (int y = HOLE_Y; y < HOLE_Y + HOLE_HEIGHT; y++) {
                p.clear(HOLE_X, y, p.centre() - p.halfBeam(HOLE_X, y));
            }
            // The chine behind the hole is stove in too.
            p.clear(HOLE_X, HOLE_Y, p.centre() - p.halfBeam(HOLE_X, HOLE_Y - 1));
        }
        return p;
    }

    /** The hole's z at its lowest layer: the port side's shell cell there. */
    public static int holeZ(ShipPlan plan) {
        return plan.centre() - plan.halfBeam(HOLE_X, HOLE_Y);
    }
}
