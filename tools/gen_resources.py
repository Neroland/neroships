#!/usr/bin/env python3
"""Generate every NeroShips content resource from the design table (``tools/content/design.py``).

Writes, deterministically and idempotently:
  tools/content/manifest.json                      the machine-readable content list (the coder's source of truth)
  assets/neroships/blockstates, models/block, models/item, items
  data/neroships/loot_table/blocks, recipe, tags/{block,item}
      (loot tables twice: the base copy in the format before Minecraft 26.3, and the 26.3+ format in the
      ``resources-26.3`` overlay, which the build merges over the base for 26.3 and later)
  data/minecraft/tags (mineable, stairs, slabs, doors, trapdoors, climbable)
  data/neroland/tags/item/highlight/{tools,materials,machines}.json
  tools/lang/content.en_us.json                    names and tooltips, for merging into en_us.json
and then the recipe-book unlock advancements through ``tools/gen_recipe_unlocks.py``.

Usage, from the repo root:
    python3 tools/gen_resources.py            # write everything, then re-read every JSON file
    python3 tools/gen_resources.py --check    # exit 1 if a file is missing, stale or orphaned (writes nothing)

Textures come from ``tools/gen_textures.py``; this script fails if a model names a texture that painter does not
make. No Minecraft datagen is involved.
"""

import argparse
import copy
import json
import sys
from pathlib import Path

TOOLS = Path(__file__).resolve().parent
REPO = TOOLS.parent
sys.path.insert(0, str(TOOLS))

from art.palette import AZURE_HEX, DYE_NAMES  # noqa: E402
from content import design, models  # noqa: E402
import gen_recipe_unlocks  # noqa: E402
import gen_textures  # noqa: E402

RES = REPO / "common" / "src" / "main" / "resources"
RES_26_3 = REPO / "common" / "src" / "main" / "resources-26.3"      # merged over RES for Minecraft 26.3 and later
ASSETS = RES / "assets" / "neroships"
DATA = RES / "data"
NS = "neroships"
B = NS + ":block/"

# Ids that Java registers today. A tag that names an unregistered id fails to load as a whole (and would take
# minecraft:mineable/axe with it), so every other id is written as an optional entry. Set to None once every id
# in the manifest is registered, and rerun: the entries become plain strings.
REGISTERED_IN_JAVA = None

Y = {"north": 0, "east": 90, "south": 180, "west": 270}


def ref(model, x=0, y=0):
    out = {"model": B + model}
    if x:
        out["x"] = x
    if y:
        out["y"] = y
    return out


def template(name, id_):
    text = (TOOLS / "content" / "templates" / (name + ".json")).read_text(encoding="utf-8")
    return json.loads(text.replace("{id}", id_))


def blockstate(e):
    """Returns (blockstate JSON, {model name: model JSON} for the simple parented models)."""
    id_, arch, extra = e["id"], e["archetype"], {}
    tex = lambda name: B + name
    if arch == "cube":
        if id_ == "cargo_crate":
            extra[id_] = {"parent": "minecraft:block/cube_column",
                          "textures": {"end": tex("cargo_crate_top"), "side": tex("cargo_crate_side")}}
        else:
            extra[id_] = {"parent": "minecraft:block/cube_all", "textures": {"all": tex(id_)}}
        return {"variants": {"": ref(id_)}}, extra
    if arch == "glass_cube":
        extra[id_] = {"parent": "minecraft:block/cube_all", "textures": {"all": tex(id_)}}
        return {"variants": {"": ref(id_)}}, extra
    if arch == "stairs":
        t = {"bottom": tex(e["base"]), "side": tex(e["base"]), "top": tex(e["base"])}
        extra[id_] = {"parent": "minecraft:block/stairs", "textures": t}
        extra[id_ + "_inner"] = {"parent": "minecraft:block/inner_stairs", "textures": t}
        extra[id_ + "_outer"] = {"parent": "minecraft:block/outer_stairs", "textures": t}
        return template("stairs", id_), extra
    if arch == "slab":
        t = {"bottom": tex(e["base"]), "side": tex(e["base"]), "top": tex(e["base"])}
        extra[id_] = {"parent": "minecraft:block/slab", "textures": t}
        extra[id_ + "_top"] = {"parent": "minecraft:block/slab_top", "textures": t}
        return {"variants": {"type=bottom": ref(id_), "type=double": ref(e["base"]), "type=top": ref(id_ + "_top")}}, extra
    if arch == "door":
        t = {"bottom": tex(id_ + "_bottom"), "top": tex(id_ + "_top")}
        for half in ("bottom", "top"):
            for hinge in ("left", "right"):
                for suffix in ("", "_open"):
                    name = "%s_%s%s" % (half, hinge, suffix)
                    extra[id_ + "_" + name] = {"parent": "minecraft:block/door_" + name, "textures": t}
        return template("door", id_), extra
    if arch == "trapdoor":
        for part in ("bottom", "top", "open"):
            extra[id_ + "_" + part] = {"parent": "minecraft:block/template_trapdoor_" + part, "textures": {"texture": tex(id_)}}
        return template("trapdoor", id_), extra
    if arch == "ladder":
        extra[id_] = {"parent": "minecraft:block/ladder", "textures": {"particle": tex(id_), "texture": tex(id_)}}
        return template("ladder", id_), extra
    if arch == "pane":
        parts = [{"apply": ref(id_ + "_post")}]
        for side, y in Y.items():
            parts.append({"when": {side: "true"}, "apply": ref(id_ + "_side", y=y)})
        return {"multipart": parts}, extra
    if arch == "pillar":
        return {"variants": {"axis=x": ref(id_, x=90, y=90), "axis=y": ref(id_), "axis=z": ref(id_, x=90)}}, extra
    if arch == "horizontal":
        if "frame" in e["properties"]:                            # the propeller: one model per blade angle
            return {"variants": {"facing=%s,frame=%s" % (f, n): ref(id_ if n == "0" else "%s_%s" % (id_, n), y=y)
                                 for f, y in Y.items() for n in e["properties"]["frame"]}}, extra
        return {"variants": {"facing=" + f: ref(id_, y=y) for f, y in Y.items()}}, extra
    if arch == "face_attached":
        v = {}
        for f, y in Y.items():
            v["face=floor,facing=" + f] = ref(id_, y=y)
            v["face=wall,facing=" + f] = ref(id_, x=90, y=y)
            v["face=ceiling,facing=" + f] = ref(id_, x=180, y=(y + 180) % 360)
        return {"variants": dict(sorted(v.items()))}, extra
    if arch == "lantern":
        return {"variants": {"hanging=false": ref(id_), "hanging=true": ref(id_ + "_hanging")}}, extra
    if arch == "toggle_light":
        v = {}
        for f, y in Y.items():
            v["facing=%s,lit=false" % f] = ref(id_, y=y)
            v["facing=%s,lit=true" % f] = ref(id_ + "_lit", y=y)
        return {"variants": v}, extra
    if arch == "two_cell":
        v = {}
        for f, y in Y.items():
            v["facing=%s,part=foot" % f] = ref(id_ + "_foot", y=y)
            v["facing=%s,part=head" % f] = ref(id_ + "_head", y=y)
        return {"variants": v}, extra
    if arch == "dyeable_panel":
        v = {}
        for axis, y in (("x", 0), ("z", 90)):
            for colour in DYE_NAMES:
                v["axis=%s,color=%s,furled=false" % (axis, colour)] = ref("sail_" + colour, y=y)
                v["axis=%s,color=%s,furled=true" % (axis, colour)] = ref("sail_%s_furled" % colour, y=y)
        return {"variants": v}, extra
    if arch == "dyeable_wall":
        v = {}
        for f, y in Y.items():
            for colour in DYE_NAMES:
                v["color=%s,facing=%s" % (colour, f)] = ref("%s_%s" % (e.get("model_prefix", "pennant"), colour), y=y)
        return {"variants": v}, extra
    if arch == "floor_axis":
        return {"variants": {"axis=x": ref(id_, y=90), "axis=z": ref(id_)}}, extra
    if arch in ("plain", "floats_on_water"):
        if "lit" in e["properties"]:                              # the harbour light: an unlit model beside the lit one
            return {"variants": {"lit=false": ref(id_ + "_off"), "lit=true": ref(id_)}}, extra
        return {"variants": {"": ref(id_)}}, extra
    raise SystemExit("%s: unknown archetype %s" % (id_, arch))


def loot(e):
    id_ = NS + ":" + e["id"]
    entry = {"type": "minecraft:item", "name": id_}
    pool = {"condition": {"type": "minecraft:survives_explosion"}, "entries": [entry], "rolls": 1}
    state = {"door": {"half": "lower"}, "two_cell": {"part": "head"}}.get(e["loot"])
    if state:
        pool["entries"] = [{"type": "minecraft:item",
                            "condition": {"type": "minecraft:match_block", "blocks": id_, "state": state},
                            "name": id_}]
    elif e["loot"] == "slab":
        pool = {"entries": [{"type": "minecraft:item", "modifier": [
            {"type": "minecraft:set_count",
             "condition": {"type": "minecraft:match_block", "blocks": id_, "state": {"type": "double"}}, "count": 2},
            {"type": "minecraft:explosion_decay"}], "name": id_}], "rolls": 1}
    elif e["loot"] != "self":
        raise SystemExit("%s: unknown loot %s" % (e["id"], e["loot"]))
    return {"type": "minecraft:block", "pools": [pool], "random_sequence": "%s:blocks/%s" % (NS, e["id"])}


def legacy_loot(e):
    """The same loot table in the format before Minecraft 26.3: condition lists, "functions" with a "function" key,
    the block_state_property predicate, float rolls and counts."""
    def condition(c):
        if c["type"] == "minecraft:match_block":
            return {"block": c["blocks"], "condition": "minecraft:block_state_property", "properties": c["state"]}
        return {"condition": c["type"]}

    def walk(node):
        out = {}
        for k, v in node.items():
            if k == "condition":
                out["conditions"] = [condition(v)]
            elif k == "modifier":
                out["functions"] = [walk(dict(m, function=m["type"])) for m in v]
            elif k == "entries":
                out[k] = [walk(x) for x in v]
            elif k == "rolls" or (k == "count" and "function" in node):
                out[k] = float(v)
            elif k == "type" and "function" in node:
                continue
            else:
                out[k] = v
        return dict(sorted(out.items()))

    table = loot(e)
    return {"type": table["type"], "pools": [walk(p) for p in table["pools"]], "random_sequence": table["random_sequence"]}


# What lies in a pirate ship's hold, by table: rolls, then (item, weight, least, most).
CHESTS = {
    "pirate_hold": ((4, 7), [
        ("neroships:round_shot", 10, 4, 12), ("neroships:chain_shot", 5, 2, 6), ("neroships:grapple_shot", 3, 1, 3),
        ("minecraft:gunpowder", 8, 3, 10), ("minecraft:iron_ingot", 8, 3, 9), ("minecraft:gold_ingot", 5, 2, 6),
        ("minecraft:string", 5, 4, 12), ("minecraft:cooked_cod", 6, 3, 9), ("minecraft:bread", 6, 2, 6),
        ("minecraft:lapis_lazuli", 4, 4, 12), ("minecraft:redstone", 4, 4, 12),
        ("nerolandcore:ferronickel_ingot", 4, 2, 5)]),
    "pirate_captain": ((5, 8), [
        ("minecraft:gold_ingot", 10, 4, 10), ("minecraft:emerald", 8, 2, 7), ("minecraft:diamond", 3, 1, 3),
        ("minecraft:golden_apple", 3, 1, 1), ("minecraft:ender_pearl", 4, 1, 3), ("minecraft:spyglass", 2, 1, 1),
        ("minecraft:experience_bottle", 4, 2, 6), ("minecraft:heart_of_the_sea", 1, 1, 1),
        ("neroships:grapple_shot", 4, 2, 4), ("nerolandcore:iridium_ingot", 3, 1, 3)]),
}


def chest(name, legacy):
    """A chest table in the format of Minecraft 26.3 and newer, or the one before it."""
    (least, most), items = CHESTS[name]
    uniform = lambda a, b: a if a == b else {"type": "minecraft:uniform", "min": a, "max": b}
    entries = []
    for item, weight, a, b in items:
        entry = {"type": "minecraft:item", "name": item, "weight": weight}
        if b > 1 and legacy:
            entry["functions"] = [{"function": "minecraft:set_count", "count": uniform(a, b)}]
        elif b > 1:
            entry["modifier"] = {"type": "minecraft:set_count", "count": uniform(a, b)}
        entries.append(entry)
    return {"type": "minecraft:chest", "pools": [{"rolls": uniform(least, most), "entries": entries}]}


def recipes(e):
    """{file name: recipe JSON} for one entry."""
    out = {}
    for n, r in enumerate(e["recipes"]):
        r = dict(r)
        count, suffix = r.pop("count"), r.pop("suffix", "" if n == 0 else "_%d" % n)
        r["result"] = {"id": NS + ":" + e["id"], "count": count}
        if r["type"] == "minecraft:stonecutting":
            r.pop("category", None)
        out[e["id"] + suffix] = r
    return out


def tag(ids):
    values = []
    for i in ids:
        registered = REGISTERED_IN_JAVA is None or i in REGISTERED_IN_JAVA
        values.append(NS + ":" + i if registered else {"id": NS + ":" + i, "required": False})
    return {"replace": False, "values": values}


def manifest(entries):
    out = []
    for n, e in enumerate(entries):
        m = copy.deepcopy(e)
        m["tab_order"] = n
        m["recipes"] = [dict(file="data/neroships/recipe/%s.json" % name, **r) for name, r in recipes(e).items()]
        m["lang"] = {("block" if e["kind"] == "block" else "item") + ".neroships." + e["id"]: e["name"],
                     ("block" if e["kind"] == "block" else "item") + ".neroships." + e["id"] + ".tooltip": e["tooltip"]}
        if e["kind"] == "block":
            m["mineable_tag"] = "minecraft:mineable/" + e["tool"]
            m["loot_table"] = "data/neroships/loot_table/blocks/%s.json" % e["id"]
        out.append(m)
    counts = {}
    for e in entries:
        counts[e["group"]] = counts.get(e["group"], 0) + 1
    return {
        "schema": 1,
        "comment": "Generated by tools/gen_resources.py from tools/content/design.py. Do not edit. See tools/content/README.md.",
        "namespace": NS,
        "family_colour": AZURE_HEX,
        "minecraft": "26.4",
        "registered_in_java": sorted(REGISTERED_IN_JAVA) if REGISTERED_IN_JAVA is not None else "all",
        "dye_colors": DYE_NAMES,
        "groups": [{"id": g, "title": t, "count": counts.get(g, 0)} for g, t in design.GROUPS],
        "count": len(entries),
        "entries": out,
    }


def expected():
    entries = design.CONTENT
    ids = [e["id"] for e in entries]
    if len(set(ids)) != len(ids):
        raise SystemExit("duplicate ids")
    files = {}
    put = lambda path, value: files.__setitem__(path, json.dumps(value, indent=2, ensure_ascii=False) + "\n")
    element_models = models.build()
    used_models, block_models = set(), dict(element_models)
    lang, tags = {}, {}
    add = lambda name, i: tags.setdefault(name, []).append(i)
    for cls in design.MASS_CLASSES:
        tags["neroships/tags/block/mass/" + cls] = []

    for e in entries:
        id_ = e["id"]
        kind = e["kind"]
        lang["%s.neroships.%s" % (kind, id_)] = e["name"]
        lang["%s.neroships.%s.tooltip" % (kind, id_)] = e["tooltip"]
        add("neroland/tags/item/highlight/" + e["highlight"], id_)
        for t in e["tags"]:
            add("neroships/tags/item/" + t, id_)
        for name, r in recipes(e).items():
            put(DATA / NS / "recipe" / (name + ".json"), r)
        if kind == "block":
            state, extra = blockstate(e)
            block_models.update(extra)
            put(ASSETS / "blockstates" / (id_ + ".json"), state)
            put(DATA / NS / "loot_table" / "blocks" / (id_ + ".json"), legacy_loot(e))
            put(RES_26_3 / "data" / NS / "loot_table" / "blocks" / (id_ + ".json"), loot(e))
            add("minecraft/tags/block/mineable/" + e["tool"], id_)
            if e["mass"] not in design.MASS_CLASSES:
                raise SystemExit("%s: unknown mass class %s" % (id_, e["mass"]))
            add("neroships/tags/block/mass/" + e["mass"], id_)
            for t in e["tags"]:
                add("neroships/tags/block/" + t, id_)
            for t in e["vanilla_tags"]:
                add("minecraft/tags/block/" + t, id_)
                if t != "climbable":
                    add("minecraft/tags/item/" + t, id_)
            used_models.update(v["model"][len(B):] for v in walk_models(state))
        if e["item_model"] == "block":
            if e["model"] not in block_models:
                raise SystemExit("%s: no block model %s" % (id_, e["model"]))
            used_models.add(e["model"])
            put(ASSETS / "models" / "item" / (id_ + ".json"), {"parent": B + e["model"]})
        else:
            put(ASSETS / "models" / "item" / (id_ + ".json"),
                {"parent": "minecraft:item/generated", "textures": {"layer0": NS + ":" + e["item_texture"]}})
        put(ASSETS / "items" / (id_ + ".json"), {"model": {"type": "minecraft:model", "model": "%s:item/%s" % (NS, id_)}})

    for name in sorted(used_models):
        if name not in block_models and name not in ids:        # a slab's double state reuses its base cube
            raise SystemExit("blockstate names a missing model: " + name)
    unused = sorted(set(block_models) - used_models)
    if unused:
        raise SystemExit("models nothing uses: " + ", ".join(unused))
    for name, m in sorted(block_models.items()):
        put(ASSETS / "models" / "block" / (name + ".json"), m)
    for path, text in files.items():                             # every texture a model or item names must be painted
        if "models" in path.parts:
            for value in json.loads(text).get("textures", {}).values():
                if value.startswith(NS + ":"):
                    kind, name = value[len(NS) + 1:].split("/")
                    if name not in (gen_textures.BLOCK if kind == "block" else gen_textures.ITEM):
                        raise SystemExit("%s names an unpainted texture %s" % (path.name, value))
    for name, members in sorted(tags.items()):
        t = tag(members)
        if name.startswith("neroships/tags/block/mass/"):
            t["values"] = design.VANILLA_MASS[name.rsplit("/", 1)[1]] + t["values"]
        put(DATA / (name + ".json"), t)
    put(DATA / "neroships/tags/block/watertight.json", {"replace": False, "values": list(design.WATERTIGHT)})
    put(DATA / "neroships/tags/block/cargo_holds.json", {"replace": False, "values": list(design.CARGO_HOLDS)})
    put(DATA / "neroships/tags/item/lift_fuel.json", {"replace": False, "values": list(design.LIFT_FUEL)})
    put(TOOLS / "lang" / "content.en_us.json", lang)
    for name in CHESTS:
        put(DATA / NS / "loot_table" / "chests" / (name + ".json"), chest(name, True))
        put(RES_26_3 / "data" / NS / "loot_table" / "chests" / (name + ".json"), chest(name, False))
    put(DATA / "neroland" / "tags" / "entity_type" / "raiders.json", {"replace": False, "values": [NS + ":corsair"]})
    put(TOOLS / "content" / "manifest.json", manifest(entries))
    return files


def walk_models(node):
    if isinstance(node, dict):
        if "model" in node:
            yield node
        for v in node.values():
            yield from walk_models(v)
    elif isinstance(node, list):
        for v in node:
            yield from walk_models(v)


OWNED_DIRS = [ASSETS / "blockstates", ASSETS / "models" / "block", ASSETS / "models" / "item", ASSETS / "items",
              DATA / NS / "loot_table", DATA / NS / "recipe", DATA / NS / "tags", DATA / "minecraft" / "tags",
              DATA / "neroland" / "tags", RES_26_3 / "data" / NS / "loot_table"]


def main():
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--check", action="store_true", help="verify the files on disk; write nothing")
    args = parser.parse_args()
    files = expected()
    rel = lambda p: p.relative_to(REPO).as_posix()
    problems = []
    for path, text in files.items():
        current = path.read_text(encoding="utf-8") if path.exists() else None
        if current != text:
            if args.check:
                problems.append(("MISSING " if current is None else "STALE   ") + rel(path))
            else:
                path.parent.mkdir(parents=True, exist_ok=True)
                path.write_text(text, encoding="utf-8", newline="\n")
    for folder in OWNED_DIRS:
        for path in sorted(folder.rglob("*.json")) if folder.is_dir() else []:
            if path not in files:
                problems.append("ORPHAN  " + rel(path))
    # recipe-book unlocks: the family generator reads the recipes just written
    unlocks, _ = gen_recipe_unlocks.expected()
    clashes = {k: v for k, v in gen_recipe_unlocks.grids().items() if len(v) > 1}
    for ids in clashes.values():
        problems.append("CLASH   " + " = ".join(ids))
    adv = DATA / NS / "advancement" / "recipes"
    for path, text in unlocks.items():
        current = path.read_text(encoding="utf-8") if path.exists() else None
        if current != text:
            if args.check:
                problems.append(("MISSING " if current is None else "STALE   ") + rel(path))
            else:
                path.parent.mkdir(parents=True, exist_ok=True)
                path.write_text(text, encoding="utf-8", newline="\n")
    for path in sorted(adv.rglob("*.json")) if adv.is_dir() else []:
        if path not in unlocks:
            problems.append("ORPHAN  " + rel(path))
    reread = 0
    for path in list(files) + list(unlocks):
        if path.exists():
            json.loads(path.read_text(encoding="utf-8"))
            reread += 1
    for line in problems:
        print(line)
    print("%d content ids, %d resource files, %d recipe unlocks; %d JSON files re-read: %s" % (
        len(design.CONTENT), len(files), len(unlocks), reread, "FAILED" if problems else "ok"))
    return 1 if problems else 0


if __name__ == "__main__":
    sys.exit(main())
