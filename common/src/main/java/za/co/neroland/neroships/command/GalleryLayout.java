package za.co.neroland.neroships.command;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.core.BlockPos;

import za.co.neroland.neroships.ship.berth.BerthPlan;
import za.co.neroland.neroships.ship.berth.Lie;

/**
 * The floor plan of {@code /neroships gallery}, as offsets from its origin (the block the player stood in; X east,
 * Z south, Y up). A stone harbour north of the origin: a quay around a basin of water three deep, its surface level
 * with the quay, sea lanterns along the basin's edge, and two workboats on the water, each at least one block of
 * water away from the quay and from each other so that a launch takes exactly the boat. A third is tied to the quay by a
 * pier, for the launch preview to cut off. The moored boats stay as blocks. A Berth Marker
 * on the east quay marks a berth the afloat ship docks in; the afloat boat is launched by the build and turned to {@link #AFLOAT_TURNS}. West of the basin the quay
 * runs on under the content wall ({@link GalleryContentLayout}). Pure: the build, the clear, the capture shots and the
 * tests all read this one plan.
 */
public final class GalleryLayout {

    /** The tag on every entity the gallery spawns (its floating labels). */
    public static final String ENTITY_TAG = "neroships_gallery";

    /** The west edge: the quay runs on under {@link GalleryContentLayout}'s content wall. */
    public static final int MIN_X = -39;
    public static final int MAX_X = 15;
    /** The north edge: far enough north for the content wall's columns of {@link GalleryContentLayout#SLOTS}. */
    public static final int MIN_Z = -36;
    public static final int MAX_Z = 1;
    /**
     * The whole gallery's footprint with the fleet basin ({@link GalleryFleetLayout}): the harbour's, widened east and
     * north only.
     */
    public static final int WHOLE_MAX_X = GalleryFleetLayout.MAX_X;
    public static final int WHOLE_MIN_Z = GalleryFleetLayout.MIN_Z;
    /** The basin's stone bed. */
    public static final int BED_Y = -4;
    /** The quay's surface and the basin's top water layer: one below the origin, so the player stands on the quay. */
    public static final int FLOOR_Y = -1;
    /** The highest layer cleared to air above the quay. */
    public static final int CLEAR_TOP_Y = 7;

    public static final int BASIN_MIN_X = -12;
    public static final int BASIN_MAX_X = 12;
    public static final int BASIN_MIN_Z = -21;
    public static final int BASIN_MAX_Z = -3;

    /** A sea lantern every this many blocks along the basin's edge. */
    public static final int LANTERN_STEP = 4;

    /** The moored workboat's deck north-west corner. */
    public static final Offset MOORED_BOAT = new Offset(-11, 0, -9);
    /** Where the afloat workboat is built before the gallery launches it. */
    public static final Offset AFLOAT_BOAT = new Offset(1, 0, -9);
    /** Quarter turns clockwise from its launch heading (east) the afloat ship is set to: bow north. */
    public static final int AFLOAT_TURNS = 3;

    /** A second moored workboat, joined to the north quay by a pier: the launch preview's exhibit. */
    public static final Offset PIER_BOAT = new Offset(-11, 0, -17);
    /** The pier's west-to-east place, and its first cell at the boat's side and last cell on the quay. */
    public static final int PIER_X = -6;
    public static final int PIER_FROM_Z = -18;
    public static final int PIER_TO_Z = BASIN_MIN_Z - 1;

    /** The Berth Marker on the east quay, facing the basin: the afloat ship docks there. */
    public static final Offset BERTH = new Offset(BASIN_MAX_X + 1, 0, -10);
    /** Its berth: a workboat's length and one block to spare each way, against the quay, bow north like the ship. */
    public static final BerthPlan BERTH_PLAN = new BerthPlan(Lie.BOW_RIGHT, Workboat.LENGTH + 2, Workboat.WIDTH + 1, 0);

    /** The Cargo Hoist beside the marker, its barrel of goods, and the crate they go to on the afloat ship's deck. */
    public static final Offset HOIST = BERTH.plus(0, 0, -2);
    public static final Offset HOIST_GOODS = HOIST.plus(0, 0, -1);
    public static final Offset HOLD = AFLOAT_BOAT.plus(Workboat.LENGTH - 2, 1, Workboat.WIDTH / 2);

    /** What the shell holds at one cell. */
    public enum Kind {
        /** Not part of the gallery. */
        OUTSIDE,
        AIR,
        WATER,
        /** The basin's bed and the stone under the quay. */
        STONE,
        /** The quay's walking surface. */
        QUAY,
        LANTERN
    }

    /** An offset from the gallery's origin. */
    public record Offset(int dx, int dy, int dz) {

        public Offset plus(int x, int y, int z) {
            return new Offset(dx + x, dy + y, dz + z);
        }

        public BlockPos at(BlockPos origin) {
            return origin.offset(dx, dy, dz);
        }
    }

    /** A floating label: its offset and lang key. */
    public record Label(Offset at, String key) {
    }

    /**
     * The labels: one over each workboat, three lines on sailing and using the afloat ship (it is unowned, so anyone
     * may take its wheel), and the title over the far quay.
     */
    public static final List<Label> LABELS = List.of(
            new Label(new Offset(0, 3, MIN_Z + 1), "neroships.gallery.label.title"),
            new Label(MOORED_BOAT.plus(Workboat.LENGTH / 2, 3, Workboat.WIDTH / 2), "neroships.gallery.label.moored"),
            new Label(PIER_BOAT.plus(Workboat.LENGTH / 2, 4, Workboat.WIDTH / 2), "neroships.gallery.label.pier"),
            new Label(PIER_BOAT.plus(Workboat.LENGTH / 2, 3, Workboat.WIDTH / 2), "neroships.gallery.label.pier_cut"),
            new Label(BERTH.plus(0, 4, 0), "neroships.gallery.label.berth"),
            new Label(BERTH.plus(0, 3, 0), "neroships.gallery.label.berth_dock"),
            new Label(HOIST.plus(0, 2, 0), "neroships.gallery.label.hoist"),
            new Label(new Offset(3, 6, -10), "neroships.gallery.label.afloat"),
            new Label(new Offset(3, 5, -10), "neroships.gallery.label.wheel"),
            new Label(new Offset(3, 4, -10), "neroships.gallery.label.screen"),
            new Label(new Offset(3, 3, -10), "neroships.gallery.label.use"));

    private GalleryLayout() {
    }

    public static boolean inFootprint(int dx, int dz) {
        return dx >= MIN_X && dx <= MAX_X && dz >= MIN_Z && dz <= MAX_Z;
    }

    public static boolean inBasin(int dx, int dz) {
        return dx >= BASIN_MIN_X && dx <= BASIN_MAX_X && dz >= BASIN_MIN_Z && dz <= BASIN_MAX_Z;
    }

    /** The shell at one offset; the workboats and labels come on top of it. */
    public static Kind shell(int dx, int dy, int dz) {
        if (!inFootprint(dx, dz) || dy < BED_Y || dy > CLEAR_TOP_Y) {
            return Kind.OUTSIDE;
        }
        if (dy > FLOOR_Y) {
            return Kind.AIR;
        }
        if (inBasin(dx, dz)) {
            return dy == BED_Y ? Kind.STONE : Kind.WATER;
        }
        if (dy < FLOOR_Y) {
            return Kind.STONE;
        }
        return lantern(dx, dz) ? Kind.LANTERN : Kind.QUAY;
    }

    /** A quay cell on the basin's edge, every {@link #LANTERN_STEP} blocks. */
    static boolean lantern(int dx, int dz) {
        boolean westOrEast = (dx == BASIN_MIN_X - 1 || dx == BASIN_MAX_X + 1) && dz >= BASIN_MIN_Z && dz <= BASIN_MAX_Z;
        boolean northOrSouth = (dz == BASIN_MIN_Z - 1 || dz == BASIN_MAX_Z + 1) && dx >= BASIN_MIN_X
                && dx <= BASIN_MAX_X;
        return westOrEast && Math.floorMod(dz, LANTERN_STEP) == 0 || northOrSouth && Math.floorMod(dx, LANTERN_STEP) == 0;
    }

    /**
     * Every cell a workboat with its deck's north-west corner at {@code corner} fills, turned {@code quarterTurns}
     * clockwise about its helm (as a mooring turns it).
     */
    public static List<Offset> boatCells(Offset corner, int quarterTurns) {
        Offset helm = corner.plus(Workboat.HELM.getX(), Workboat.HELM.getY(), Workboat.HELM.getZ());
        List<Offset> cells = new ArrayList<>();
        for (int x = 0; x < Workboat.LENGTH; x++) {
            for (int z = 0; z < Workboat.WIDTH; z++) {
                cells.add(turned(corner.plus(x, 0, z), helm, quarterTurns));
            }
        }
        for (BlockPos fitting : Workboat.FITTINGS) {
            cells.add(turned(corner.plus(fitting.getX(), fitting.getY(), fitting.getZ()), helm, quarterTurns));
        }
        return cells;
    }

    /** The helm of a workboat whose deck's north-west corner is {@code corner}. */
    public static Offset helmOf(Offset corner) {
        return corner.plus(Workboat.HELM.getX(), Workboat.HELM.getY(), Workboat.HELM.getZ());
    }

    /** {@code cell} turned clockwise seen from above (east to south) about {@code pivot}. */
    static Offset turned(Offset cell, Offset pivot, int quarterTurns) {
        int x = cell.dx() - pivot.dx();
        int z = cell.dz() - pivot.dz();
        for (int i = 0; i < Math.floorMod(quarterTurns, 4); i++) {
            int t = x;
            x = -z;
            z = t;
        }
        return new Offset(pivot.dx() + x, cell.dy(), pivot.dz() + z);
    }

    /**
     * Whether every cell floats in the basin with water on each side: inside the basin, one block clear of the quay,
     * on the water's surface or above it. Then a launch, which takes every block face-connected to the helm, takes
     * the boat and nothing of the harbour.
     */
    public static boolean afloatInBasin(List<Offset> cells) {
        for (Offset c : cells) {
            if (c.dy() <= FLOOR_Y) {
                return false;
            }
            if (!inBasin(c.dx() - 1, c.dz()) || !inBasin(c.dx() + 1, c.dz()) || !inBasin(c.dx(), c.dz() - 1)
                    || !inBasin(c.dx(), c.dz() + 1)) {
                return false;
            }
        }
        return true;
    }

    /** Whether no cell of {@code a} is in or face-next to a cell of {@code b}. */
    public static boolean apart(List<Offset> a, List<Offset> b) {
        Set<Offset> near = new HashSet<>();
        for (Offset c : b) {
            near.add(c);
            near.add(c.plus(1, 0, 0));
            near.add(c.plus(-1, 0, 0));
            near.add(c.plus(0, 1, 0));
            near.add(c.plus(0, -1, 0));
            near.add(c.plus(0, 0, 1));
            near.add(c.plus(0, 0, -1));
        }
        for (Offset c : a) {
            if (near.contains(c)) {
                return false;
            }
        }
        return true;
    }
}
