package za.co.neroland.neroships.command.fixture;

import za.co.neroland.neroships.command.fixture.ShipPlan.Facing;
import za.co.neroland.neroships.command.fixture.ShipPlan.Part;

/**
 * The airship: a planked hull, 15 by 7, hung by four masts under a wool envelope with coloured bands and a tail fin,
 * the Brass Helm aft, a Star Drive before it and two Lift Drives amidships. It floats on water like any ship; its
 * Lift Drives carry it into the air. Pure.
 */
public final class Airship {

    public static final int LENGTH = 15;
    public static final int BEAM = 7;
    /** The solid bottom's top layer: the deck people stand on is its upper side. */
    public static final int BILGE_TOP = 1;
    /** The trim's layer, one block above the deck. */
    public static final int TOP_Y = 2;
    public static final int DRIVES = 2;

    private static final int ENVELOPE_Y = 11;
    private static final double HALF_LENGTH = 7.5;
    private static final double HALF_HEIGHT = 3.4;
    private static final double HALF_BEAM = 3.5;
    private static final int BAND_STEP = 4;

    private Airship() {
    }

    public static ShipPlan plan() {
        ShipPlan p = new ShipPlan("neroships.gallery.fleet.airship", LENGTH, BEAM, FixtureStyle.airship());
        int c = p.centre();
        p.hull(TOP_Y, BILGE_TOP);
        p.set(2, TOP_Y, c, Part.HELM, Facing.EAST);
        p.set(6, TOP_Y, c, Part.DRIVE);
        p.set(8, TOP_Y, c, Part.DRIVE);
        p.set(4, TOP_Y, c, Part.STAR_DRIVE);
        p.set(10, TOP_Y, c, Part.CHEST, Facing.WEST);
        for (int x = 0; x < LENGTH; x++) {
            for (int y = ENVELOPE_Y - 3; y <= ENVELOPE_Y + 3; y++) {
                for (int z = 0; z < BEAM; z++) {
                    if (inEnvelope(x, y, z, c) && skin(x, y, z, c)) {
                        p.set(x, y, z, x % BAND_STEP == BAND_STEP - 1 ? Part.ENVELOPE_BAND : Part.ENVELOPE);
                    }
                }
            }
        }
        for (int x = 0; x <= 2; x++) {
            for (int y = ENVELOPE_Y; y <= ENVELOPE_Y + 3; y++) {
                if (!inEnvelope(x, y, c, c)) {
                    p.set(x, y, c, Part.ENVELOPE_BAND);
                }
            }
        }
        // The masts stand on the hull's sides, just inside the trim, and reach up to the envelope.
        for (int x : new int[] {4, 10}) {
            for (int z : new int[] {c - 2, c + 2}) {
                for (int y = TOP_Y; !p.filled(x, y, z); y++) {
                    p.set(x, y, z, Part.MAST);
                }
            }
        }
        return p;
    }

    private static boolean inEnvelope(int x, int y, int z, int centre) {
        double dx = (x - (LENGTH - 1) / 2.0) / HALF_LENGTH;
        double dy = (y - ENVELOPE_Y) / HALF_HEIGHT;
        double dz = (z - centre) / HALF_BEAM;
        return dx * dx + dy * dy + dz * dz <= 1;
    }

    /** Whether a cell of the envelope is its skin: a neighbour, corners included, lies outside. */
    private static boolean skin(int x, int y, int z, int centre) {
        for (int i = -1; i <= 1; i++) {
            for (int j = -1; j <= 1; j++) {
                for (int k = -1; k <= 1; k++) {
                    if (!inEnvelope(x + i, y + j, z + k, centre)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }
}
