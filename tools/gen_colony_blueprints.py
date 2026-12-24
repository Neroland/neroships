#!/usr/bin/env python3
"""Generate NeroShips' colony building for NeroColonies: the Harbour (a mod building).

Run from the repository root:

    python3 tools/gen_colony_blueprints.py           # write the JSON, then check it
    python3 tools/gen_colony_blueprints.py --check   # check the shipped JSON only (fails on drift)

NeroColonies (1.0.0+) builds blueprints another mod ships under ``data/<modid>/nerocolonies/blueprints/``.
NeroShips ships one chain there, the Harbour, levels I to III, and a building morale file under
``data/neroships/nerocolonies/morale/``. It is data only: NeroShips never depends on NeroColonies, and nothing here
gates a NeroShips block, recipe or item.

What it is: a quay of deck planking. Its north edge is the waterside: bollards and mooring posts along it, a berth
post in the middle and a Harbour Light on the corner, with a pier lamp by the way in and stacked planks for crates.
Level II adds a harbourmaster's shed (a lantern inside, a life ring and an anchor outside) and a taller light. Level
III adds a berth north of the quay with a small fishing boat lying in it: a caulked hull, a weathered deck, a mast
with a furled sail on a spar and a pennant at the top. The boat has no helm, so it is scenery and can never be
launched. Every level unlocks the Fisher (who needs natural water within reach, as at NeroColonies' own Fishing Hut).

Every NeroShips block in it is a plain block without a block entity: never a helm, a cargo container or anything that
records a player. The rules checked (``check``): NeroColonies' mod-building purity rule (only ``neroships:``,
``nerolandcore:`` and ``nerocolonies:`` blocks plus air, only those namespaces as materials, at least one material,
never ``"stage": "founding"``, ``upgrade_to`` only inside ``neroships``); every NeroShips block a registered block
with an item, no block entity and not a helm; NeroColonies' default size limits; a full floor; a south entrance; a
walkable way to every fitting; block light of at least 1 on every roofed cell a mob could stand on; no floating
block; upgrades never shrink; more fittings and a higher bill per level; stage settled or growing; display names in
``en_us``. ``--check`` also fails on drift.

Coordinates: x runs west -> east, z runs north -> south, y up. The FRONT is the +Z (south) side, where the entrance
is. Layer 0 is the floor. Standard library only.
"""
import json
import math
import os
import sys
from collections import deque

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, "common", "src", "main", "resources")
DATA = os.path.join(RES, "data", "neroships", "nerocolonies")
OUT_DIR = os.path.join(DATA, "blueprints")
MORALE = os.path.join(DATA, "morale", "harbour.json")
LANG = os.path.join(RES, "assets", "neroships", "lang", "en_us.json")
BLOCKSTATES = os.path.join(RES, "assets", "neroships", "blockstates")
ITEMS = os.path.join(RES, "assets", "neroships", "items")
MANIFEST = os.path.join(ROOT, "tools", "content", "manifest.json")

OWN = "neroships"
AIR = "minecraft:air"
MAX_W, MAX_H = 32, 40          # NeroColonies' default maxBlueprintFootprint / maxBlueprintHeight
CLEAR_UP_TO = 4                # unset cells up to this layer are air (clears the level below on upgrade)
LEVELS = (1, 2, 3)
H = 7                          # floor plus six layers (the light tower and the boat's mast)


def ns(s):
    return "neroships:" + s


def core(s):
    return "nerolandcore:" + s


def block_id(state):
    return state.split("[")[0]


# --------------------------------------------------------------------------- blocks

QUAY = ns("oiled_deck_planking")
EDGE = ns("dark_deck_planking")         # the quay's waterside row
CRATE = ns("caulked_planks")            # stacked planks stand in for crates (no container, nothing stored)
SHED_WALL = ns("caulked_planks")
SHED_ROOF = ns("dark_deck_planking")
PLINTH = core("starsteel_block")        # the light tower
HULL = ns("caulked_planks")
DECK = ns("weathered_deck_planking")
LIGHT = core("void_crystal_block")      # a steady block light of 6, set into the floor only if a roofed cell is dark

BOLLARD = ns("bollard")
POST = ns("mooring_post")
HARBOUR_LIGHT = ns("harbour_light[lit=true]")
# A pier lamp and mooring posts, not the Pier Nameboard or the Berth Marker: those two have block entities (their text
# and settings), and the Harbour places none, because NeroColonies never replaces a block entity on an upgrade.
PIER_LAMP = ns("pier_lamp")
LANTERN = ns("ships_lantern[hanging=true]")
BENCH = ns("deck_bench[facing=south]")
LIFE_RING = ns("life_ring[face=wall,facing=south]")
ANCHOR = ns("anchor[face=floor,facing=south]")
MAST = ns("wooden_mast[axis=y]")
SPAR = ns("spar[axis=x]")
SAIL = ns("sail[axis=x,furled=true,color=white]")
PENNANT = ns("pennant[facing=east,color=red]")
FENDER = ns("fender[facing=south]")

# The quay fittings: walkable to, priced one for one, counted per level.
FIXTURES = {BOLLARD, POST, block_id(HARBOUR_LIGHT), block_id(PIER_LAMP)}
# Every NeroShips block the Harbour may use (none has a block entity; checked against the content manifest).
ALLOWED_OWN = {block_id(s) for s in (QUAY, EDGE, CRATE, SHED_WALL, SHED_ROOF, HULL, DECK, BOLLARD, POST,
                                     HARBOUR_LIGHT, PIER_LAMP, LANTERN, BENCH, LIFE_RING, ANCHOR, MAST, SPAR, SAIL,
                                     PENNANT, FENDER)}
ONE_FOR_ONE = FIXTURES | {block_id(s) for s in (LANTERN, BENCH, LIFE_RING, ANCHOR, MAST, SPAR, SAIL, PENNANT,
                                                FENDER)} | {LIGHT}
LIGHTS = {block_id(HARBOUR_LIGHT): 15, block_id(LANTERN): 15, LIGHT: 6}

# Footprints (width, depth) and stages.
SIZE = {1: (11, 9), 2: (15, 11), 3: (17, 15)}
NAMES = {1: "Harbour I", 2: "Harbour II", 3: "Harbour III"}
STAGE = {1: "settled", 2: "growing", 3: "growing"}
JOBS = {1: 2, 2: 3, 3: 4}
MORALE_BONUS = {1: 1, 2: 2, 3: 3}


def bid_of(level):
    return "harbour_%d" % level


class B:
    """A voxel grid. Unset cells at or below CLEAR_UP_TO are air, above are holes (left as they are)."""

    def __init__(self, w, d):
        self.w = w
        self.d = d
        self.c = {}

    def set(self, x, y, z, s):
        if not (0 <= x < self.w and 0 <= z < self.d) or y < 0 or y >= H:
            raise SystemExit("cell (%d,%d,%d) outside %dx%dx%d" % (x, y, z, self.w, H, self.d))
        self.c[(x, y, z)] = s

    def get(self, x, y, z):
        return self.c.get((x, y, z))


def harbour(level):
    """One level of the Harbour, in its own coordinates."""
    w, d = SIZE[level]
    b = B(w, d)
    quay_z = 4 if level == 3 else 0          # level III: a berth of four rows north of the quay
    for x in range(w):
        for z in range(d):
            b.set(x, 0, z, QUAY if z > quay_z else EDGE)
    # The waterside: bollards every fourth cell, mooring posts between and in the middle.
    mid = w // 2
    for x in range(1, w - 1):
        if x == mid:
            b.set(x, 1, quay_z, POST)
        elif (x - 1) % 4 == 0:
            b.set(x, 1, quay_z, BOLLARD)
        elif (x - 3) % 4 == 0:
            b.set(x, 1, quay_z, POST)
    # The Harbour Light on the north-east corner: on the floor at level I, on a plinth after.
    lx = w - 1
    if level == 1:
        b.set(lx, 1, quay_z, HARBOUR_LIGHT)
    else:
        b.set(lx, 1, quay_z, PLINTH)
        b.set(lx, 2, quay_z, PLINTH)
        b.set(lx, 3, quay_z, HARBOUR_LIGHT)
    # The pier lamp by the way in, and the stacked planks along the east side.
    b.set(1, 1, d - 2, PIER_LAMP)
    for z in (d - 4, d - 3):
        b.set(w - 2, 1, z, CRATE)
    b.set(w - 2, 2, d - 4, CRATE)
    if level >= 2:
        b.set(w - 3, 1, d - 4, CRATE)
    if level >= 2:
        shed(b, quay_z)
    if level == 3:
        boat(b)
    return b


def shed(b, quay_z):
    """The harbourmaster's shed on the west side: 5 wide, 4 deep, a south door, a lantern and a bench inside."""
    x0, z0 = 1, quay_z + 2
    x1, z1 = x0 + 4, z0 + 3
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            edge = x in (x0, x1) or z in (z0, z1)
            for y in (1, 2, 3):
                b.set(x, y, z, SHED_WALL if edge else AIR)
            b.set(x, 4, z, SHED_ROOF)
    door = x0 + 2
    b.set(door, 1, z1, AIR)
    b.set(door, 2, z1, AIR)
    b.set(door, 3, z0 + 1, LANTERN)
    b.set(x0 + 1, 1, z0 + 1, BENCH)
    b.set(x0 + 3, 2, z1 + 1, LIFE_RING)
    b.set(x0 + 1, 1, z1 + 1, ANCHOR)


def boat(b):
    """A small fishing boat lying in the berth (rows 1 to 3): hull, deck, mast, furled sail, pennant. No helm."""
    x0, x1 = 4, b.w - 5
    for x in range(x0, x1 + 1):
        rows = (2,) if x in (x0, x1) else (1, 2, 3)
        for z in rows:
            b.set(x, 1, z, HULL)
            b.set(x, 2, z, DECK)
    mx = (x0 + x1) // 2
    for y in (3, 4, 5):
        b.set(mx, y, 2, MAST)
    b.set(mx - 1, 4, 2, SPAR)
    b.set(mx + 1, 4, 2, SPAR)
    b.set(mx - 1, 3, 2, SAIL)
    b.set(mx + 1, 3, 2, SAIL)
    b.set(mx + 1, 5, 2, PENNANT)
    b.set(x0 + 2, 1, 4, FENDER)
    b.set(x1 - 2, 1, 4, FENDER)


# --------------------------------------------------------------------------- materials

def materials_for(states, lower_states):
    """The bill. Fittings, lights and furniture are priced for what this level adds over the level below, one for
    one; bulk building blocks at 45 % (rounded up), as NeroColonies prices its own. Largest first."""
    counts = {}
    for s in states:
        bid = block_id(s)
        if bid != AIR:
            counts[bid] = counts.get(bid, 0) + 1
    before = {}
    for s in lower_states:
        bid = block_id(s)
        if bid in ONE_FOR_ONE:
            before[bid] = before.get(bid, 0) + 1
    out = []
    for bid, n in counts.items():
        if bid in ONE_FOR_ONE:
            cnt = n - before.get(bid, 0)
        else:
            cnt = max(1, int(math.ceil(n * 0.45)))
        if cnt > 0:
            out.append((bid, cnt))
    out.sort(key=lambda t: (-t[1], t[0]))
    return [{"item": bid, "count": cnt} for (bid, cnt) in out]


# --------------------------------------------------------------------------- emit

POOL = "#ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789$%&+=-~<>/|!?:;@,'`()[]{}"


def cells(b):
    grid = dict(b.c)
    for x in range(b.w):
        for z in range(b.d):
            for y in range(1, CLEAR_UP_TO + 1):
                grid.setdefault((x, y, z), AIR)
    return grid


def to_doc(level, b, lower_states):
    W, D = b.w, b.d
    grid = cells(b)
    states = sorted(set(grid.values()), key=lambda s: (s != AIR, s))
    palette = {}
    pool = [ch for ch in POOL if ch != "."]
    for s in states:
        palette[s] = "_" if s == AIR else pool.pop(0)
    layers = []
    for y in range(H):
        rows = []
        for z in range(D):
            rows.append("".join(palette[grid[(x, y, z)]] if (x, y, z) in grid else "." for x in range(W)))
        layers.append(rows)
    doc = {"name": "blueprint.neroships.%s" % bid_of(level), "category": "farm", "stage": STAGE[level],
           "priority": 46 + level, "max": 1, "level": level}
    if level < 3:
        doc["upgrade_to"] = "neroships:%s" % bid_of(level + 1)
    doc["roles"] = ["social"]
    doc["unlocks"] = ["nerocolonies:fisher"]
    doc["capacity"] = {"housing": 0, "storage": 0, "jobs": JOBS[level]}
    doc["palette"] = {ch: s for s, ch in sorted(palette.items(), key=lambda kv: kv[1])}
    doc["layers"] = layers
    doc["materials"] = materials_for(grid.values(), lower_states)
    doc["rotate"] = True
    return doc


def dumps(doc):
    lines = ["{"]
    keys = list(doc.keys())
    for i, k in enumerate(keys):
        v = doc[k]
        comma = "," if i < len(keys) - 1 else ""
        if k == "palette":
            lines.append('  "palette": {')
            items = list(v.items())
            for j, (ch, s) in enumerate(items):
                lines.append("    %s: %s%s" % (json.dumps(ch), json.dumps(s), "," if j < len(items) - 1 else ""))
            lines.append("  }" + comma)
        elif k == "layers":
            lines.append('  "layers": [')
            for j, layer in enumerate(v):
                lines.append("    [")
                for r, row in enumerate(layer):
                    lines.append("      %s%s" % (json.dumps(row), "," if r < len(layer) - 1 else ""))
                lines.append("    ]" + ("," if j < len(v) - 1 else ""))
            lines.append("  ]" + comma)
        elif k == "materials":
            lines.append('  %s: [' % json.dumps(k))
            for j, m in enumerate(v):
                lines.append("    %s%s" % (json.dumps(m), "," if j < len(v) - 1 else ""))
            lines.append("  ]" + comma)
        else:
            lines.append("  %s: %s%s" % (json.dumps(k), json.dumps(v), comma))
    lines.append("}")
    return "\n".join(lines) + "\n"


def morale_doc():
    return {"buildings": [{"building": "neroships:%s" % bid_of(level), "bonus": MORALE_BONUS[level]}
                          for level in LEVELS]}


# --------------------------------------------------------------------------- checks

ALLOWED_NS = (OWN, "nerolandcore", "nerocolonies")
MOD_AIR = {"minecraft:air", "minecraft:cave_air", "minecraft:void_air"}
CORE_BLOCKS = {"starsteel_block", "void_crystal_block"}
STAGES = ("settled", "growing")


def grid_of(doc):
    pal = doc["palette"]
    g = {}
    for y, layer in enumerate(doc["layers"]):
        for z, row in enumerate(layer):
            for x, ch in enumerate(row):
                if ch in pal:
                    g[(x, y, z)] = pal[ch]
    return g


def dims(doc):
    L = doc["layers"]
    return len(L[0][0]), len(L[0]), len(L)


# Blocks a walker passes through (no collision) or may not stand on.
NO_COLLISION = {block_id(s) for s in (LIFE_RING, ANCHOR, PENNANT)}


def passable(s):
    return s is None or block_id(s) in MOD_AIR or block_id(s) in NO_COLLISION


def stand_fn(g, W, D):
    def stand(x, y, z):
        if not (0 <= x < W and 0 <= z < D) or y < 1:
            return False
        if not passable(g.get((x, y, z))) or not passable(g.get((x, y + 1, z))):
            return False
        below = g.get((x, y - 1, z))
        return below is not None and not passable(below)
    return stand


def walk(doc):
    """Cells a walker reaches from the south edge, stepping up or down one block."""
    g = grid_of(doc)
    W, D, _ = dims(doc)
    stand = stand_fn(g, W, D)
    seen = set()
    q = deque()
    for x in range(W):
        if stand(x, 1, D - 1):
            seen.add((x, 1, D - 1))
            q.append((x, 1, D - 1))
    while q:
        x, y, z = q.popleft()
        for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            for dy in (0, 1, -1):
                n = (x + dx, y + dy, z + dz)
                if n in seen:
                    continue
                if dy == 1 and not passable(g.get((x, y + 2, z))):
                    continue
                if stand(*n):
                    seen.add(n)
                    q.append(n)
    return seen, g


def lights_of(g):
    return [(p, LIGHTS[block_id(s)]) for p, s in g.items() if block_id(s) in LIGHTS]


def light_at(lights, x, y, z):
    """Block light at a cell: the brightest light less its Manhattan distance (occlusion ignored)."""
    best = 0
    for (lx, ly, lz), lv in lights:
        best = max(best, lv - abs(lx - x) - abs(ly - y) - abs(lz - z))
    return best


def dark_cells(doc, g):
    """Every roofed cell a mob could stand on whose feet get no block light."""
    W, D, Hh = dims(doc)
    stand = stand_fn(g, W, D)
    lights = lights_of(g)
    out = []
    for x in range(W):
        for z in range(D):
            for y in range(1, Hh - 1):
                if not stand(x, y, z):
                    continue
                roofed = any(g.get((x, yy, z)) is not None and block_id(g[(x, yy, z)]) not in MOD_AIR
                             for yy in range(y + 2, Hh))
                if roofed and light_at(lights, x, y, z) < 1:
                    out.append((x, y, z))
    return out


def light_up(level, b, lower_states):
    """Sets lights into the floor until no roofed standing cell is dark."""
    for _ in range(200):
        doc = to_doc(level, b, lower_states)
        g = grid_of(doc)
        dark = dark_cells(doc, g)
        if not dark:
            return doc
        lights = lights_of(g)
        x, y, z = min(dark, key=lambda c: (light_at(lights, *c), c))
        spots = [(abs(fx - x) + abs(fz - z), fx, fz) for fx in range(b.w) for fz in range(b.d)
                 if b.get(fx, 1, fz) in (None, AIR) and b.get(fx, 0, fz) == QUAY]
        if not spots:
            break
        _, fx, fz = min(spots)
        b.set(fx, 0, fz, LIGHT)
    raise SystemExit("%s: could not light every roofed cell" % bid_of(level))


def manifest_entries():
    with open(MANIFEST, encoding="utf-8") as f:
        return {e["id"]: e for e in json.load(f)["entries"]}


def check(bid, doc, lang, all_docs, manifest):
    problems = []
    pal = doc["palette"]
    W, D, Hh = dims(doc)
    if doc.get("stage") not in STAGES:
        problems.append("stage %r (settled or growing; never founding)" % doc.get("stage"))
    if not doc.get("materials"):
        problems.append("no materials")
    if W > MAX_W or D > MAX_W or Hh > MAX_H:
        problems.append("size %dx%dx%d over %dx%dx%d" % (W, D, Hh, MAX_W, MAX_W, MAX_H))
    if doc.get("unlocks") != ["nerocolonies:fisher"]:
        problems.append("unlocks %r, not the Fisher" % doc.get("unlocks"))
    for k, s in pal.items():
        if len(k) != 1:
            problems.append("palette key %r" % k)
        b = block_id(s)
        if b in MOD_AIR:
            continue
        nsp, name = b.split(":", 1)
        if nsp not in ALLOWED_NS:
            problems.append("impure block %s" % b)
        elif nsp == OWN:
            e = manifest.get(name)
            if not (os.path.exists(os.path.join(BLOCKSTATES, name + ".json"))
                    and os.path.exists(os.path.join(ITEMS, name + ".json"))):
                problems.append("unknown NeroShips block or block without an item: %s" % b)
            elif e is None or e.get("block_entity") is not None:
                problems.append("NeroShips block %s has a block entity" % b)
            elif "helm" in name or e.get("group") == "helms":
                problems.append("a helm (%s) may never be in a blueprint" % b)
            elif b not in ALLOWED_OWN:
                problems.append("NeroShips block %s is not on the Harbour's list" % b)
        elif nsp == "nerolandcore" and name not in CORE_BLOCKS:
            problems.append("unchecked Neroland Core block %s" % b)
        elif nsp == "nerocolonies":
            problems.append("unexpected NeroColonies block %s" % b)
    for m in doc.get("materials", []):
        if m["item"].split(":", 1)[0] not in ALLOWED_NS:
            problems.append("impure material %s" % m["item"])
        if m.get("count", 0) <= 0:
            problems.append("material %s with no count" % m["item"])
    up = doc.get("upgrade_to")
    if up:
        if not up.startswith(OWN + ":"):
            problems.append("upgrade_to %s leaves the namespace" % up)
        target = all_docs.get(up.split(":", 1)[1])
        if target is None:
            problems.append("upgrade_to %s missing" % up)
        else:
            tw, td, _ = dims(target)
            if tw < W or td < D:
                problems.append("upgrade_to %s shrinks" % up)
    g = grid_of(doc)
    for x in range(W):
        for z in range(D):
            s = g.get((x, 0, z))
            if s is None or block_id(s) in MOD_AIR:
                problems.append("floor hole at %d,%d" % (x, z))
    for (x, y, z), s in g.items():
        if y == 0 or block_id(s) in MOD_AIR:
            continue
        if not any((g.get(p) is not None and block_id(g[p]) not in MOD_AIR) for p in (
                (x + a, y + b2, z + c2) for a in (-1, 0, 1) for b2 in (-1, 0, 1) for c2 in (-1, 0, 1)
                if (a, b2, c2) != (0, 0, 0))):
            problems.append("%s at %d,%d,%d floats" % (block_id(s), x, y, z))
    # Wall-hung pieces need the block behind them.
    for (x, y, z), s in g.items():
        if block_id(s) in (block_id(PENNANT), block_id(FENDER), block_id(LIFE_RING)) and "face=floor" not in s:
            back = {"facing=east": (-1, 0), "facing=west": (1, 0), "facing=south": (0, -1),
                    "facing=north": (0, 1)}
            for key, (dx, dz) in back.items():
                if key in s:
                    behind = g.get((x + dx, y, z + dz))
                    if behind is None or block_id(behind) in MOD_AIR:
                        problems.append("%s at %d,%d,%d has nothing behind it" % (block_id(s), x, y, z))
    if not any(block_id(s) in LIGHTS for s in pal.values()):
        problems.append("no light")
    dark = dark_cells(doc, g)
    if dark:
        problems.append("%d roofed standing cells at block light 0, e.g. %d,%d,%d" % ((len(dark),) + dark[0]))
    seen, g = walk(doc)
    if not seen:
        problems.append("no south (+Z) entrance")
    for (x, y, z), s in g.items():
        if block_id(s) not in FIXTURES:
            continue
        near = any((x + dx, y + dy, z + dz) in seen for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1))
                   for dy in range(-3, 2))
        if not near:
            problems.append("%s at %d,%d,%d cannot be reached on foot" % (block_id(s), x, y, z))
    if doc["name"] not in lang:
        problems.append("display name %s missing from en_us" % doc["name"])
    return problems


def count(doc, blocks):
    return sum(1 for s in grid_of(doc).values() if block_id(s) in blocks)


def check_chain(docs):
    """Each level adds fittings and the bill rises."""
    problems = []
    for level in LEVELS[1:]:
        doc, below = docs[bid_of(level)], docs[bid_of(level - 1)]
        if count(doc, FIXTURES) <= count(below, FIXTURES):
            problems.append("%s: no more fittings than the level below" % bid_of(level))
        if sum(m["count"] for m in doc["materials"]) <= sum(m["count"] for m in below["materials"]):
            problems.append("%s: the bill does not rise" % bid_of(level))
    return problems


def load_lang():
    with open(LANG, encoding="utf-8") as f:
        return json.load(f)


def summary(docs):
    print("%-10s %-6s %-8s %-7s %5s %s" % ("id", "cat", "stage", "WxDxH", "bill", "fittings"))
    for bid in sorted(docs):
        d = docs[bid]
        W, D, Hh = dims(d)
        print("%-10s %-6s %-8s %-7s %5d %d" % (bid, d["category"], d["stage"], "%dx%dx%d" % (W, D, Hh),
                                              sum(x["count"] for x in d["materials"]), count(d, FIXTURES)))


def build():
    docs = {}
    lower_states = []
    for level in LEVELS:
        doc = light_up(level, harbour(level), lower_states)
        docs[bid_of(level)] = doc
        lower_states = list(grid_of(doc).values())
    return docs


def main(argv):
    check_only = "--check" in argv
    docs = build()
    texts = {os.path.join(OUT_DIR, bid + ".json"): dumps(doc) for bid, doc in docs.items()}
    texts[MORALE] = json.dumps(morale_doc(), indent=2) + "\n"
    drift = 0
    if check_only:
        for path, text in sorted(texts.items()):
            if not os.path.exists(path) or open(path, encoding="utf-8").read() != text:
                print("DRIFT %s" % os.path.relpath(path, ROOT))
                drift += 1
        if os.path.isdir(OUT_DIR):
            for f in sorted(os.listdir(OUT_DIR)):
                if f.endswith(".json") and os.path.join(OUT_DIR, f) not in texts:
                    print("DRIFT %s (no longer generated)" % os.path.relpath(os.path.join(OUT_DIR, f), ROOT))
                    drift += 1
    else:
        os.makedirs(OUT_DIR, exist_ok=True)
        os.makedirs(os.path.dirname(MORALE), exist_ok=True)
        for f in os.listdir(OUT_DIR):
            if f.endswith(".json") and os.path.join(OUT_DIR, f) not in texts:
                os.remove(os.path.join(OUT_DIR, f))
        for path, text in texts.items():
            with open(path, "w", encoding="utf-8", newline="\n") as f:
                f.write(text)
        print("wrote %d blueprints and the morale file" % len(docs))
    for path in texts:
        if os.path.exists(path):
            with open(path, encoding="utf-8") as f:
                json.load(f)
    lang = load_lang()
    names = {"blueprint.neroships.%s" % bid_of(level): NAMES[level] for level in LEVELS}
    missing = 0
    for k, v in sorted(names.items()):
        if lang.get(k) != v:
            print("LANG en_us needs %s: %s" % (json.dumps(k), json.dumps(v)))
            missing += 1
    summary(docs)
    failed = drift + missing
    manifest = manifest_entries()
    for bid in sorted(docs):
        for p in check(bid, docs[bid], lang, docs, manifest):
            print("ERROR %s: %s" % (bid, p))
            failed += 1
    for p in check_chain(docs):
        print("ERROR %s" % p)
        failed += 1
    print("%d blueprints, %d problems" % (len(docs), failed))
    return 1 if failed else 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
