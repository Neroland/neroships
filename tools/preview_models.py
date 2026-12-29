#!/usr/bin/env python3
"""Draw a review sheet of the hand-designed element models: ``art/content_models.png``.

A small software renderer (the textures it draws need Pillow): each model is drawn twice in isometric view, from the front
left (north-west, the side a block faces) and from the back right (south-east), with the game's auto-UV rules and
flat face shading. It is a design aid, not the game's renderer: face ``rotation`` is ignored and translucent
pixels are drawn solid.

Usage, from the repo root:  python3 tools/preview_models.py
                            python3 tools/preview_models.py --sheet wiki/images/new-content-beta8.png <id> <id> ...

With ``--sheet`` it draws one labelled cell per content id instead (front-left view, the block's display name
under it). Ids without an element model are drawn from their archetype: a cube, a flat ladder or hatch, a door.
"""

import json
import math
import sys
from pathlib import Path

TOOLS = Path(__file__).resolve().parent
REPO = TOOLS.parent
sys.path.insert(0, str(TOOLS))

from art import png  # noqa: E402
from art.paint import Img  # noqa: E402
from content import models  # noqa: E402
import gen_textures  # noqa: E402

S = 4                      # pixels per model unit
SHADE = {"up": 1.0, "down": 0.5, "north": 0.8, "south": 0.8, "west": 0.62, "east": 0.62}
CELL_W, CELL_H = 248, 150


def face_points(el, face, n):
    (x1, y1, z1), (x2, y2, z2) = el["from"], el["to"]
    grid = lambda a, b: [a + (b - a) * (i + 0.5) / max(1, int((b - a) * n)) for i in range(max(1, int((b - a) * n)))] if b > a else [a]
    if face in ("up", "down"):
        y = y2 if face == "up" else y1
        for x in grid(x1, x2):
            for z in grid(z1, z2):
                yield (x, y, z), ((x, z) if face == "up" else (x, 16 - z)), (x1, x2, z1, z2)
    elif face in ("north", "south"):
        z = z1 if face == "north" else z2
        for x in grid(x1, x2):
            for y in grid(y1, y2):
                yield (x, y, z), ((16 - x, 16 - y) if face == "north" else (x, 16 - y)), (x1, x2, y1, y2)
    else:
        x = x1 if face == "west" else x2
        for z in grid(z1, z2):
            for y in grid(y1, y2):
                yield (x, y, z), ((z, 16 - y) if face == "west" else (16 - z, 16 - y)), (z1, z2, y1, y2)


def auto_range(el, face):
    (x1, y1, z1), (x2, y2, z2) = el["from"], el["to"]
    return {"up": (x1, z1, x2, z2), "down": (x1, 16 - z2, x2, 16 - z1), "north": (16 - x2, 16 - y2, 16 - x1, 16 - y1),
            "south": (x1, 16 - y2, x2, 16 - y1), "west": (z1, 16 - y2, z2, 16 - y1),
            "east": (16 - z2, 16 - y2, 16 - z1, 16 - y1)}[face]


def rotate(p, rot):
    if not rot:
        return p
    ox, oy, oz = rot["origin"]
    a = math.radians(rot["angle"])
    x, y, z = p[0] - ox, p[1] - oy, p[2] - oz
    c, s = math.cos(a), math.sin(a)
    if rot["axis"] == "x":
        y, z = y * c - z * s, y * s + z * c
    elif rot["axis"] == "y":
        x, z = x * c + z * s, -x * s + z * c
    else:
        x, y = x * c - y * s, x * s + y * c
    return (x + ox, y + oy, z + oz)


def render(model, textures, flip):
    w, h = int(27.8 * S) + 2, 32 * S + 2
    img, depth = Img(w, h), {}
    for el in model["elements"]:
        for face, spec in el["faces"].items():
            tex = textures[model["textures"][spec["texture"][1:]].split("/")[-1]]
            a = auto_range(el, face)
            uv = spec.get("uv")
            for p, (u, v), _ in face_points(el, face, S * 1.6):
                if uv:
                    fu = (u - a[0]) / (a[2] - a[0]) if a[2] != a[0] else 0
                    fv = (v - a[1]) / (a[3] - a[1]) if a[3] != a[1] else 0
                    u, v = uv[0] + fu * (uv[2] - uv[0]), uv[1] + fv * (uv[3] - uv[1])
                c = tex.get(min(15, max(0, int(u))), min(15, max(0, int(v))))
                if c[3] < 40:
                    continue
                x, y, z = rotate(p, el.get("rotation"))
                if flip:
                    x, z = 16 - x, 16 - z
                sx = int((x - z) * 0.866 * S + w / 2)
                sy = int(((x + z) * 0.5 - y) * S + 16 * S)
                d = x + z + y
                if 0 <= sx < w and 0 <= sy < h and d >= depth.get((sx, sy), -1e9):
                    depth[(sx, sy)] = d
                    k = SHADE[face]
                    img.set(sx, sy, (int(c[0] * k), int(c[1] * k), int(c[2] * k), 255))
    return img


def main():
    textures = {name: gen_textures.finished(name, fn()) for name, fn in gen_textures.BLOCK.items()}
    built = models.build()
    if "--sheet" in sys.argv:
        at = sys.argv.index("--sheet")
        return sheet(REPO / sys.argv[at + 1], sys.argv[at + 2:], built, textures)
    dyed = ("sail_", "pennant_", "signal_flag_line_")
    names = [n for n in built
             if not any(n.startswith(d) and n[len(d):].replace("_furled", "") not in ("white", "light_blue") for d in dyed)]
    cols = 5
    rows = (len(names) + cols - 1) // cols
    out = Img(cols * CELL_W + 8, rows * CELL_H + 20, (22, 28, 38, 255))
    gen_textures.text(out, 6, 6, "neroships element models  left: from the front left  right: from the back right",
                      (132, 198, 255, 255))
    for n, name in enumerate(names):
        ox, oy = 8 + (n % cols) * CELL_W, 20 + (n // cols) * CELL_H
        out.blit(render(built[name], textures, True), ox, oy)
        out.blit(render(built[name], textures, False), ox + 118, oy)
        gen_textures.text(out, ox, oy + 134, name[:40], (226, 230, 236, 255))
    path = REPO / "art" / "content_models.png"
    path.write_bytes(png.encode(out.w, out.h, out.px))
    png.decode(path.read_bytes())
    print("%d models drawn to %s" % (len(names), path.relative_to(REPO).as_posix()))


def stand_in(e, built):
    """The model drawn for one content row: its own element model, or a plain one for its archetype."""
    name = e.get("model") or e["id"]
    for candidate in (name, e["id"], e["id"] + "_inventory"):
        if candidate in built:
            return built[candidate]
    arch, eid = e["archetype"], e["id"]
    tex = lambda t: {"t": "neroships:block/" + t}
    if arch in ("ladder", "face_attached"):
        return {"textures": tex(eid), "elements": [{"from": [0, 0, 15.2], "to": [16, 16, 15.2], "faces": {
            "north": {"texture": "#t", "uv": [0, 0, 16, 16]}}}]}
    if arch == "trapdoor":
        return {"textures": tex(eid), "elements": [models.box(0, 0, 0, 16, 3, 16, "t")]}
    if arch == "door":
        return {"textures": {"t": "neroships:block/%s_bottom" % eid, "u": "neroships:block/%s_top" % eid}, "elements": [
            {"from": [0, 0, 13], "to": [16, 16, 16], "faces": {f: {"texture": "#t", "uv": [0, 0, 16, 16]} for f in SHADE}},
            {"from": [0, 16, 13], "to": [16, 32, 16], "faces": {f: {"texture": "#u", "uv": [0, 0, 16, 16]} for f in SHADE}}]}
    height = 8 if arch == "slab" else 16
    els = [models.box(0, 0, 0, 16, height, 16, "t")]
    if arch == "stairs":
        els = [models.box(0, 0, 0, 16, 8, 16, "t"), models.box(0, 8, 8, 16, 16, 16, "t")]
    base = eid.replace("_stairs", "").replace("_slab", "")
    return {"textures": tex(base), "elements": els}


def sheet(path, ids, built, textures):
    from content import design
    rows_by_id = {e["id"]: e for e in design.CONTENT}
    lang = json.loads((TOOLS / "lang" / "content.en_us.json").read_text())
    cols, cw, ch = 7, 126, 150
    rows = (len(ids) + cols - 1) // cols
    out = Img(cols * cw + 8, rows * ch + 8, (22, 28, 38, 255))
    for n, eid in enumerate(ids):
        e = rows_by_id[eid]
        ox, oy = 8 + (n % cols) * cw, 4 + (n // cols) * ch
        if e["kind"] == "item":
            icon = gen_textures.ITEM[eid]()
            for x in range(16 * 5):
                for y in range(16 * 5):
                    c = icon.get(x // 5, y // 5)
                    if c[3] > 40:
                        out.set(ox + 16 + x, oy + 34 + y, c)
        else:
            model = stand_in(e, built)
            if e["archetype"] == "door":
                model = {"textures": model["textures"], "elements": [
                    dict(el, **{"from": [el["from"][0], el["from"][1] * 0.5, el["from"][2]],
                                "to": [el["to"][0], el["to"][1] * 0.5, el["to"][2]]}) for el in model["elements"]]}
            out.blit(render(model, textures, True), ox, oy)
        name = lang.get("%s.neroships.%s" % (e["kind"], eid), eid)
        words, lines = name.split(), [""]
        for word in words:
            if len(lines[-1]) + len(word) + 1 > 19:
                lines.append("")
            lines[-1] = (lines[-1] + " " + word).strip()
        for i, line in enumerate(lines[:2]):
            gen_textures.text(out, ox + 2, oy + 128 + i * 9, line.lower(), (226, 230, 236, 255))
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_bytes(png.encode(out.w, out.h, out.px))
    png.decode(path.read_bytes())
    print("%d ids drawn to %s" % (len(ids), path.relative_to(REPO).as_posix()))


if __name__ == "__main__":
    main()
