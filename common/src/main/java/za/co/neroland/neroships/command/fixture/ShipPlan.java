package za.co.neroland.neroships.command.fixture;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import za.co.neroland.neroships.ship.buoyancy.Hydrostatics;
import za.co.neroland.neroships.ship.buoyancy.ShipMass;
import za.co.neroland.neroships.ship.hull.Cell;

/**
 * A gallery ship as a plan: which part stands at each cell, in ship space (X from stern to bow, so the bow faces east
 * when built; Z across the beam; Y up from the keel). Pure: the parts are named, not blocks, so the plan can be
 * tested without a game. Its {@link FixtureStyle} names each part's block and the mass class that block has in the
 * {@code neroships:mass/*} tags, so a plan can estimate its own weight and draft with the same rules the server
 * applies; {@link FixturePalette} places the blocks.
 */
public final class ShipPlan {

    /** What stands at a cell; the plan's {@link FixtureStyle} chooses its block and mass class. */
    public enum Part {
        HULL,
        /** The hull's shell in the layers just under the trim: a band above the waterline a style may plate. */
        TOPSIDE,
        HULL_TRIM,
        DECK,
        KEEL,
        BEAM,
        WALL,
        ROOF,
        WINDOW,
        RAIL,
        MAST,
        /** A solid block at a mast's top, for a pennant to hang on. */
        MASTHEAD,
        YARD,
        SAIL,
        LADDER,
        LIGHT,
        LANTERN,
        CHEST,
        BARREL,
        TABLE,
        FURNACE,
        BOILER,
        FUNNEL,
        /** The funnel block that caps a funnel stack. */
        FUNNEL_TOP,
        BALLAST,
        /** The solid bottom below the lowest open deck: keeps every open space above the waterline. */
        BILGE,
        /** A figurehead on the bow, facing ahead, hung on the hull behind it. */
        FIGUREHEAD,
        /** A pennant hung on a {@link #MASTHEAD}, flying the way it faces. */
        PENNANT,
        /** A lookout basket set on top of a mast. */
        CROWS_NEST,
        /** An airship's gas bag, and the coloured bands and fin on it. */
        ENVELOPE,
        ENVELOPE_BAND,
        /** A Lift Drive, built fully charged. */
        DRIVE,
        /** A Star Drive, built fully charged. */
        STAR_DRIVE,
        /** A Deck Cannon, facing out over the rail. */
        CANNON,
        HELM;

        /** Whether the part is a container (its filled slots add cargo weight). */
        public boolean container() {
            return this == CHEST || this == BARREL || this == FURNACE;
        }
    }

    /** How many shell layers under the trim are {@link Part#TOPSIDE}. */
    public static final int TOPSIDE_LAYERS = 3;

    /** Which way a part faces, in ship space (EAST is the bow). */
    public enum Facing {
        NONE,
        NORTH,
        EAST,
        SOUTH,
        WEST
    }

    /** One placed part. */
    public record Piece(Part part, Facing facing) {
    }

    private final String key;
    private final int length;
    private final int beam;
    private final FixtureStyle style;
    private final Map<Cell, Piece> cells = new LinkedHashMap<>();
    private Cell helm;

    public ShipPlan(String key, int length, int beam, FixtureStyle style) {
        this.key = key;
        this.length = length;
        this.beam = beam;
        this.style = style;
    }

    /** The blocks this ship is built from. */
    public FixtureStyle style() {
        return style;
    }

    /** The gallery label's lang key. */
    public String key() {
        return key;
    }

    public int length() {
        return length;
    }

    public int beam() {
        return beam;
    }

    /** The helm's cell. */
    public Cell helm() {
        return helm;
    }

    /** Every placed part, in the order the plan placed them (structure before fittings). */
    public Map<Cell, Piece> cells() {
        return Collections.unmodifiableMap(cells);
    }

    public Piece at(int x, int y, int z) {
        return cells.get(new Cell(x, y, z));
    }

    public boolean filled(int x, int y, int z) {
        return cells.containsKey(new Cell(x, y, z));
    }

    /** The highest layer used, plus one. */
    public boolean has(Part part) {
        return cells.values().stream().anyMatch(p -> p.part() == part);
    }

    public int height() {
        int top = 0;
        for (Cell c : cells.keySet()) {
            top = Math.max(top, c.y() + 1);
        }
        return top;
    }

    public ShipPlan set(int x, int y, int z, Part part) {
        return set(x, y, z, part, Facing.NONE);
    }

    public ShipPlan set(int x, int y, int z, Part part, Facing facing) {
        Cell c = new Cell(x, y, z);
        cells.remove(c);
        cells.put(c, new Piece(part, facing));
        if (part == Part.HELM) {
            helm = c;
        }
        return this;
    }

    /** A light set into the deck or hull at a cell, only where the deck or hull has a block. */
    public ShipPlan light(int x, int y, int z) {
        return filled(x, y, z) ? set(x, y, z, Part.LIGHT) : this;
    }

    /** Removes the part at a cell (an opening). */
    public ShipPlan clear(int x, int y, int z) {
        cells.remove(new Cell(x, y, z));
        return this;
    }

    /** Fills a box (inclusive corners) with one part. */
    public ShipPlan box(int x0, int y0, int z0, int x1, int y1, int z1, Part part) {
        for (int y = Math.min(y0, y1); y <= Math.max(y0, y1); y++) {
            for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++) {
                for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++) {
                    set(x, y, z, part);
                }
            }
        }
        return this;
    }

    // ---- the hull ------------------------------------------------------------------------------------------------

    /** The middle of the beam. */
    public int centre() {
        return (beam - 1) / 2;
    }

    /**
     * How far from the centre line the hull reaches at {@code (x, y)}: the full half beam above the bilge, narrower in
     * the two bottom layers, drawn in to a point over the last {@code beam} blocks of the bow and rounded at the stern.
     * Negative where the hull has no cell.
     */
    public int halfBeam(int x, int y) {
        int half = centre();
        int h = half - Math.max(0, 2 - y);
        int fromBow = length - 1 - x;
        if (fromBow < beam) {
            h = Math.min(h, fromBow * half / beam);
        }
        if (x == 0) {
            h = Math.min(h, half - 1);
        }
        return h;
    }

    /** Whether the hull's outline includes {@code (x, y, z)}. */
    public boolean insideHull(int x, int y, int z) {
        if (x < 0 || x >= length || z < 0 || z >= beam || y < 0) {
            return false;
        }
        int h = halfBeam(x, y);
        return h >= 0 && Math.abs(z - centre()) <= h;
    }

    /**
     * The hull up to layer {@code topY}: a shell of {@link Part#HULL} one block thick (the bottom layer whole, with a
     * {@link Part#KEEL} down the centre line), layers 1 to {@code bilgeTop} filled solid with {@link Part#BILGE}, and a
     * whole deck of {@link Part#DECK} at every layer in {@code decks}. The top layer of the shell is
     * {@link Part#HULL_TRIM} and the {@value #TOPSIDE_LAYERS} under it {@link Part#TOPSIDE}. A whole hull keeps the
     * water out of its open spaces at any depth; the solid bilge weighs the ship down and keeps its holds high.
     */
    public ShipPlan hull(int topY, int bilgeTop, int... decks) {
        for (int y = 0; y <= topY; y++) {
            for (int x = 0; x < length; x++) {
                for (int z = 0; z < beam; z++) {
                    if (!insideHull(x, y, z)) {
                        continue;
                    }
                    boolean shell = y == 0 || !insideHull(x - 1, y, z) || !insideHull(x + 1, y, z)
                            || !insideHull(x, y, z - 1) || !insideHull(x, y, z + 1) || !insideHull(x, y - 1, z);
                    if (shell) {
                        Part part = y == topY ? Part.HULL_TRIM : y == 0 && z == centre() ? Part.KEEL
                                : y >= topY - TOPSIDE_LAYERS ? Part.TOPSIDE : Part.HULL;
                        set(x, y, z, part);
                    } else if (y <= bilgeTop) {
                        set(x, y, z, Part.BILGE);
                    }
                }
            }
        }
        for (int deck : decks) {
            for (int x = 0; x < length; x++) {
                for (int z = 0; z < beam; z++) {
                    if (insideHull(x, deck, z) && !filled(x, deck, z)) {
                        set(x, deck, z, Part.DECK);
                    }
                }
            }
        }
        return this;
    }

    /** A rail of {@link Part#RAIL} on layer {@code y} around the edge of the deck below it, where nothing stands. */
    public ShipPlan rail(int y) {
        for (int x = 0; x < length; x++) {
            for (int z = 0; z < beam; z++) {
                if (insideHull(x, y - 1, z) && (!insideHull(x - 1, y - 1, z) || !insideHull(x + 1, y - 1, z)
                        || !insideHull(x, y - 1, z - 1) || !insideHull(x, y - 1, z + 1)) && !filled(x, y, z)) {
                    set(x, y, z, Part.RAIL);
                }
            }
        }
        return this;
    }

    /**
     * A ladder from layer {@code fromY} up to {@code toY} at {@code (x, z)}, against a {@link Part#BEAM} post on its
     * {@code postSide} (west or east of it), with an opening cut in every deck it passes.
     */
    public ShipPlan ladder(int x, int z, int fromY, int toY, Facing postSide) {
        int px = postSide == Facing.WEST ? x - 1 : x + 1;
        Facing faces = postSide == Facing.WEST ? Facing.EAST : Facing.WEST;
        for (int y = fromY; y <= toY; y++) {
            set(px, y, z, Part.BEAM);
            set(x, y, z, Part.LADDER, faces);
        }
        return this;
    }

    /** A room's walls on layers {@code y0..y1} around the box {@code x0..x1, z0..z1} (corners inclusive). */
    public ShipPlan walls(int x0, int y0, int z0, int x1, int y1, int z1, Part part) {
        for (int y = y0; y <= y1; y++) {
            for (int x = x0; x <= x1; x++) {
                for (int z = z0; z <= z1; z++) {
                    if (x == x0 || x == x1 || z == z0 || z == z1) {
                        set(x, y, z, part);
                    }
                }
            }
        }
        return this;
    }

    // ---- what the server will make of it ----------------------------------------------------------------------

    /** Every cell, for the hull scanner and the floating rules. */
    public List<Cell> cellList() {
        return new ArrayList<>(cells.keySet());
    }

    /** The weight the server will count, with {@code filledSlots} cargo slots and the given multiplier. */
    public double tonnes(int filledSlots, double multiplier) {
        ShipMass.Builder b = new ShipMass.Builder();
        for (Piece p : cells.values()) {
            b.add(style.of(p.part()).mass());
        }
        return b.build(ShipMass.cargoOf(filledSlots)).total(multiplier);
    }

    /** How the ship will float with {@code filledSlots} cargo slots, at multiplier 1. */
    public Hydrostatics.Floating floating(int filledSlots) {
        return Hydrostatics.solve(Hydrostatics.Profile.of(cellList()), tonnes(filledSlots, 1.0));
    }
}
