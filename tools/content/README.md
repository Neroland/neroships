<!--
manifest.json schema (version 1). Generated; never edit it by hand.
  namespace, minecraft, family_colour, dye_colors[16], registered_in_java, count
  groups[]:  {id, title, count}
  entries[]: one per registered id, in creative-tab order (tab_order)
    id, kind ("block" | "item"), name, group, tooltip, wiki, lang{key: text}
    archetype      the block class family to use (table below); "item" for a plain item
    properties     {blockstate property: [values]}; add "waterlogged" yourself when waterloggable is true
    facing_rule    "bow" (ShipHelmBlock) | "player" (front toward the placer) | "wall" (the clicked side; needs the block behind) | null
    shape          "full" | "vanilla" (the archetype's own shape) | [[x1,y1,z1,x2,y2,z2], ...] in 1/16, drawn facing north
    light          0..15, or {"<property>=<value>": level}
    sound, map_color   SoundType and MapColor constant names
    mass           "light" | "medium" | "heavy" | "very_heavy": the neroships:mass/<class> block tag it goes in
    hardness, resistance, tool ("axe" | "pickaxe"), requires_tool (always false: every block drops by hand)
    occludes       true only for full opaque cubes
    waterloggable, block_entity (null | "container_27"), render_layer ("solid" | "cutout" | "translucent")
    traits[]       behaviour flags: helm, seat, bed, container, toggle, dyeable, climbable, floats, rings_on_use,
                   shows_heading, shows_depth, no_collision, needs_support
    behaviour      the rule to implement, in a sentence or two
    model, item_model ("block" | "generated"), item_texture, stack_size, craft_remainder
    loot           "self" | "slab" | "door" | "two_cell"; loot_table and mineable_tag name the files
    tags[]         neroships:<tag> block and item tags; vanilla_tags[] minecraft:<tag>; highlight (Core highlight tag)
    base           for stairs and slabs, the block they are made of
    recipes[]      the recipe files, as written
-->

# NeroShips content set

`design.py` is the content table: every block and item with its behaviour archetype, state, material, recipe,
tags and text. `models.py` holds the hand-designed element models. `manifest.json` is generated from both and is
what the Java side reads to register the content.

## Commands

Run from the repo root (Python 3, standard library only):

```text
python3 tools/gen_textures.py            # textures and art/content_sheet.png
python3 tools/gen_resources.py           # manifest, blockstates, models, items, loot, recipes, unlocks, tags, lang
python3 tools/preview_models.py          # art/content_models.png, a drawing of every element model
python3 tools/gen_textures.py --check && python3 tools/gen_resources.py --check
```

`--check` writes nothing and fails on a missing, stale or orphaned file. Edit the Python, never the JSON or the
PNGs. `tools/gen_recipe_unlocks.py` is the family's recipe-unlock generator; `gen_resources.py` runs it.

## Archetypes

| Archetype | Use | State |
|-----------|-----|-------|
| `cube` | plain full block (`cargo_crate` adds a container) | none |
| `glass_cube` | full block that does not occlude, like glass | none |
| `stairs`, `slab`, `door`, `trapdoor`, `ladder`, `lantern`, `pane` | the vanilla class of that name | vanilla |
| `pillar` | `RotatedPillarBlock` with a thinner shape | `axis` |
| `horizontal` | horizontal facing block, placed by `facing_rule` | `facing` |
| `face_attached` | floor, wall or ceiling, like a button | `face`, `facing` |
| `toggle_light` | horizontal facing, lit on use or power | `facing`, `lit` |
| `two_cell` | bed-like pair | `facing`, `part` |
| `dyeable_panel` | the sail: a dye sets `color`, use toggles `furled` | `axis` (x, z), `furled`, `color` |
| `dyeable_wall` | the pennant: a dye sets `color` | `facing`, `color` |
| `floor_axis` | the gangway | `axis` (x, z) |
| `floats_on_water` | the buoys, placed on water like a lily pad | none |
| `plain` | a shaped block with no state (the harbour light adds `lit`, with an unlit model `<id>_off`) | none, or `lit` |

## Notes for registration

- Every id is registered in Java (`registry/ContentTable`), so `REGISTERED_IN_JAVA` in `tools/gen_resources.py` is
  `None` and tag entries are plain ids. A new id needs its Java table row in the same change: a tag that names a
  missing id fails to load as a whole. `ContentTableTest` compares the table with this manifest.
- Colours are blockstate values with one model and texture each; nothing uses a tint index, so no colour
  provider is needed.
- Render layers: `cutout` for `pennant`, `rope_ladder`, `deck_hatch`, `ships_door`, `life_ring`, `ship_plaque`;
  `translucent` for the three portholes; everything else is solid.
- Face-attached models are drawn lying on the floor with their top toward the south, which is the end that
  points up on a wall.
- The strings are in `tools/lang/content.en_us.json`: `block.neroships.<id>`, `item.neroships.<id>` and the same
  key with `.tooltip`.
