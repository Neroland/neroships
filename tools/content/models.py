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
    # steel helm: a plinth and column, a sloped desk toward the pilot, a hooded screen at the bow edge and a small
    # steel wheel on the stern side
    cy = 6.5
    m["steel_helm"] = model([
        box(2, 0, 3, 14, 1, 13, IR), box(3, 1, 4, 13, 2, 12, ST), box(5, 2, 5.5, 11, 8, 10.5, ST),
        box(4.9, 4, 5.4, 11.1, 4.75, 10.6, "glow_azure"),
        box(2, 8, 3, 14, 10, 12, ST), box(1.5, 9.5, 2.5, 14.5, 10.25, 12.5, IR),
        box(2.5, 10, 4, 13.5, 11.5, 11.5, ST, rot=("x", 22.5, [8, 10, 11.5]),
            up={"texture": "steel_helm_desk", "uv": [2.5, 7, 13.5, 14.5]}),
        box(2, 10, 2.5, 14, 16, 4, ST, south={"texture": "steel_helm_screen", "uv": [2, 2, 14, 8]}),
        box(1.5, 15.5, 2, 14.5, 16, 5, IR), box(1.5, 10, 2.25, 2, 15.5, 4.5, IR), box(14, 10, 2.25, 14.5, 15.5, 4.5, IR),
        # throttle
        box(12, 10.5, 8, 13, 13.5, 9, IR, rot=("x", -22.5, [12.5, 10.5, 8.5])),
        box(11.75, 13, 6.4, 13.25, 14.25, 7.9, "glow_azure"),
        # wheel
        box(7.5, cy - 0.5, 10.5, 8.5, cy + 0.5, 13, IR),
        box(6.5, cy + 3, 13, 9.5, cy + 4, 14, ST), box(6.5, cy - 4, 13, 9.5, cy - 3, 14, ST),
        box(4, cy - 1.5, 13, 5, cy + 1.5, 14, ST), box(11, cy - 1.5, 13, 12, cy + 1.5, 14, ST),
        box(5, cy + 1.5, 13, 6.5, cy + 3, 14, ST), box(9.5, cy + 1.5, 13, 11, cy + 3, 14, ST),
        box(5, cy - 3, 13, 6.5, cy - 1.5, 14, ST), box(9.5, cy - 3, 13, 11, cy - 1.5, 14, ST),
        box(5, cy - 0.4, 13.15, 11, cy + 0.4, 13.85, IR), box(7.6, cy - 3, 13.1, 8.4, cy + 3, 13.9, IR),
        box(7, cy - 1, 12.75, 9, cy + 1, 14.25, "glow_azure"),
    ], ST)

    # --- face-attached, drawn lying on the floor; on a wall the model's south end points up ---
    # anchor: ring and stock at the south (upper) end, the crown and two flukes at the north end
    def arm(sign):
        a, o = 45 * sign, [8, 1, 2.75]
        x = lambda v: 8 - sign * (8 - v)
        lo = lambda p, q: (min(x(p), x(q)), max(x(p), x(q)))
        (a1, a2), (f1, f2), (t1, t2) = lo(2.5, 8), lo(1.25, 3.5), lo(0.5, 1.25)
        return [box(a1, 0.1, 1.9, a2, 1.9, 3.6, IR, rot=("y", a, o)),
                box(f1, 0, 1.4, f2, 1.5, 4.1, IR, rot=("y", a, o)),
                box(t1, 0.2, 2.1, t2, 1.3, 3.4, IR, rot=("y", a, o))]
    m["anchor"] = model([
        box(7, 0, 2.5, 9, 2.25, 12.5, IR), box(6.5, 0, 1.25, 9.5, 2, 3.25, IR),
        box(6.75, 0.1, 9, 9.25, 2.4, 9.75, BR),
        box(2.5, 0.25, 10.5, 13.5, 2.25, 12, W), box(2, 0, 10.25, 3, 2.5, 12.25, IR), box(13, 0, 10.25, 14, 2.5, 12.25, IR),
        box(7.25, 0.4, 12.5, 8.75, 1.9, 13.25, IR),
        box(5.75, 0.5, 13, 10.25, 1.75, 14, BR), box(5.75, 0.5, 15, 10.25, 1.75, 16, BR),
        box(5.75, 0.5, 14, 6.75, 1.75, 15, BR), box(9.25, 0.5, 14, 10.25, 1.75, 15, BR),
    ] + arm(1) + arm(-1), IR)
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
    m["ticket_box"] = model([
        box(4, 0, 4, 12, 1, 12, IR), box(6.5, 1, 6.5, 9.5, 6, 9.5, W), box(3, 6, 4, 13, 14, 12, W, north="ticket_box_front"),
        box(2.5, 14, 3.5, 13.5, 15, 12.5, BR), box(2.5, 5, 3.5, 13.5, 6, 12.5, BR),
        box(5, 7, 3, 11, 7.5, 4, BR), box(6.5, 7.5, 3.25, 9.5, 8, 3.75, "sail_white"),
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
    def wing(sign):
        x = lambda v: 8 + sign * v
        b = lambda p, q, *r: (min(x(p), x(q)), max(x(p), x(q)))
        rz = lambda: ("z", 22.5 * sign, [x(2.5), 9, 12])
        (s1, s2), (m1, m2), (t1, t2) = b(2, 5.5), b(4.5, 7.5), b(6.5, 8)
        return [box(s1, 8.5, 6.5, s2, 10, 14, SB, rot=rz()),
                box(m1, 8.75, 8.5, m2, 9.75, 15.5, SB, rot=rz()),
                box(t1, 8.9, 11, t2, 9.6, 16, IR, rot=rz())]
    m["seabird_figurehead"] = model([
        # scroll bracket against the hull
        box(5.5, 1, 14, 10.5, 9, 16, W), box(6.5, 0, 12, 9.5, 3, 14, W), box(7, 0.5, 10.5, 9, 2, 12, BR),
        # body, chest lifted toward the bow
        box(5.5, 4.5, 6, 10.5, 10, 14.5, SB, rot=("x", 22.5, [8, 6, 13])),
        box(6.5, 9.5, 14, 9.5, 10.5, 16, SB), box(7, 9.75, 15, 9, 11.25, 16, IR),
        # neck, head, beak
        box(6.5, 10, 3.5, 9.5, 13.5, 6.5, SB), box(6, 12.5, 1.5, 10, 16, 6, SB),
        box(7, 13, 0, 9, 14.5, 1.5, BR), box(7.5, 12.25, 0, 8.5, 13, 0.75, BR),
        box(5.9, 14, 2.5, 6.1, 15, 3.5, IR), box(9.9, 14, 2.5, 10.1, 15, 3.5, IR),
    ] + wing(1) + wing(-1), SB)
    fin = "sail_light_blue"
    neck = ("x", -22.5, [8, 4, 11])
    jaw = ("x", -22.5, [8, 11, 7.5])
    m["serpent_figurehead"] = model([
        # coil against the hull, with two side fins
        box(5, 0, 10.5, 11, 5, 16, SP), box(6, 5, 12.5, 10, 7, 16, SP),
        box(2.5, 1.5, 12, 5, 2.5, 16, fin, rot=("z", -22.5, [5, 2, 14])),
        box(11, 1.5, 12, 13.5, 2.5, 16, fin, rot=("z", 22.5, [11, 2, 14])),
        # neck rising toward the bow, with a dorsal fin
        box(6, 4, 9, 10, 13, 13, SP, rot=neck), box(7.5, 5, 13, 8.5, 12, 14.5, fin, rot=neck),
        # head and snout, brow ridge, horns
        box(5, 11.5, 2.5, 11, 15.5, 8.5, SP), box(5.5, 11.5, 0, 10.5, 14, 2.5, SP),
        box(4.75, 14.5, 3, 11.25, 15.75, 5, SP), box(7.5, 15.5, 4, 8.5, 16, 8.5, fin),
        box(5, 15, 6.5, 5.75, 16, 9.5, BR), box(10.25, 15, 6.5, 11, 16, 9.5, BR),
        box(4.8, 13.25, 3.5, 5.2, 14.25, 4.75, "glow_azure"), box(10.8, 13.25, 3.5, 11.2, 14.25, 4.75, "glow_azure"),
        # open lower jaw and teeth
        box(5.75, 9.5, 0.5, 10.25, 11, 7.5, SP, rot=jaw),
        box(5.75, 11, 0.25, 6.5, 11.5, 0.9, "paint_white"), box(9.5, 11, 0.25, 10.25, 11.5, 0.9, "paint_white"),
        box(7.6, 10.9, 0.3, 8.4, 11.4, 2.5, "paint_red"),
    ], SP)

    # tidewyrm: a broad horned head with the jaws wide open, frills at the neck
    TW, TB = "figurehead_tidewyrm", "wyrm_belly"
    m["tidewyrm_figurehead"] = model([
        box(4, 1, 11, 12, 12, 16, TW), box(5, 0, 12, 11, 1, 16, TB),
        box(4.5, 7, 6, 11.5, 13.5, 11, TW), box(4, 9.5, 1, 12, 13.5, 6, TW), box(5, 9.75, 0, 11, 12.5, 1, TW),
        box(4.5, 4, 1.5, 11.5, 6, 10.5, TB, rot=("x", -22.5, [8, 6, 10])),
        box(5, 8.75, 0.5, 5.75, 9.75, 1.25, "paint_white"), box(10.25, 8.75, 0.5, 11, 9.75, 1.25, "paint_white"),
        box(4.5, 8.5, 3, 5.25, 9.5, 3.75, "paint_white"), box(10.75, 8.5, 3, 11.5, 9.5, 3.75, "paint_white"),
        box(6.5, 6.25, 3, 9.5, 7, 9, "paint_red"),
        box(3.6, 11, 3, 4.1, 12.5, 4.75, "glow_warm"), box(11.9, 11, 3, 12.4, 12.5, 4.75, "glow_warm"),
        box(4.5, 13, 6, 5.75, 16, 9, "limed_horn", rot=("x", 22.5, [5, 13, 7])),
        box(10.25, 13, 6, 11.5, 16, 9, "limed_horn", rot=("x", 22.5, [11, 13, 7])),
        box(2, 4, 11, 4, 13, 11.75, "sail_cyan"), box(12, 4, 11, 14, 13, 11.75, "sail_cyan"),
        box(7.5, 13, 5, 8.5, 15, 15, "sail_cyan"),
    ], TW)

    # --- rigging ---
    m["flagpole"] = model([box(7, 0, 7, 9, 16, 9, "steel_mast_side")], "steel_mast_side")
    for name, side, endt in (("wooden_mast", "wooden_mast_side", "wooden_mast_end"),
                             ("steel_mast", "steel_mast_side", "steel_mast_end")):
        m[name] = model([box(3, 0, 3, 13, 16, 13, side, up=endt, down=endt)], side)
    m["steel_spar"] = model([box(5, 0, 5, 11, 16, 11, "steel_mast_side", up="steel_mast_end", down="steel_mast_end")],
                            "steel_mast_side")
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
        line = "signal_flag_line_" + colour               # a flat string of flags, one pixel off the support
        m[line] = model([
            {"from": [0, 8, 15], "to": [16, 16, 15], "faces": {
                "north": {"texture": "#" + line, "uv": [16, 0, 0, 8]},
                "south": {"texture": "#" + line, "uv": [0, 0, 16, 8]}}},
        ], line, extra={"ambientocclusion": False})
        pen = "pennant_" + colour
        m[pen] = model([
            {"from": [8, 4, 0], "to": [8, 14, 16], "faces": {
                "east": {"texture": "#" + pen, "uv": [0, 2, 16, 12]},
                "west": {"texture": "#" + pen, "uv": [16, 2, 0, 12]}}},
            box(7.75, 12.5, 16, 8.25, 13, 23, RP, uv=[0, 0, 7, 0.5]), box(7.75, 5, 16, 8.25, 5.5, 23, RP, uv=[0, 0, 7, 0.5]),
        ], pen, extra={"ambientocclusion": False})
    # propeller frames 1..3: the blades turned 22.5, 45 and 67.5 degrees about the shaft (frame 0 is the pitched
    # model below). Two crossed bars; 67.5 is the cross turned -22.5.
    for n, angle in ((1, 22.5), (2, 45), (3, -22.5)):
        m["propeller_%d" % n] = model([
            box(7, 7, 8, 9, 9, 16, ST), box(6, 6, 4, 10, 10, 8, BR), box(7, 7, 3, 9, 9, 4, BR),
            box(6, 0, 5.5, 10, 16, 6.5, BR, rot=("z", angle, [8, 8, 6])),
            box(0, 6, 5.55, 16, 10, 6.45, BR, rot=("z", angle, [8, 8, 6])),
        ], BR)
    m["propeller"] = model([
        box(7, 7, 8, 9, 9, 16, ST), box(6, 6, 4, 10, 10, 8, BR), box(7, 7, 3, 9, 9, 4, BR),
        box(6, 10, 5.5, 10, 16, 6.5, BR, rot=("y", 22.5, [8, 13, 6])),
        box(6, 0, 5.5, 10, 6, 6.5, BR, rot=("y", -22.5, [8, 3, 6])),
        box(0, 6, 5.5, 6, 10, 6.5, BR, rot=("x", 22.5, [3, 8, 6])),
        box(10, 6, 5.5, 16, 10, 6.5, BR, rot=("x", -22.5, [13, 8, 6])),
    ], BR)
    m["funnel"] = model([box(2, 0, 2, 14, 16, 14, "funnel_side", up="funnel_top", down="funnel_top")], "funnel_side")
    # fender: a rounded rubber cylinder in a rope net, hung from a rope eye against the hull behind it
    m["fender"] = model([
        box(5, 2.5, 11.5, 11, 11.5, 15.5, "fender"), box(6, 2.5, 10.5, 10, 11.5, 16, "fender"),
        box(6, 11.5, 11.5, 10, 12.75, 15.5, "fender"), box(6, 1.25, 11.5, 10, 2.5, 15.5, "fender"),
        box(7, 12.75, 12.5, 9, 13.5, 14.5, IR), box(7, 0.5, 12.5, 9, 1.25, 14.5, IR),
        box(4.75, 4.25, 11.25, 11.25, 5.25, 15.75, RP), box(5.75, 4.25, 10.25, 10.25, 5.25, 16, RP),
        box(4.75, 8.75, 11.25, 11.25, 9.75, 15.75, RP), box(5.75, 8.75, 10.25, 10.25, 9.75, 16, RP),
        box(7.6, 2, 10.2, 8.4, 12.25, 10.6, RP), box(4.7, 2, 13.1, 5.1, 12.25, 13.9, RP), box(10.9, 2, 13.1, 11.3, 12.25, 13.9, RP),
        box(7.6, 13.5, 13.1, 8.4, 15.25, 13.9, RP), box(7.6, 15.25, 13.1, 8.4, 16, 16, RP),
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
    # mooring post: a tarred pile with an iron band and cap, a cross pin, and two turns of rope with a hanging end
    m["mooring_post"] = model([
        box(5, 0, 5, 11, 13, 11, "mooring_post_side", down="wooden_mast_end"),
        box(5.5, 13, 5.5, 10.5, 14, 10.5, "mooring_post_side", up="wooden_mast_end"),
        box(4.5, 11.75, 4.5, 11.5, 12.75, 11.5, IR), box(2.5, 10, 7.25, 13.5, 11.25, 8.75, IR),
        box(5.25, 14, 5.25, 10.75, 15, 10.75, IR), box(6.5, 15, 6.5, 9.5, 16, 9.5, IR),
        box(4.25, 6.5, 4.25, 11.75, 8, 11.75, RP), box(4.5, 8, 4.5, 11.5, 9.5, 11.5, RP),
        box(11.75, 6.75, 6.5, 13, 8.25, 8.5, RP), box(12, 2.5, 7, 12.75, 6.75, 7.75, RP),
    ], "mooring_post_side")
    for colour in ("red", "green", "yellow"):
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
        # The arm that points out over the water: two arrow-shaped steps with a small lamp at the tip.
        box(6.5, 8, 4, 9.5, 10, 6, IR), box(5.5, 7.5, 3, 10.5, 10.5, 4, "marker_stripes"),
        box(7, 8, 2, 9, 10, 3, IR), box(7.5, 8.5, 1, 8.5, 9.5, 2, "glow_azure"),
    ], "marker_stripes")
    # cargo hoist: a post on an iron foot with a winch drum, and a braced jib out over the water with a hook on a rope
    m["cargo_hoist"] = model([
        box(2, 0, 2, 14, 2, 14, IR), box(4, 2, 4, 12, 3, 12, IR), box(6, 3, 6, 10, 22, 10, "marker_stripes"),
        box(5.5, 22, 5.5, 10.5, 24, 10.5, IR), box(6.5, 19, -8, 9.5, 21.5, 6, "marker_stripes"),
        box(7, 15, 3.5, 9, 17, 6, IR), box(7, 17, 1.5, 9, 19, 4, IR),
        box(4, 7, 10, 12, 12, 14, RP), box(3, 6, 9.5, 4, 13, 14.5, IR), box(12, 6, 9.5, 13, 13, 14.5, IR),
        box(13, 9, 11.5, 15, 10, 12.5, BR), box(7, 18, -8.5, 9, 22, -6, IR),
        box(7.5, 9, -7.75, 8.5, 18, -6.75, RP), box(7, 7, -8.25, 9, 9, -6.25, BR), box(7.5, 5, -7.75, 8.5, 7, -6.75, IR),
        box(7.5, 5, -6.75, 8.5, 6, -5.25, IR),
    ], "marker_stripes")
    # ------------------------------------------------------------------------------------------------------
    # 0.1.0-beta.8
    # ------------------------------------------------------------------------------------------------------
    DK, PW, PK = "oiled_deck_planking", "paint_white", "paint_black"

    # crow's nest: a planked floor on a mast cap, a slatted basket with an iron hoop and a brass rim
    slats = []
    for a in (0.5, 4.5, 8.5, 12.5):
        slats += [box(a, 2, 0.25, a + 3, 10.5, 1, W), box(a, 2, 15, a + 3, 10.5, 15.75, W),
                  box(0.25, 2, a, 1, 10.5, a + 3, W), box(15, 2, a, 15.75, 10.5, a + 3, W)]
    m["crows_nest"] = model([
        box(0, 0, 0, 16, 2, 16, DK), box(5, 2, 5, 11, 4, 11, "wooden_mast_side", up="wooden_mast_end"),
        box(4.5, 2, 4.5, 11.5, 2.75, 11.5, IR),
        box(0, 2, 0, 16, 3.5, 1.25, IR), box(0, 2, 14.75, 16, 3.5, 16, IR),
        box(0, 2, 1.25, 1.25, 3.5, 14.75, IR), box(14.75, 2, 1.25, 16, 3.5, 14.75, IR),
        box(0, 10.5, 0, 16, 12, 1.5, BR), box(0, 10.5, 14.5, 16, 12, 16, BR),
        box(0, 10.5, 1.5, 1.5, 12, 14.5, BR), box(14.5, 10.5, 1.5, 16, 12, 14.5, BR),
        box(0, 6.5, 0, 16, 7.25, 0.25, RP), box(0, 6.5, 15.75, 16, 7.25, 16, RP),
        box(0, 6.5, 0.25, 0.25, 7.25, 15.75, RP), box(15.75, 6.5, 0.25, 16, 7.25, 15.75, RP),
    ] + slats, W)

    # chain railing: an iron stanchion with a ball top; two chains that sag toward the gap between posts
    post = [box(7, 0, 7, 9, 14, 9, IR), box(6, 0, 6, 10, 1, 10, IR), box(6.5, 14, 6.5, 9.5, 16, 9.5, ST)]
    side = []
    for top in (13.5, 7.5):
        side += [box(7.5, top - 1, 4.5, 8.5, top, 7, "chain"), box(7.5, top - 1.5, 2, 8.5, top - 0.5, 4.5, "chain"),
                 box(7.5, top - 2, 0, 8.5, top - 1, 2, "chain")]
    m["chain_railing_post"] = model(post, IR)
    m["chain_railing_side"] = model(side, "chain")
    m["chain_railing_inventory"] = model(post + [turn(e, 1) for e in side] + [turn(e, 3) for e in side], IR)

    # deck chair: a long frame leaning back, a prop frame crossing it, and a striped sling
    SL = "deck_chair_canvas"
    def chair_side(x, inner):
        return [box(x, -2.5, 7.5, x + 1, 14.5, 8.5, W, rot=("x", 45, [x + 0.5, 6, 8])),
                box(inner, -1.5, 9, inner + 1, 8.5, 10, W, rot=("x", -45, [inner + 0.5, 3.5, 9.5]))]
    m["deck_chair"] = model(
        chair_side(2, 3) + chair_side(13, 12) + [
            box(2, 11.5, 13.5, 14, 12.5, 14.5, W), box(2, 0, 1.5, 14, 1, 2.5, W), box(3, 0, 12.5, 13, 1, 13.5, W),
            box(3, 6.5, 5.5, 13, 7.5, 6.5, W),
            box(3.5, 6.05, 11, 12.5, 12.45, 11.5, SL, rot=("x", 45, [8, 9.25, 11.25])),
            box(3.5, 6, 5.3, 12.5, 6.5, 9.4, SL, rot=("x", -22.5, [8, 6.25, 7.25])),
            box(4, 12.5, 13.75, 12, 13, 14.25, BR),
        ], W)

    # mess table: a planked top with fiddles (the raised rim) on two trestles
    def trestle(x):
        return [box(x, 0, 3, x + 2, 11, 5, W), box(x, 0, 11, x + 2, 11, 13, W), box(x + 0.5, 3, 5, x + 1.5, 4.5, 11, W),
                box(x - 0.5, 0, 2.5, x + 2.5, 1, 5.5, W), box(x - 0.5, 0, 10.5, x + 2.5, 1, 13.5, W)]
    m["mess_table"] = model(trestle(2) + trestle(12) + [
        box(0, 11, 0, 16, 13, 16, W, up=DK), box(4, 3.25, 7.25, 12, 4.25, 8.75, W),
        box(0, 13, 0, 16, 14, 1, W), box(0, 13, 15, 16, 14, 16, W), box(0, 13, 1, 1, 14, 15, W), box(15, 13, 1, 16, 14, 15, W),
        box(0, 12.75, 0, 1.25, 14.25, 1.25, BR), box(14.75, 12.75, 0, 16, 14.25, 1.25, BR),
        box(0, 12.75, 14.75, 1.25, 14.25, 16, BR), box(14.75, 12.75, 14.75, 16, 14.25, 16, BR),
    ], W)

    # sea chest: a brass-bound trunk with a low domed lid, a lock on the front and rope beckets on the ends
    def becket(x1, x2):
        return [box(x1, 5.5, 6, x2, 6.5, 7, RP), box(x1, 5.5, 9, x2, 6.5, 10, RP), box(x1, 3.5, 6, x2, 5.5, 6.75, RP),
                box(x1, 3.5, 9.25, x2, 5.5, 10, RP), box(x1, 3, 6, x2, 3.75, 10, RP)]
    m["sea_chest"] = model([
        box(1, 0, 3, 15, 8, 13, W), box(1, 8.25, 3, 15, 10, 13, W), box(1.25, 8, 3.25, 14.75, 8.25, 12.75, IR),
        box(2, 10, 4, 14, 11.25, 12, W), box(3.5, 11.25, 5.5, 12.5, 12, 10.5, W),
        box(3.25, 0, 2.75, 4.75, 10.25, 13.25, BR), box(11.25, 0, 2.75, 12.75, 10.25, 13.25, BR),
        box(3.25, 10.25, 3.75, 4.75, 11.5, 12.25, BR), box(11.25, 10.25, 3.75, 12.75, 11.5, 12.25, BR),
        box(0.75, 0, 2.75, 2.25, 1.5, 4.25, BR), box(13.75, 0, 2.75, 15.25, 1.5, 4.25, BR),
        box(0.75, 0, 11.75, 2.25, 1.5, 13.25, BR), box(13.75, 0, 11.75, 15.25, 1.5, 13.25, BR),
        box(6.75, 5.5, 2.5, 9.25, 9, 3, BR), box(7.25, 9, 2.5, 8.75, 9.75, 3.25, BR),
        box(7.6, 6.25, 2.4, 8.4, 7.5, 2.5, IR),
    ] + becket(0.25, 1) + becket(15, 15.75), W)

    # searchlight: a drum lamp in a yoke on a pedestal; the lens is on the facing side
    def searchlight(lens):
        return model([
            box(4, 0, 4, 12, 1, 12, IR), box(6.5, 1, 6.5, 9.5, 3.5, 9.5, ST), box(2, 3.5, 7, 14, 4.5, 9, IR),
            box(2, 4.5, 7, 3, 11, 9, IR), box(13, 4.5, 7, 14, 11, 9, IR),
            box(1.5, 9, 7.5, 2, 10.5, 8.5, BR), box(14, 9, 7.5, 14.5, 10.5, 8.5, BR),
            box(3, 5.5, 3, 13, 14.5, 11.5, ST, north={"texture": lens, "uv": [1, 1, 15, 15]}),
            box(4, 4.75, 3.5, 12, 15.25, 11, ST), box(3.25, 14, 1.5, 12.75, 14.75, 3, IR),
            box(2.75, 6, 2.5, 3.25, 14.25, 3.5, IR), box(12.75, 6, 2.5, 13.25, 14.25, 3.5, IR),
            box(5, 7, 11.5, 11, 13, 12.75, ST), box(6.5, 8.5, 12.75, 9.5, 11.5, 13.5, IR),
            box(7, 15.25, 5.5, 9, 15.75, 9.5, IR),
        ], ST)
    m["searchlight"] = searchlight("searchlight_lens")
    m["searchlight_lit"] = searchlight("searchlight_lens_lit")

    # deck winch: a rope drum between two cheeks, a gear on one side and a crank on the other
    m["deck_winch"] = model([
        box(1, 0, 3, 15, 1, 13, IR),
        box(2.5, 1, 4, 4, 9.5, 12, ST), box(12, 1, 4, 13.5, 9.5, 12, ST),
        box(2.5, 9.5, 5.5, 4, 10.5, 10.5, ST), box(12, 9.5, 5.5, 13.5, 10.5, 10.5, ST),
        box(4, 2.5, 4.5, 4.75, 9.5, 11.5, IR), box(11.25, 2.5, 4.5, 12, 9.5, 11.5, IR),
        box(4.75, 3.5, 5.5, 11.25, 8.5, 10.5, RP), box(4.75, 4, 5, 11.25, 8, 11, RP),
        box(1, 5.5, 7.5, 15.5, 6.5, 8.5, IR),
        box(1.5, 3.5, 5.5, 2.25, 8.5, 10.5, BR), box(1.5, 4.5, 4.75, 2.25, 7.5, 11.25, BR),
        box(14.25, 5.75, 7.5, 15, 10.75, 8.5, IR), box(15, 9.5, 7.25, 16, 11, 8.75, W),
        box(4.5, 10, 6, 5.5, 11.5, 7, IR, rot=("x", 22.5, [5, 10, 6.5])),
        box(7.5, 1, 10.75, 8.5, 4.5, 11.5, RP), box(7, 1, 11.5, 9, 1.75, 13, RP),
    ], ST)

    # ventilator cowl: a white stem and a trumpet mouth, red inside, toward the facing
    m["ventilator_cowl"] = model([
        box(4, 0, 4, 12, 1, 12, ST), box(5, 1, 5, 11, 9, 11, PW), box(4.5, 6.5, 4.5, 11.5, 7.5, 11.5, ST),
        box(4.5, 8, 4, 11.5, 15, 11, PW), box(5.5, 15, 4, 10.5, 16, 10, PW),
        box(3, 15, 0, 13, 16, 4, PW), box(3, 7, 0, 13, 8, 4, PW), box(3, 8, 0, 4, 15, 4, PW), box(12, 8, 0, 13, 15, 4, PW),
        box(4, 8, 2.5, 12, 15, 4, "paint_red"), box(5, 9, 3.5, 11, 14, 4.25, PK, only=("north",)),
        box(1.75, 9, 7.5, 4.5, 10, 8.5, BR), box(11.5, 9, 7.5, 14.25, 10, 8.5, BR),
    ], PW)

    # signal cannon: an iron gun on a stepped wooden truck carriage; the muzzle is on the facing side
    def truck(x, z):
        return [box(x, 0, z, x + 1, 4, z + 4, W), box(x - 0.25, 1.5, z + 1.5, x + 1.25, 2.5, z + 2.5, IR)]
    # deck cannon: a heavy gun with brass rings on a stepped oak carriage, its muzzle over the facing side
    m["deck_cannon"] = model([
        box(3, 2, 4, 5, 8, 16, W), box(11, 2, 4, 13, 8, 16, W), box(3, 8, 4, 5, 9.5, 11, W), box(11, 8, 4, 13, 9.5, 11, W),
        box(5, 2, 5, 11, 4, 15, W), box(2.75, 5, 13, 13.25, 6, 14, IR),
        box(5.25, 6, 0, 10.75, 11.5, 10, IR), box(4.5, 5.25, 9, 11.5, 12.25, 14, IR),
        box(4.75, 5.5, -3, 11.25, 12, 0, IR), box(6.25, 7, -3.1, 9.75, 10.5, -3, PK, only=("north",)),
        box(5, 5.75, 2, 11, 11.75, 3, BR), box(5, 5.75, 7, 11, 11.75, 8, BR), box(4.25, 5, 13, 11.75, 12.5, 14, BR),
        box(2.5, 7.75, 6.5, 13.5, 9.75, 8.5, IR), box(7, 8, 14, 9, 10, 16, IR), box(7.5, 12.25, 12, 8.5, 13, 13, BR),
    ] + [box(x, 0, z, x + 1.5, 4, z + 4, W) for x in (1.5, 13) for z in (4.5, 11.5)]
      + [box(x, 1.5, z + 1.5, x + 0.5, 2.5, z + 2.5, IR) for x in (1.1, 14.4) for z in (4.5, 11.5)], IR)
    # salvage winch: a drum of rope between two iron cheeks and a jib with a pulley and hook over the facing side
    m["salvage_winch"] = model([
        box(1, 0, 1, 15, 2, 15, W), box(1.5, 2, 2, 14.5, 3, 14, IR),
        box(2.5, 3, 5, 4, 13, 13, "marker_stripes"), box(12, 3, 5, 13.5, 13, 13, "marker_stripes"),
        box(4, 5, 6, 12, 11, 12, RP), box(4, 4.5, 6.5, 12, 11.5, 11.5, RP), box(4, 4, 5.5, 4.75, 12, 12.5, BR),
        box(11.25, 4, 5.5, 12, 12, 12.5, BR), box(13.5, 7.5, 8.5, 15, 8.5, 9.5, IR), box(14.5, 7.5, 8.5, 15.5, 12, 9.5, IR),
        box(7, 11, 9, 9, 13, 11, IR), box(6.75, 12.5, -4, 9.25, 15, 13, IR), box(6.25, 11.5, -5, 9.75, 15.5, -3, BR),
        box(7.6, 3, -4.4, 8.4, 11.5, -3.6, RP), box(7, 1.5, -5, 9, 3, -3, BR), box(7.5, 0, -4.5, 8.5, 1.5, -3.5, IR),
        box(7.5, 0, -3.5, 8.5, 1, -2, IR),
    ], IR)
    m["signal_cannon"] = model([
        box(4.5, 2, 4, 6, 6.5, 14, W), box(10, 2, 4, 11.5, 6.5, 14, W),
        box(4.5, 6.5, 4, 6, 7.5, 9, W), box(10, 6.5, 4, 11.5, 7.5, 9, W),
        box(6, 2, 5, 10, 3.25, 14, W), box(4, 1.5, 5, 12, 2.5, 6, IR), box(4, 1.5, 12, 12, 2.5, 13, IR),
        box(6.25, 5, 2.5, 9.75, 8.5, 12, IR), box(5.75, 4.5, 9.5, 10.25, 9, 13, IR),
        box(5.5, 4.25, 1, 10.5, 9.25, 2.5, IR), box(6.75, 5.5, 0.9, 9.25, 8, 1, PK, only=("north",)),
        box(6, 4.75, 5.5, 10, 8.75, 6.5, BR), box(6, 4.75, 8.5, 10, 8.75, 9.25, BR),
        box(4.25, 6, 6.5, 11.75, 7.5, 8, IR), box(7.25, 6, 13, 8.75, 7.5, 14, IR), box(7, 5.75, 14, 9, 7.75, 15, IR),
        box(7.6, 9, 11, 8.4, 9.5, 11.8, BR),
        box(6.5, 3.25, 11, 9.5, 4.5, 13.5, W),
    ] + truck(3, 3.5) + truck(12, 3.5) + truck(3, 10.5) + truck(12, 10.5), IR)

    # fog horn: a brass trumpet on an iron post, widening to a bell mouth on the facing side
    m["fog_horn"] = model([
        box(5, 0, 7, 11, 1, 13, IR), box(7, 1, 9, 9, 8, 11, IR), box(6.5, 7.5, 8.5, 9.5, 8.5, 11.5, IR),
        box(6.5, 8, 12.5, 9.5, 11.5, 15.5, IR), box(7.5, 11.5, 13.5, 8.5, 12.5, 14.5, BR),
        box(7, 8.5, 9.5, 9, 10.5, 12.5, BR), box(6.5, 8, 7, 9.5, 11, 9.5, BR), box(5.75, 7.25, 4.25, 10.25, 11.75, 7, BR),
        box(5, 6.5, 1.5, 11, 12.5, 4.25, BR),
        box(4, 12.5, 0, 12, 13.5, 1.5, BR), box(4, 5.5, 0, 12, 6.5, 1.5, BR),
        box(4, 6.5, 0, 5, 12.5, 1.5, BR), box(11, 6.5, 0, 12, 12.5, 1.5, BR),
        box(5, 6.5, 1, 11, 12.5, 1.5, PK, only=("north",)),
        box(7.75, 4, 13.75, 8.25, 8, 14.25, "chain"), box(7.25, 3, 13.5, 8.75, 4, 14.5, BR),
    ], BR)

    # lift drive: a steel cage of four posts around a glowing core, a brass coil above and below it, a gauge in front
    m["lift_drive"] = model([
        box(1, 0, 1, 15, 3, 15, IR), box(1, 13, 1, 15, 16, 15, IR),
        box(1.5, 3, 1.5, 4, 13, 4, ST), box(12, 3, 1.5, 14.5, 13, 4, ST),
        box(1.5, 3, 12, 4, 13, 14.5, ST), box(12, 3, 12, 14.5, 13, 14.5, ST),
        box(5.5, 4.5, 5.5, 10.5, 11.5, 10.5, "glow_azure"),
        box(4.5, 3, 4.5, 11.5, 4.5, 11.5, BR), box(4.5, 11.5, 4.5, 11.5, 13, 11.5, BR),
        box(4.75, 7.25, 4.75, 11.25, 8.75, 5.5, BR), box(4.75, 7.25, 10.5, 11.25, 8.75, 11.25, BR),
        box(4.75, 7.25, 5.5, 5.5, 8.75, 10.5, BR), box(10.5, 7.25, 5.5, 11.25, 8.75, 10.5, BR),
        box(6, 0.75, 0.5, 10, 2.25, 1, "glow_azure"), box(5, 13.75, 0.5, 11, 15.25, 1, BR),
    ], ST)

    # star drive: a faceted violet star on a stepped steel base, two brass rings around it, four claws over it
    ring = ("z", 22.5, [8, 9, 8])
    m["star_drive"] = model([
        box(1, 0, 1, 15, 2, 15, IR), box(2, 2, 2, 14, 3.5, 14, ST), box(4, 3.5, 4, 12, 4.5, 12, BR),
        box(6, 5.5, 6, 10, 12.5, 10, "glow_violet"), box(4.75, 7, 6.5, 11.25, 11, 9.5, "glow_violet"),
        box(6.5, 7, 4.75, 9.5, 11, 11.25, "glow_violet"),
        box(2.5, 8.5, 2.5, 13.5, 9.5, 3.5, BR), box(2.5, 8.5, 12.5, 13.5, 9.5, 13.5, BR),
        box(2.5, 8.5, 3.5, 3.5, 9.5, 12.5, BR), box(12.5, 8.5, 3.5, 13.5, 9.5, 12.5, BR),
        box(3.75, 13, 7.5, 12.25, 13.75, 8.5, "gilt", rot=ring), box(3.75, 4.25, 7.5, 12.25, 5, 8.5, "gilt", rot=ring),
        box(3, 5, 7.5, 3.75, 13, 8.5, "gilt", rot=ring), box(12.25, 5, 7.5, 13, 13, 8.5, "gilt", rot=ring),
        box(1.5, 3.5, 1.5, 3, 14, 3, ST), box(13, 3.5, 1.5, 14.5, 14, 3, ST),
        box(1.5, 3.5, 13, 3, 14, 14.5, ST), box(13, 3.5, 13, 14.5, 14, 14.5, ST),
        box(1.5, 14, 1.5, 6, 15, 3, ST), box(10, 14, 1.5, 14.5, 15, 3, ST),
        box(1.5, 14, 13, 6, 15, 14.5, ST), box(10, 14, 13, 14.5, 15, 14.5, ST),
        box(1.25, 15, 1.25, 3.25, 16, 3.25, BR), box(12.75, 15, 1.25, 14.75, 16, 3.25, BR),
        box(1.25, 15, 12.75, 3.25, 16, 14.75, BR), box(12.75, 15, 12.75, 14.75, 16, 14.75, BR),
        box(6, 0.5, 0.5, 10, 1.75, 1, "glow_violet"),
    ], ST)

    # dolphin figurehead: a leaping dolphin, tail flukes against the hull, head and beak diving toward the bow
    DP = "figurehead_dolphin"
    head = ("x", -22.5, [8, 10, 5])
    m["dolphin_figurehead"] = model([
        box(6, 0, 13, 10, 4.5, 16, W), box(5.5, 3.5, 13.5, 10.5, 4.5, 16, BR),
        box(3, 2, 14.5, 13, 3.25, 16, DP), box(4, 2.5, 13.25, 6.5, 3.5, 14.5, DP), box(9.5, 2.5, 13.25, 12, 3.5, 14.5, DP),
        box(6.5, 3, 12, 9.5, 6, 15, DP),
        box(6, 4.5, 8.5, 10, 9.5, 14, DP, rot=("x", 22.5, [8, 6.5, 11.5])),
        box(5.5, 8, 4.5, 10.5, 13.5, 10.5, DP), box(6, 7.5, 5, 10, 8.25, 10, PW),
        box(6, 8, 1.5, 10, 12.75, 5.5, DP, rot=head), box(6.5, 7.6, 2, 9.5, 8.4, 5.5, PW, rot=head),
        box(7, 6.75, 0, 9, 8.5, 2.75, DP), box(7.25, 6.5, 0.25, 8.75, 6.75, 2.5, PW),
        box(5.9, 10.5, 3, 6.1, 11.4, 3.9, IR, rot=head), box(9.9, 10.5, 3, 10.1, 11.4, 3.9, IR, rot=head),
        box(7.5, 13.5, 6, 8.5, 15.25, 9.5, DP), box(7.5, 15, 7.75, 8.5, 16, 10, DP),
        box(3.25, 7, 5.5, 5.5, 8, 8.5, DP, rot=("z", -22.5, [5.5, 8, 7])),
        box(10.5, 7, 5.5, 12.75, 8, 8.5, DP, rot=("z", 22.5, [10.5, 8, 7])),
    ], DP)

    # lion figurehead: a gilded lion, full mane, one paw raised toward the bow
    LN, GI = "figurehead_lion", "gilt"
    m["lion_figurehead"] = model([
        box(5.5, 0, 13, 10.5, 9, 16, W), box(6.5, 0, 11.5, 9.5, 2.5, 13, W),
        box(5, 2, 8.5, 11, 10, 14, GI), box(5.5, 3, 7.5, 10.5, 8.5, 8.5, LN),
        box(4, 8.5, 4.5, 12, 16, 11, LN), box(3.25, 9.5, 6, 12.75, 15, 9.5, LN), box(4.5, 7.5, 5.5, 11.5, 8.5, 10, LN),
        box(5.5, 9.5, 2.75, 10.5, 14.75, 4.5, GI), box(6.5, 9.5, 1, 9.5, 12, 2.75, GI),
        box(7.25, 11.25, 0.6, 8.75, 12.1, 1, IR), box(6.75, 9.6, 0.9, 9.25, 10.1, 1, IR),
        box(5.25, 13.6, 2.4, 10.75, 14.4, 3, LN),
        box(6, 12.7, 2.65, 7, 13.5, 2.75, IR), box(9, 12.7, 2.65, 10, 13.5, 2.75, IR),
        box(4.75, 15, 5, 6.5, 16, 6.25, GI), box(9.5, 15, 5, 11.25, 16, 6.25, GI),
        box(9.5, 5, 3.5, 11.5, 7, 9, GI, rot=("x", 22.5, [10.5, 6, 8])), box(9.25, 6.25, 1.5, 11.75, 8.5, 3.75, LN),
        box(4.5, 2, 6.5, 6.5, 7.5, 8.5, GI), box(4.25, 0.75, 5.25, 6.75, 2.5, 8.5, LN),
        box(10.5, 3, 12, 11.5, 4, 15.5, GI), box(10.5, 4, 14.5, 11.5, 7, 15.5, GI), box(10.25, 6.75, 14.25, 11.75, 8.25, 15.75, LN),
    ], LN)

    # stern lantern: a tall four-sided lamp with a stepped crown
    def stern_lantern(dy, hanging):
        els = [
            box(5, dy, 5, 11, dy + 1, 11, BR), box(6, dy + 1, 6, 10, dy + 2, 10, BR),
            box(5, dy + 2, 5, 11, dy + 10, 11, "glow_warm"),
            box(4.5, dy + 2, 4.5, 5.5, dy + 10, 5.5, BR), box(10.5, dy + 2, 4.5, 11.5, dy + 10, 5.5, BR),
            box(4.5, dy + 2, 10.5, 5.5, dy + 10, 11.5, BR), box(10.5, dy + 2, 10.5, 11.5, dy + 10, 11.5, BR),
            box(4.75, dy + 5.6, 4.75, 11.25, dy + 6.4, 11.25, BR),
            box(4, dy + 10, 4, 12, dy + 11, 12, BR), box(5, dy + 11, 5, 11, dy + 12, 11, BR),
            box(6, dy + 12, 6, 10, dy + 13, 10, BR), box(7.5, dy + 13, 7.5, 8.5, dy + 14, 8.5, BR),
        ]
        if hanging:
            els += [box(7.75, dy + 14, 7.75, 8.25, 16, 8.25, IR)]
        return model(els, BR)
    m["stern_lantern"] = stern_lantern(0, False)
    m["stern_lantern_hanging"] = stern_lantern(1, True)

    # rope pile: three flaked-down turns with the end laid across the top
    m["rope_pile"] = model([
        box(1, 0, 1, 15, 2.5, 15, RP), box(2, 2.5, 2, 14, 4.75, 14, RP), box(3.5, 4.75, 3.5, 12.5, 6.5, 12.5, RP),
        box(6, 6.4, 6, 10, 6.6, 10, PK, only=("up",)),
        box(3, 6.5, 7.25, 12, 7.25, 8.5, RP, rot=("y", 22.5, [8, 6.75, 8])), box(12.5, 2.5, 9.5, 13.75, 5.5, 10.75, RP),
    ], RP)

    # cargo net: one flat sheet just off the surface, seen from both sides
    m["cargo_net"] = model([
        {"from": [0, 0.25, 0], "to": [16, 0.25, 16], "faces": {
            "up": {"texture": "#cargo_net", "uv": [0, 0, 16, 16]},
            "down": {"texture": "#cargo_net", "uv": [0, 16, 16, 0]}}},
    ], "cargo_net", extra={"ambientocclusion": False})

    # ship in a bottle: the bottle lies across the facing on a stand, neck to the west; a little ketch inside
    BG = "bottle_glass"
    m["ship_in_a_bottle"] = model([
        box(3, 0, 6, 13, 1, 10, W), box(4, 1, 6.5, 5, 2.5, 9.5, W), box(11.5, 1, 6.5, 12.5, 2.5, 9.5, W),
        box(7, 0.75, 5.9, 9, 1, 6, BR, only=("north",)),
        # inside: sea, hull, masts, two fore-and-aft sails, a pennant
        box(5.25, 2.3, 6.25, 13, 3, 10.25, "sail_light_blue"), box(6.75, 3, 7.4, 11.25, 4, 8.6, W),
        box(6, 3.5, 7.75, 6.75, 4, 8.25, W),
        box(8.4, 4, 7.85, 8.7, 7.4, 8.15, W), box(10.4, 4, 7.85, 10.7, 6.6, 8.15, W),
        box(6.5, 4.4, 7.95, 8.4, 7, 8.05, CV), box(8.9, 4.4, 7.95, 10.4, 6.4, 8.05, CV),
        box(7.7, 7, 7.95, 8.4, 7.4, 8.05, "glow_azure"),
        # the glass: body, shoulder, neck; then the cork
        box(4.5, 2, 5.5, 13.5, 8, 10.5, BG), box(3.5, 3, 6.5, 4.5, 7, 9.5, BG), box(1.75, 4, 7, 3.5, 6, 9, BG),
        box(0.75, 4.25, 7.25, 1.75, 5.75, 8.75, RP),
    ], W)

    # --- harbour ---
    m["pier_lamp"] = model([
        box(5.5, 0, 5.5, 10.5, 1.5, 10.5, IR), box(7, 1.5, 7, 9, 9, 9, IR), box(6.5, 4, 6.5, 9.5, 4.75, 9.5, IR),
        box(3.5, 7, 7.5, 12.5, 7.75, 8.5, IR),
        box(4.5, 9, 4.5, 11.5, 10, 11.5, IR), box(5.5, 10, 5.5, 10.5, 14, 10.5, "glow_warm"),
        box(5, 10, 5, 6, 14, 6, IR), box(10, 10, 5, 11, 14, 6, IR), box(5, 10, 10, 6, 14, 11, IR), box(10, 10, 10, 11, 14, 11, IR),
        box(4, 14, 4, 12, 15, 12, IR), box(6, 15, 6, 10, 15.75, 10, IR), box(7.5, 15.75, 7.5, 8.5, 16, 8.5, BR),
    ], IR)
    m["dock_cleat"] = model([
        box(3, 0, 6, 13, 1, 10, IR), box(4.5, 1, 7, 6.5, 3, 9, IR), box(9.5, 1, 7, 11.5, 3, 9, IR),
        box(2, 3, 7, 14, 4.5, 9, ST), box(1, 3.25, 7.25, 2, 4.25, 8.75, ST), box(14, 3.25, 7.25, 15, 4.25, 8.75, ST),
        box(6.75, 1, 6.5, 9.25, 5.25, 9.5, RP), box(3.75, 2.5, 6.6, 4.75, 5, 9.4, RP), box(11.25, 2.5, 6.6, 12.25, 5, 9.4, RP),
        box(7.5, 0, 9.5, 8.5, 1, 15, RP), box(8.5, 0, 14, 12, 1, 15, RP),
    ], IR)
    TY = "tyre"
    m["tyre_fender"] = model([
        box(5, 11.5, 12.5, 11, 14.5, 15.5, TY), box(5, 2.5, 12.5, 11, 5.5, 15.5, TY),
        box(2, 5.5, 12.5, 5, 11.5, 15.5, TY), box(11, 5.5, 12.5, 14, 11.5, 15.5, TY),
        box(3, 3.5, 12.5, 5, 5.5, 15.5, TY), box(11, 3.5, 12.5, 13, 5.5, 15.5, TY),
        box(3, 11.5, 12.5, 5, 13.5, 15.5, TY), box(11, 11.5, 12.5, 13, 13.5, 15.5, TY),
        box(3.75, 13, 15, 4.25, 16, 15.5, "chain"), box(11.75, 13, 15, 12.25, 16, 15.5, "chain"),
        box(3.25, 15.25, 15.25, 4.75, 16, 16, IR), box(11.25, 15.25, 15.25, 12.75, 16, 16, IR),
    ], TY)
    m["harbour_bell"] = model([
        box(6, 0, 8.5, 10, 2, 12.5, IR), box(6.5, 2, 9, 9.5, 15, 12, PW), box(6, 15, 8.5, 10, 16, 12.5, IR),
        box(7.5, 13, 3.5, 8.5, 14, 9, IR), box(7.5, 11, 8, 8.5, 13, 9, IR),
        box(7.6, 10.75, 6.5, 8.4, 13.25, 7.3, IR, rot=("x", 45, [8, 12, 7])),
        box(7.5, 12, 4.5, 8.5, 13, 5.5, BR), box(6.5, 10, 3.5, 9.5, 12, 6.5, BR), box(5.5, 7, 2.5, 10.5, 10, 7.5, BR),
        box(5, 6, 2, 11, 7, 8, BR), box(7.5, 4.75, 4.5, 8.5, 6, 5.5, IR), box(7.75, 2, 4.75, 8.25, 4.75, 5.25, RP),
    ], BR)
    return m
