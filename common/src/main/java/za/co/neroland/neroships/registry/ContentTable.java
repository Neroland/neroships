package za.co.neroland.neroships.registry;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Every NeroShips block and item, in creative-tab order: the Java mirror of {@code tools/content/manifest.json}
 * (generated from {@code tools/content/design.py}). {@link ModBlocks} and {@link ModItems} register from it; the
 * resources come from {@code tools/gen_resources.py}. {@code ContentTableTest} fails when the two disagree.
 *
 * <p>Pure: strings and numbers only, so the test needs no game. Shapes are boxes in sixteenths, drawn facing north (a
 * face-attached block's box is drawn lying on the floor with its top toward the south; a pillar's along y).
 */
public final class ContentTable {

    /** {@code full}: a whole cube. {@code vanilla}: the archetype's own vanilla shape. */
    public static final int[][] FULL = new int[0][];
    public static final int[][] VANILLA = new int[0][];

    public enum Kind { BLOCK, ITEM }

    /**
     * One row.
     *
     * @param archetype    the block family (see {@code tools/content/README.md}); {@code item} for an item
     * @param sound        a {@code BlockSoundSets} name; {@code mapColor} a {@code MapColor} name (blocks only)
     * @param light        the light level, always or only while {@code lit} when {@code litOnly}
     * @param shape        {@link #FULL}, {@link #VANILLA} or the boxes
     * @param facingRule   {@code bow}, {@code player}, {@code wall} or null
     * @param base         a stair or slab's full block
     * @param renderLayer  {@code solid}, {@code cutout} or {@code translucent} (26.x picks it from the texture; kept
     *                     for the test and the docs)
     */
    public record Row(String id, Kind kind, String group, String archetype, String sound, String mapColor,
            float hardness, float resistance, int light, boolean litOnly, int[][] shape, boolean waterloggable,
            String facingRule, List<String> traits, int stackSize, String craftRemainder, String base,
            boolean occludes, String renderLayer) {

        public boolean has(String trait) {
            return traits.contains(trait);
        }

        public boolean isBlock() {
            return kind == Kind.BLOCK;
        }
    }

    public static final List<Row> ROWS = List.of(
        block("ship_helm", "helms", "horizontal", "WOOD", "WOOD", 2.0F, 3.0F, 0, false, boxes(box(3, 0, 3, 13, 11, 13), box(2, 3, 12, 14, 16, 13)), false, "bow", List.of("helm"), 64, null, false, "solid"),
        block("brass_helm", "helms", "horizontal", "COPPER", "GOLD", 3.0F, 6.0F, 0, false, boxes(box(3, 0, 3, 13, 11, 13), box(2, 3, 12, 14, 16, 13)), false, "bow", List.of("helm"), 64, null, false, "solid"),
        block("steel_helm", "helms", "horizontal", "METAL", "METAL", 3.5F, 6.0F, 3, false, boxes(box(1, 0, 2, 15, 13, 13)), false, "bow", List.of("helm"), 64, null, false, "solid"),
        block("oiled_deck_planking", "planking", "cube", "WOOD", "WOOD", 2.0F, 3.0F, 0, false, FULL, false, null, List.of(), 64, null, true, "solid"),
        block("oiled_deck_planking_stairs", "planking", "stairs", "WOOD", "WOOD", 2.0F, 3.0F, 0, false, VANILLA, true, null, List.of(), 64, "oiled_deck_planking", false, "solid"),
        block("oiled_deck_planking_slab", "planking", "slab", "WOOD", "WOOD", 2.0F, 3.0F, 0, false, VANILLA, true, null, List.of(), 64, "oiled_deck_planking", false, "solid"),
        block("weathered_deck_planking", "planking", "cube", "WOOD", "STONE", 2.0F, 3.0F, 0, false, FULL, false, null, List.of(), 64, null, true, "solid"),
        block("weathered_deck_planking_stairs", "planking", "stairs", "WOOD", "STONE", 2.0F, 3.0F, 0, false, VANILLA, true, null, List.of(), 64, "weathered_deck_planking", false, "solid"),
        block("weathered_deck_planking_slab", "planking", "slab", "WOOD", "STONE", 2.0F, 3.0F, 0, false, VANILLA, true, null, List.of(), 64, "weathered_deck_planking", false, "solid"),
        block("dark_deck_planking", "planking", "cube", "WOOD", "PODZOL", 2.0F, 3.0F, 0, false, FULL, false, null, List.of(), 64, null, true, "solid"),
        block("dark_deck_planking_stairs", "planking", "stairs", "WOOD", "PODZOL", 2.0F, 3.0F, 0, false, VANILLA, true, null, List.of(), 64, "dark_deck_planking", false, "solid"),
        block("dark_deck_planking_slab", "planking", "slab", "WOOD", "PODZOL", 2.0F, 3.0F, 0, false, VANILLA, true, null, List.of(), 64, "dark_deck_planking", false, "solid"),
        block("teak_deck_planking", "planking", "cube", "WOOD", "COLOR_ORANGE", 2.0F, 3.0F, 0, false, FULL, false, null, List.of(), 64, null, true, "solid"),
        block("teak_deck_planking_stairs", "planking", "stairs", "WOOD", "COLOR_ORANGE", 2.0F, 3.0F, 0, false, VANILLA, true, null, List.of(), 64, "teak_deck_planking", false, "solid"),
        block("teak_deck_planking_slab", "planking", "slab", "WOOD", "COLOR_ORANGE", 2.0F, 3.0F, 0, false, VANILLA, true, null, List.of(), 64, "teak_deck_planking", false, "solid"),
        block("whitewashed_deck_planking", "planking", "cube", "WOOD", "QUARTZ", 2.0F, 3.0F, 0, false, FULL, false, null, List.of(), 64, null, true, "solid"),
        block("whitewashed_deck_planking_stairs", "planking", "stairs", "WOOD", "QUARTZ", 2.0F, 3.0F, 0, false, VANILLA, true, null, List.of(), 64, "whitewashed_deck_planking", false, "solid"),
        block("whitewashed_deck_planking_slab", "planking", "slab", "WOOD", "QUARTZ", 2.0F, 3.0F, 0, false, VANILLA, true, null, List.of(), 64, "whitewashed_deck_planking", false, "solid"),
        block("caulked_planks", "planking", "cube", "WOOD", "SAND", 2.0F, 3.0F, 0, false, FULL, false, null, List.of(), 64, null, true, "solid"),
        block("steel_hull_plating", "hull", "cube", "METAL", "METAL", 4.0F, 8.0F, 0, false, FULL, false, null, List.of(), 64, null, true, "solid"),
        block("steel_hull_plating_stairs", "hull", "stairs", "METAL", "METAL", 4.0F, 8.0F, 0, false, VANILLA, true, null, List.of(), 64, "steel_hull_plating", false, "solid"),
        block("steel_hull_plating_slab", "hull", "slab", "METAL", "METAL", 4.0F, 8.0F, 0, false, VANILLA, true, null, List.of(), 64, "steel_hull_plating", false, "solid"),
        block("azure_hull_plating", "hull", "cube", "METAL", "COLOR_LIGHT_BLUE", 4.0F, 8.0F, 0, false, FULL, false, null, List.of(), 64, null, true, "solid"),
        block("azure_hull_plating_stairs", "hull", "stairs", "METAL", "COLOR_LIGHT_BLUE", 4.0F, 8.0F, 0, false, VANILLA, true, null, List.of(), 64, "azure_hull_plating", false, "solid"),
        block("azure_hull_plating_slab", "hull", "slab", "METAL", "COLOR_LIGHT_BLUE", 4.0F, 8.0F, 0, false, VANILLA, true, null, List.of(), 64, "azure_hull_plating", false, "solid"),
        block("white_hull_plating", "hull", "cube", "METAL", "SNOW", 4.0F, 8.0F, 0, false, FULL, false, null, List.of(), 64, null, true, "solid"),
        block("white_hull_plating_stairs", "hull", "stairs", "METAL", "SNOW", 4.0F, 8.0F, 0, false, VANILLA, true, null, List.of(), 64, "white_hull_plating", false, "solid"),
        block("white_hull_plating_slab", "hull", "slab", "METAL", "SNOW", 4.0F, 8.0F, 0, false, VANILLA, true, null, List.of(), 64, "white_hull_plating", false, "solid"),
        block("red_hull_plating", "hull", "cube", "METAL", "COLOR_RED", 4.0F, 8.0F, 0, false, FULL, false, null, List.of(), 64, null, true, "solid"),
        block("red_hull_plating_stairs", "hull", "stairs", "METAL", "COLOR_RED", 4.0F, 8.0F, 0, false, VANILLA, true, null, List.of(), 64, "red_hull_plating", false, "solid"),
        block("red_hull_plating_slab", "hull", "slab", "METAL", "COLOR_RED", 4.0F, 8.0F, 0, false, VANILLA, true, null, List.of(), 64, "red_hull_plating", false, "solid"),
        block("black_hull_plating", "hull", "cube", "METAL", "COLOR_BLACK", 4.0F, 8.0F, 0, false, FULL, false, null, List.of(), 64, null, true, "solid"),
        block("black_hull_plating_stairs", "hull", "stairs", "METAL", "COLOR_BLACK", 4.0F, 8.0F, 0, false, VANILLA, true, null, List.of(), 64, "black_hull_plating", false, "solid"),
        block("black_hull_plating_slab", "hull", "slab", "METAL", "COLOR_BLACK", 4.0F, 8.0F, 0, false, VANILLA, true, null, List.of(), 64, "black_hull_plating", false, "solid"),
        block("green_hull_plating", "hull", "cube", "METAL", "COLOR_GREEN", 4.0F, 8.0F, 0, false, FULL, false, null, List.of(), 64, null, true, "solid"),
        block("green_hull_plating_stairs", "hull", "stairs", "METAL", "COLOR_GREEN", 4.0F, 8.0F, 0, false, VANILLA, true, null, List.of(), 64, "green_hull_plating", false, "solid"),
        block("green_hull_plating_slab", "hull", "slab", "METAL", "COLOR_GREEN", 4.0F, 8.0F, 0, false, VANILLA, true, null, List.of(), 64, "green_hull_plating", false, "solid"),
        block("yellow_hull_plating", "hull", "cube", "METAL", "COLOR_YELLOW", 4.0F, 8.0F, 0, false, FULL, false, null, List.of(), 64, null, true, "solid"),
        block("yellow_hull_plating_stairs", "hull", "stairs", "METAL", "COLOR_YELLOW", 4.0F, 8.0F, 0, false, VANILLA, true, null, List.of(), 64, "yellow_hull_plating", false, "solid"),
        block("yellow_hull_plating_slab", "hull", "slab", "METAL", "COLOR_YELLOW", 4.0F, 8.0F, 0, false, VANILLA, true, null, List.of(), 64, "yellow_hull_plating", false, "solid"),
        block("copper_sheathing", "hull", "cube", "COPPER", "COLOR_ORANGE", 3.0F, 6.0F, 0, false, FULL, false, null, List.of(), 64, null, true, "solid"),
        block("copper_sheathing_stairs", "hull", "stairs", "COPPER", "COLOR_ORANGE", 3.0F, 6.0F, 0, false, VANILLA, true, null, List.of(), 64, "copper_sheathing", false, "solid"),
        block("copper_sheathing_slab", "hull", "slab", "COPPER", "COLOR_ORANGE", 3.0F, 6.0F, 0, false, VANILLA, true, null, List.of(), 64, "copper_sheathing", false, "solid"),
        block("wooden_mast", "rigging", "pillar", "WOOD", "WOOD", 2.0F, 3.0F, 0, false, boxes(box(3, 0, 3, 13, 16, 13)), true, null, List.of(), 64, null, false, "solid"),
        block("steel_mast", "rigging", "pillar", "METAL", "METAL", 3.5F, 6.0F, 0, false, boxes(box(3, 0, 3, 13, 16, 13)), true, null, List.of(), 64, null, false, "solid"),
        block("spar", "rigging", "pillar", "WOOD", "WOOD", 2.0F, 3.0F, 0, false, boxes(box(5, 0, 5, 11, 16, 11)), true, null, List.of(), 64, null, false, "solid"),
        block("sail", "rigging", "dyeable_panel", "WOOL", "WOOL", 0.8F, 0.8F, 0, false, boxes(box(0, 0, 7, 16, 16, 9)), false, null, List.of("dyeable", "toggle"), 64, null, false, "solid"),
        block("flagpole", "rigging", "plain", "METAL", "METAL", 3.5F, 6.0F, 0, false, boxes(box(7, 0, 7, 9, 16, 9)), true, null, List.of(), 64, null, false, "solid"),
        block("pennant", "rigging", "dyeable_wall", "WOOL", "WOOL", 0.8F, 0.8F, 0, false, boxes(box(7, 4, 0, 9, 14, 16)), false, "wall", List.of("dyeable", "no_collision", "needs_support"), 64, null, false, "cutout"),
        block("rope_ladder", "rigging", "ladder", "LADDER", "SAND", 0.6F, 0.6F, 0, false, VANILLA, true, null, List.of("climbable"), 64, null, false, "cutout"),
        block("steel_spar", "rigging", "pillar", "METAL", "METAL", 3.5F, 6.0F, 0, false, boxes(box(5, 0, 5, 11, 16, 11)), true, null, List.of(), 64, null, false, "solid"),
        block("crows_nest", "rigging", "plain", "WOOD", "WOOD", 2.0F, 3.0F, 0, false, boxes(box(0, 0, 0, 16, 2, 16), box(0, 2, 0, 16, 12, 1), box(0, 2, 15, 16, 12, 16), box(0, 2, 1, 1, 12, 15), box(15, 2, 1, 16, 12, 15)), true, null, List.of(), 64, null, false, "solid"),
        block("shrouds", "rigging", "ladder", "LADDER", "SAND", 0.6F, 0.6F, 0, false, VANILLA, true, null, List.of("climbable"), 64, null, false, "cutout"),
        block("signal_flag_line", "rigging", "dyeable_wall", "WOOL", "WOOL", 0.8F, 0.8F, 0, false, boxes(box(0, 8, 14, 16, 16, 16)), false, "wall", List.of("dyeable", "no_collision", "needs_support"), 64, null, false, "cutout"),
        block("wooden_deck_railing", "access", "pane", "WOOD", "WOOD", 2.0F, 3.0F, 0, false, VANILLA, true, null, List.of(), 64, null, false, "solid"),
        block("brass_deck_railing", "access", "pane", "COPPER", "GOLD", 3.0F, 6.0F, 0, false, VANILLA, true, null, List.of(), 64, null, false, "solid"),
        block("steel_deck_railing", "access", "pane", "METAL", "METAL", 3.5F, 6.0F, 0, false, VANILLA, true, null, List.of(), 64, null, false, "solid"),
        block("rope_fence", "access", "pane", "WOOD", "WOOD", 2.0F, 3.0F, 0, false, VANILLA, true, null, List.of(), 64, null, false, "solid"),
        block("brass_porthole", "access", "glass_cube", "COPPER", "GOLD", 3.0F, 6.0F, 0, false, FULL, false, null, List.of(), 64, null, false, "translucent"),
        block("steel_porthole", "access", "glass_cube", "METAL", "METAL", 4.0F, 8.0F, 0, false, FULL, false, null, List.of(), 64, null, false, "translucent"),
        block("wooden_porthole", "access", "glass_cube", "GLASS", "WOOD", 2.0F, 3.0F, 0, false, FULL, false, null, List.of(), 64, null, false, "translucent"),
        block("gangway", "access", "floor_axis", "WOOD", "WOOD", 2.0F, 3.0F, 0, false, boxes(box(0, 0, 0, 16, 2, 16)), true, null, List.of(), 64, null, false, "solid"),
        block("deck_hatch", "access", "trapdoor", "WOOD", "WOOD", 2.0F, 3.0F, 0, false, VANILLA, true, null, List.of(), 64, null, false, "cutout"),
        block("ships_door", "access", "door", "WOOD", "WOOD", 2.0F, 3.0F, 0, false, VANILLA, false, null, List.of(), 64, null, false, "cutout"),
        block("chain_railing", "access", "pane", "CHAIN", "METAL", 3.5F, 6.0F, 0, false, VANILLA, true, null, List.of(), 64, null, false, "solid"),
        block("steel_deck_hatch", "access", "trapdoor", "METAL", "METAL", 3.5F, 6.0F, 0, false, VANILLA, true, null, List.of(), 64, null, false, "cutout"),
        block("steel_ships_door", "access", "door", "METAL", "METAL", 3.5F, 6.0F, 0, false, VANILLA, false, null, List.of(), 64, null, false, "cutout"),
        block("ships_ladder", "access", "ladder", "METAL", "METAL", 3.5F, 6.0F, 0, false, VANILLA, true, null, List.of("climbable"), 64, null, false, "cutout"),
        block("anchor", "deck_fittings", "face_attached", "CHAIN", "METAL", 3.5F, 6.0F, 0, false, boxes(box(1, 0, 1, 15, 2, 16)), true, null, List.of("no_collision", "anchor_point"), 64, null, false, "solid"),
        block("capstan", "deck_fittings", "plain", "WOOD", "WOOD", 2.0F, 3.0F, 0, false, boxes(box(2, 0, 2, 14, 15, 14)), true, null, List.of(), 64, null, false, "solid"),
        block("ships_bell", "deck_fittings", "horizontal", "COPPER", "GOLD", 3.0F, 6.0F, 0, false, boxes(box(1, 0, 5, 15, 16, 11)), true, "player", List.of("rings_on_use"), 64, null, false, "solid"),
        block("binnacle", "deck_fittings", "horizontal", "COPPER", "GOLD", 3.0F, 6.0F, 0, false, boxes(box(4, 0, 4, 12, 13, 12)), true, "player", List.of("shows_heading"), 64, null, false, "solid"),
        block("depth_sounder", "deck_fittings", "horizontal", "METAL", "METAL", 3.5F, 6.0F, 3, false, boxes(box(3, 0, 4, 13, 11, 12)), true, "player", List.of("shows_depth"), 64, null, false, "solid"),
        block("chart_table", "deck_fittings", "horizontal", "WOOD", "WOOD", 2.0F, 3.0F, 0, false, boxes(box(0, 0, 0, 16, 14, 16)), true, "player", List.of(), 64, null, false, "solid"),
        block("ticket_box", "deck_fittings", "horizontal", "WOOD", "WOOD", 2.0F, 3.0F, 0, false, boxes(box(3, 0, 3, 13, 15, 13)), true, "player", List.of(), 64, null, false, "solid"),
        block("captains_chair", "deck_fittings", "horizontal", "WOOD", "WOOD", 2.0F, 3.0F, 0, false, boxes(box(2, 0, 3, 14, 8, 13), box(3, 8, 11, 13, 16, 13)), true, "player", List.of("seat"), 64, null, false, "solid"),
        block("deck_bench", "deck_fittings", "horizontal", "WOOD", "WOOD", 2.0F, 3.0F, 0, false, boxes(box(0, 0, 3, 16, 8, 12), box(0, 8, 12, 16, 15, 13)), true, "player", List.of("seat"), 64, null, false, "solid"),
        block("hammock", "deck_fittings", "two_cell", "WOOL", "WOOL", 0.8F, 0.8F, 0, false, boxes(box(2, 4, 0, 14, 10, 16)), false, null, List.of("bed"), 1, null, false, "solid"),
        block("cargo_crate", "deck_fittings", "cube", "WOOD", "WOOD", 2.0F, 3.0F, 0, false, FULL, false, null, List.of("container"), 64, null, true, "solid"),
        block("cargo_barrel_rack", "deck_fittings", "horizontal", "WOOD", "WOOD", 2.0F, 3.0F, 0, false, boxes(box(0, 0, 1, 16, 15, 15)), false, "player", List.of("container"), 64, null, false, "solid"),
        block("ships_lantern", "deck_fittings", "lantern", "LANTERN", "GOLD", 3.0F, 6.0F, 15, false, boxes(box(5, 0, 5, 11, 10, 11)), true, null, List.of(), 64, null, false, "solid"),
        block("signal_lamp", "deck_fittings", "toggle_light", "METAL", "METAL", 3.5F, 6.0F, 15, true, boxes(box(4, 0, 3, 12, 14, 12)), true, "player", List.of("toggle"), 64, null, false, "solid"),
        block("deck_chair", "deck_fittings", "horizontal", "WOOD", "WOOD", 2.0F, 3.0F, 0, false, boxes(box(2, 0, 1, 14, 6, 14), box(2, 6, 10, 14, 15, 15)), true, "player", List.of("seat"), 64, null, false, "solid"),
        block("mess_table", "deck_fittings", "plain", "WOOD", "WOOD", 2.0F, 3.0F, 0, false, boxes(box(0, 11, 0, 16, 14, 16), box(1, 0, 2, 15, 11, 14)), true, null, List.of(), 64, null, false, "solid"),
        block("sea_chest", "deck_fittings", "horizontal", "WOOD", "WOOD", 2.0F, 3.0F, 0, false, boxes(box(1, 0, 2, 15, 12, 14)), true, "player", List.of("container"), 64, null, false, "solid"),
        block("searchlight", "deck_fittings", "toggle_light", "METAL", "METAL", 3.5F, 6.0F, 15, true, boxes(box(2, 0, 2, 14, 15, 14)), true, "player", List.of("toggle"), 64, null, false, "solid"),
        block("deck_winch", "deck_fittings", "horizontal", "METAL", "METAL", 3.5F, 6.0F, 0, false, boxes(box(1, 0, 3, 15, 11, 13)), true, "player", List.of(), 64, null, false, "solid"),
        block("ventilator_cowl", "deck_fittings", "horizontal", "METAL", "METAL", 3.5F, 6.0F, 0, false, boxes(box(4, 0, 4, 12, 16, 12), box(3, 7, 0, 13, 16, 4)), true, "player", List.of(), 64, null, false, "solid"),
        block("signal_cannon", "deck_fittings", "horizontal", "METAL", "METAL", 3.5F, 6.0F, 0, false, boxes(box(3, 0, 1, 13, 9, 15)), true, "player", List.of("signal_cannon"), 64, null, false, "solid"),
        block("deck_cannon", "deck_fittings", "horizontal", "METAL", "METAL", 3.5F, 6.0F, 0, false, boxes(box(2, 0, 0, 14, 13, 16)), true, "player", List.of("deck_cannon"), 64, null, false, "solid"),
        block("salvage_winch", "deck_fittings", "horizontal", "METAL", "METAL", 3.5F, 6.0F, 0, false, boxes(box(1, 0, 1, 15, 4, 15), box(4, 4, 4, 12, 16, 12)), true, "player", List.of("winch"), 64, null, false, "solid"),
        block("fog_horn", "deck_fittings", "horizontal", "COPPER", "GOLD", 3.0F, 6.0F, 0, false, boxes(box(4, 0, 0, 12, 13, 16)), true, "player", List.of("fog_horn"), 64, null, false, "solid"),
        block("lift_drive", "deck_fittings", "horizontal", "METAL", "METAL", 3.5F, 6.0F, 7, false, boxes(box(1, 0, 1, 15, 16, 15)), true, "player", List.of("lift"), 64, null, false, "solid"),
        block("star_drive", "deck_fittings", "horizontal", "METAL", "METAL", 3.5F, 6.0F, 10, false, boxes(box(1, 0, 1, 15, 16, 15)), true, "player", List.of("star"), 64, null, false, "solid"),
        block("seabird_figurehead", "decor", "horizontal", "WOOD", "WOOD", 2.0F, 3.0F, 0, false, boxes(box(4, 0, 0, 12, 16, 16)), true, "wall", List.of("needs_support"), 64, null, false, "solid"),
        block("serpent_figurehead", "decor", "horizontal", "WOOD", "WOOD", 2.0F, 3.0F, 0, false, boxes(box(4, 0, 0, 12, 16, 16)), true, "wall", List.of("needs_support"), 64, null, false, "solid"),
        block("dolphin_figurehead", "decor", "horizontal", "WOOD", "WOOD", 2.0F, 3.0F, 0, false, boxes(box(4, 0, 0, 12, 16, 16)), true, "wall", List.of("needs_support"), 64, null, false, "solid"),
        block("lion_figurehead", "decor", "horizontal", "WOOD", "WOOD", 2.0F, 3.0F, 0, false, boxes(box(4, 0, 0, 12, 16, 16)), true, "wall", List.of("needs_support"), 64, null, false, "solid"),
        block("tidewyrm_figurehead", "decor", "horizontal", "WOOD", "WOOD", 2.0F, 3.0F, 0, false, boxes(box(2, 0, 0, 14, 16, 16)), true, "wall", List.of("needs_support"), 64, null, false, "solid"),
        block("propeller", "decor", "horizontal", "COPPER", "GOLD", 3.0F, 6.0F, 0, false, boxes(box(0, 0, 3, 16, 16, 8), box(7, 7, 8, 9, 9, 16)), true, "wall", List.of("needs_support", "spins"), 64, null, false, "solid"),
        block("funnel", "decor", "plain", "METAL", "COLOR_BLACK", 4.0F, 8.0F, 0, false, boxes(box(2, 0, 2, 14, 16, 14)), false, null, List.of(), 64, null, false, "solid"),
        block("life_ring", "decor", "face_attached", "WOOL", "WOOL", 0.8F, 0.8F, 0, false, boxes(box(2, 0, 2, 14, 3, 14)), true, null, List.of("no_collision"), 64, null, false, "cutout"),
        block("fender", "decor", "horizontal", "WOOL", "COLOR_BLACK", 0.8F, 0.8F, 0, false, boxes(box(5, 1, 11, 11, 16, 16)), true, "wall", List.of("needs_support"), 64, null, false, "solid"),
        block("ship_plaque", "decor", "face_attached", "COPPER", "GOLD", 3.0F, 6.0F, 0, false, boxes(box(3, 0, 5, 13, 1, 11)), true, null, List.of("no_collision", "nameplate"), 64, null, false, "cutout"),
        block("stern_lantern", "decor", "lantern", "LANTERN", "GOLD", 3.0F, 6.0F, 15, false, boxes(box(4, 0, 4, 12, 14, 12)), true, null, List.of(), 64, null, false, "solid"),
        block("rope_pile", "decor", "plain", "LADDER", "SAND", 0.6F, 0.6F, 0, false, boxes(box(1, 0, 1, 15, 7, 15)), true, null, List.of(), 64, null, false, "solid"),
        block("cargo_net", "decor", "face_attached", "LADDER", "SAND", 0.6F, 0.6F, 0, false, boxes(box(0, 0, 0, 16, 1, 16)), true, null, List.of("no_collision"), 64, null, false, "cutout"),
        block("ship_in_a_bottle", "decor", "horizontal", "GLASS", "WOOD", 2.0F, 3.0F, 0, false, boxes(box(2, 0, 5, 14, 8, 11)), true, "player", List.of(), 16, null, false, "translucent"),
        block("bollard", "harbour", "plain", "METAL", "METAL", 3.5F, 6.0F, 0, false, boxes(box(3, 0, 3, 13, 11, 13)), true, null, List.of(), 64, null, false, "solid"),
        block("mooring_post", "harbour", "plain", "WOOD", "PODZOL", 2.0F, 3.0F, 0, false, boxes(box(5, 0, 5, 11, 16, 11)), true, null, List.of(), 64, null, false, "solid"),
        block("channel_buoy_red", "harbour", "floats_on_water", "METAL", "COLOR_RED", 3.5F, 6.0F, 7, false, boxes(box(3, 0, 3, 13, 14, 13)), false, null, List.of("floats"), 64, null, false, "solid"),
        block("channel_buoy_green", "harbour", "floats_on_water", "METAL", "COLOR_GREEN", 3.5F, 6.0F, 7, false, boxes(box(3, 0, 3, 13, 14, 13)), false, null, List.of("floats"), 64, null, false, "solid"),
        block("channel_buoy_yellow", "harbour", "floats_on_water", "METAL", "COLOR_YELLOW", 3.5F, 6.0F, 7, false, boxes(box(3, 0, 3, 13, 14, 13)), false, null, List.of("floats"), 64, null, false, "solid"),
        block("harbour_light", "harbour", "plain", "METAL", "METAL", 3.5F, 6.0F, 15, true, boxes(box(3, 0, 3, 13, 16, 13)), true, null, List.of("toggle"), 64, null, false, "solid"),
        block("pier_nameboard", "harbour", "horizontal", "WOOD", "WOOD", 2.0F, 3.0F, 0, false, boxes(box(0, 0, 7, 16, 16, 9)), true, "player", List.of("nameplate"), 16, null, false, "solid"),
        block("berth_marker", "harbour", "horizontal", "METAL", "METAL", 3.5F, 6.0F, 5, false, boxes(box(4, 0, 4, 12, 15, 12), box(6, 7, 1, 10, 11, 4)), true, "bow", List.of("berth"), 64, null, false, "solid"),
        block("cargo_hoist", "harbour", "horizontal", "METAL", "METAL", 3.5F, 6.0F, 0, false, boxes(box(2, 0, 2, 14, 3, 14), box(5, 3, 5, 11, 16, 11)), true, "bow", List.of("hoist"), 64, null, false, "solid"),
        block("pier_lamp", "harbour", "plain", "METAL", "METAL", 3.5F, 6.0F, 15, false, boxes(box(6, 0, 6, 10, 9, 10), box(4, 9, 4, 12, 16, 12)), true, null, List.of(), 64, null, false, "solid"),
        block("dock_cleat", "harbour", "horizontal", "METAL", "METAL", 3.5F, 6.0F, 0, false, boxes(box(1, 0, 5, 15, 5, 11)), true, "player", List.of(), 64, null, false, "solid"),
        block("tyre_fender", "harbour", "horizontal", "WOOL", "COLOR_BLACK", 0.8F, 0.8F, 0, false, boxes(box(2, 1, 12, 14, 16, 16)), true, "wall", List.of("needs_support"), 64, null, false, "solid"),
        block("harbour_bell", "harbour", "horizontal", "COPPER", "GOLD", 3.0F, 6.0F, 0, false, boxes(box(5, 0, 2, 11, 16, 12)), true, "player", List.of("rings_on_use"), 64, null, false, "solid"),
        item("rope_coil", 64, null, List.of()),
        item("canvas_bolt", 64, null, List.of()),
        item("brass_fittings", 64, null, List.of()),
        item("tar_bucket", 16, "minecraft:bucket", List.of()),
        item("round_shot", 16, null, List.of()),
        item("chain_shot", 16, null, List.of()),
        item("grapple_shot", 16, null, List.of()),
        item("boarding_line", 1, null, List.of()),
        item("wyrmscale", 64, null, List.of()),
        item("sextant", 1, null, List.of("shows_heading")),
        item("captains_log", 1, null, List.of("lists_ships")),
        item("boatswains_whistle", 1, null, List.of("whistle"))
    );

    private static final Map<String, Row> BY_ID = new LinkedHashMap<>();

    static {
        for (Row row : ROWS) {
            if (BY_ID.put(row.id(), row) != null) {
                throw new IllegalStateException("duplicate content id " + row.id());
            }
        }
    }

    private ContentTable() {
    }

    public static Optional<Row> row(String id) {
        return Optional.ofNullable(BY_ID.get(id));
    }

    /** The rows of one manifest group, in tab order. */
    public static List<Row> group(String group) {
        return ROWS.stream().filter(r -> r.group().equals(group)).toList();
    }

    /** The manifest's group ids, in order. */
    public static List<String> groups() {
        return ROWS.stream().map(Row::group).distinct().toList();
    }

    private static Row block(String id, String group, String archetype, String sound, String mapColor, float hardness,
            float resistance, int light, boolean litOnly, int[][] shape, boolean waterloggable, String facingRule,
            List<String> traits, int stackSize, String base, boolean occludes, String renderLayer) {
        return new Row(id, Kind.BLOCK, group, archetype, sound, mapColor, hardness, resistance, light, litOnly, shape,
                waterloggable, facingRule, traits, stackSize, null, base, occludes, renderLayer);
    }

    private static Row item(String id, int stackSize, String craftRemainder, List<String> traits) {
        return new Row(id, Kind.ITEM, "items", "item", null, null, 0F, 0F, 0, false, null, false, null, traits,
                stackSize, craftRemainder, null, false, null);
    }

    private static int[][] boxes(int[]... boxes) {
        return boxes;
    }

    private static int[] box(int x1, int y1, int z1, int x2, int y2, int z2) {
        return new int[] {x1, y1, z1, x2, y2, z2};
    }
}
