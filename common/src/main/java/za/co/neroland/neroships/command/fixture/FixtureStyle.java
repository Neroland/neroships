package za.co.neroland.neroships.command.fixture;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

import za.co.neroland.neroships.command.fixture.ShipPlan.Part;
import za.co.neroland.neroships.ship.buoyancy.MassClass;

/**
 * Which block stands for each {@link Part} of one gallery ship, by id, with the mass class that block has in the
 * {@code neroships:mass/*} tags (so a plan can weigh itself without a game). Mostly NeroShips blocks; the engine room,
 * the ballast and the deck lights stay vanilla. Swapping a style restyles a ship without touching its plan. Pure:
 * {@link FixturePalette} turns the ids into block states, and {@code FixtureStyleTest} checks every id and mass class
 * against the blocks and tags the mod ships.
 */
public final class FixtureStyle {

    /**
     * One block, by id, and its mass class. A ladder's post ({@link Part#BEAM}), a mast head and the hull behind a
     * figurehead must be full blocks: ladders and wall fittings need a sturdy face behind them.
     */
    public record Choice(String block, MassClass mass) {
    }

    private static final Choice GLOWSTONE = new Choice("minecraft:glowstone", MassClass.DEFAULT);
    private static final Choice FURNACE = new Choice("minecraft:furnace", MassClass.HEAVY);
    private static final Choice BOILER = new Choice("minecraft:iron_block", MassClass.VERY_HEAVY);
    private static final Choice BALLAST = new Choice("minecraft:cobblestone", MassClass.HEAVY);

    private final String name;
    private final Map<Part, Choice> choices;

    private FixtureStyle(String name, Map<Part, Choice> choices) {
        this.name = name;
        this.choices = Collections.unmodifiableMap(choices);
    }

    private static Choice light(String id) {
        return new Choice("neroships:" + id, MassClass.LIGHT);
    }

    private static Choice heavy(String id) {
        return new Choice("neroships:" + id, MassClass.HEAVY);
    }

    /** Parts every style shares: lights, the engine room, ballast, cargo, ladders, sails and tables. */
    private static EnumMap<Part, Choice> base() {
        EnumMap<Part, Choice> m = new EnumMap<>(Part.class);
        m.put(Part.LIGHT, GLOWSTONE);
        m.put(Part.FURNACE, FURNACE);
        m.put(Part.BOILER, BOILER);
        m.put(Part.BALLAST, BALLAST);
        m.put(Part.BILGE, light("caulked_planks"));
        m.put(Part.CHEST, light("cargo_crate"));
        m.put(Part.BARREL, light("cargo_barrel_rack"));
        m.put(Part.TABLE, light("chart_table"));
        m.put(Part.LADDER, light("rope_ladder"));
        m.put(Part.SAIL, light("sail"));
        m.put(Part.YARD, light("spar"));
        m.put(Part.LANTERN, heavy("ships_lantern"));
        return m;
    }

    /** The coaster: caulked planks, oiled decks, brass fittings and the Brass Helm. */
    public static FixtureStyle coaster() {
        EnumMap<Part, Choice> m = base();
        m.put(Part.HULL, light("caulked_planks"));
        m.put(Part.TOPSIDE, light("caulked_planks"));
        m.put(Part.HULL_TRIM, light("dark_deck_planking"));
        m.put(Part.DECK, light("oiled_deck_planking"));
        m.put(Part.KEEL, light("wooden_mast"));
        m.put(Part.BEAM, light("dark_deck_planking"));
        m.put(Part.MAST, light("wooden_mast"));
        m.put(Part.MASTHEAD, light("dark_deck_planking"));
        m.put(Part.WALL, light("weathered_deck_planking"));
        m.put(Part.ROOF, light("dark_deck_planking_slab"));
        m.put(Part.WINDOW, heavy("brass_porthole"));
        m.put(Part.RAIL, heavy("brass_deck_railing"));
        m.put(Part.HELM, heavy("brass_helm"));
        return new FixtureStyle("coaster", m);
    }

    /** The tall ship: dark planking, wooden masts, rope rails, a seabird figurehead, a pennant and the wooden wheel. */
    public static FixtureStyle tallShip() {
        EnumMap<Part, Choice> m = base();
        m.put(Part.HULL, light("dark_deck_planking"));
        m.put(Part.TOPSIDE, light("dark_deck_planking"));
        m.put(Part.HULL_TRIM, light("caulked_planks"));
        m.put(Part.DECK, light("weathered_deck_planking"));
        m.put(Part.KEEL, light("wooden_mast"));
        m.put(Part.BEAM, light("caulked_planks"));
        m.put(Part.MAST, light("wooden_mast"));
        m.put(Part.MASTHEAD, light("caulked_planks"));
        m.put(Part.WALL, light("oiled_deck_planking"));
        m.put(Part.ROOF, light("oiled_deck_planking_slab"));
        m.put(Part.WINDOW, light("wooden_porthole"));
        m.put(Part.RAIL, light("wooden_deck_railing"));
        m.put(Part.FIGUREHEAD, light("seabird_figurehead"));
        m.put(Part.PENNANT, light("pennant"));
        m.put(Part.HELM, light("ship_helm"));
        return new FixtureStyle("tall_ship", m);
    }

    /**
     * The steamer: a planked underbody with black steel plating above it, a white superstructure, steel fittings, a
     * plated stack capped by a funnel, and the Steel Helm. (A hull plated all over would outweigh its own hull.)
     */
    public static FixtureStyle steamer() {
        EnumMap<Part, Choice> m = base();
        m.put(Part.HULL, light("dark_deck_planking"));
        m.put(Part.TOPSIDE, heavy("black_hull_plating"));
        m.put(Part.HULL_TRIM, heavy("white_hull_plating"));
        m.put(Part.DECK, light("oiled_deck_planking"));
        m.put(Part.KEEL, light("wooden_mast"));
        m.put(Part.BEAM, heavy("steel_hull_plating"));
        m.put(Part.MAST, heavy("steel_mast"));
        m.put(Part.MASTHEAD, heavy("steel_hull_plating"));
        m.put(Part.WALL, heavy("white_hull_plating"));
        m.put(Part.ROOF, heavy("white_hull_plating_slab"));
        m.put(Part.WINDOW, heavy("steel_porthole"));
        m.put(Part.RAIL, heavy("steel_deck_railing"));
        m.put(Part.FUNNEL, heavy("red_hull_plating"));
        m.put(Part.FUNNEL_TOP, heavy("funnel"));
        m.put(Part.HELM, heavy("steel_helm"));
        return new FixtureStyle("steamer", m);
    }

    public String name() {
        return name;
    }

    /** The block for a part; a style that does not name the part is a programming error. */
    public Choice of(Part part) {
        Choice c = choices.get(part);
        if (c == null) {
            throw new IllegalArgumentException(name + " has no block for " + part);
        }
        return c;
    }

    /** Every part this style names. */
    public Map<Part, Choice> choices() {
        return choices;
    }
}
