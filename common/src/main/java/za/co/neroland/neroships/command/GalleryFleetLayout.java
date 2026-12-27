package za.co.neroland.neroships.command;

import java.util.ArrayList;
import java.util.List;

import za.co.neroland.neroships.command.GalleryLayout.Kind;
import za.co.neroland.neroships.command.GalleryLayout.Offset;
import za.co.neroland.neroships.command.fixture.Airship;
import za.co.neroland.neroships.command.fixture.Coaster;
import za.co.neroland.neroships.command.fixture.Launch;
import za.co.neroland.neroships.command.fixture.PirateShip;
import za.co.neroland.neroships.command.fixture.ShipPlan;
import za.co.neroland.neroships.command.fixture.Steamer;
import za.co.neroland.neroships.command.fixture.TallShip;
import za.co.neroland.neroships.ship.berth.BerthPlan;
import za.co.neroland.neroships.ship.berth.Lie;
import za.co.neroland.neroships.ship.combat.PirateKind;
import za.co.neroland.neroships.ship.hull.Cell;

/**
 * The floor plan of the gallery's fleet basin, east of the harbour ({@link GalleryLayout}) and reaching north of it, as
 * offsets from the same origin. A deep basin of water inside a stone quay with sea lanterns, and three multi-deck ships
 * on it, bows east, three blocks of water between them and from the quay: the coaster nearest the harbour, then the
 * tall ship, then the steamer; and east of the coaster, in its lane, the holed launch, which fills and goes down.
 * East of that the airship, which docks in the air at a tower on the south quay once it is launched. North of the
 * steamer the pirate brig, and north of her a lane for the sea monsters ({@link GalleryCreatures}).
 * Each is built with its keel already as deep as the plan says it will float, so the launch hardly moves it. Pure:
 * the build, the clear and the tests read this one plan.
 */
public final class GalleryFleetLayout {

    /** The fleet's footprint: east of the harbour's, no further south than it. */
    public static final int MIN_X = GalleryLayout.MAX_X + 1;
    public static final int MAX_X = MIN_X + 68;
    public static final int MIN_Z = -70;
    public static final int MAX_Z = GalleryLayout.MAX_Z;

    public static final int BASIN_MIN_X = MIN_X + 3;
    public static final int BASIN_MAX_X = MAX_X - 3;
    public static final int BASIN_MIN_Z = MIN_Z + 3;
    public static final int BASIN_MAX_Z = -4;
    /** The basin's stone bed: deep enough under the heaviest ship's keel for its draft plus clearance. */
    public static final int BED_Y = -10;
    /** The highest layer cleared to air (above the tallest mast). */
    public static final int CLEAR_TOP_Y = 26;
    /** The middle of the sea monsters' lane, north of the brig. */
    public static final int MONSTERS_Z = BASIN_MIN_Z + 4;
    /** Blocks of water between ships, and between a ship and the quay. */
    public static final int GAP = 3;
    /** The airship's tower on the south quay: its middle, how far it reaches each way, and the marker's height. */
    public static final int TOWER_HALF = 1;
    public static final int TOWER_MARKER_Y = 7;
    /** The tower berth: the airship lies along the quay in the air, bow east. */
    public static final BerthPlan TOWER_PLAN = new BerthPlan(Lie.BOW_RIGHT, Airship.LENGTH + 2, Airship.BEAM + 1, 0,
            true);
    /** The height of a still water source's surface above its block. */
    public static final double WATER_SURFACE = 8.0 / 9.0;

    /** One ship of the fleet: its plan, where its ship-space origin goes, and its two label lines. */
    public record Slot(ShipPlan plan, Offset corner, Offset label) {

        /** The helm's offset. */
        public Offset helm() {
            Cell h = plan.helm();
            return corner.plus(h.x(), h.y(), h.z());
        }

        /** Every cell the ship fills, as offsets. */
        public List<Offset> cells() {
            List<Offset> out = new ArrayList<>(plan.cells().size());
            for (Cell c : plan.cells().keySet()) {
                out.add(corner.plus(c.x(), c.y(), c.z()));
            }
            return out;
        }
    }

    private GalleryFleetLayout() {
    }

    /** The three ships, south to north, then the holed launch, the airship and the pirate brig, with fresh plans. */
    public static List<Slot> slots() {
        List<Slot> slots = new ArrayList<>(6);
        int southEdge = BASIN_MAX_Z - GAP;
        for (ShipPlan plan : List.of(Coaster.plan(), TallShip.plan(), Steamer.plan())) {
            int z = southEdge - plan.beam() + 1;
            Offset corner = new Offset(BASIN_MIN_X + GAP, keelDy(plan), z);
            Offset label = new Offset(corner.dx() + plan.length() / 2, GalleryLayout.FLOOR_Y + 3, southEdge + 2);
            slots.add(new Slot(plan, corner, label));
            southEdge = z - 1 - GAP;
        }
        // The holed launch, east of the coaster in the same lane.
        ShipPlan launch = Launch.plan(true);
        Slot coaster = slots.get(0);
        int z = coaster.corner().dz() + coaster.plan().beam() - launch.beam();
        Offset corner = new Offset(coaster.corner().dx() + coaster.plan().length() + GAP, keelDy(launch), z);
        Offset label = new Offset(corner.dx() + launch.length() / 2, GalleryLayout.FLOOR_Y + 3, coaster.label().dz());
        slots.add(new Slot(launch, corner, label));
        // The airship, east of the launch in the same lane.
        ShipPlan airship = Airship.plan();
        corner = new Offset(corner.dx() + launch.length() + GAP, keelDy(airship), z);
        label = new Offset(corner.dx() + airship.length() / 2, GalleryLayout.FLOOR_Y + 3, coaster.label().dz());
        slots.add(new Slot(airship, corner, label));
        // The brig, in her own lane north of the steamer.
        ShipPlan brig = PirateShip.plan(PirateKind.BRIG);
        corner = new Offset(BASIN_MIN_X + GAP, keelDy(brig), southEdge - brig.beam() + 1);
        label = new Offset(corner.dx() + brig.length() / 2, GalleryLayout.FLOOR_Y + 3, southEdge + 2);
        slots.add(new Slot(brig, corner, label));
        return slots;
    }

    /** The Berth Marker at the top of the airship's tower, facing north over the basin. */
    public static Offset towerMarker() {
        Slot airship = slots().get(4);
        return new Offset(airship.corner().dx() + Airship.LENGTH / 2, TOWER_MARKER_Y, BASIN_MAX_Z + 1);
    }

    /** The ladder up the tower's south side, from the quay to its floor. */
    public static List<Offset> towerLadder() {
        Offset m = towerMarker();
        List<Offset> out = new ArrayList<>();
        for (int dy = GalleryLayout.FLOOR_Y + 1; dy < TOWER_MARKER_Y; dy++) {
            out.add(new Offset(m.dx(), dy, m.dz() + 2 + 2 * TOWER_HALF));
        }
        return out;
    }

    /** The tower's stone: a shaft behind the quay's edge and a floor one block wider, with a lantern in each corner. */
    static Kind tower(Offset marker, int dx, int dy, int dz) {
        int x = Math.abs(dx - marker.dx());
        int z = dz - marker.dz();
        if (dy <= GalleryLayout.FLOOR_Y || dy >= TOWER_MARKER_Y || z < 0 || z > 1 + 2 * TOWER_HALF
                || x > TOWER_HALF + 1) {
            return Kind.AIR;
        }
        if (dy == TOWER_MARKER_Y - 1) {
            return x == TOWER_HALF + 1 && (z == 0 || z == 1 + 2 * TOWER_HALF) ? Kind.LANTERN : Kind.QUAY;
        }
        return z > 0 && x <= TOWER_HALF ? Kind.QUAY : Kind.AIR;
    }

    /**
     * The keel layer that puts the ship's estimated waterline on the water's surface: the plan's draft below the top
     * water layer's surface, rounded to a whole block.
     */
    public static int keelDy(ShipPlan plan) {
        return (int) Math.round(GalleryLayout.FLOOR_Y + WATER_SURFACE - plan.floating(0).draft());
    }

    public static boolean inFootprint(int dx, int dz) {
        return dx >= MIN_X && dx <= MAX_X && dz >= MIN_Z && dz <= MAX_Z;
    }

    public static boolean inBasin(int dx, int dz) {
        return dx >= BASIN_MIN_X && dx <= BASIN_MAX_X && dz >= BASIN_MIN_Z && dz <= BASIN_MAX_Z;
    }

    /** The basin and quay at one offset; the ships and labels come on top. */
    public static Kind shell(int dx, int dy, int dz) {
        if (!inFootprint(dx, dz) || dy < BED_Y || dy > CLEAR_TOP_Y) {
            return Kind.OUTSIDE;
        }
        if (dy > GalleryLayout.FLOOR_Y) {
            return Kind.AIR;
        }
        if (inBasin(dx, dz)) {
            return dy == BED_Y ? Kind.STONE : Kind.WATER;
        }
        if (dy < GalleryLayout.FLOOR_Y) {
            return Kind.STONE;
        }
        return lantern(dx, dz) ? Kind.LANTERN : Kind.QUAY;
    }

    /** A quay cell on the basin's edge, every {@link GalleryLayout#LANTERN_STEP} blocks. */
    static boolean lantern(int dx, int dz) {
        boolean westOrEast = (dx == BASIN_MIN_X - 1 || dx == BASIN_MAX_X + 1) && dz >= BASIN_MIN_Z && dz <= BASIN_MAX_Z;
        boolean northOrSouth = (dz == BASIN_MIN_Z - 1 || dz == BASIN_MAX_Z + 1) && dx >= BASIN_MIN_X
                && dx <= BASIN_MAX_X;
        return westOrEast && Math.floorMod(dz, GalleryLayout.LANTERN_STEP) == 0
                || northOrSouth && Math.floorMod(dx, GalleryLayout.LANTERN_STEP) == 0;
    }

    /**
     * Whether every cell lies over the basin with water or air on every side, and the keel clears the bed by
     * {@code clearance} blocks: a launch then takes exactly the ship, and it has water under it to sail.
     */
    public static boolean afloatInBasin(List<Offset> cells, int clearance) {
        for (Offset c : cells) {
            if (c.dy() <= BED_Y + clearance) {
                return false;
            }
            if (!inBasin(c.dx() - 1, c.dz()) || !inBasin(c.dx() + 1, c.dz()) || !inBasin(c.dx(), c.dz() - 1)
                    || !inBasin(c.dx(), c.dz() + 1)) {
                return false;
            }
        }
        return true;
    }
}
