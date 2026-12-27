"""The NeroShips content set: every block and item, with everything the Java side needs to register it.

This table is the one place the content is designed. ``tools/gen_resources.py`` turns it into
``tools/content/manifest.json`` (the coder's source of truth) and into every asset and data file. Edit this
file, never the manifest or the generated JSON.
"""

from art.palette import DYE_NAMES

NS = "neroships"

# material presets: sound (SoundType), map colour (MapColor), hardness, blast resistance, mining tool, and the
# mass class (the block tag neroships:mass/<class> that ShipBuoyancy reads): wood, canvas and rope are light,
# brass and steel heavy.
WOOD = dict(sound="WOOD", map_color="WOOD", hardness=2.0, resistance=3.0, tool="axe", mass="light")
DARK = dict(WOOD, map_color="PODZOL")
STEEL = dict(sound="METAL", map_color="METAL", hardness=3.5, resistance=6.0, tool="pickaxe", mass="heavy")
HULL = dict(sound="METAL", map_color="METAL", hardness=4.0, resistance=8.0, tool="pickaxe", mass="heavy")
BRASS = dict(sound="COPPER", map_color="GOLD", hardness=3.0, resistance=6.0, tool="pickaxe", mass="heavy")
CLOTH = dict(sound="WOOL", map_color="WOOL", hardness=0.8, resistance=0.8, tool="axe", mass="light")
ROPE = dict(sound="LADDER", map_color="SAND", hardness=0.6, resistance=0.6, tool="axe", mass="light")

MASS_CLASSES = ["light", "medium", "heavy", "very_heavy"]
# Vanilla blocks in each mass class, written ahead of the NeroShips blocks in data/neroships/tags/block/mass/.
# A block in none of them weighs the default.
VANILLA_MASS = {
    "light": ["#minecraft:wool", "#minecraft:wool_carpets", "#minecraft:leaves", "#minecraft:wooden_slabs",
              "#minecraft:wooden_trapdoors", "#minecraft:wooden_fences", "#minecraft:fence_gates",
              "#minecraft:wooden_buttons", "#minecraft:wooden_pressure_plates", "#minecraft:banners",
              "#minecraft:candles", "minecraft:ladder", "minecraft:scaffolding", "minecraft:torch",
              "minecraft:wall_torch", "minecraft:soul_torch", "minecraft:soul_wall_torch", "minecraft:lantern",
              "minecraft:soul_lantern", "minecraft:hay_block"],
    "medium": ["#minecraft:planks", "#minecraft:logs", "#minecraft:wooden_stairs", "#minecraft:wooden_doors",
               "#minecraft:beds", "minecraft:chest", "minecraft:trapped_chest", "minecraft:barrel",
               "minecraft:crafting_table", "minecraft:glass", "minecraft:glass_pane", "minecraft:bookshelf",
               "minecraft:lectern"],
    "heavy": ["#minecraft:stone_bricks", "#minecraft:terracotta", "minecraft:stone", "minecraft:cobblestone",
              "minecraft:mossy_cobblestone", "minecraft:smooth_stone", "minecraft:bricks", "minecraft:deepslate",
              "minecraft:cobbled_deepslate", "minecraft:furnace", "minecraft:blast_furnace", "minecraft:smoker",
              "minecraft:iron_bars", "minecraft:cauldron", "minecraft:iron_door", "minecraft:iron_trapdoor",
              # The chain is minecraft:iron_chain from 1.21.9 and minecraft:chain before it: both optional, so the
              # tag loads on every line (a missing required entry would fail the whole tag).
              {"id": "minecraft:iron_chain", "required": False}, {"id": "minecraft:chain", "required": False}],
    "very_heavy": ["#minecraft:anvil", "minecraft:iron_block", "minecraft:raw_iron_block", "minecraft:gold_block",
                   "minecraft:copper_block", "minecraft:netherite_block", "minecraft:diamond_block",
                   "minecraft:obsidian", "minecraft:crying_obsidian", "minecraft:lodestone"],
}

# Blocks that keep water out of a hull although their shape is not a full cube (data/neroships/tags/block/watertight):
# stairs, slabs, doors, trapdoors and panes. A door or trapdoor keeps it out only while it is shut (its "open" state);
# every full cube keeps it out anyway. The grated Deck Hatch is in #minecraft:trapdoors but not in
# #minecraft:wooden_trapdoors, so it lets water through.
LIFT_FUEL = ["#minecraft:coals"]
WATERTIGHT = ["#minecraft:stairs", "#minecraft:slabs", "#minecraft:doors", "#minecraft:wooden_trapdoors",
              "minecraft:iron_trapdoor", "neroships:steel_deck_hatch", "minecraft:glass_pane", {"id": "#c:glass_panes", "required": False}]

# The containers aboard that Cargo Hoists load and unload (data/neroships/tags/block/cargo_holds). Chests, trapped
# chests and the Sea Chest are left out: they are the crew's own.
CARGO_HOLDS = ["neroships:cargo_crate", "neroships:cargo_barrel_rack", "minecraft:barrel"] + [
    {"id": "nerostorage:" + i, "required": False}
    for i in ("freight_crate", "reinforced_freight_crate", "heavy_freight_crate")]

P, S, D = "#minecraft:planks", "minecraft:stick", "#neroships:deck_planking"
R, C, B, T = "neroships:rope_coil", "neroships:canvas_bolt", "neroships:brass_fittings", "neroships:tar_bucket"
I, N, G, H = "minecraft:iron_ingot", "minecraft:iron_nugget", "minecraft:glass", "neroships:steel_hull_plating"
L, K, TORCH = "#minecraft:logs", "minecraft:compass", "minecraft:torch"

CONTENT = []


def shaped(pattern, key, count=1, category="misc"):
    return {"type": "minecraft:crafting_shaped", "category": category, "pattern": pattern, "key": key, "count": count}


def shapeless(ingredients, count=1, category="misc"):
    return {"type": "minecraft:crafting_shapeless", "category": category, "ingredients": ingredients, "count": count}


def cut(base, count=1):
    return {"type": "minecraft:stonecutting", "ingredient": base, "count": count, "suffix": "_from_%s_stonecutting" % base.split(":")[1]}


def block(id_, name, group, archetype, tooltip, wiki, material, recipes, **kw):
    e = dict(id=id_, kind="block", name=name, group=group, archetype=archetype, tooltip=tooltip, wiki=wiki)
    e.update(material)
    e.update(dict(
        properties={}, light=0, block_entity=None, render_layer="solid", shape="full", waterloggable=False,
        facing_rule=None, traits=[], item_model="block", stack_size=64, loot="self", tags=[], vanilla_tags=[],
        highlight="materials", model=id_, behaviour="", requires_tool=False, occludes=False,
    ))
    e.update(kw)
    e["recipes"] = recipes
    CONTENT.append(e)
    return e


def item(id_, name, tooltip, wiki, recipes, **kw):
    e = dict(id=id_, kind="item", name=name, group="items", archetype="item", tooltip=tooltip, wiki=wiki,
             stack_size=64, tags=["materials"], vanilla_tags=[], highlight="materials", item_model="generated",
             item_texture="item/" + id_, traits=[], behaviour="")
    e.update(kw)
    e["recipes"] = recipes
    CONTENT.append(e)
    return e


FACING = {"facing": ["north", "east", "south", "west"]}
AXIS = {"axis": ["x", "y", "z"]}

# ---------------------------------------------------------------------------------------------------------
# 1. Helms. All three share ShipHelmBlock's behaviour: facing is the bow, right-click launches.
# ---------------------------------------------------------------------------------------------------------
HELM_SHAPE = [[3, 0, 3, 13, 11, 13], [2, 3, 12, 14, 16, 13]]
block("ship_helm", "Ship Helm", "helms", "horizontal",
      "Marks the bow and launches the hull it stands on.",
      "The Ship Helm is a ship's wheel on a pedestal: its arrow points to the bow, and using it launches the hull.",
      WOOD, [shaped(["IKI", " P ", "PPP"], {"I": "minecraft:copper_ingot", "K": K, "P": P})],
      properties=FACING, facing_rule="bow", shape=HELM_SHAPE, waterloggable=False, tags=["helms"], highlight="machines",
      traits=["helm"], behaviour="Existing ShipHelmBlock. Registered already; only its art and recipe are new.")
block("brass_helm", "Brass Helm", "helms", "horizontal",
      "A polished brass helm. Works like the Ship Helm.",
      "The Brass Helm is a Ship Helm with a brass pedestal and wheel; it launches and steers the same way.",
      BRASS, [shaped(["BKB", " B ", "PPP"], {"B": B, "K": K, "P": P})],
      properties=FACING, facing_rule="bow", shape=HELM_SHAPE, tags=["helms"], highlight="machines", traits=["helm"],
      behaviour="Same class and rules as ship_helm (every helm check should use the block tag neroships:helms).")
block("steel_helm", "Steel Helm", "helms", "horizontal",
      "A steel steering console. Works like the Ship Helm.",
      "The Steel Helm is a steering console with a heading display; it launches and steers like the Ship Helm.",
      STEEL, [shaped(["IKI", " I ", "III"], {"I": I, "K": K})],
      properties=FACING, facing_rule="bow", shape=[[1, 0, 2, 15, 13, 13]], light=3, tags=["helms"],
      highlight="machines", traits=["helm"], behaviour="Same class and rules as ship_helm.")

# ---------------------------------------------------------------------------------------------------------
# 2. Planking and plating, each with stairs and slabs.
# ---------------------------------------------------------------------------------------------------------


def family(base, name, group, tooltip, wiki, material, recipe, tag, stonecut):
    block(base, name, group, "cube", tooltip, wiki, material, [recipe], tags=[tag], occludes=True)
    stairs = [shaped(["X  ", "XX ", "XXX"], {"X": NS + ":" + base}, 4, "building")]
    slab = [shaped(["XXX"], {"X": NS + ":" + base}, 6, "building")]
    if stonecut:
        stairs.append(cut(NS + ":" + base, 1))
        slab.append(cut(NS + ":" + base, 2))
    block(base + "_stairs", name + " Stairs", group, "stairs", "Stairs of %s." % name,
          "%s Stairs are the stair form of %s." % (name, name), material, stairs, base=base, model=base + "_stairs",
          properties={"facing": FACING["facing"], "half": ["top", "bottom"],
                      "shape": ["straight", "inner_left", "inner_right", "outer_left", "outer_right"]},
          shape="vanilla", waterloggable=True, tags=[tag], vanilla_tags=["stairs"])
    block(base + "_slab", name + " Slab", group, "slab", "A slab of %s." % name,
          "%s Slab is the half-height form of %s." % (name, name), material, slab, base=base, model=base + "_slab",
          properties={"type": ["top", "bottom", "double"]}, shape="vanilla", waterloggable=True, loot="slab",
          tags=[tag], vanilla_tags=["slabs"])


def ring(centre):
    return shaped(["PPP", "PXP", "PPP"], {"P": P, "X": centre}, 8, "building")


family("oiled_deck_planking", "Oiled Deck Planking", "planking", "Warm, oiled deck boards.",
       "Oiled Deck Planking is a warm honey-toned deck board with staggered joints.", WOOD,
       ring("minecraft:honeycomb"), "deck_planking", False)
family("weathered_deck_planking", "Weathered Deck Planking", "planking", "Deck boards silvered by salt and sun.",
       "Weathered Deck Planking is a pale grey deck board, for an old working deck.", dict(WOOD, map_color="STONE"),
       ring("minecraft:light_gray_dye"), "deck_planking", False)
family("dark_deck_planking", "Dark Deck Planking", "planking", "Deck boards sealed with tar.",
       "Dark Deck Planking is a tar-sealed, near-black deck board.", DARK, ring(T), "deck_planking", False)
family("teak_deck_planking", "Teak Deck Planking", "planking", "Golden-brown teak deck boards.",
       "Teak Deck Planking is a golden-brown deck board with fine dark seams, for a yacht's deck.",
       dict(WOOD, map_color="COLOR_ORANGE"), ring("minecraft:brown_dye"), "deck_planking", False)
family("whitewashed_deck_planking", "Whitewashed Deck Planking", "planking", "Deck boards scrubbed and limed white.",
       "Whitewashed Deck Planking is a limed, off-white deck board for a clean bright deck.",
       dict(WOOD, map_color="QUARTZ"), ring("minecraft:bone_meal"), "deck_planking", False)
block("caulked_planks", "Caulked Planks", "planking", "cube", "Pale hull planks with tarred seams.",
      "Caulked Planks are pale hull boards with black tarred seams between them.", dict(WOOD, map_color="SAND"),
      [shapeless([P, P, P, P, R, T], 4, "building")], tags=["deck_planking"], occludes=True)

HULL_COLOURS = [("steel", "Steel", "METAL", None), ("azure", "Azure", "COLOR_LIGHT_BLUE", "minecraft:light_blue_dye"),
                ("white", "White", "SNOW", "minecraft:white_dye"), ("red", "Red", "COLOR_RED", "minecraft:red_dye"),
                ("black", "Black", "COLOR_BLACK", "minecraft:black_dye"),
                ("green", "Green", "COLOR_GREEN", "minecraft:green_dye"),
                ("yellow", "Yellow", "COLOR_YELLOW", "minecraft:yellow_dye")]
for key, label, colour, dye in HULL_COLOURS:
    if dye is None:
        rec = shaped(["III", "ICI", "III"], {"I": I, "C": "#minecraft:coals"}, 16, "building")
        tip, wiki = "Riveted steel plate for a hull.", "Steel Hull Plating is bare riveted steel plate in two strakes."
    else:
        rec = shaped(["HHH", "HXH", "HHH"], {"H": H, "X": dye}, 8, "building")
        tip = "Riveted hull plate painted %s." % label.lower()
        wiki = "%s Hull Plating is Steel Hull Plating painted %s." % (label, label.lower())
    family(key + "_hull_plating", label + " Hull Plating", "hull", tip, wiki, dict(HULL, map_color=colour), rec,
           "hull_plating", True)

family("copper_sheathing", "Copper Sheathing", "hull", "Overlapping copper sheets for a hull's bottom.",
       "Copper Sheathing is a skin of overlapping nailed copper sheets, the classic cladding below a wooden ship's waterline.",
       dict(HULL, sound="COPPER", map_color="COLOR_ORANGE", hardness=3.0, resistance=6.0),
       shaped(["CCC", "CPC", "CCC"], {"C": "minecraft:copper_ingot", "P": P}, 8, "building"), "hull_plating", True)

# ---------------------------------------------------------------------------------------------------------
# 3. Rigging.
# ---------------------------------------------------------------------------------------------------------
block("wooden_mast", "Wooden Mast", "rigging", "pillar", "A banded wooden mast. Place it along any axis.",
      "The Wooden Mast is a round spar ten pixels thick with an iron band, placed along any axis like a log.",
      WOOD, [shaped(["L", "L", "L"], {"L": L}, 3, "building")], properties=AXIS, shape=[[3, 0, 3, 13, 16, 13]],
      waterloggable=True, tags=["masts"])
block("steel_mast", "Steel Mast", "rigging", "pillar", "A white-painted steel mast with an azure band.",
      "The Steel Mast is the metal counterpart of the Wooden Mast, painted white with an azure band.",
      STEEL, [shaped(["H", "H", "H"], {"H": H}, 3, "building")], properties=AXIS, shape=[[3, 0, 3, 13, 16, 13]],
      waterloggable=True, tags=["masts"])
block("spar", "Spar", "rigging", "pillar", "A thin wooden yard for hanging sails.",
      "The Spar is a six-pixel wooden yard, placed along any axis; sails hang well beneath it.",
      WOOD, [shaped(["MM"], {"M": "neroships:wooden_mast"}, 4, "building")], properties=AXIS,
      shape=[[5, 0, 5, 11, 16, 11]], waterloggable=True, tags=["masts"])
block("sail", "Sail", "rigging", "dyeable_panel", "A canvas panel. Use it to furl or unfurl; use a dye to colour it.",
      "The Sail is a thin canvas panel in sixteen colours: use it to furl or unfurl it, and use any dye on it to recolour it.",
      CLOTH, [shaped(["RCR", "CCC", "RCR"], {"R": R, "C": C}, 6, "misc")],
      properties={"axis": ["x", "z"], "furled": ["true", "false"], "color": DYE_NAMES},
      shape=[[0, 0, 7, 16, 16, 9]], waterloggable=False, tags=["sails"], render_layer="solid",
      item_model="generated", item_texture="item/sail", traits=["dyeable", "toggle"],
      behaviour="axis is the horizontal axis the panel spans (x: panel runs east-west). Placement: axis from the "
                "player's facing, color=white, furled=false. Empty-hand use toggles furled (and, suggested, every "
                "connected sail of the same axis in the column). A dye item sets color (consume one outside "
                "creative). furled shape: [0,11,5.5,16,16,10.5], no collision when furled. Drops a plain sail. "
                "Flammable like wool.")
block("flagpole", "Flagpole", "rigging", "plain", "A slim white pole for pennants.",
      "The Flagpole is a two-pixel white pole that stacks; hang a Pennant from its side.",
      STEEL, [shaped(["B", "S", "S"], {"B": B, "S": S}, 2, "misc")], shape=[[7, 0, 7, 9, 16, 9]],
      waterloggable=True, tags=["masts"])
block("pennant", "Pennant", "rigging", "dyeable_wall", "A swallowtail flag. Use a dye to colour it.",
      "The Pennant is a swallowtail flag in sixteen colours that flies from the side of a mast, flagpole or wall; use any dye on it to recolour it.",
      CLOTH, [shapeless([C, R, S], 2, "misc")],
      properties={"facing": FACING["facing"], "color": DYE_NAMES}, shape=[[7, 4, 0, 9, 14, 16]],
      facing_rule="wall", render_layer="cutout", tags=["sails"], item_model="generated",
      item_texture="block/pennant_white", traits=["dyeable", "no_collision", "needs_support"],
      behaviour="facing is the way the flag flies; it needs any block behind it (opposite of facing) and breaks "
                "without one. No collision. A dye item sets color. The model's two ties reach 7 pixels into the "
                "supporting cell, so they meet a flagpole or mast. Drops a plain pennant.")
block("rope_ladder", "Rope Ladder", "rigging", "ladder", "A climbable rope ladder.",
      "The Rope Ladder climbs like a ladder and suits a ship's side or a mast.",
      ROPE, [shaped(["R R", "SSS", "R R"], {"R": R, "S": S}, 6, "misc")], properties=FACING,
      shape="vanilla", waterloggable=True, render_layer="cutout", vanilla_tags=["climbable"], tags=["deck_fittings"],
      item_model="generated", item_texture="block/rope_ladder", traits=["climbable"],
      behaviour="Vanilla LadderBlock. Suggested later: hangs without a wall while a rope ladder is above it.")

block("steel_spar", "Steel Spar", "rigging", "pillar", "A thin steel yard. Place it along any axis.",
      "The Steel Spar is a six-pixel white steel yard with an azure band, the metal counterpart of the Spar.",
      STEEL, [shaped(["MM"], {"M": "neroships:steel_mast"}, 4, "building")], properties=AXIS,
      shape=[[5, 0, 5, 11, 16, 11]], waterloggable=True, tags=["masts"])
block("crows_nest", "Crow's Nest", "rigging", "plain", "A lookout basket for the top of a mast.",
      "The Crow's Nest is a railed lookout basket with a mast stub through its floor; set it on top of a mast and stand in it.",
      WOOD, [shaped(["R R", "D D", "DMD"], {"R": R, "D": D, "M": "neroships:wooden_mast"})],
      shape=[[0, 0, 0, 16, 2, 16], [0, 2, 0, 16, 12, 1], [0, 2, 15, 16, 12, 16], [0, 2, 1, 1, 12, 15],
             [15, 2, 1, 16, 12, 15]],
      waterloggable=True, tags=["masts"],
      behaviour="Plain block. Collision is the floor plus four 1-pixel walls 12 pixels high, so a player stands "
                "inside it; the outline may be the full box up to y=12.")
block("shrouds", "Shrouds", "rigging", "ladder", "A climbable net of tarred rope.",
      "Shrouds are a climbable net of tarred rope with rope rungs, for the side of a mast or hull.",
      ROPE, [shaped(["RRR", "RRR"], {"R": R}, 6, "misc")], properties=FACING,
      shape="vanilla", waterloggable=True, render_layer="cutout", vanilla_tags=["climbable"], tags=["deck_fittings"],
      item_model="generated", item_texture="block/shrouds", traits=["climbable"],
      behaviour="Vanilla LadderBlock, like rope_ladder.")
block("signal_flag_line", "Signal Flag Line", "rigging", "dyeable_wall",
      "A string of signal flags for a wall or rail. Use a dye to colour it.",
      "The Signal Flag Line is a string of small flags, alternately dyed and white, that hangs flat along a wall, rail or mast; use any dye on it to recolour it.",
      CLOTH, [shapeless([C, R, R], 3, "misc")],
      properties={"facing": FACING["facing"], "color": DYE_NAMES}, shape=[[0, 8, 14, 16, 16, 16]],
      facing_rule="wall", render_layer="cutout", tags=["sails"], item_model="generated",
      item_texture="block/signal_flag_line_white", model_prefix="signal_flag_line", model="signal_flag_line_white",
      traits=["dyeable", "no_collision", "needs_support"],
      behaviour="Same class and rules as pennant (facing points away from the supporting block behind it; no "
                "collision; a dye sets color). Unlike the pennant its flags lie flat against the support, in the "
                "2 pixels nearest it. Drops a plain signal_flag_line.")

# ---------------------------------------------------------------------------------------------------------
# 4. Access: railings, portholes, gangway, hatch, door.
# ---------------------------------------------------------------------------------------------------------
for key, label, material, rec in (
        ("wooden", "Wooden", WOOD, shaped(["PPP", "S S"], {"P": P, "S": S}, 6, "misc")),
        ("brass", "Brass", BRASS, shaped(["BBB", "S S"], {"B": B, "S": S}, 6, "misc")),
        ("steel", "Steel", STEEL, shaped(["III", "N N"], {"I": I, "N": N}, 8, "misc"))):
    block(key + "_deck_railing", label + " Deck Railing", "access", "pane", "A %s railing that joins its neighbours." % key,
          "The %s Deck Railing is a post-and-rail guard that connects like a glass pane." % label, material, [rec],
          properties={d: ["true", "false"] for d in ("north", "east", "south", "west")}, shape="vanilla",
          waterloggable=True, tags=["railings"], model=key + "_deck_railing_inventory",
          behaviour="Vanilla IronBarsBlock (pane) connection rules. Blockstate is multipart: post always, one arm per true side.")
block("rope_fence", "Rope Fence", "access", "pane", "Posts strung with two ropes.",
      "The Rope Fence is a row of wooden posts with two ropes between them; it connects like a glass pane.",
      WOOD, [shaped(["SRS", "SRS"], {"S": S, "R": R}, 6, "misc")],
      properties={d: ["true", "false"] for d in ("north", "east", "south", "west")}, shape="vanilla",
      waterloggable=True, tags=["railings"], model="rope_fence_inventory",
      behaviour="Vanilla IronBarsBlock (pane) connection rules, like the deck railings.")
for key, label, material, frame in (("brass", "Brass", BRASS, B), ("steel", "Steel", HULL, H), ("wooden", "Wooden", WOOD, P)):
    block(key + "_porthole", label + " Porthole", "access", "glass_cube", "A round window set in %s." % {"wooden": "wood"}.get(key, key),
          "The %s Porthole is a full hull block with a round glass window through it." % label,
          dict(material, sound="GLASS" if key == "wooden" else material["sound"]),
          [shaped([" F ", "FGF", " F "], {"F": frame, "G": G}, 2, "building")],
          render_layer="translucent", tags=["portholes"],
          behaviour="Full cube, TransparentBlock-style: no occlusion, lets light through, hides the faces between two portholes.")
block("gangway", "Gangway", "access", "floor_axis", "A walkable plank with side lips, for boarding.",
      "The Gangway is a low boarding plank with raised edges; lay several in a row from pier to deck.",
      WOOD, [shaped(["DDD", "R R"], {"D": D, "R": R}, 3, "misc")], properties={"axis": ["x", "z"]},
      shape=[[0, 0, 0, 16, 2, 16]], waterloggable=True, tags=["deck_fittings"],
      behaviour="axis is the walking direction, from the player's facing. Collision is the 2-pixel deck only. "
                "Extending (use to push the next plank out) is a later feature.")
block("deck_hatch", "Deck Hatch", "access", "trapdoor", "A grated hatch for the deck.",
      "The Deck Hatch is a wooden grating that opens like a trapdoor.",
      WOOD, [shaped(["DDD", "DBD"], {"D": D, "B": B}, 2, "redstone")],
      properties={"facing": FACING["facing"], "half": ["top", "bottom"], "open": ["true", "false"]},
      shape="vanilla", waterloggable=True, render_layer="cutout", vanilla_tags=["trapdoors"], tags=["deck_fittings"],
      model="deck_hatch_bottom", behaviour="Vanilla TrapDoorBlock with a wooden BlockSetType (opens by hand).")
block("ships_door", "Ship's Door", "access", "door", "A mahogany cabin door with a porthole.",
      "The Ship's Door is a mahogany cabin door with a brass-rimmed porthole and a brass kick plate.",
      WOOD, [shaped(["DD", "DD", "DD"], {"D": D}, 3, "redstone")],
      properties={"facing": FACING["facing"], "half": ["upper", "lower"], "hinge": ["left", "right"], "open": ["true", "false"]},
      shape="vanilla", render_layer="cutout", loot="door", vanilla_tags=["doors"], tags=["deck_fittings"],
      item_model="generated", item_texture="item/ships_door",
      behaviour="Vanilla DoorBlock with a wooden BlockSetType (opens by hand).")

block("chain_railing", "Chain Railing", "access", "pane", "Iron stanchions hung with chain.",
      "The Chain Railing is a row of iron stanchions with two chains between them; it connects like a glass pane.",
      dict(STEEL, sound="CHAIN"), [shaped(["NNN", "I I"], {"N": N, "I": I}, 6, "misc")],
      properties={d: ["true", "false"] for d in ("north", "east", "south", "west")}, shape="vanilla",
      waterloggable=True, tags=["railings"], model="chain_railing_inventory",
      behaviour="Vanilla IronBarsBlock (pane) connection rules, like the deck railings.")
block("steel_deck_hatch", "Steel Deck Hatch", "access", "trapdoor", "A watertight steel hatch with a wheel.",
      "The Steel Deck Hatch is a solid steel hatch with a locking wheel that opens like a trapdoor; shut, it keeps water out of a hull.",
      STEEL, [shaped(["HHH", "HBH"], {"H": H, "B": B}, 2, "redstone")],
      properties={"facing": FACING["facing"], "half": ["top", "bottom"], "open": ["true", "false"]},
      shape="vanilla", waterloggable=True, render_layer="cutout", vanilla_tags=["trapdoors"], tags=["deck_fittings"],
      model="steel_deck_hatch_bottom",
      behaviour="Vanilla TrapDoorBlock that opens by hand (a BlockSetType with canOpenByHand, metal sounds; "
                "BlockSetType.COPPER where it exists, else a wooden set type). It is in the block tag "
                "neroships:watertight, so a shut hatch keeps water out.")
block("steel_ships_door", "Steel Ship's Door", "access", "door", "A steel bulkhead door with a porthole.",
      "The Steel Ship's Door is a white steel bulkhead door with a round porthole, a locking wheel and dog levers.",
      STEEL, [shaped(["HH", "HH", "HH"], {"H": H}, 3, "redstone")],
      properties={"facing": FACING["facing"], "half": ["upper", "lower"], "hinge": ["left", "right"], "open": ["true", "false"]},
      shape="vanilla", render_layer="cutout", loot="door", vanilla_tags=["doors"], tags=["deck_fittings"],
      item_model="generated", item_texture="item/steel_ships_door",
      behaviour="Vanilla DoorBlock that opens by hand (a BlockSetType with canOpenByHand, metal sounds; "
                "BlockSetType.COPPER where it exists, else a wooden set type).")
block("ships_ladder", "Ship's Ladder", "access", "ladder", "A climbable steel ladder.",
      "The Ship's Ladder is a steel ladder with round rungs, for bulkheads, funnels and steel masts.",
      STEEL, [shaped(["N N", "NNN", "N N"], {"N": N}, 4, "misc")], properties=FACING,
      shape="vanilla", waterloggable=True, render_layer="cutout", vanilla_tags=["climbable"], tags=["deck_fittings"],
      item_model="generated", item_texture="block/ships_ladder", traits=["climbable"],
      behaviour="Vanilla LadderBlock, like rope_ladder.")

# ---------------------------------------------------------------------------------------------------------
# 5. Deck fittings.
# ---------------------------------------------------------------------------------------------------------
block("anchor", "Anchor", "deck_fittings", "face_attached", "An iron anchor. Use it aboard to drop or weigh anchor.",
      "The Anchor lies flat on a deck or hangs against a wall; used aboard a launched ship by its owner or a captain, it drops or weighs the anchor.",
      dict(STEEL, sound="CHAIN"), [shaped([" R ", " I ", "III"], {"R": R, "I": I})],
      properties={"face": ["floor", "wall", "ceiling"], "facing": FACING["facing"]}, shape=[[1, 0, 1, 15, 2, 16]],
      waterloggable=True, tags=["deck_fittings"], item_model="generated", item_texture="item/anchor",
      traits=["no_collision", "anchor_point"], highlight="machines",
      behaviour="Vanilla FaceAttachedHorizontalDirectionalBlock placement (face + facing). Shape is the 2-pixel slab "
                "against the attached face. anchor_point: used aboard an afloat ship it drops or weighs the anchor, "
                "exactly like the capstan (ShipHelm, behind mayPilot); on land it does nothing.")
block("capstan", "Capstan", "deck_fittings", "plain", "A winding drum. Use it aboard to drop or weigh the anchor.",
      "The Capstan is a rope-wound drum with four bars; used aboard a launched ship by its owner or a captain, it drops or weighs the anchor.",
      WOOD, [shaped(["SMS", "RMR", "DDD"], {"S": S, "M": "neroships:wooden_mast", "R": R, "D": D})],
      shape=[[2, 0, 2, 14, 15, 14]], waterloggable=True, tags=["deck_fittings"], highlight="machines")
block("ships_bell", "Ship's Bell", "deck_fittings", "horizontal", "Use it to ring the bell.",
      "The Ship's Bell hangs in a wooden frame and rings when used.",
      BRASS, [shaped([" R ", "BBB", "BGB"], {"R": R, "B": B, "G": "minecraft:gold_nugget"})],
      properties=FACING, facing_rule="player", shape=[[1, 0, 5, 15, 16, 11]], waterloggable=True, tags=["deck_fittings"],
      highlight="machines", traits=["rings_on_use"],
      behaviour="On use: play minecraft:block.bell.use at the block (works afloat) with a 10-tick cooldown; a redstone pulse rings it too.")
block("binnacle", "Binnacle", "deck_fittings", "horizontal", "A compass housing. Shows the ship's heading.",
      "The Binnacle is a brass compass housing; used aboard, it tells you the ship's heading.",
      BRASS, [shaped([" G ", "BKB", " P "], {"G": G, "B": B, "K": K, "P": P})],
      properties=FACING, facing_rule="player", shape=[[4, 0, 4, 12, 13, 12]], waterloggable=True, tags=["deck_fittings"],
      highlight="machines", traits=["shows_heading"],
      behaviour="On use aboard an afloat ship: overlay message with the ship's heading (compass point and degrees, "
                "no coordinates). On land: the player's own facing. No block entity.")
block("depth_sounder", "Depth Sounder", "deck_fittings", "horizontal", "Reads the water depth under the keel.",
      "The Depth Sounder reads how many blocks of water lie under the ship when used.",
      STEEL, [shaped(["BGB", "IXI", " R "], {"B": B, "G": G, "I": I, "X": "minecraft:redstone", "R": R})],
      properties=FACING, facing_rule="player", shape=[[3, 0, 4, 13, 11, 12]], light=3, waterloggable=True,
      tags=["deck_fittings"], highlight="machines", traits=["shows_depth"],
      behaviour="On use: overlay message with the water depth below the block (aboard: below the ship's lowest "
                "layer, the same probe MoveRule uses; loaded chunks only). No coordinates. No block entity.")
block("chart_table", "Chart Table", "deck_fittings", "horizontal", "A navigator's table. Use it aboard to read the ship's name and size, or a starship's Star Chart.",
      "The Chart Table is a navigator's table with a chart, a course line and dividers on top; used aboard, it reads out the ship's name, size and block count. On a ship with a [Star Drive](#star-drive) it opens the [Star Chart](Starships.md#reading-the-star-chart) for her owner, captains and crew.",
      WOOD, [shaped(["CMC", "D D", "D D"], {"C": C, "M": "minecraft:map", "D": D})],
      properties=FACING, facing_rule="player", shape=[[0, 0, 0, 16, 14, 16]], waterloggable=True, tags=["deck_fittings"],
      behaviour="Decorative. A later phase may open the ship's own map from it.")
block("ticket_box", "Ticket Box", "deck_fittings", "horizontal", "Aboard a ferry: use it twice to take a ticket to the next stop.",
      "The Ticket Box sells passage on a ship run as a ferry: used aboard, it shows the next stop and the fare, and used again it gives a ticket. The fare is paid on arrival.",
      WOOD, [shaped(["BPB", "DGD", " S "], {"B": B, "P": "minecraft:paper", "D": D, "G": G, "S": S})],
      properties=FACING, facing_rule="player", shape=[[3, 0, 3, 13, 15, 13]], waterloggable=True,
      tags=["deck_fittings"], highlight="machines",
      behaviour="On use aboard an afloat ship: the ferry's next stop and fare, then a ticket (server.Ferries). On "
                "land: a notice. No block entity; it holds no credits.")
block("captains_chair", "Captain's Chair", "deck_fittings", "horizontal", "Use it to sit down.",
      "The Captain's Chair is a mahogany armchair with an azure cushion; use it to sit, on land or aboard a ship, moored or afloat.",
      WOOD, [shaped(["D  ", "DCD", "S S"], {"D": D, "C": C, "S": S})],
      properties=FACING, facing_rule="player", shape=[[2, 0, 3, 14, 8, 13], [3, 8, 11, 13, 16, 13]],
      waterloggable=True, tags=["deck_fittings", "seats"], traits=["seat"],
      behaviour="Seat: facing is the way the sitter looks. Seat height 8 pixels. Works aboard a ship afloat: the "
                "seat entity is carried with the ship.")
block("deck_bench", "Deck Bench", "deck_fittings", "horizontal", "A slatted bench. Use it to sit down.",
      "The Deck Bench is a wooden bench on iron legs that joins end to end; use it to sit, on land or aboard a ship, moored or afloat.",
      WOOD, [shaped(["DDD", "S S"], {"D": D, "S": S}, 2)],
      properties=FACING, facing_rule="player", shape=[[0, 0, 3, 16, 8, 12], [0, 8, 12, 16, 15, 13]],
      waterloggable=True, tags=["deck_fittings", "seats"], traits=["seat"],
      behaviour="Seat, like captains_chair. Seat height 8 pixels.")
block("hammock", "Hammock", "deck_fittings", "two_cell", "A canvas hammock, two blocks long. Sleep in it.",
      "The Hammock is a canvas bed slung across two blocks; it works as a bed on land and on a moored ship, and you can sleep in it aboard a ship under way.",
      CLOTH, [shaped(["R R", "CCC"], {"R": R, "C": C})],
      properties={"facing": FACING["facing"], "part": ["head", "foot"]}, shape=[[2, 4, 0, 14, 10, 16]],
      loot="two_cell", tags=["deck_fittings", "seats"], item_model="generated", item_texture="item/hammock",
      stack_size=1, traits=["bed"],
      behaviour="Bed-like pair: facing points from the foot cell to the head cell (vanilla BedBlock layout, "
                "properties facing + part; add occupied if you extend BedBlock). Only the head part drops the item. "
                "Aboard an afloat ship sleeping works, but the respawn point is not set (server.HammockSleep).")
block("cargo_crate", "Cargo Crate", "deck_fittings", "cube", "Holds 27 stacks.",
      "The Cargo Crate is a braced pine crate with 27 slots, like a chest that stacks and needs no room to open.",
      WOOD, [shaped(["PRP", "P P", "PRP"], {"P": P, "R": R})],
      block_entity="container_27", occludes=True, tags=["deck_fittings", "containers"], model="cargo_crate",
      highlight="machines", traits=["container"],
      behaviour="27-slot container (chest menu, 3 rows). Opens through MenuOpener; drops its contents when broken; comparator output.")
block("cargo_barrel_rack", "Cargo Barrel Rack", "deck_fittings", "horizontal", "Three lashed barrels. Holds 27 stacks.",
      "The Cargo Barrel Rack is three barrels lashed on a cradle, with 27 slots between them.",
      WOOD, [shaped(["AA", "DD"], {"A": "minecraft:barrel", "D": D})],
      properties=FACING, facing_rule="player", shape=[[0, 0, 1, 16, 15, 15]], block_entity="container_27",
      tags=["deck_fittings", "containers"], highlight="machines", traits=["container"],
      behaviour="27-slot container, same block entity type as cargo_crate.")
block("ships_lantern", "Ship's Lantern", "deck_fittings", "lantern", "A bright brass lantern. Stands or hangs.",
      "The Ship's Lantern is a brass lantern of light level 15 that stands on a surface or hangs beneath one.",
      dict(BRASS, sound="LANTERN"), [shaped([" B ", "BTB", " B "], {"B": B, "T": TORCH})],
      properties={"hanging": ["true", "false"]}, light=15, shape=[[5, 0, 5, 11, 10, 11]], waterloggable=True,
      tags=["deck_fittings", "lights"], item_model="generated", item_texture="item/ships_lantern",
      behaviour="Vanilla LanternBlock. Hanging shape is the same box raised 3 pixels plus the chain to the ceiling.")
block("signal_lamp", "Signal Lamp", "deck_fittings", "toggle_light", "Use it to switch the lamp on or off.",
      "The Signal Lamp is a shuttered steel lamp: use it, or power it, to switch its light on and off.",
      STEEL, [shaped(["BGB", "GTG", "BXB"], {"B": B, "G": G, "T": TORCH, "X": "minecraft:redstone"})],
      properties={"facing": FACING["facing"], "lit": ["true", "false"]}, light={"lit=true": 15},
      facing_rule="player", shape=[[4, 0, 3, 12, 14, 12]], waterloggable=True, tags=["deck_fittings", "lights"],
      highlight="machines", traits=["toggle"],
      behaviour="Use toggles lit (click sound); a redstone signal also sets lit. The lens is on the facing side.")

block("deck_chair", "Deck Chair", "deck_fittings", "horizontal", "A folding canvas chair. Use it to sit down.",
      "The Deck Chair is a folding wooden frame with a striped canvas sling; use it to sit, on land or aboard a ship, moored or afloat.",
      WOOD, [shaped(["S  ", "SCS", "S S"], {"S": S, "C": C})],
      properties=FACING, facing_rule="player", shape=[[2, 0, 1, 14, 6, 14], [2, 6, 10, 14, 15, 15]],
      waterloggable=True, tags=["deck_fittings", "seats"], traits=["seat"],
      behaviour="Seat, like captains_chair. Seat height 6 pixels.")
block("mess_table", "Mess Table", "deck_fittings", "plain", "A trestle table with a raised rim.",
      "The Mess Table is a trestle table whose raised rim keeps plates aboard in a swell.",
      WOOD, [shaped(["DDD", "S S", "S S"], {"D": D, "S": S}, 2)],
      shape=[[0, 11, 0, 16, 14, 16], [1, 0, 2, 15, 11, 14]], waterloggable=True, tags=["deck_fittings"])
block("sea_chest", "Sea Chest", "deck_fittings", "horizontal", "A brass-bound chest. Holds 27 stacks.",
      "The Sea Chest is a brass-bound mahogany chest with rope handles and 27 slots.",
      WOOD, [shaped(["DBD", "D D", "DDD"], {"D": D, "B": B})],
      properties=FACING, facing_rule="player", shape=[[1, 0, 2, 15, 12, 14]], block_entity="container_27",
      waterloggable=True, tags=["deck_fittings", "containers"], highlight="machines", traits=["container"],
      behaviour="27-slot container, same block entity type as cargo_crate (CargoRackBlock rules: facing toward "
                "the placer, opens through MenuOpener, drops its contents, comparator output). The lock is on "
                "the facing side.")
block("searchlight", "Searchlight", "deck_fittings", "toggle_light", "A big deck lamp. Use or power it to switch it.",
      "The Searchlight is a drum lamp in a steel yoke with a glass lens: use it, or power it, to switch its light on and off.",
      STEEL, [shaped(["IGI", "GXG", "IRI"], {"I": I, "G": G, "X": "neroships:ships_lantern", "R": "minecraft:redstone"})],
      properties={"facing": FACING["facing"], "lit": ["true", "false"]}, light={"lit=true": 15},
      facing_rule="player", shape=[[2, 0, 2, 14, 15, 14]], waterloggable=True, tags=["deck_fittings", "lights"],
      highlight="machines", traits=["toggle"],
      behaviour="Same class and rules as signal_lamp. The lens is on the facing side.")
block("deck_winch", "Deck Winch", "deck_fittings", "horizontal", "A hand winch wound with rope.",
      "The Deck Winch is a rope drum between two steel cheeks with a crank handle, for the look of a working deck.",
      STEEL, [shaped(["IRI", "ISI", "HHH"], {"I": I, "R": R, "S": S, "H": H})],
      properties=FACING, facing_rule="player", shape=[[1, 0, 3, 15, 11, 13]], waterloggable=True,
      tags=["deck_fittings"], behaviour="Decorative.")
block("ventilator_cowl", "Ventilator Cowl", "deck_fittings", "horizontal", "A deck ventilator with a red mouth.",
      "The Ventilator Cowl is a white deck ventilator whose trumpet mouth, painted red inside, faces the way you place it.",
      STEEL, [shaped(["HH ", "HX ", " H "], {"H": H, "X": "minecraft:red_dye"}, 2)],
      properties=FACING, facing_rule="player", shape=[[4, 0, 4, 12, 16, 12], [3, 7, 0, 13, 16, 4]],
      waterloggable=True, tags=["deck_fittings"], behaviour="Decorative. The mouth is on the facing side.")
block("signal_cannon", "Signal Cannon", "deck_fittings", "horizontal", "Use it with gunpowder to fire a salute.",
      "The Signal Cannon is a small iron gun on a wooden carriage; use it with gunpowder in hand to fire a blank with a bang and a puff of smoke. It harms nothing.",
      STEEL, [shaped(["  I", "III", "D D"], {"I": "minecraft:iron_block", "D": D})],
      properties=FACING, facing_rule="player", shape=[[3, 0, 1, 13, 9, 15]], waterloggable=True,
      tags=["deck_fittings"], highlight="machines", traits=["signal_cannon"],
      behaviour="On use with minecraft:gunpowder in the used hand: consume one outside creative, play an "
                "explosion-like sound (minecraft:entity.generic.explode, low volume pitch ~1.4) and spawn smoke "
                "particles at the muzzle (the facing side, 3 pixels beyond the block, y 7.5/16), 40-tick "
                "cooldown per block. Without gunpowder: an overlay hint. No projectile, no damage, no block "
                "change. Aboard a ship the sound and smoke play at the ship's world position.")
block("deck_cannon", "Deck Cannon", "deck_fittings", "horizontal", "Load it with a shot, then use it to fire.",
      "The Deck Cannon is a heavy iron gun on an oak truck carriage; load it with round, chain or grapple shot and it fires where you look, over the side it faces.",
      STEEL, [shaped(["  H", "HHH", "BDB"], {"H": "minecraft:iron_block", "B": B, "D": D})],
      properties={"facing": FACING["facing"], "loaded": ["none", "round", "chain", "grapple"]}, facing_rule="player",
      shape=[[2, 0, 0, 14, 13, 16]], waterloggable=True, tags=["deck_fittings"], highlight="machines",
      traits=["deck_cannon"],
      behaviour="Using it with a shot loads it (one shot, taken outside creative); using it loaded fires along the "
                "player's look, within 35 degrees of the facing side and -10 to +35 degrees up. A rising redstone edge "
                "fires it straight ahead. It rests 80 ticks, then a gun aboard a ship takes the same shot again from "
                "the ship's cargo holds. Shots never break blocks of the world.")
block("salvage_winch", "Salvage Winch", "deck_fittings", "horizontal", "Brings up goods from wrecks below.",
      "The Salvage Winch lowers a hook over the side and brings up, item by item, what lies in sunken ships and in wrecks nobody has opened yet.",
      STEEL, [shaped(["IIR", "IBR", "LHL"], {"I": I, "R": R, "B": B, "L": L, "H": "minecraft:hopper"})],
      properties=FACING, facing_rule="player", shape=[[1, 0, 1, 15, 4, 15], [4, 4, 4, 12, 16, 12]], waterloggable=True,
      tags=["deck_fittings"], highlight="machines", traits=["winch"], block_entity="salvage_winch",
      behaviour="Block entity 'salvage_winch' with nine slots. Aboard a ship at rest, or on land, it looks for a wreck "
                "within 8 blocks and 48 down, in loaded chunks only, and moves one stack every 40 ticks. Never a "
                "container a player owns: only beaten ships' holds and chests whose loot nobody has rolled.")
block("fog_horn", "Fog Horn", "deck_fittings", "horizontal", "Use it to sound the horn.",
      "The Fog Horn is a brass trumpet on a bracket; use it, or power it, to sound a long low note.",
      BRASS, [shaped(["BB ", "BBG", " S "], {"B": B, "G": "minecraft:copper_block", "S": S})],
      properties=FACING, facing_rule="player", shape=[[4, 0, 0, 12, 13, 16]], waterloggable=True,
      tags=["deck_fittings"], highlight="machines", traits=["fog_horn"],
      behaviour="On use: play a low horn (a goat horn sound event, e.g. the first of "
                "SoundEvents.GOAT_HORN_SOUND_VARIANTS, pitch ~0.6; a note-block didgeridoo below 1.19 is not "
                "needed) at the block, 60-tick cooldown; a rising redstone edge sounds it too. Works afloat "
                "(sound at the ship's world position). The bell mouth is on the facing side.")
block("lift_drive", "Lift Drive", "deck_fittings", "horizontal",
      "Makes a ship an airship. Feed it coal or Neroland energy.",
      "The Lift Drive is a steel cage around a glowing core; aboard a ship it burns energy to hold her in the air.",
      STEEL, [shaped(["HPH", "UFU", "HPH"], {"H": H, "P": "neroships:propeller", "U": "minecraft:copper_block",
                                             "F": "minecraft:blast_furnace"})],
      properties=FACING, facing_rule="player", shape=[[1, 0, 1, 15, 16, 15]], light=7, waterloggable=True,
      tags=["deck_fittings"], highlight="machines", traits=["lift"], block_entity="lift",
      behaviour="Block entity 'lift' (Core energy buffer). Use with an item of neroships:lift_fuel to add energy, "
                "empty-handed to read its charge and what it lifts. Aboard an afloat ship every drive holds up "
                "liftPerDrive tonnes while it has energy; the gauge is on the facing side.")
block("star_drive", "Star Drive", "deck_fittings", "horizontal",
      "Takes an airship to another world. Feed it coal or Neroland energy.",
      "The Star Drive is a violet star held in brass rings; aboard an airship at the top of the sky it opens the way "
      "to another world.",
      STEEL, [shaped(["SVS", "HLH", "SVS"], {"H": H, "L": "neroships:lift_drive",
                                             "S": "nerolandcore:starsteel_ingot", "V": "nerolandcore:void_crystal"})],
      properties=FACING, facing_rule="player", shape=[[1, 0, 1, 15, 16, 15]], light=10, waterloggable=True,
      tags=["deck_fittings"], highlight="machines", traits=["star"], block_entity="star",
      behaviour="Block entity 'star' (Core energy buffer). Use with an item of neroships:lift_fuel to add energy, "
                "empty-handed to read its charge and what a journey takes. Aboard an airship the Star Chart "
                "shows the worlds it reaches; the gauge is on the facing side.")

# ---------------------------------------------------------------------------------------------------------
# 6. Decoration.
# ---------------------------------------------------------------------------------------------------------
for key, label, extra, desc in (("seabird", "Seabird", "minecraft:feather", "a white seabird with a brass beak"),
                                ("serpent", "Serpent", "minecraft:kelp", "a sea serpent with glowing azure eyes"),
                                ("dolphin", "Dolphin", "minecraft:prismarine_shard", "a leaping grey dolphin with a pale belly"),
                                ("lion", "Lion", "minecraft:gold_nugget", "a gilded lion with a full mane and one raised paw")):
    block(key + "_figurehead", label + " Figurehead", "decor", "horizontal", "A carved %s for the bow." % key,
          "The %s Figurehead is %s, mounted on the bow and looking ahead." % (label, desc),
          WOOD, [shaped(["XL ", "LLL", " L "], {"X": extra, "L": L})],
          properties=FACING, facing_rule="wall", shape=[[4, 0, 0, 12, 16, 16]], waterloggable=True,
          tags=["figureheads"], traits=["needs_support"],
          behaviour="facing is the way it looks; it is placed on the side of a block and needs that block behind it.")
block("tidewyrm_figurehead", "Tidewyrm Figurehead", "decor", "horizontal", "Carved round a scale of the Tidewyrm.",
      "The Tidewyrm Figurehead is the horned head of the great sea wyrm with its jaws wide open, for a ship that has beaten one.",
      WOOD, [shaped(["XX ", "LLL", " L "], {"X": "neroships:wyrmscale", "L": L})],
      properties=FACING, facing_rule="wall", shape=[[2, 0, 0, 14, 16, 16]], waterloggable=True,
      tags=["figureheads"], traits=["needs_support"],
      behaviour="facing is the way it looks; it is placed on the side of a block and needs that block behind it.")
block("propeller", "Propeller", "decor", "horizontal", "A brass four-blade propeller.",
      "The Propeller is a brass four-blade screw on a shaft, mounted on the stern; aboard a ship that is under way it spins.",
      BRASS, [shaped([" I ", "IBI", " I "], {"I": I, "B": B})],
      properties={"facing": FACING["facing"], "frame": ["0", "1", "2", "3"]}, facing_rule="wall",
      shape=[[0, 0, 3, 16, 16, 8], [7, 7, 8, 9, 9, 16]], waterloggable=True,
      tags=["deck_fittings"], traits=["needs_support", "spins"],
      behaviour="facing is the way the hub points (away from the block it is mounted on). frame (integer 0..3, "
                "default 0) turns the blades 0, 22.5, 45 and 67.5 degrees about the shaft. The world only ever "
                "holds frame 0; the client draws a propeller aboard a ship that is under way with the frame "
                "swapped by time, so it spins without a block update.")
block("funnel", "Funnel", "decor", "plain", "A ship's funnel. Stacks; smokes when powered or under way.",
      "The Funnel is a black smokestack section with an azure band; stack sections for height. It smokes while powered, and aboard a ship that is under way.",
      HULL | {"map_color": "COLOR_BLACK"}, [shaped(["H H", "H H", "HFH"], {"H": H, "F": "minecraft:furnace"}, 2)],
      shape=[[2, 0, 2, 14, 16, 14]], tags=["deck_fittings"],
      behaviour="Decorative. Smoke particles from the top section while the ship is under way are a later feature.")
block("life_ring", "Life Ring", "decor", "face_attached", "A red and white life ring for a wall or deck.",
      "The Life Ring is a red and white ring with a grab rope that hangs on a wall or lies on a deck.",
      CLOTH, [shaped(["CRC", "R R", "CRC"], {"C": C, "R": R}, 2, "misc")],
      properties={"face": ["floor", "wall", "ceiling"], "facing": FACING["facing"]}, shape=[[2, 0, 2, 14, 3, 14]],
      waterloggable=True, render_layer="cutout", tags=["deck_fittings"], item_model="generated",
      item_texture="block/life_ring", traits=["no_collision"])
block("fender", "Fender", "decor", "horizontal", "A rope-netted bumper for a hull's side.",
      "The Fender is a rope-netted bumper that hangs on a hull's side to keep it off the pier.",
      dict(CLOTH, map_color="COLOR_BLACK"), [shaped(["R", "C", "C"], {"R": R, "C": C}, 2, "misc")],
      properties=FACING, facing_rule="wall", shape=[[5, 1, 11, 11, 16, 16]], waterloggable=True,
      tags=["deck_fittings"], traits=["needs_support"],
      behaviour="Hangs on the side of the block behind it (opposite of facing).")
block("ship_plaque", "Ship Plaque", "decor", "face_attached", "A brass name plate. Shows the ship's name aboard.",
      "The Ship Plaque is a small brass name plate for a wall or deck. Aboard a ship it shows the ship's name; on land, use it with a renamed item or a Name Tag to copy that name onto it.",
      BRASS, [shaped(["BB"], {"B": B}, 2, "misc")],
      properties={"face": ["floor", "wall", "ceiling"], "facing": FACING["facing"]}, shape=[[3, 0, 5, 13, 1, 11]],
      waterloggable=True, render_layer="cutout", tags=["deck_fittings"], item_model="generated",
      item_texture="block/ship_plaque", traits=["no_collision", "nameplate"], block_entity="nameplate",
      behaviour="Block entity 'nameplate' (shared with pier_nameboard): one stored line, cleaned with "
                "ShipNames.clean, at most 24 characters, drawn by a block-entity renderer on the plate. Aboard an "
                "afloat ship it shows that ship's name and stores nothing; elsewhere, use with a renamed item or a "
                "Name Tag copies the item's name (nothing consumed), sneak-use with an empty hand clears it. Text "
                "box: tools/content/README.md, 'Nameplates'.")

block("stern_lantern", "Stern Lantern", "decor", "lantern", "A tall crowned stern lamp. Stands or hangs.",
      "The Stern Lantern is a tall brass lamp with a crown, of light level 15, for the taffrail or a cabin ceiling; it stands on a surface or hangs beneath one.",
      dict(BRASS, sound="LANTERN"), [shaped([" B ", "GTG", " B "], {"B": B, "G": G, "T": TORCH})],
      properties={"hanging": ["true", "false"]}, light=15, shape=[[4, 0, 4, 12, 14, 12]], waterloggable=True,
      tags=["deck_fittings", "lights"], behaviour="Vanilla LanternBlock. Hanging shape: [4, 1, 4, 12, 16, 12].")
block("rope_pile", "Rope Pile", "decor", "plain", "A neat coil of heavy rope.",
      "The Rope Pile is a flaked-down coil of heavy mooring rope with its end laid across the top.",
      ROPE, [shaped(["RR", "RR"], {"R": R})], shape=[[1, 0, 1, 15, 7, 15]], waterloggable=True,
      tags=["deck_fittings"])
block("cargo_net", "Cargo Net", "decor", "face_attached", "A rope net for a wall, deck or ceiling.",
      "The Cargo Net is a knotted rope net that lies on a deck, hangs on a wall or is slung under a ceiling.",
      ROPE, [shaped(["R R", " R ", "R R"], {"R": R}, 4, "misc")],
      properties={"face": ["floor", "wall", "ceiling"], "facing": FACING["facing"]}, shape=[[0, 0, 0, 16, 1, 16]],
      waterloggable=True, render_layer="cutout", tags=["deck_fittings"], item_model="generated",
      item_texture="block/cargo_net", traits=["no_collision"])
block("ship_in_a_bottle", "Ship in a Bottle", "decor", "horizontal", "A tiny ship under sail, in a bottle.",
      "The Ship in a Bottle is a little two-masted ship in a corked glass bottle on a wooden stand, for the captain's cabin.",
      dict(WOOD, sound="GLASS"), [shaped([" C ", "SGS", " D "], {"C": C, "S": S, "G": "minecraft:glass_bottle", "D": D})],
      properties=FACING, facing_rule="player", shape=[[2, 0, 5, 14, 8, 11]], waterloggable=True,
      render_layer="translucent", tags=["deck_fittings"], stack_size=16,
      behaviour="Decorative. The bottle lies across the facing: its neck points to the placer's right.")

# ---------------------------------------------------------------------------------------------------------
# 7. Harbour.
# ---------------------------------------------------------------------------------------------------------
block("bollard", "Bollard", "harbour", "plain", "An iron mooring bollard for a pier.",
      "The Bollard is a short iron post with a cross pin, for the edge of a pier.",
      STEEL, [shaped(["I I", "HHH"], {"I": I, "H": H}, 2, "misc")], shape=[[3, 0, 3, 13, 11, 13]],
      waterloggable=True, tags=["harbour"])
block("mooring_post", "Mooring Post", "harbour", "plain", "A tarred post with a rope wrap.",
      "The Mooring Post is a tarred wooden pile with an iron cap and a rope wrap, at home standing in water.",
      DARK, [shaped(["R", "L", "L"], {"R": R, "L": L}, 2, "misc")], shape=[[5, 0, 5, 11, 16, 11]],
      waterloggable=True, tags=["harbour"])
for key, label, dye, side in (("red", "Red", "minecraft:red_dye", "the port side of a channel"),
                              ("green", "Green", "minecraft:green_dye", "the starboard side of a channel"),
                              ("yellow", "Yellow", "minecraft:yellow_dye", "a hazard or an anchorage")):
    block("channel_buoy_" + key, label + " Channel Buoy", "harbour", "floats_on_water",
          "A lit %s buoy. Floats on water." % key,
          "The %s Channel Buoy floats on water and marks %s with a dim %s light." % (label, side, key),
          dict(STEEL, map_color="COLOR_" + key.upper()),
          [shaped([" T ", "HXH", " H "], {"T": TORCH, "H": H, "X": dye}, 2, "misc")],
          light=7, shape=[[3, 0, 3, 13, 14, 13]], tags=["harbour", "lights"], traits=["floats"],
          behaviour="Placed like a lily pad: it sits in the air block above a water source and breaks if the water goes "
                    "(also allow placing on a solid top face). The model's lowest 4 pixels are the float.")
block("harbour_light", "Harbour Light", "harbour", "plain", "A striped beacon. Use or power it to switch it.",
      "The Harbour Light is a red and white striped beacon of light level 15 for a pier head or breakwater; use it, "
      "or power it, to switch it on and off.",
      STEEL, [shaped([" X ", "HGH", "HHH"], {"X": "neroships:ships_lantern", "H": H, "G": G})],
      properties={"lit": ["true", "false"]}, light={"lit=true": 15}, shape=[[3, 0, 3, 13, 16, 13]],
      waterloggable=True, tags=["harbour", "lights"], traits=["toggle"],
      behaviour="Placed lit. Use toggles lit; a rising redstone edge switches it on, a falling edge off.")
block("pier_nameboard", "Pier Nameboard", "harbour", "horizontal", "An enamel board on two posts. Use a named item to letter it.",
      "The Pier Nameboard is an azure enamel board on two posts; use it with a renamed item or a Name Tag to copy that name onto both sides, cleaned and at most 24 characters.",
      WOOD, [shaped(["DDD", "DDD", "S S"], {"D": D, "S": S}, 2, "misc")],
      properties=FACING, facing_rule="player", shape=[[0, 0, 7, 16, 16, 9]], waterloggable=True, tags=["harbour"],
      stack_size=16, traits=["nameplate"], block_entity="nameplate",
      behaviour="Block entity 'nameplate': one stored line (ShipNames.clean, at most 24 characters), drawn white "
                "on both sides of the board by a block-entity renderer. Use with a renamed item or a Name Tag "
                "copies the item's name (nothing consumed); sneak-use with an empty hand clears it. Never shows a "
                "ship's name by itself. Text box: tools/content/README.md, 'Nameplates'.")
block("berth_marker", "Berth Marker", "harbour", "horizontal",
      "Marks a berth. Place it at the water's edge or on a tower, looking out; use it to set how a ship lies.",
      "The Berth Marker is an azure and white striped post with an azure lamp and an arm that points out over the "
      "water; it keeps where a ship lies at a pier and which way, and guides its pilot in.",
      STEEL, [shaped(["T", "X", "M"], {"T": TORCH, "X": "minecraft:light_blue_dye", "M": "neroships:mooring_post"})],
      light=5, properties=FACING, facing_rule="bow", shape=[[4, 0, 4, 12, 15, 12], [6, 7, 1, 10, 11, 4]],
      waterloggable=True, tags=["harbour", "lights"], highlight="machines", traits=["berth"], block_entity="berth",
      behaviour="Block entity 'berth': how a ship lies (bow left, bow right, bow in, stern in), the berth's length "
                "and beam, its distance from the marker, whether airships dock at it in the air and one optional "
                "name (ShipNames.clean, at most 24 characters). Use opens its screen; a named item letters it. The "
                "arm is on the facing side.")

block("cargo_hoist", "Cargo Hoist", "harbour", "horizontal",
      "Loads and unloads the ship in a berth near it. Put a chest or barrel beside it.",
      "The Cargo Hoist is a small striped derrick with a hook on a rope; standing by a berth it carries goods between "
      "the containers beside it and the holds of the ship that docks there.",
      STEEL, [shaped(["IIR", "LBN", "L  "], {"I": I, "R": R, "L": L, "B": B, "N": N})],
      properties=FACING, facing_rule="bow", shape=[[2, 0, 2, 14, 3, 14], [5, 3, 5, 11, 16, 11]],
      waterloggable=True, tags=["harbour"], highlight="machines", traits=["hoist"], block_entity="hoist",
      behaviour="Block entity 'hoist' (saves nothing). Serves berths within 8 blocks; works on a docked ship's cargo "
                "order for that stop, 64 items a second. A redstone signal holds it. The arm is on the facing side.")

block("pier_lamp", "Pier Lamp", "harbour", "plain", "An iron lamp post for a pier.",
      "The Pier Lamp is an iron post with a glass lamp head of light level 15, to light a pier or a quay.",
      STEEL, [shaped(["X", "I", "I"], {"X": "neroships:ships_lantern", "I": I})],
      light=15, shape=[[6, 0, 6, 10, 9, 10], [4, 9, 4, 12, 16, 12]], waterloggable=True,
      tags=["harbour", "lights"])
block("dock_cleat", "Dock Cleat", "harbour", "horizontal", "A two-horned iron cleat with a turn of rope.",
      "The Dock Cleat is a low two-horned iron cleat with a figure-of-eight of rope, for a pier's edge or a deck.",
      STEEL, [shaped(["I I", "NRN"], {"I": I, "N": N, "R": R}, 2, "misc")],
      properties=FACING, facing_rule="player", shape=[[1, 0, 5, 15, 5, 11]], waterloggable=True,
      tags=["harbour"], behaviour="Decorative. The horns run across the facing (east-west when facing north).")
block("tyre_fender", "Tyre Fender", "harbour", "horizontal", "An old tyre hung on a pier wall.",
      "The Tyre Fender is an old tyre hung flat against a pier wall on two chains, to take a hull's knocks.",
      dict(CLOTH, map_color="COLOR_BLACK", sound="WOOL"), [shaped(["N N", "CCC", "CCC"], {"N": N, "C": "#minecraft:coals"}, 2, "misc")],
      properties=FACING, facing_rule="wall", shape=[[2, 1, 12, 14, 16, 16]], waterloggable=True,
      tags=["harbour"], traits=["needs_support"],
      behaviour="Hangs on the side of the block behind it (opposite of facing), like the fender.")
block("harbour_bell", "Harbour Bell", "harbour", "horizontal", "A bell on a post. Use it to ring it.",
      "The Harbour Bell is a brass bell hung from an iron bracket on a white post; it rings when used or powered.",
      BRASS, [shaped(["II ", "BX ", " L "], {"I": I, "B": B, "X": "neroships:ships_bell", "L": L})],
      properties=FACING, facing_rule="player", shape=[[5, 0, 2, 11, 16, 12]], waterloggable=True,
      tags=["harbour"], highlight="machines", traits=["rings_on_use"],
      behaviour="Same class and rules as ships_bell. The bell hangs on the facing side of the post.")

# ---------------------------------------------------------------------------------------------------------
# 8. Items.
# ---------------------------------------------------------------------------------------------------------
item("rope_coil", "Rope Coil", "Crafting material: rope for rigging and lashings.",
     "The Rope Coil is the rope every rigging and lashing recipe uses.",
     [shaped(["SSS"], {"S": "minecraft:string"}, 2)])
item("canvas_bolt", "Canvas Bolt", "Crafting material: sailcloth.",
     "The Canvas Bolt is a roll of sailcloth for sails, pennants, hammocks and cushions.",
     [shaped(["WWW", "SSS"], {"W": "#minecraft:wool", "S": "minecraft:string"}, 3)])
item("brass_fittings", "Brass Fittings", "Crafting material: cleats, rings and screws.",
     "Brass Fittings are the cleats, rings and screws that brass ship parts are made from.",
     [shaped(["CN", "NC"], {"C": "minecraft:copper_ingot", "N": "minecraft:gold_nugget"}, 4)])
item("tar_bucket", "Tar Bucket", "Crafting material: tar for sealing planks. Gives the bucket back.",
     "The Tar Bucket seals planks; crafting with it hands the empty bucket back.",
     [shapeless(["minecraft:bucket", "#minecraft:coals", "#minecraft:coals"])], stack_size=16,
     craft_remainder="minecraft:bucket", behaviour="Item with craftRemainder minecraft:bucket.")
item("round_shot", "Round Shot", "For a Deck Cannon. Breaks hulls and hurts what it hits.",
     "Round Shot is an iron ball with its powder; from a Deck Cannon it cracks and holes a hull and wounds what it hits.",
     [shaped([" I ", "IGI", " I "], {"I": I, "G": "minecraft:gunpowder"}, 4)], stack_size=16, tags=["cannon_shots"])
item("chain_shot", "Chain Shot", "For a Deck Cannon. Slows the ship it hits.",
     "Chain Shot is two half balls on a chain; it tears at a ship's rigging and slows her for a quarter of a minute.",
     [shaped(["N N", "IGI", "N N"], {"I": I, "N": N, "G": "minecraft:gunpowder"}, 3)], stack_size=16, tags=["cannon_shots"])
item("grapple_shot", "Grapple Shot", "For a Deck Cannon. Pulls two ships together.",
     "Grapple Shot is a four-armed hook on a line; it catches in a hull and draws the two ships together for boarding.",
     [shaped([" I ", "IRI", " G "], {"I": I, "R": R, "G": "minecraft:gunpowder"}, 2)], stack_size=16, tags=["cannon_shots"])
item("boarding_line", "Boarding Line", "Use it at a deck up to 20 blocks away to swing across.",
     "The Boarding Line is a hook on a rope; use it while you look at a deck within 20 blocks and it swings you across.",
     [shaped([" IN", " RI", "R  "], {"I": I, "N": N, "R": R})], stack_size=1, tags=[], highlight="tools",
     behaviour="On use: finds the ship block looked at within 20 blocks and throws the player there in one arc. No fall "
               "damage on landing. 60-tick cooldown.")
item("wyrmscale", "Wyrmscale", "A scale of the Tidewyrm. Crafting material.",
     "Wyrmscale is a hand-sized blue-green scale; only the Tidewyrm drops it.", [], stack_size=64)
item("sextant", "Sextant", "Use it to read your heading. Shows no coordinates.",
     "The Sextant reads the heading you face as degrees and a compass point; it never shows coordinates.",
     [shaped(["B G", " B ", "BBB"], {"B": B, "G": G})], stack_size=1, tags=[], highlight="tools", traits=["shows_heading"],
     behaviour="On use: overlay message with the player's facing as a compass point and whole degrees, plus the "
               "ship's heading when standing on an afloat ship. Never coordinates. 20-tick cooldown.")
item("captains_log", "Captain's Log", "A bound log book. Use it to list your ships afloat.",
     "The Captain's Log is a bound azure log book; use it to list your own ships that are afloat, each with its name, your role aboard and whether it is anchored or under way. It never shows a position.",
     [shapeless(["minecraft:book", R, "minecraft:ink_sac"])], stack_size=1, tags=[], highlight="tools",
     traits=["lists_ships"],
     behaviour="On use (server): list the holder's own ships afloat (owner, captain or crew; from the ship store), "
               "one line each: name, the holder's role, anchored / under way / taking on water. No position, no "
               "other player's name or id. Nothing is stored on the item. 20-tick cooldown.")
item("boatswains_whistle", "Boatswain's Whistle", "Use it to pipe a call.",
     "The Boatswain's Whistle is a brass pipe on a lanyard; use it to pipe a short high call that everyone nearby hears.",
     [shaped(["R ", "BB"], {"R": R, "B": B})], stack_size=1, tags=[], highlight="tools", traits=["whistle"],
     behaviour="On use: play a short high whistle at the player (a note-block flute or pling note, pitch ~1.8, "
               "two notes 3 ticks apart if cheap), 30-tick item cooldown. No other effect, no damage.")

GROUPS = [
    ("helms", "Helms"), ("planking", "Deck planking"), ("hull", "Hull plating"), ("rigging", "Rigging"),
    ("access", "Railings, windows and ways through"), ("deck_fittings", "Deck fittings"), ("decor", "Decoration"),
    ("harbour", "Harbour"), ("items", "Items"),
]
