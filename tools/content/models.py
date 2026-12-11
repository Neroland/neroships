"""Hand-designed element models for the non-cube NeroShips blocks.

Every model is drawn facing north (front or bow toward -z) in 1/16 block units. Faces carry no ``uv`` unless
stated, so Minecraft reads each face from the texture at the element's own position: material textures tile, and
detail textures (dials, screens, arrows) are painted where their face reads them. A texture variable has the
same name as its texture file under ``textures/block``.

``build()`` returns {model name: model JSON}. Edit here, then run ``python3 tools/gen_resources.py``.
"""

FACES = ("down", "up", "north", "south", "west", "east")
NS = "neroships:block/"


def box(x1, y1, z1, x2, y2, z2, tex, rot=None, only=None, skip=(), uv=None, **face):
    """One cuboid. ``tex`` is the default texture; ``up="name"`` (or any face) overrides one face, and a dict
    such as ``north={"texture": "barrel_end", "uv": [0, 0, 16, 16], "rotation": 90}`` sets a face in full."""
    faces = {}
    lo, hi = (x1, y1, z1), (x2, y2, z2)
    edge = {"down": (1, lo), "up": (1, hi), "north": (2, lo), "south": (2, hi), "west": (0, lo), "east": (0, hi)}
    for f in FACES:
        if (only and f not in only) or f in skip:
            continue
        spec = face.get(f, tex)
        out = dict(spec) if isinstance(spec, dict) else {"texture": spec}
        out["texture"] = "#" + out["texture"]
        if uv is not None and "uv" not in out:
            out["uv"] = uv
        axis, corner = edge[f]
        if rot is None and corner[axis] in (0, 16):
            out["cullface"] = f
        faces[f] = out
    el = {"from": [x1, y1, z1], "to": [x2, y2, z2], "faces": faces}
    if rot:
        el["rotation"] = {"origin": rot[2], "axis": rot[0], "angle": rot[1]}
    return el


def turn(el, quarters):
    """The element turned clockwise (seen from above) about the block centre: north -> east -> south -> west."""
    order = ("north", "east", "south", "west")
    for _ in range(quarters % 4):
        (x1, y1, z1), (x2, y2, z2) = el["from"], el["to"]
        faces = {}
        for f, spec in el["faces"].items():
            g = order[(order.index(f) + 1) % 4] if f in order else f
            spec = dict(spec)
            if "cullface" in spec:
                spec["cullface"] = g
            faces[g] = spec
        el = {"from": [16 - z2, y1, x1], "to": [16 - z1, y2, x2], "faces": faces}
    return el


def model(elements, particle, parent="minecraft:block/block", extra=None):
    used = []
    for el in elements:
        for spec in el["faces"].values():
            name = spec["texture"][1:]
            if name not in used:
                used.append(name)
    textures = {"particle": NS + particle}
    for name in sorted(used):
        textures[name] = NS + name
    out = {"parent": parent, "textures": textures, "elements": elements}
    if extra:
        out.update(extra)
    return out


def wheel(z, cy, rim, hub):
    """A ship's wheel in the x-y plane, one unit thick from z, centred on (8, cy)."""
    a, b = z, z + 1
    return [
        box(5, cy + 4.5, a, 11, cy + 5.5, b, rim), box(5, cy - 5.5, a, 11, cy - 4.5, b, rim),
        box(2.5, cy - 3, a, 3.5, cy + 3, b, rim), box(12.5, cy - 3, a, 13.5, cy + 3, b, rim),
        box(3.5, cy + 3, a, 5, cy + 4.5, b, rim), box(11, cy + 3, a, 12.5, cy + 4.5, b, rim),
        box(3.5, cy - 4.5, a, 5, cy - 3, b, rim), box(11, cy - 4.5, a, 12.5, cy - 3, b, rim),
        box(7.5, cy - 4.5, a + 0.1, 8.5, cy + 4.5, b - 0.1, rim),
        box(3.5, cy - 0.5, a + 0.15, 12.5, cy + 0.5, b - 0.15, rim),
        box(7.5, cy - 5, a + 0.2, 8.5, cy + 5, b - 0.2, rim, rot=("z", 45, [8, cy, a + 0.5])),
        box(7.5, cy - 5, a + 0.25, 8.5, cy + 5, b - 0.25, rim, rot=("z", -45, [8, cy, a + 0.5])),
        box(7.5, cy + 5.5, a + 0.1, 8.5, cy + 6.5, b - 0.1, rim), box(7.5, cy - 6.5, a + 0.1, 8.5, cy - 5.5, b - 0.1, rim),
        box(1.5, cy - 0.5, a + 0.1, 2.5, cy + 0.5, b - 0.1, rim), box(13.5, cy - 0.5, a + 0.1, 14.5, cy + 0.5, b - 0.1, rim),
        box(7, cy - 1, a - 0.25, 9, cy + 1, b + 0.25, hub),
    ]


def build():
    m = {}
    W, BR, ST, IR, RP = "mahogany", "brass", "steel", "dark_iron", "rope"
    CV = "sail_white"

    # --- helms: facing = the bow; the wheel is on the stern side, where the pilot stands ---
    m["ship_helm"] = model([
        box(3, 0, 3, 13, 2, 13, W), box(5, 2, 5, 11, 10, 11, W), box(4.5, 7, 4.5, 11.5, 8, 11.5, BR),
        box(4, 10, 4, 12, 11, 12, BR, up="helm_top"), box(7.5, 9, 11, 8.5, 10, 12, BR),
    ] + wheel(12, 9.5, W, BR), W)
    m["brass_helm"] = model([
        box(3, 0, 3, 13, 1, 13, W), box(4, 1, 4, 12, 2, 12, BR), box(6, 2, 6, 10, 10, 10, BR),
        box(5.5, 5, 5.5, 10.5, 6, 10.5, W), box(4, 10, 4, 12, 11, 12, BR, up="brass_helm_top"),
        box(7.5, 9, 10, 8.5, 10, 12, BR),
    ] + wheel(12, 9.5, BR, W), BR)
    m["steel_helm"] = model([
        box(2, 0, 3, 14, 9, 12, ST), box(1, 0, 2, 15, 1, 13, IR),
        box(2, 9, 3, 14, 13, 7, ST, south="steel_helm_screen"), box(2, 9, 7, 14, 10, 12, ST, up="steel_helm_desk"),
        box(7.5, 10, 9.5, 8.5, 12, 10.5, IR), box(5, 12, 9.5, 11, 13, 10.5, IR),
        box(4, 11, 9.5, 5, 14.5, 10.5, "glow_azure"), box(11, 11, 9.5, 12, 14.5, 10.5, "glow_azure"),
    ], ST)

    # --- face-attached, drawn lying on the floor; on a wall the model's south end points up ---
    m["anchor"] = model([
        box(7, 0, 3, 9, 2, 13, IR), box(4, 0.25, 10.5, 12, 1.75, 11.5, IR),
        box(6, 0, 13, 10, 2, 14, IR), box(6, 0, 15, 10, 2, 16, IR), box(6, 0, 14, 7, 2, 15, IR), box(9, 0, 14, 10, 2, 15, IR),
        box(3, 0, 2, 7, 2, 3.5, IR), box(9, 0, 2, 13, 2, 3.5, IR), box(7, 0, 1, 9, 2, 3, IR),
        box(2, 0, 3.5, 3.5, 2, 6, IR), box(12.5, 0, 3.5, 14, 2, 6, IR),
        box(1, 0.25, 5, 2, 1.75, 7, IR), box(3.5, 0.25, 5, 4.5, 1.75, 6.5, IR),
        box(14, 0.25, 5, 15, 1.75, 7, IR), box(11.5, 0.25, 5, 12.5, 1.75, 6.5, IR),
    ], IR)
    ring = dict(up="life_ring", down="life_ring")
    m["life_ring"] = model([
        box(5, 0, 2, 11, 2.5, 5, CV, **ring), box(5, 0, 11, 11, 2.5, 14, CV, **ring),
        box(2, 0, 5, 5, 2.5, 11, CV, **ring), box(11, 0, 5, 14, 2.5, 11, CV, **ring),
        box(3, 0, 3, 5, 2.5, 5, CV, **ring), box(11, 0, 3, 13, 2.5, 5, CV, **ring),
        box(3, 0, 11, 5, 2.5, 13, CV, **ring), box(11, 0, 11, 13, 2.5, 13, CV, **ring),
    ], "life_ring")
    m["ship_plaque"] = model([box(3, 0, 5, 13, 1, 11, BR, up="ship_plaque")], BR)

    # --- deck fittings ---
    m["capstan"] = model([
        box(2, 0, 2, 14, 1, 14, BR), box(3, 1, 3, 13, 2, 13, W), box(5, 2, 5, 11, 11, 11, W),
        box(4.5, 4, 4.5, 11.5, 8, 11.5, RP), box(4, 11, 4, 12, 14, 12, W), box(6, 14, 6, 10, 15, 10, BR),
        box(0, 12, 7.5, 4, 13, 8.5, W), box(12, 12, 7.5, 16, 13, 8.5, W),
        box(7.5, 12, 0, 8.5, 13, 4, W), box(7.5, 12, 12, 8.5, 13, 16, W),
    ], W)
    m["ships_bell"] = model([
        box(2, 0, 7, 4, 14, 9, W), box(12, 0, 7, 14, 14, 9, W), box(1, 0, 5, 5, 1, 11, W), box(11, 0, 5, 15, 1, 11, W),
        box(2, 14, 7, 14, 16, 9, W), box(7, 12, 7, 9, 14, 9, BR), box(5.5, 8, 5.5, 10.5, 12, 10.5, BR),
        box(4.5, 6, 4.5, 11.5, 8, 11.5, BR), box(7.5, 4.5, 7.5, 8.5, 6, 8.5, IR), box(7.75, 2, 7.75, 8.25, 4.5, 8.25, RP),
    ], BR)
    m["binnacle"] = model([
        box(4, 0, 4, 12, 2, 12, W), box(5.5, 2, 5.5, 10.5, 9, 10.5, W), box(5, 9, 5, 11, 10, 11, BR),
        box(4, 10, 4, 12, 13, 12, BR, up="binnacle_dial"),
        box(2, 9.5, 7, 4, 11.5, 9, "paint_red"), box(12, 9.5, 7, 14, 11.5, 9, "paint_green"),
        box(3, 10, 7.5, 4, 11, 8.5, BR), box(7.5, 13, 4, 8.5, 14, 5, "glow_azure"),
    ], BR)
    m["depth_sounder"] = model([
        box(3, 0, 4, 13, 2, 12, IR), box(4, 2, 5, 12, 9, 11, ST, north="depth_sounder_display"),
        box(12, 4, 7, 14, 8, 9, BR), box(14, 5.5, 7.5, 15, 6.5, 8.5, IR), box(6, 9, 6, 10, 11, 10, RP),
        box(5.5, 11, 5.5, 10.5, 11.5, 10.5, BR), box(7.75, 0, 12, 8.25, 9, 12.5, RP),
    ], ST)
    m["chart_table"] = model([
        box(1, 0, 1, 3, 12, 3, W), box(13, 0, 1, 15, 12, 3, W), box(1, 0, 13, 3, 12, 15, W), box(13, 0, 13, 15, 12, 15, W),
        box(0, 12, 0, 16, 14, 16, W, up="chart_table_top"), box(3, 9, 2, 13, 12, 14, W),
        box(7.5, 10, 1.5, 8.5, 11, 2, BR), box(3, 3, 2.25, 13, 4, 2.75, W), box(3, 3, 13.25, 13, 4, 13.75, W),
    ], W)
    m["captains_chair"] = model([
        box(3, 0, 3, 5, 6, 5, W), box(11, 0, 3, 13, 6, 5, W), box(3, 0, 11, 5, 6, 13, W), box(11, 0, 11, 13, 6, 13, W),
        box(3, 6, 3, 13, 8, 13, W), box(4, 8, 4, 12, 9, 11, "sail_light_blue"),
        box(3, 8, 11, 13, 16, 13, W), box(4.5, 10, 10.5, 11.5, 15, 11, "sail_light_blue"),
        box(2, 11, 4, 4, 12, 12, W), box(12, 11, 4, 14, 12, 12, W),
        box(2.5, 8, 4.5, 3.5, 11, 5.5, BR), box(12.5, 8, 4.5, 13.5, 11, 5.5, BR),
    ], W)
    m["deck_bench"] = model([
        box(0, 6, 3, 16, 8, 12, W), box(1, 0, 4, 3, 6, 6, IR), box(13, 0, 4, 15, 6, 6, IR),
        box(1, 0, 10, 3, 6, 12, IR), box(13, 0, 10, 15, 6, 12, IR),
        box(0, 10, 12, 16, 15, 13, W), box(1, 6, 12, 3, 10, 13, IR), box(13, 6, 12, 15, 10, 13, IR),
        box(1, 1, 6, 3, 2, 10, IR), box(13, 1, 6, 15, 2, 10, IR),
    ], W)
    # hammock: facing points from the foot cell to the head cell; the cloth sags toward the join
    m["hammock_head"] = model([
        box(2, 9, 0, 14, 10, 3, CV), box(2, 7, 3, 14, 8, 7, CV), box(2, 5, 7, 14, 6, 11, CV), box(2, 4, 11, 14, 5, 16, CV),
        box(2, 8, 2.5, 14, 9, 3, CV), box(2, 6, 6.5, 14, 7, 7, CV),
        box(4, 8, 3.5, 12, 9.5, 6.5, "sail_light_blue"),
        box(3, 10, 0, 4, 12, 1, RP), box(12, 10, 0, 13, 12, 1, RP), box(3, 12, 0, 13, 13, 1, RP),
    ], CV)
    m["hammock_foot"] = model([
        box(2, 9, 13, 14, 10, 16, CV), box(2, 7, 9, 14, 8, 13, CV), box(2, 5, 5, 14, 6, 9, CV), box(2, 4, 0, 14, 5, 5, CV),
        box(2, 8, 13, 14, 9, 13.5, CV), box(2, 6, 9, 14, 7, 9.5, CV),
        box(3, 10, 15, 4, 12, 16, RP), box(12, 10, 15, 13, 12, 16, RP), box(3, 12, 15, 13, 13, 16, RP),
    ], CV)
    end = {"texture": "barrel_end", "uv": [0, 0, 16, 16]}
    stave = {"texture": "barrel_side", "rotation": 90}
    def barrel(x1, y1, x2, y2):
        return box(x1, y1, 1, x2, y2, 15, "barrel_side", north=end, south=end, up=stave, down=stave)
    m["cargo_barrel_rack"] = model([
        box(0, 0, 2, 16, 1, 4, W), box(0, 0, 12, 16, 1, 14, W), box(7.5, 1, 2, 8.5, 3, 14, W),
        barrel(0.5, 1, 7.5, 8), barrel(8.5, 1, 15.5, 8), barrel(4.5, 8, 11.5, 15),
    ], "barrel_side")

    def lantern(dy, hanging):
        els = [
            box(5, dy, 5, 11, dy + 1, 11, BR), box(6, dy + 1, 6, 10, dy + 8, 10, "glow_warm"),
            box(5.5, dy + 1, 5.5, 6.5, dy + 8, 6.5, BR), box(9.5, dy + 1, 5.5, 10.5, dy + 8, 6.5, BR),
            box(5.5, dy + 1, 9.5, 6.5, dy + 8, 10.5, BR), box(9.5, dy + 1, 9.5, 10.5, dy + 8, 10.5, BR),
            box(5, dy + 8, 5, 11, dy + 9, 11, BR), box(6.5, dy + 9, 6.5, 9.5, dy + 10, 9.5, BR),
        ]
        if hanging:
            els += [box(7.5, dy + 10, 7.5, 8.5, 16, 8.5, IR)]
        else:
            els += [box(6.5, dy + 10, 7.5, 7, dy + 12, 8.5, BR), box(9, dy + 10, 7.5, 9.5, dy + 12, 8.5, BR),
                    box(6.5, dy + 12, 7.5, 9.5, dy + 12.5, 8.5, BR)]
        return model(els, BR)
    m["ships_lantern"] = lantern(0, False)
    m["ships_lantern_hanging"] = lantern(3, True)

    def signal(front):
        return model([
            box(5, 0, 5, 11, 1, 11, IR), box(7.5, 1, 7.5, 8.5, 5, 8.5, IR),
            box(4, 5, 5, 12, 13, 12, ST, north=front), box(3.5, 13, 3, 12.5, 14, 12, IR),
            box(3, 8, 7.5, 4, 10, 9.5, BR), box(12, 8, 7.5, 13, 10, 9.5, BR), box(7, 8, 12, 9, 10, 14, BR),
        ], ST)
    m["signal_lamp"] = signal("signal_lamp_front")
    m["signal_lamp_lit"] = signal("signal_lamp_front_lit")

    # --- figureheads: facing = the way it looks; mounted against the block behind (south) ---
    SB, SP = "figurehead_seabird", "figurehead_serpent"
    m["seabird_figurehead"] = model([
        box(5, 3, 9, 11, 9, 16, SB), box(6, 7, 5, 10, 13, 10, SB), box(6, 11, 1.5, 10, 15, 6, SB),
        box(7, 12, 0, 9, 13.5, 1.5, BR), box(7.5, 11.5, 0.5, 8.5, 12, 1.5, BR),
        box(5.8, 13, 3, 6.2, 14, 4, IR), box(9.8, 13, 3, 10.2, 14, 4, IR),
        box(2, 5, 9, 5, 11, 16, SB), box(11, 5, 9, 14, 11, 16, SB),
        box(1, 8, 12, 2, 12, 16, SB), box(14, 8, 12, 15, 12, 16, SB), box(7, 15, 2.5, 9, 16, 5, BR),
    ], SB)
    m["serpent_figurehead"] = model([
        box(5.5, 0, 11, 10.5, 6, 16, SP), box(6, 4, 7, 10, 10, 12, SP), box(6, 8, 3, 10, 14, 8, SP),
        box(5, 11, 0, 11, 16, 5, SP), box(6, 9.5, 0, 10, 11, 3, SP),
        box(4.8, 13.5, 1.5, 5.2, 14.5, 2.5, "glow_azure"), box(10.8, 13.5, 1.5, 11.2, 14.5, 2.5, "glow_azure"),
        box(7.5, 14, 5, 8.5, 16, 8, "sail_light_blue"), box(7.5, 10, 8, 8.5, 13, 9, "sail_light_blue"),
        box(7.5, 6, 12, 8.5, 9, 13, "sail_light_blue"),
    ], SP)

    # --- rigging ---
    m["flagpole"] = model([box(7, 0, 7, 9, 16, 9, "steel_mast_side")], "steel_mast_side")
    for name, side, endt in (("wooden_mast", "wooden_mast_side", "wooden_mast_end"),
                             ("steel_mast", "steel_mast_side", "steel_mast_end")):
        m[name] = model([box(3, 0, 3, 13, 16, 13, side, up=endt, down=endt)], side)
    m["spar"] = model([box(5, 0, 5, 11, 16, 11, "wooden_mast_side", up="wooden_mast_end", down="wooden_mast_end")],
                      "wooden_mast_side")
    from art.palette import DYE_NAMES
    for colour in DYE_NAMES:
        tex = "sail_" + colour
        m[tex] = model([box(0, 0, 7, 16, 16, 9, tex)], tex)
        m[tex + "_furled"] = model([
            box(0, 11, 5.5, 16, 15.75, 10.5, tex),
            box(2.5, 10.75, 5.25, 3.5, 16, 10.75, RP), box(7.5, 10.75, 5.25, 8.5, 16, 10.75, RP),
            box(12.5, 10.75, 5.25, 13.5, 16, 10.75, RP),
        ], tex)
        pen = "pennant_" + colour
        m[pen] = model([
            {"from": [8, 4, 0], "to": [8, 14, 16], "faces": {
                "east": {"texture": "#" + pen, "uv": [0, 2, 16, 12]},
                "west": {"texture": "#" + pen, "uv": [16, 2, 0, 12]}}},
            box(7.75, 12.5, 16, 8.25, 13, 23, RP, uv=[0, 0, 7, 0.5]), box(7.75, 5, 16, 8.25, 5.5, 23, RP, uv=[0, 0, 7, 0.5]),
        ], pen, extra={"ambientocclusion": False})
    m["propeller"] = model([
        box(7, 7, 8, 9, 9, 16, ST), box(6, 6, 4, 10, 10, 8, BR), box(7, 7, 3, 9, 9, 4, BR),
        box(6, 10, 5.5, 10, 16, 6.5, BR, rot=("y", 22.5, [8, 13, 6])),
        box(6, 0, 5.5, 10, 6, 6.5, BR, rot=("y", -22.5, [8, 3, 6])),
        box(0, 6, 5.5, 6, 10, 6.5, BR, rot=("x", 22.5, [3, 8, 6])),
        box(10, 6, 5.5, 16, 10, 6.5, BR, rot=("x", -22.5, [13, 8, 6])),
    ], BR)
    m["funnel"] = model([box(2, 0, 2, 14, 16, 14, "funnel_side", up="funnel_top", down="funnel_top")], "funnel_side")
    m["fender"] = model([
        box(5, 2, 11, 11, 12, 16, "fender"), box(6, 12, 12, 10, 13, 15, "fender"), box(6, 1, 12, 10, 2, 15, "fender"),
        box(7.5, 13, 13, 8.5, 16, 14, RP),
    ], "fender")
    m["gangway"] = model([
        box(1, 0, 0, 15, 2, 16, "oiled_deck_planking"), box(0, 0, 0, 1, 4, 16, W), box(15, 0, 0, 16, 4, 16, W),
        box(2, 2, 2.5, 14, 2.5, 3.5, W), box(2, 2, 7.5, 14, 2.5, 8.5, W), box(2, 2, 12.5, 14, 2.5, 13.5, W),
    ], "oiled_deck_planking")

    # --- railings: pane-like multipart, a post plus one arm per connected side ---
    for name, tex in (("wooden_deck_railing", W), ("brass_deck_railing", BR), ("steel_deck_railing", ST)):
        post = [box(7, 0, 7, 9, 16, 9, tex)]
        side = [box(7, 14, 0, 9, 16, 7, tex), box(7.5, 7, 0, 8.5, 8, 7, tex), box(7.5, 0, 3, 8.5, 14, 4, tex)]
        m[name + "_post"] = model(post, tex)
        m[name + "_side"] = model(side, tex)
        m[name + "_inventory"] = model(post + [turn(e, 1) for e in side] + [turn(e, 3) for e in side], tex)
    post = [box(6.5, 0, 6.5, 9.5, 14, 9.5, W), box(6, 14, 6, 10, 15, 10, BR), box(7, 15, 7, 9, 16, 9, BR)]
    side = [box(7.5, 11, 0, 8.5, 12, 6.5, RP), box(7.5, 5, 0, 8.5, 6, 6.5, RP)]
    m["rope_fence_post"] = model(post, W)
    m["rope_fence_side"] = model(side, RP)
    m["rope_fence_inventory"] = model(post + [turn(e, 1) for e in side] + [turn(e, 3) for e in side], W)

    # --- harbour ---
    m["bollard"] = model([
        box(3, 0, 3, 13, 2, 13, IR), box(5, 2, 5, 11, 9, 11, IR), box(4, 9, 4, 12, 11, 12, IR),
        box(2, 6, 7, 14, 7.5, 9, IR), box(6, 11, 6, 10, 11.5, 10, "glow_azure"),
    ], IR)
    m["mooring_post"] = model([
        box(5, 0, 5, 11, 14, 11, "mooring_post_side", up="wooden_mast_end", down="wooden_mast_end"),
        box(4.5, 8, 4.5, 11.5, 11, 11.5, RP), box(4.5, 14, 4.5, 11.5, 15, 11.5, IR), box(5.5, 15, 5.5, 10.5, 16, 10.5, IR),
    ], "mooring_post_side")
    for colour in ("red", "green"):
        hull, lamp = "buoy_" + colour, "glow_" + colour
        m["channel_buoy_" + colour] = model([
            box(3, 0, 3, 13, 4, 13, hull), box(4, 4, 4, 12, 8, 12, hull),
            box(5, 8, 5, 6, 13, 6, hull), box(10, 8, 5, 11, 13, 6, hull),
            box(5, 8, 10, 6, 13, 11, hull), box(10, 8, 10, 11, 13, 11, hull),
            box(5, 13, 5, 11, 14, 11, hull), box(7, 14, 7, 9, 16, 9, lamp),
        ], hull)
    def harbour_light(lamp):
        return model([
            box(3, 0, 3, 13, 3, 13, "paint_white"), box(5, 3, 5, 11, 9, 11, "beacon_stripes"),
            box(4, 9, 4, 12, 10, 12, IR), box(5.5, 10, 5.5, 10.5, 14, 10.5, lamp),
            box(4.5, 14, 4.5, 11.5, 15, 11.5, IR), box(7.5, 15, 7.5, 8.5, 16, 8.5, BR),
        ], "paint_white")
    m["harbour_light"] = harbour_light("glow_warm")
    m["harbour_light_off"] = harbour_light(IR)
    m["pier_nameboard"] = model([
        box(1, 0, 7, 3, 16, 9, W), box(13, 0, 7, 15, 16, 9, W),
        box(0, 8, 7.5, 16, 15, 8.5, W, north="nameboard", south="nameboard"),
    ], W)
    m["berth_marker"] = model([
        box(4, 0, 4, 12, 1, 12, IR), box(6, 1, 6, 10, 12, 10, "marker_stripes"),
        box(5, 12, 5, 11, 13, 11, IR), box(6.5, 13, 6.5, 9.5, 15, 9.5, "glow_azure"),
    ], "marker_stripes")
    return m
